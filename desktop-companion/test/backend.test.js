const test = require('node:test');
const assert = require('node:assert/strict');
const { hashPassword, verifyPassword, generateSessionToken, hashToken, hasRole, ROLES } = require('../service/auth');
const { ALLOWLIST } = require('../service/allowlist');

test('scrypt password hashing verifies valid password and rejects wrong password', () => {
  const hash = hashPassword('JmaithaLab!2026');
  assert.ok(hash.startsWith('scrypt:'));
  assert.equal(verifyPassword('JmaithaLab!2026', hash), true);
  assert.equal(verifyPassword('WrongPass!2026', hash), false);
  assert.throws(() => hashPassword('short'));
});

test('session token hashing is deterministic SHA-256 and never stores raw token', () => {
  const tok = generateSessionToken();
  assert.equal(tok.length, 64);
  const hashed = hashToken(tok);
  assert.notEqual(hashed, tok);
  assert.equal(hashed.length, 64);
  assert.equal(hashToken(tok), hashed);
});

test('RBAC hasRole enforces ADMIN, TECHNICIAN, and RECEPTIONIST boundaries', () => {
  assert.deepEqual(ROLES, ['ADMIN', 'TECHNICIAN', 'RECEPTIONIST']);
  assert.equal(hasRole({ role: 'ADMIN' }, ['ADMIN']), true);
  assert.equal(hasRole({ role: 'TECHNICIAN' }, ['ADMIN']), false);
  assert.equal(hasRole({ role: 'RECEPTIONIST' }, ['ADMIN', 'TECHNICIAN']), false);
  assert.equal(hasRole({ role: 'TECHNICIAN' }, ['ADMIN', 'TECHNICIAN']), true);
});

test('high-impact Windows repairs require explicit consent flag in allowlist', () => {
  for (const op of ['windows/sfc-scannow', 'windows/dism-restore', 'windows/chkdsk-scan']) {
    assert.ok(ALLOWLIST[op], `${op} must exist`);
    assert.equal(ALLOWLIST[op].requiresConsent, true, `${op} must require explicit consent`);
    assert.equal(ALLOWLIST[op].requiresAdmin, true, `${op} must declare admin requirement`);
  }
});
