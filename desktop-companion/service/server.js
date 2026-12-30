const http = require('http');
const crypto = require('crypto');
const os = require('os');
const path = require('path');
const { ALLOWLIST, verifyBearerToken } = require('./allowlist');
const { checkBinaryAvailable, executeAllowlisted } = require('./windowsDiagnostics');
const { openDatabase } = require('./db');

const HOST = '127.0.0.1'; // Strictly loopback only

function createLocalServer(options = {}) {
  const port = Number(options.port || process.env.JMAITHA_PORT || 4720);
  const sessionToken = options.token || process.env.JMAITHA_TOKEN || crypto.randomBytes(24).toString('hex');
  const db = openDatabase(options.dataDir || path.resolve(__dirname, '..'));

  function sendJson(res, statusCode, payload) {
    const body = JSON.stringify(payload);
    res.writeHead(statusCode, {
      'Content-Type': 'application/json; charset=utf-8',
      'Cache-Control': 'no-store',
      'X-Content-Type-Options': 'nosniff',
      'X-Frame-Options': 'DENY',
      'Access-Control-Allow-Origin': `http://${HOST}:${port}`
    });
    res.end(body);
  }

  function readJsonBody(req) {
    return new Promise((resolve, reject) => {
      let data = '';
      req.on('data', (chunk) => {
        data += chunk;
        if (data.length > 64 * 1024) {
          reject(new Error('Payload too large'));
          req.destroy();
        }
      });
      req.on('end', () => {
        if (!data) return resolve({});
        try {
          resolve(JSON.parse(data));
        } catch {
          reject(new Error('Invalid JSON'));
        }
      });
      req.on('error', reject);
    });
  }

  const server = http.createServer(async (req, res) => {
    const reqUrl = new URL(req.url || '/', `http://${HOST}:${port}`);

    if (req.method === 'OPTIONS') {
      res.writeHead(204);
      return res.end();
    }

    if (!verifyBearerToken(req.headers.authorization, sessionToken)) {
      return sendJson(res, 401, { error: 'Unauthorized: valid Bearer session token required.' });
    }

    if (reqUrl.pathname === '/api/v1/health' && req.method === 'GET') {
      const [adbAvailable, fastbootAvailable] = await Promise.all([
        checkBinaryAvailable('adb', ['version']),
        checkBinaryAvailable('fastboot', ['--version'])
      ]);
      return sendJson(res, 200, {
        service: 'jmaitha-tech-repair',
        version: '1.0.0',
        platform: `${os.platform()} ${os.release()}`,
        arch: os.arch(),
        hostname: os.hostname(),
        totalMemBytes: os.totalmem(),
        freeMemBytes: os.freemem(),
        uptimeSeconds: Math.floor(os.uptime()),
        adbAvailable,
        fastbootAvailable,
        allowlistCount: Object.keys(ALLOWLIST).length
      });
    }

    if (reqUrl.pathname === '/api/v1/allowlist' && req.method === 'GET') {
      const entries = Object.entries(ALLOWLIST).map(([key, spec]) => ({
        key,
        method: spec.method,
        platform: spec.platform,
        exe: spec.exe,
        args: spec.args
      }));
      return sendJson(res, 200, { items: entries });
    }

    if (reqUrl.pathname === '/api/v1/history' && req.method === 'GET') {
      return sendJson(res, 200, { items: db.getRecentLogs() });
    }

    if (reqUrl.pathname === '/api/v1/sessions' && req.method === 'GET') {
      return sendJson(res, 200, { items: db.getRepairSessions() });
    }

    if (reqUrl.pathname === '/api/v1/sessions' && req.method === 'POST') {
      try {
        const body = await readJsonBody(req);
        if (!body.deviceType || !body.model || !body.problemDescription) {
          return sendJson(res, 400, { error: 'deviceType, model, and problemDescription are required.' });
        }
        const ref = db.createRepairSession({
          deviceType: String(body.deviceType).slice(0, 20),
          manufacturer: String(body.manufacturer || '').slice(0, 80),
          model: String(body.model).slice(0, 100),
          customerName: String(body.customerName || 'Walk-in').slice(0, 120),
          problemDescription: String(body.problemDescription).slice(0, 500),
          chargeKes: Number(body.chargeKes) || 0
        });
        return sendJson(res, 201, { referenceNo: ref });
      } catch (err) {
        return sendJson(res, 400, { error: err.message });
      }
    }

    const key = reqUrl.pathname.replace(/^\/api\/v1\//, '');
    const spec = ALLOWLIST[key];
    if (!spec || req.method !== spec.method) {
      return sendJson(res, 403, { error: 'Forbidden: endpoint not in security allowlist.' });
    }

    const result = await executeAllowlisted(key);
    db.logOperation(key, result.status, result.output);
    return sendJson(res, result.ok ? 200 : 422, result);
  });

  return {
    server,
    host: HOST,
    port,
    sessionToken,
    start: () => new Promise((resolve, reject) => {
      server.once('error', reject);
      server.listen(port, HOST, () => {
        const addr = server.address();
        resolve({ host: HOST, port: addr.port, sessionToken });
      });
    }),
    stop: () => new Promise((resolve) => server.close(() => resolve()))
  };
}

if (require.main === module) {
  const svc = createLocalServer();
  svc.start().then(({ host, port, sessionToken }) => {
    console.log(`JMAITHA Tech Repair service listening on http://${host}:${port}`);
    console.log(`Session Bearer Token: ${sessionToken}`);
    console.log('Security: localhost-only binding, fixed execFile allowlist.');
  }).catch((err) => {
    console.error('Failed to start service:', err.message);
    process.exit(1);
  });
}

module.exports = { createLocalServer };
