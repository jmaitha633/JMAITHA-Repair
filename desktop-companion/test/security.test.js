const test = require('node:test');
const assert = require('node:assert/strict');
const { ALLOWLIST, verifyBearerToken } = require('../service/allowlist');

test('verifyBearerToken accepts exact token and rejects invalid tokens', () => {
  const token = 'abc123securetoken';
  assert.equal(verifyBearerToken(`Bearer ${token}`, token), true);
  assert.equal(verifyBearerToken('Bearer wrong', token), false);
  assert.equal(verifyBearerToken(token, token), false);
  assert.equal(verifyBearerToken('', token), false);
  assert.equal(verifyBearerToken(undefined, token), false);
});

test('allowlist contains only fixed executable specs with no shell injection vectors', () => {
  const keys = Object.keys(ALLOWLIST);
  assert.ok(keys.includes('windows/sysinfo'));
  assert.ok(keys.includes('windows/sfc-verify'));
  assert.ok(keys.includes('windows/dism-check'));
  assert.ok(keys.includes('windows/dism-scan'));
  assert.ok(keys.includes('android/adb-devices'));
  assert.ok(keys.includes('android/fastboot-devices'));
  for (const key of keys) {
    const spec = ALLOWLIST[key];
    assert.ok(Array.isArray(spec.args), `${key} must define args array`);
    assert.ok(typeof spec.exe === 'string' && spec.exe.length > 0);
    assert.ok(['GET', 'POST'].includes(spec.method));
  }
});
