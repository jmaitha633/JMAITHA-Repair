const path = require('path');
const fs = require('fs');
const Database = require('better-sqlite3');

const REPAIR_STATUSES = Object.freeze([
  'Received',
  'Diagnosing',
  'Awaiting Approval',
  'Awaiting Parts',
  'Repairing',
  'Testing',
  'Completed',
  'Collected'
]);

function openDatabase(baseDir) {
  const dataDir = path.join(baseDir, 'config');
  fs.mkdirSync(dataDir, { recursive: true });
  const dbPath = path.join(dataDir, 'jmaitha_companion.db');
  const db = new Database(dbPath);
  db.pragma('journal_mode = WAL');
  db.pragma('foreign_keys = ON');

  // Preserve legacy tables verbatim and add normalized production tables additively
  db.exec(`
    CREATE TABLE IF NOT EXISTS diagnostic_history (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      endpoint TEXT NOT NULL,
      status TEXT NOT NULL,
      output TEXT NOT NULL,
      created_at TEXT NOT NULL DEFAULT (datetime('now'))
    );
    CREATE TABLE IF NOT EXISTS repair_sessions (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      reference_no TEXT UNIQUE NOT NULL,
      customer_name TEXT DEFAULT 'Walk-in',
      device_type TEXT NOT NULL,
      manufacturer TEXT,
      model TEXT,
      problem_description TEXT,
      charge_kes REAL DEFAULT 0,
      status TEXT DEFAULT 'INTAKE',
      outcome TEXT DEFAULT '',
      created_at TEXT NOT NULL DEFAULT (datetime('now'))
    );

    CREATE TABLE IF NOT EXISTS users (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      username TEXT UNIQUE NOT NULL,
      display_name TEXT NOT NULL,
      role TEXT NOT NULL CHECK(role IN ('ADMIN','TECHNICIAN','RECEPTIONIST')),
      password_hash TEXT NOT NULL,
      active INTEGER NOT NULL DEFAULT 1,
      created_at TEXT NOT NULL DEFAULT (datetime('now'))
    );

    CREATE TABLE IF NOT EXISTS sessions (
      token_hash TEXT PRIMARY KEY,
      user_id INTEGER NOT NULL,
      expires_at INTEGER NOT NULL,
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );

    CREATE TABLE IF NOT EXISTS customers (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      full_name TEXT NOT NULL,
      phone TEXT NOT NULL,
      email TEXT DEFAULT '',
      address TEXT DEFAULT '',
      notes TEXT DEFAULT '',
      created_at TEXT NOT NULL DEFAULT (datetime('now'))
    );

    CREATE TABLE IF NOT EXISTS devices (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      customer_id INTEGER,
      device_type TEXT NOT NULL CHECK(device_type IN ('ANDROID','WINDOWS')),
      manufacturer TEXT NOT NULL,
      model TEXT NOT NULL,
      variant TEXT DEFAULT '',
      serial_or_imei TEXT DEFAULT '',
      os_version TEXT DEFAULT '',
      ownership_confirmed INTEGER NOT NULL DEFAULT 0,
      last_status TEXT DEFAULT 'Registered',
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL
    );

    CREATE TABLE IF NOT EXISTS repair_jobs (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      reference_no TEXT UNIQUE NOT NULL,
      customer_id INTEGER,
      device_id INTEGER,
      assigned_user_id INTEGER,
      device_type TEXT NOT NULL CHECK(device_type IN ('ANDROID','WINDOWS')),
      manufacturer TEXT NOT NULL,
      model TEXT NOT NULL,
      reported_problem TEXT NOT NULL,
      diagnosis TEXT DEFAULT '',
      repair_procedure TEXT DEFAULT '',
      parts_used TEXT DEFAULT '',
      labor_kes REAL NOT NULL DEFAULT 0,
      parts_kes REAL NOT NULL DEFAULT 0,
      status TEXT NOT NULL DEFAULT 'Received' CHECK(status IN (
        'Received','Diagnosing','Awaiting Approval','Awaiting Parts',
        'Repairing','Testing','Completed','Collected'
      )),
      backup_verified INTEGER NOT NULL DEFAULT 0,
      customer_approved INTEGER NOT NULL DEFAULT 0,
      warranty_notes TEXT DEFAULT '30 days software service warranty',
      completed_at TEXT,
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      updated_at TEXT NOT NULL DEFAULT (datetime('now')),
      FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE SET NULL,
      FOREIGN KEY (device_id) REFERENCES devices(id) ON DELETE SET NULL,
      FOREIGN KEY (assigned_user_id) REFERENCES users(id) ON DELETE SET NULL
    );

    CREATE TABLE IF NOT EXISTS firmware_records (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      manufacturer TEXT NOT NULL,
      model TEXT NOT NULL,
      variant TEXT DEFAULT '',
      version TEXT NOT NULL,
      source_url TEXT NOT NULL,
      expected_sha256 TEXT DEFAULT '',
      verified_sha256 TEXT DEFAULT '',
      integrity_status TEXT NOT NULL DEFAULT 'UNVERIFIED',
      created_at TEXT NOT NULL DEFAULT (datetime('now'))
    );

    CREATE TABLE IF NOT EXISTS backup_records (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      device_id INTEGER,
      file_name TEXT NOT NULL,
      size_bytes INTEGER NOT NULL DEFAULT 0,
      sha256 TEXT NOT NULL,
      destination TEXT DEFAULT 'Local Technician Storage',
      verified INTEGER NOT NULL DEFAULT 1,
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      FOREIGN KEY (device_id) REFERENCES devices(id) ON DELETE SET NULL
    );

    CREATE TABLE IF NOT EXISTS audit_logs (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      actor_user_id INTEGER,
      actor_username TEXT NOT NULL,
      action TEXT NOT NULL,
      target TEXT DEFAULT '',
      status TEXT NOT NULL,
      details TEXT DEFAULT '',
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      FOREIGN KEY (actor_user_id) REFERENCES users(id) ON DELETE SET NULL
    );

    CREATE TABLE IF NOT EXISTS app_settings (
      key TEXT PRIMARY KEY,
      value TEXT NOT NULL,
      updated_at TEXT NOT NULL DEFAULT (datetime('now'))
    );
  `);

  function nextJobRef() {
    const year = new Date().getFullYear();
    const row = db.prepare('SELECT COUNT(*) AS cnt FROM repair_jobs').get();
    return `JTR-${year}-${String((row.cnt || 0) + 1).padStart(4, '0')}`;
  }

  return {
    dbPath,
    close: () => db.close(),

    // Legacy helpers preserved
    logOperation: (endpoint, status, output) =>
      db.prepare('INSERT INTO diagnostic_history (endpoint, status, output) VALUES (?, ?, ?)')
        .run(endpoint, status, String(output).slice(0, 8000)),
    getRecentLogs: () =>
      db.prepare('SELECT id, endpoint, status, output, created_at FROM diagnostic_history ORDER BY id DESC LIMIT 150').all(),

    // Users & Auth
    countUsers: () => db.prepare('SELECT COUNT(*) AS cnt FROM users').get().cnt,
    createUser: ({ username, displayName, role, passwordHash }) =>
      db.prepare('INSERT INTO users (username, display_name, role, password_hash) VALUES (?, ?, ?, ?)')
        .run(username.trim().toLowerCase(), displayName.trim(), role, passwordHash),
    findUserByUsername: (username) =>
      db.prepare('SELECT * FROM users WHERE username = ? AND active = 1').get(String(username).trim().toLowerCase()),
    listUsers: () =>
      db.prepare('SELECT id, username, display_name, role, active, created_at FROM users ORDER BY id ASC').all(),

    // Sessions
    createSession: (tokenHash, userId, expiresAt) =>
      db.prepare('INSERT INTO sessions (token_hash, user_id, expires_at) VALUES (?, ?, ?)').run(tokenHash, userId, expiresAt),
    getSessionUser: (tokenHash) =>
      db.prepare(`
        SELECT u.id, u.username, u.display_name, u.role, s.expires_at
        FROM sessions s JOIN users u ON u.id = s.user_id
        WHERE s.token_hash = ? AND u.active = 1
      `).get(tokenHash),
    deleteSession: (tokenHash) =>
      db.prepare('DELETE FROM sessions WHERE token_hash = ?').run(tokenHash),

    // Audit Logs
    logAudit: ({ actorUserId = null, actorUsername = 'system', action, target = '', status = 'OK', details = '' }) =>
      db.prepare('INSERT INTO audit_logs (actor_user_id, actor_username, action, target, status, details) VALUES (?, ?, ?, ?, ?, ?)')
        .run(actorUserId, actorUsername, action, target, status, String(details).slice(0, 4000)),
    getAuditLogs: () =>
      db.prepare('SELECT * FROM audit_logs ORDER BY id DESC LIMIT 200').all(),

    // Customers
    listCustomers: () =>
      db.prepare('SELECT * FROM customers ORDER BY id DESC').all(),
    createCustomer: ({ fullName, phone, email = '', address = '', notes = '' }) =>
      db.prepare('INSERT INTO customers (full_name, phone, email, address, notes) VALUES (?, ?, ?, ?, ?)')
        .run(fullName, phone, email, address, notes),
    deleteCustomer: (id) =>
      db.prepare('DELETE FROM customers WHERE id = ?').run(id),

    // Devices
    listDevices: () =>
      db.prepare(`
        SELECT d.*, c.full_name AS customer_name
        FROM devices d LEFT JOIN customers c ON c.id = d.customer_id
        ORDER BY d.id DESC
      `).all(),
    createDevice: ({ customerId = null, deviceType, manufacturer, model, variant = '', serialOrImei = '', osVersion = '', ownershipConfirmed = 0 }) =>
      db.prepare(`
        INSERT INTO devices (customer_id, device_type, manufacturer, model, variant, serial_or_imei, os_version, ownership_confirmed)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
      `).run(customerId, deviceType, manufacturer, model, variant, serialOrImei, osVersion, ownershipConfirmed ? 1 : 0),

    // Repair Jobs
    listRepairJobs: () =>
      db.prepare(`
        SELECT j.*, c.full_name AS customer_name, u.display_name AS technician_name
        FROM repair_jobs j
        LEFT JOIN customers c ON c.id = j.customer_id
        LEFT JOIN users u ON u.id = j.assigned_user_id
        ORDER BY j.id DESC
      `).all(),
    createRepairJob: (input) => {
      const ref = nextJobRef();
      const info = db.prepare(`
        INSERT INTO repair_jobs (
          reference_no, customer_id, device_id, assigned_user_id, device_type,
          manufacturer, model, reported_problem, diagnosis, repair_procedure,
          parts_used, labor_kes, parts_kes, status, warranty_notes
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `).run(
        ref,
        input.customerId || null,
        input.deviceId || null,
        input.assignedUserId || null,
        input.deviceType,
        input.manufacturer,
        input.model,
        input.reportedProblem,
        input.diagnosis || '',
        input.repairProcedure || '',
        input.partsUsed || '',
        Number(input.laborKes || 0),
        Number(input.partsKes || 0),
        REPAIR_STATUSES.includes(input.status) ? input.status : 'Received',
        input.warrantyNotes || '30 days software service warranty'
      );
      return { id: info.lastInsertRowid, referenceNo: ref };
    },
    updateRepairJob: (id, patch) => {
      const current = db.prepare('SELECT * FROM repair_jobs WHERE id = ?').get(id);
      if (!current) return null;
      const nextStatus = REPAIR_STATUSES.includes(patch.status) ? patch.status : current.status;
      const completedAt = (nextStatus === 'Completed' || nextStatus === 'Collected')
        ? (current.completed_at || new Date().toISOString())
        : current.completed_at;
      db.prepare(`
        UPDATE repair_jobs SET
          status = ?, diagnosis = ?, repair_procedure = ?, parts_used = ?,
          labor_kes = ?, parts_kes = ?, backup_verified = ?, customer_approved = ?,
          completed_at = ?, updated_at = datetime('now')
        WHERE id = ?
      `).run(
        nextStatus,
        patch.diagnosis ?? current.diagnosis,
        patch.repairProcedure ?? current.repair_procedure,
        patch.partsUsed ?? current.parts_used,
        patch.laborKes != null ? Number(patch.laborKes) : current.labor_kes,
        patch.partsKes != null ? Number(patch.partsKes) : current.parts_kes,
        patch.backupVerified != null ? (patch.backupVerified ? 1 : 0) : current.backup_verified,
        patch.customerApproved != null ? (patch.customerApproved ? 1 : 0) : current.customer_approved,
        completedAt,
        id
      );
      return db.prepare('SELECT * FROM repair_jobs WHERE id = ?').get(id);
    },
    deleteRepairJob: (id) => db.prepare('DELETE FROM repair_jobs WHERE id = ?').run(id),

    // Dashboard Real Stats
    getDashboardStats: () => {
      const totalDevices = db.prepare('SELECT COUNT(*) AS cnt FROM devices').get().cnt;
      const totalCustomers = db.prepare('SELECT COUNT(*) AS cnt FROM customers').get().cnt;
      const totalJobs = db.prepare('SELECT COUNT(*) AS cnt FROM repair_jobs').get().cnt;
      const pendingJobs = db.prepare("SELECT COUNT(*) AS cnt FROM repair_jobs WHERE status NOT IN ('Completed','Collected')").get().cnt;
      const completedJobs = db.prepare("SELECT COUNT(*) AS cnt FROM repair_jobs WHERE status IN ('Completed','Collected')").get().cnt;
      const awaitingApproval = db.prepare("SELECT COUNT(*) AS cnt FROM repair_jobs WHERE status = 'Awaiting Approval'").get().cnt;
      const revenueRow = db.prepare('SELECT COALESCE(SUM(labor_kes + parts_kes), 0) AS total FROM repair_jobs').get();
      const totalDiagnostics = db.prepare('SELECT COUNT(*) AS cnt FROM diagnostic_history').get().cnt;
      return {
        totalDevices,
        totalCustomers,
        totalJobs,
        pendingJobs,
        completedJobs,
        awaitingApproval,
        totalRevenueKes: revenueRow.total,
        totalDiagnostics
      };
    },

    // Firmware & Backups
    listFirmware: () => db.prepare('SELECT * FROM firmware_records ORDER BY id DESC').all(),
    addFirmware: (f) => db.prepare(`
      INSERT INTO firmware_records (manufacturer, model, variant, version, source_url, expected_sha256, verified_sha256, integrity_status)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    `).run(f.manufacturer, f.model, f.variant || '', f.version, f.sourceUrl, f.expectedSha256 || '', f.verifiedSha256 || '', f.integrityStatus || 'UNVERIFIED'),

    listBackups: () => db.prepare('SELECT * FROM backup_records ORDER BY id DESC').all(),
    addBackup: (b) => db.prepare(`
      INSERT INTO backup_records (device_id, file_name, size_bytes, sha256, destination, verified)
      VALUES (?, ?, ?, ?, ?, ?)
    `).run(b.deviceId || null, b.fileName, Number(b.sizeBytes || 0), b.sha256, b.destination || 'Local Storage', b.verified ? 1 : 0),

    // Legacy compatibility endpoints
    createRepairSession: ({ customerName, deviceType, manufacturer, model, problemDescription, chargeKes }) => {
      const year = new Date().getFullYear();
      const seq = (db.prepare('SELECT COUNT(*) AS count FROM repair_sessions').get().count || 0) + 1;
      const ref = `JTR-${year}-${String(seq).padStart(4, '0')}`;
      db.prepare('INSERT INTO repair_sessions (reference_no, customer_name, device_type, manufacturer, model, problem_description, charge_kes) VALUES (?, ?, ?, ?, ?, ?, ?)')
        .run(ref, customerName, deviceType, manufacturer, model, problemDescription, chargeKes);
      return ref;
    },
    getRepairSessions: () =>
      db.prepare('SELECT id, reference_no, customer_name, device_type, manufacturer, model, problem_description, charge_kes, status, outcome, created_at FROM repair_sessions ORDER BY id DESC LIMIT 100').all(),

    // Full JSON backup snapshot (excludes password hashes & session tokens)
    exportBackupSnapshot: () => ({
      exportedAt: new Date().toISOString(),
      customers: db.prepare('SELECT * FROM customers').all(),
      devices: db.prepare('SELECT * FROM devices').all(),
      repairJobs: db.prepare('SELECT * FROM repair_jobs').all(),
      diagnosticHistory: db.prepare('SELECT * FROM diagnostic_history ORDER BY id DESC LIMIT 200').all(),
      firmwareRecords: db.prepare('SELECT * FROM firmware_records').all(),
      backupRecords: db.prepare('SELECT * FROM backup_records').all(),
      auditLogs: db.prepare('SELECT * FROM audit_logs ORDER BY id DESC LIMIT 200').all()
    })
  };
}

module.exports = { openDatabase, REPAIR_STATUSES };
