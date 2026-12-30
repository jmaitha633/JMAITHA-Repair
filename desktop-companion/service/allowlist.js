const crypto = require('crypto');

// Strict allowlist of fixed executable commands & arguments.
// Zero shell expansion, zero user-supplied flags, zero arbitrary exec.
const ALLOWLIST = Object.freeze({
  'windows/sysinfo': {
    method: 'GET',
    platform: 'win32',
    exe: 'powershell.exe',
    args: [
      '-NoProfile',
      '-NonInteractive',
      '-Command',
      'Get-ComputerInfo | Select-Object CsManufacturer,CsModel,WindowsProductName,WindowsVersion,OsBuildNumber,CsProcessors,CsTotalPhysicalMemory,BiosSMBIOSBIOSVersion | ConvertTo-Json -Depth 2'
    ]
  },
  'windows/disk-health': {
    method: 'GET',
    platform: 'win32',
    exe: 'powershell.exe',
    args: [
      '-NoProfile',
      '-NonInteractive',
      '-Command',
      'Get-PhysicalDisk | Select-Object FriendlyName,MediaType,HealthStatus,OperationalStatus,Size | ConvertTo-Json'
    ]
  },
  'windows/device-problems': {
    method: 'GET',
    platform: 'win32',
    exe: 'powershell.exe',
    args: [
      '-NoProfile',
      '-NonInteractive',
      '-Command',
      "Get-PnpDevice -PresentOnly | Where-Object { $_.Status -ne 'OK' } | Select-Object Class,FriendlyName,Status,Problem,InstanceId | ConvertTo-Json"
    ]
  },
  'windows/event-errors': {
    method: 'GET',
    platform: 'win32',
    exe: 'powershell.exe',
    args: [
      '-NoProfile',
      '-NonInteractive',
      '-Command',
      "Get-WinEvent -FilterHashtable @{LogName='System';Level=1,2} -MaxEvents 25 | Select-Object TimeCreated,Id,ProviderName,Message | ConvertTo-Json"
    ]
  },
  'windows/sfc-verify': {
    method: 'POST',
    platform: 'win32',
    exe: 'sfc.exe',
    args: ['/verifyonly']
  },
  'windows/dism-check': {
    method: 'POST',
    platform: 'win32',
    exe: 'DISM.exe',
    args: ['/Online', '/Cleanup-Image', '/CheckHealth']
  },
  'windows/dism-scan': {
    method: 'POST',
    platform: 'win32',
    exe: 'DISM.exe',
    args: ['/Online', '/Cleanup-Image', '/ScanHealth']
  },
  'windows/battery-report': {
    method: 'POST',
    platform: 'win32',
    exe: 'powercfg.exe',
    args: ['/batteryreport', '/output', 'jmaitha-battery-report.html']
  },
  'android/adb-devices': {
    method: 'GET',
    platform: 'any',
    exe: 'adb',
    args: ['devices', '-l']
  },
  'android/fastboot-devices': {
    method: 'GET',
    platform: 'any',
    exe: 'fastboot',
    args: ['devices']
  }
});

function verifyBearerToken(authHeader, expectedToken) {
  if (!expectedToken) return false;
  if (!authHeader || !authHeader.startsWith('Bearer ')) return false;
  const supplied = Buffer.from(authHeader.slice(7).trim());
  const expected = Buffer.from(expectedToken);
  if (supplied.length !== expected.length) return false;
  return crypto.timingSafeEqual(supplied, expected);
}

module.exports = { ALLOWLIST, verifyBearerToken };
