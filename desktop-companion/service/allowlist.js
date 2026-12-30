const crypto = require('crypto');

// Strict allowlist of fixed executable commands & arguments.
// Zero shell expansion, zero user-supplied flags, zero arbitrary exec.
const ALLOWLIST = Object.freeze({
  'windows/sysinfo': {
    method: 'GET',
    platform: 'win32',
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Reads manufacturer, model, Windows edition/build, CPU, RAM, and BIOS version.',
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
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Inspects physical SSD/HDD media types, SMART HealthStatus, and sizes.',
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
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Lists Device Manager devices reporting non-OK status or missing drivers.',
    exe: 'powershell.exe',
    args: [
      '-NoProfile',
      '-NonInteractive',
      '-Command',
      "Get-PnpDevice -PresentOnly | Where-Object { $_.Status -ne 'OK' } | Select-Object Class,FriendlyName,Status,Problem,InstanceId | ConvertTo-Json"
    ]
  },
  'windows/drivers': {
    method: 'GET',
    platform: 'win32',
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Enumerates signed installed Windows drivers, providers, and versions.',
    exe: 'powershell.exe',
    args: [
      '-NoProfile',
      '-NonInteractive',
      '-Command',
      'Get-CimInstance Win32_PnPSignedDriver | Select-Object -First 80 DeviceName,Manufacturer,DriverVersion,DriverDate,IsSigned | ConvertTo-Json'
    ]
  },
  'windows/network': {
    method: 'GET',
    platform: 'win32',
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Reads network adapter states, link speeds, and IP configuration.',
    exe: 'powershell.exe',
    args: [
      '-NoProfile',
      '-NonInteractive',
      '-Command',
      'Get-NetAdapter | Select-Object Name,InterfaceDescription,Status,LinkSpeed | ConvertTo-Json'
    ]
  },
  'windows/update-status': {
    method: 'GET',
    platform: 'win32',
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Checks Windows Update service state and latest installed hotfixes.',
    exe: 'powershell.exe',
    args: [
      '-NoProfile',
      '-NonInteractive',
      '-Command',
      '@{ service = (Get-Service wuauserv | Select-Object Name,Status,StartType); hotfixes = (Get-HotFix | Sort-Object InstalledOn -Descending | Select-Object -First 10 HotFixID,Description,InstalledOn) } | ConvertTo-Json -Depth 3'
    ]
  },
  'windows/event-errors': {
    method: 'GET',
    platform: 'win32',
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Reads the latest 25 Critical and Error Windows System events.',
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
    risk: 'SAFE',
    requiresAdmin: true,
    description: 'Runs read-only System File Checker (sfc /verifyonly) without modifying files.',
    exe: 'sfc.exe',
    args: ['/verifyonly']
  },
  'windows/dism-check': {
    method: 'POST',
    platform: 'win32',
    risk: 'SAFE',
    requiresAdmin: true,
    description: 'Checks whether the Windows component store is flagged as corrupted.',
    exe: 'DISM.exe',
    args: ['/Online', '/Cleanup-Image', '/CheckHealth']
  },
  'windows/dism-scan': {
    method: 'POST',
    platform: 'win32',
    risk: 'SAFE',
    requiresAdmin: true,
    description: 'Performs a deep scan of the Windows component store.',
    exe: 'DISM.exe',
    args: ['/Online', '/Cleanup-Image', '/ScanHealth']
  },
  'windows/battery-report': {
    method: 'POST',
    platform: 'win32',
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Generates an official Windows laptop battery health HTML report.',
    exe: 'powercfg.exe',
    args: ['/batteryreport', '/output', 'jmaitha-battery-report.html']
  },
  'windows/sfc-scannow': {
    method: 'POST',
    platform: 'win32',
    risk: 'CAUTION',
    requiresAdmin: true,
    requiresConsent: true,
    description: 'Repairs corrupted protected Windows system files from the component store.',
    exe: 'sfc.exe',
    args: ['/scannow']
  },
  'windows/dism-restore': {
    method: 'POST',
    platform: 'win32',
    risk: 'CAUTION',
    requiresAdmin: true,
    requiresConsent: true,
    description: 'Repairs the Windows component store using Windows Update.',
    exe: 'DISM.exe',
    args: ['/Online', '/Cleanup-Image', '/RestoreHealth']
  },
  'windows/chkdsk-scan': {
    method: 'POST',
    platform: 'win32',
    risk: 'CAUTION',
    requiresAdmin: true,
    requiresConsent: true,
    description: 'Runs an online NTFS scan on C: (verify SMART health first).',
    exe: 'chkdsk.exe',
    args: ['C:', '/scan']
  },
  'android/adb-devices': {
    method: 'GET',
    platform: 'any',
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Lists attached Android devices and RSA authorisation status via ADB.',
    exe: 'adb',
    args: ['devices', '-l']
  },
  'android/fastboot-devices': {
    method: 'GET',
    platform: 'any',
    risk: 'SAFE',
    requiresAdmin: false,
    description: 'Lists Android devices in Fastboot/Bootloader mode without modifying partitions.',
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
