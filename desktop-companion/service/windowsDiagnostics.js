const { execFile } = require('child_process');
const { ALLOWLIST } = require('./allowlist');

function checkBinaryAvailable(exe, args = ['version']) {
  return new Promise((resolve) => {
    execFile(exe, args, { timeout: 3000, windowsHide: true }, (err) => {
      resolve(!err);
    });
  });
}

function executeAllowlisted(key) {
  return new Promise((resolve) => {
    const spec = ALLOWLIST[key];
    if (!spec) {
      return resolve({ ok: false, status: 'BLOCKED', output: `Endpoint '${key}' is not allowlisted.` });
    }
    if (spec.platform === 'win32' && process.platform !== 'win32') {
      return resolve({
        ok: false,
        status: 'UNSUPPORTED_OS',
        output: `Operation '${key}' requires Windows 10/11 (current host: ${process.platform}).`
      });
    }
    execFile(
      spec.exe,
      spec.args,
      { timeout: 120000, maxBuffer: 4 * 1024 * 1024, windowsHide: true },
      (err, stdout, stderr) => {
        if (err) {
          return resolve({
            ok: false,
            status: 'ERROR',
            output: (stderr || stdout || err.message || 'Command failed').trim()
          });
        }
        resolve({
          ok: true,
          status: 'OK',
          output: (stdout || stderr || '(no output)').trim()
        });
      }
    );
  });
}

module.exports = { checkBinaryAvailable, executeAllowlisted };
