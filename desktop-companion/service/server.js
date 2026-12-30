const http = require('http');
const crypto = require('crypto');
const os = require('os');
const path = require('path');
const { ALLOWLIST, verifyBearerToken } = require('./allowlist');
const { checkBinaryAvailable, executeAllowlisted } = require('./windowsDiagnostics');
const { openDatabase, REPAIR_STATUSES } = require('./db');
const {
  ROLES,
  hashPassword,
  verifyPassword,
  generateSessionToken,
  hashToken,
  extractBearer,
  hasRole
} = require('./auth');

const HOST = '127.0.0.1';
const ALLOWED_ORIGINS = /^https?:\/\/(127\.0\.0\.1|localhost)(:\d+)?$/;

function createLocalServer(options = {}) {
  const port = Number(options.port || process.env.JMAITHA_PORT || 4720);
  const serviceToken = options.token || process.env.JMAITHA_TOKEN || crypto.randomBytes(24).toString('hex');
  const db = openDatabase(options.dataDir || path.resolve(__dirname, '..'));

  function setCorsHeaders(req, res) {
    const origin = req.headers.origin;
    if (origin && ALLOWED_ORIGINS.test(origin)) {
      res.setHeader('Access-Control-Allow-Origin', origin);
    } else {
      res.setHeader('Access-Control-Allow-Origin', `http://${HOST}:${port}`);
    }
    res.setHeader('Access-Control-Allow-Headers', 'Authorization, Content-Type');
    res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PATCH, DELETE, OPTIONS');
    res.setHeader('Vary', 'Origin');
  }

  function sendJson(req, res, statusCode, payload) {
    setCorsHeaders(req, res);
    res.writeHead(statusCode, {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'no-store',
      'X-Content-Type-Options': 'nosniff',
      'X-Frame-Options': 'DENY'
    });
    res.end(JSON.stringify(payload));
  }

  function readJsonBody(req) {
    return new Promise((resolve, reject) => {
      let data = '';
      req.on('data', (chunk) => {
        data += chunk;
        if (data.length > 128 * 1024) {
          reject(new Error('Payload too large'));
          req.destroy();
        }
      });
      req.on('end', () => {
        if (!data) return resolve({});
        try { resolve(JSON.parse(data)); }
        catch { reject(new Error('Invalid JSON payload')); }
      });
      req.on('error', reject);
    });
  }

  function resolveAuth(req) {
    const token = extractBearer(req.headers.authorization);
    if (!token) return null;
    // Direct service token grants ADMIN access for local Electron shell
    if (verifyBearerToken(req.headers.authorization, serviceToken)) {
      return { id: null, username: 'local-service', display_name: 'Local Workstation', role: 'ADMIN', isServiceToken: true };
    }
    const session = db.getSessionUser(hashToken(token));
    if (!session || session.expires_at < Date.now()) {
      if (session) db.deleteSession(hashToken(token));
      return null;
    }
    return session;
  }

  const server = http.createServer(async (req, res) => {
    const reqUrl = new URL(req.url || '/', `http://${HOST}:${port}`);
    const p = reqUrl.pathname;

    if (req.method === 'OPTIONS') {
      setCorsHeaders(req, res);
      res.writeHead(204);
      return res.end();
    }

    try {
      // Unauthenticated bootstrap status endpoint
      if (p === '/api/v1/auth/status' && req.method === 'GET') {
        return sendJson(req, res, 200, {
          initialized: db.countUsers() > 0,
          service: 'jmaitha-repair-companion',
          version: '2.0.0'
        });
      }

      // First-run Admin creation (only allowed when 0 users exist)
      if (p === '/api/v1/auth/setup' && req.method === 'POST') {
        if (db.countUsers() > 0) {
          return sendJson(req, res, 409, { error: 'Admin account already initialized.' });
        }
        const body = await readJsonBody(req);
        if (!body.username || !body.displayName || !body.password) {
          return sendJson(req, res, 400, { error: 'username, displayName, and password (8+ chars) are required.' });
        }
        const passwordHash = hashPassword(body.password);
        const info = db.createUser({
          username: body.username,
          displayName: body.displayName,
          role: 'ADMIN',
          passwordHash
        });
        db.logAudit({
          actorUserId: info.lastInsertRowid,
          actorUsername: body.username,
          action: 'ADMIN_BOOTSTRAP',
          target: 'users',
          status: 'OK'
        });
        return sendJson(req, res, 201, { ok: true, username: body.username, role: 'ADMIN' });
      }

      // Login
      if (p === '/api/v1/auth/login' && req.method === 'POST') {
        const body = await readJsonBody(req);
        const user = db.findUserByUsername(body.username || '');
        if (!user || !verifyPassword(body.password || '', user.password_hash)) {
          db.logAudit({
            actorUsername: String(body.username || 'unknown'),
            action: 'LOGIN_FAILED',
            target: 'auth',
            status: 'ERROR'
          });
          return sendJson(req, res, 401, { error: 'Invalid username or password.' });
        }
        const token = generateSessionToken();
        const expiresAt = Date.now() + 12 * 60 * 60 * 1000;
        db.createSession(hashToken(token), user.id, expiresAt);
        db.logAudit({
          actorUserId: user.id,
          actorUsername: user.username,
          action: 'LOGIN',
          target: 'auth',
          status: 'OK'
        });
        return sendJson(req, res, 200, {
          token,
          expiresAt,
          user: { id: user.id, username: user.username, displayName: user.display_name, role: user.role }
        });
      }

      // All remaining endpoints require authentication
      const actor = resolveAuth(req);
      if (!actor) {
        return sendJson(req, res, 401, { error: 'Unauthorized: valid session or Bearer token required.' });
      }

      if (p === '/api/v1/auth/logout' && req.method === 'POST') {
        const tok = extractBearer(req.headers.authorization);
        if (tok && !actor.isServiceToken) db.deleteSession(hashToken(tok));
        return sendJson(req, res, 200, { ok: true });
      }

      if (p === '/api/v1/health' && req.method === 'GET') {
        const [adbAvailable, fastbootAvailable] = await Promise.all([
          checkBinaryAvailable('adb', ['version']),
          checkBinaryAvailable('fastboot', ['--version'])
        ]);
        return sendJson(req, res, 200, {
          service: 'jmaitha-repair-companion',
          version: '2.0.0',
          platform: `${os.platform()} ${os.release()}`,
          arch: os.arch(),
          hostname: os.hostname(),
          totalMemBytes: os.totalmem(),
          freeMemBytes: os.freemem(),
          uptimeSeconds: Math.floor(os.uptime()),
          adbAvailable,
          fastbootAvailable,
          allowlistCount: Object.keys(ALLOWLIST).length,
          stats: db.getDashboardStats()
        });
      }

      if (p === '/api/v1/stats' && req.method === 'GET') {
        return sendJson(req, res, 200, db.getDashboardStats());
      }

      if (p === '/api/v1/allowlist' && req.method === 'GET') {
        const items = Object.entries(ALLOWLIST).map(([key, spec]) => ({
          key,
          method: spec.method,
          platform: spec.platform,
          risk: spec.risk || 'SAFE',
          requiresAdmin: Boolean(spec.requiresAdmin),
          requiresConsent: Boolean(spec.requiresConsent),
          description: spec.description || '',
          exe: spec.exe,
          args: spec.args
        }));
        return sendJson(req, res, 200, { items });
      }

      if (p === '/api/v1/users' && req.method === 'GET') {
        if (!hasRole(actor, ['ADMIN'])) return sendJson(req, res, 403, { error: 'Admin role required.' });
        return sendJson(req, res, 200, { items: db.listUsers() });
      }
      if (p === '/api/v1/users' && req.method === 'POST') {
        if (!hasRole(actor, ['ADMIN'])) return sendJson(req, res, 403, { error: 'Admin role required.' });
        const body = await readJsonBody(req);
        if (!ROLES.includes(body.role)) return sendJson(req, res, 400, { error: 'Invalid role.' });
        const passwordHash = hashPassword(body.password);
        const info = db.createUser({
          username: body.username,
          displayName: body.displayName,
          role: body.role,
          passwordHash
        });
        db.logAudit({ actorUserId: actor.id, actorUsername: actor.username, action: 'USER_CREATED', target: body.username, status: 'OK' });
        return sendJson(req, res, 201, { id: info.lastInsertRowid });
      }

      if (p === '/api/v1/customers' && req.method === 'GET') {
        return sendJson(req, res, 200, { items: db.listCustomers() });
      }
      if (p === '/api/v1/customers' && req.method === 'POST') {
        const b = await readJsonBody(req);
        if (!b.fullName || !b.phone) return sendJson(req, res, 400, { error: 'fullName and phone are required.' });
        const info = db.createCustomer(b);
        db.logAudit({ actorUserId: actor.id, actorUsername: actor.username, action: 'CUSTOMER_CREATED', target: b.fullName, status: 'OK' });
        return sendJson(req, res, 201, { id: info.lastInsertRowid });
      }

      if (p === '/api/v1/devices' && req.method === 'GET') {
        return sendJson(req, res, 200, { items: db.listDevices() });
      }
      if (p === '/api/v1/devices' && req.method === 'POST') {
        const b = await readJsonBody(req);
        if (!['ANDROID', 'WINDOWS'].includes(b.deviceType) || !b.manufacturer || !b.model) {
          return sendJson(req, res, 400, { error: 'deviceType (ANDROID/WINDOWS), manufacturer, and model are required.' });
        }
        const info = db.createDevice(b);
        db.logAudit({ actorUserId: actor.id, actorUsername: actor.username, action: 'DEVICE_REGISTERED', target: `${b.manufacturer} ${b.model}`, status: 'OK' });
        return sendJson(req, res, 201, { id: info.lastInsertRowid });
      }

      if (p === '/api/v1/jobs' && req.method === 'GET') {
        return sendJson(req, res, 200, { items: db.listRepairJobs(), statuses: REPAIR_STATUSES });
      }
      if (p === '/api/v1/jobs' && req.method === 'POST') {
        const b = await readJsonBody(req);
        if (!['ANDROID', 'WINDOWS'].includes(b.deviceType) || !b.manufacturer || !b.model || !b.reportedProblem) {
          return sendJson(req, res, 400, { error: 'deviceType, manufacturer, model, and reportedProblem are required.' });
        }
        const created = db.createRepairJob({ ...b, assignedUserId: b.assignedUserId || actor.id });
        db.logAudit({ actorUserId: actor.id, actorUsername: actor.username, action: 'JOB_CREATED', target: created.referenceNo, status: 'OK' });
        return sendJson(req, res, 201, created);
      }
      const jobMatch = p.match(/^\/api\/v1\/jobs\/(\d+)$/);
      if (jobMatch && req.method === 'PATCH') {
        if (!hasRole(actor, ['ADMIN', 'TECHNICIAN'])) {
          return sendJson(req, res, 403, { error: 'Technician or Admin role required to update repairs.' });
        }
        const b = await readJsonBody(req);
        const updated = db.updateRepairJob(Number(jobMatch[1]), b);
        if (!updated) return sendJson(req, res, 404, { error: 'Repair job not found.' });
        db.logAudit({ actorUserId: actor.id, actorUsername: actor.username, action: 'JOB_UPDATED', target: updated.reference_no, status: 'OK', details: `Status -> ${updated.status}` });
        return sendJson(req, res, 200, updated);
      }
      if (jobMatch && req.method === 'DELETE') {
        if (!hasRole(actor, ['ADMIN'])) return sendJson(req, res, 403, { error: 'Admin role required to delete repair jobs.' });
        db.deleteRepairJob(Number(jobMatch[1]));
        db.logAudit({ actorUserId: actor.id, actorUsername: actor.username, action: 'JOB_DELETED', target: jobMatch[1], status: 'OK' });
        return sendJson(req, res, 200, { ok: true });
      }

      if (p === '/api/v1/history' && req.method === 'GET') {
        return sendJson(req, res, 200, { items: db.getRecentLogs() });
      }
      if (p === '/api/v1/audit' && req.method === 'GET') {
        if (!hasRole(actor, ['ADMIN', 'TECHNICIAN'])) return sendJson(req, res, 403, { error: 'Elevated role required.' });
        return sendJson(req, res, 200, { items: db.getAuditLogs() });
      }
      if (p === '/api/v1/backup/export' && req.method === 'GET') {
        if (!hasRole(actor, ['ADMIN'])) return sendJson(req, res, 403, { error: 'Admin role required for database backup.' });
        db.logAudit({ actorUserId: actor.id, actorUsername: actor.username, action: 'DB_BACKUP_EXPORT', target: 'sqlite', status: 'OK' });
        return sendJson(req, res, 200, db.exportBackupSnapshot());
      }

      // Legacy /api/v1/sessions preserved
      if (p === '/api/v1/sessions' && req.method === 'GET') {
        return sendJson(req, res, 200, { items: db.getRepairSessions() });
      }
      if (p === '/api/v1/sessions' && req.method === 'POST') {
        const body = await readJsonBody(req);
        if (!body.deviceType || !body.model || !body.problemDescription) {
          return sendJson(req, res, 400, { error: 'deviceType, model, and problemDescription are required.' });
        }
        const ref = db.createRepairSession(body);
        return sendJson(req, res, 201, { referenceNo: ref });
      }

      // Allowlisted Windows & Android Operations
      const key = p.replace(/^\/api\/v1\//, '');
      const spec = ALLOWLIST[key];
      if (!spec || req.method !== spec.method) {
        return sendJson(req, res, 403, { error: 'Forbidden: endpoint not in security allowlist.' });
      }
      if (!hasRole(actor, ['ADMIN', 'TECHNICIAN'])) {
        return sendJson(req, res, 403, { error: 'Technician or Admin role required for diagnostics.' });
      }
      if (spec.requiresConsent) {
        const body = await readJsonBody(req);
        if (body.confirmed !== true) {
          return sendJson(req, res, 409, {
            error: 'Explicit technician confirmation required ({ "confirmed": true }).',
            operation: key,
            description: spec.description,
            risk: spec.risk
          });
        }
      }

      const result = await executeAllowlisted(key);
      db.logOperation(key, result.status, result.output);
      db.logAudit({
        actorUserId: actor.id,
        actorUsername: actor.username,
        action: `EXEC_${key.toUpperCase()}`,
        target: spec.exe,
        status: result.status,
        details: result.output.slice(0, 300)
      });
      return sendJson(req, res, result.ok ? 200 : 422, result);
    } catch (err) {
      return sendJson(req, res, 400, { error: err.message || 'Bad request' });
    }
  });

  return {
    server,
    db,
    host: HOST,
    port,
    sessionToken: serviceToken,
    start: () => new Promise((resolve, reject) => {
      server.once('error', reject);
      server.listen(port, HOST, () => {
        const addr = server.address();
        resolve({ host: HOST, port: addr.port, sessionToken: serviceToken });
      });
    }),
    stop: () => new Promise((resolve) => server.close(() => { db.close(); resolve(); }))
  };
}

if (require.main === module) {
  const svc = createLocalServer();
  svc.start().then(({ host, port, sessionToken }) => {
    console.log(`JMAITHA Repair Companion Service v2.0 listening on http://${host}:${port}`);
    console.log(`Service Bearer Token: ${sessionToken}`);
    console.log('Security: localhost-only binding, scrypt auth, RBAC, fixed execFile allowlist.');
  }).catch((err) => {
    console.error('Failed to start service:', err.message);
    process.exit(1);
  });
}

module.exports = { createLocalServer };
