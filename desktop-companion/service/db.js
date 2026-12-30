const path = require('path');
const fs = require('fs');
const Database = require('better-sqlite3');

function openDatabase(baseDir) {
  const dataDir = path.join(baseDir, 'config');
  fs.mkdirSync(dataDir, { recursive: true });
  const dbPath = path.join(dataDir, 'jmaitha_companion.db');
  const db = new Database(dbPath);
  db.pragma('journal_mode = WAL');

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
  `);

  const insertLog = db.prepare(
    'INSERT INTO diagnostic_history (endpoint, status, output) VALUES (?, ?, ?)'
  );
  const recentLogs = db.prepare(
    'SELECT id, endpoint, status, output, created_at FROM diagnostic_history ORDER BY id DESC LIMIT 100'
  );
  const countSessions = db.prepare('SELECT COUNT(*) AS count FROM repair_sessions');
  const insertSession = db.prepare(
    'INSERT INTO repair_sessions (reference_no, customer_name, device_type, manufacturer, model, problem_description, charge_kes) VALUES (?, ?, ?, ?, ?, ?, ?)'
  );
  const listSessions = db.prepare(
    'SELECT id, reference_no, customer_name, device_type, manufacturer, model, problem_description, charge_kes, status, outcome, created_at FROM repair_sessions ORDER BY id DESC LIMIT 100'
  );

  return {
    logOperation: (endpoint, status, output) =>
      insertLog.run(endpoint, status, String(output).slice(0, 8000)),
    getRecentLogs: () => recentLogs.all(),
    createRepairSession: ({ customerName, deviceType, manufacturer, model, problemDescription, chargeKes }) => {
      const year = new Date().getFullYear();
      const seq = (countSessions.get().count || 0) + 1;
      const ref = `JTR-${year}-${String(seq).padStart(4, '0')}`;
      insertSession.run(ref, customerName, deviceType, manufacturer, model, problemDescription, chargeKes);
      return ref;
    },
    getRepairSessions: () => listSessions.all()
  };
}

module.exports = { openDatabase };
