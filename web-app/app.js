const STORE_KEYS = {
  jobs: 'jmaitha_jobs_v1',
  hashes: 'jmaitha_hashes_v1',
  logs: 'jmaitha_logs_v1',
  settings: 'jmaitha_settings_v1'
};

const VIEW_META = {
  dashboard: ['Dashboard', 'Real browser device diagnostics, offline runbooks, and repair tracking.'],
  usb: ['USB Scanner', 'WebUSB device detection in supported browsers.'],
  windows: ['Windows Centre', 'Stage 2 diagnostics, guided repairs, and official account recovery.'],
  android: ['Android Centre', 'ADB/Fastboot commands, recovery guidance, and anti-bypass policy.'],
  firmware: ['Firmware & Drivers', 'Verified official manufacturer HTTPS download portals.'],
  verify: ['Backup & SHA-256', 'Private on-device cryptographic file verification.'],
  jobs: ['Jobs & Customers', 'Offline repair tickets billed in KES with CSV/print export.'],
  settings: ['Settings & Bridge', 'Workshop profile, privacy masking, and optional Windows bridge.']
};

const WIN_RUNBOOKS = [
  { cat: 'DIAGNOSTICS', risk: 'SAFE', title: 'Windows System & Hardware Inventory', cmd: 'Get-ComputerInfo | Select-Object CsManufacturer,CsModel,WindowsProductName,WindowsVersion,OsBuildNumber,CsTotalPhysicalMemory,BiosSMBIOSBIOSVersion', desc: 'Collects make, model, Windows build, RAM, and BIOS version.', endpoint: 'windows/sysinfo' },
  { cat: 'DIAGNOSTICS', risk: 'SAFE', title: 'System File Checker — Verify Only', cmd: 'sfc /verifyonly', desc: 'Scans protected Windows files without modifying them (Run as Admin).', endpoint: 'windows/sfc-verify' },
  { cat: 'DIAGNOSTICS', risk: 'SAFE', title: 'DISM Component Store — CheckHealth', cmd: 'DISM /Online /Cleanup-Image /CheckHealth', desc: 'Checks if component store is flagged corrupted (Run as Admin).', endpoint: 'windows/dism-check' },
  { cat: 'DIAGNOSTICS', risk: 'SAFE', title: 'DISM Component Store — ScanHealth', cmd: 'DISM /Online /Cleanup-Image /ScanHealth', desc: 'Deep scan of Windows component store (Run as Admin).', endpoint: 'windows/dism-scan' },
  { cat: 'DIAGNOSTICS', risk: 'SAFE', title: 'Disk Health & SMART Status', cmd: 'Get-PhysicalDisk | Select-Object FriendlyName,MediaType,HealthStatus,OperationalStatus,Size', desc: 'Checks physical drive health before any repair.', endpoint: 'windows/disk-health' },
  { cat: 'DIAGNOSTICS', risk: 'SAFE', title: 'Laptop Battery Health Report', cmd: 'powercfg /batteryreport /output "$env:TEMP\\jmaitha-battery-report.html"', desc: 'Compares design capacity vs current full charge capacity.', endpoint: 'windows/battery-report' },
  { cat: 'DIAGNOSTICS', risk: 'SAFE', title: 'Device Manager Problem Devices', cmd: "Get-PnpDevice -PresentOnly | Where-Object { $_.Status -ne 'OK' }", desc: 'Lists missing drivers or devices reporting errors.', endpoint: 'windows/device-problems' },
  { cat: 'DIAGNOSTICS', risk: 'SAFE', title: 'Recent Critical System Events', cmd: "Get-WinEvent -FilterHashtable @{LogName='System';Level=1,2} -MaxEvents 25", desc: 'Shows latest 25 Critical/Error events.', endpoint: 'windows/event-errors' },
  { cat: 'REPAIR', risk: 'CAUTION', title: 'System File Checker — Repair', cmd: 'sfc /scannow', desc: 'Repairs corrupted protected Windows system files (backup first).' },
  { cat: 'REPAIR', risk: 'CAUTION', title: 'DISM RestoreHealth', cmd: 'DISM /Online /Cleanup-Image /RestoreHealth', desc: 'Repairs component store from Windows Update or verified ISO.' },
  { cat: 'REPAIR', risk: 'CAUTION', title: 'Network Stack Reset', cmd: 'ipconfig /flushdns && netsh winsock reset && netsh int ip reset', desc: 'Resets Winsock and TCP/IP configuration (requires restart).' },
  { cat: 'REPAIR', risk: 'CAUTION', title: 'Boot Windows Recovery (WinRE)', cmd: 'shutdown /r /o /f /t 0', desc: 'Opens Startup Repair, Safe Mode, and System Restore menus.' },
  { cat: 'ACCOUNT_RECOVERY', risk: 'SAFE', title: 'Official Microsoft Account Recovery', cmd: 'https://account.live.com/password/reset', desc: 'Authorised owner password reset — no password bypasses or hash extraction.' },
  { cat: 'ACCOUNT_RECOVERY', risk: 'SAFE', title: 'Local Account Recovery Options', cmd: 'Sign-in screen → Reset password (Security Questions / Reset USB)', desc: 'Built-in Windows recovery methods only.' }
];

const AND_RUNBOOKS = [
  { risk: 'SAFE', title: 'Check ADB Connection & Authorisation', cmd: 'adb devices -l', desc: 'Distinguishes device (authorised), unauthorized, offline, or not connected.' },
  { risk: 'SAFE', title: 'Check Fastboot / Bootloader Status', cmd: 'fastboot devices', desc: 'Detects devices in Bootloader mode without flashing or unlocking.' },
  { risk: 'SAFE', title: 'Safe Reboot Modes', cmd: 'adb reboot | adb reboot recovery | adb reboot bootloader', desc: 'Enters normal OS, Recovery, or Bootloader cleanly.' },
  { risk: 'CAUTION', title: 'Bootloop & Stuck-on-Startup Checklist', cmd: 'Check stuck buttons → Safe Mode → Wipe cache partition only', desc: 'Warn customer before any factory reset or official firmware rescue.' },
  { risk: 'SAFE', title: 'FRP / Google Account / Lock Policy', cmd: 'https://accounts.google.com/signin/recovery', desc: 'Strictly no bypasses. Use official ownership recovery only.' }
];

const PORTALS = [
  { vendor: 'Google Pixel', title: 'Official Factory Images & OTA', url: 'https://developers.google.com/android/images' },
  { vendor: 'Google Android', title: 'Platform Tools (ADB & Fastboot)', url: 'https://developer.android.com/tools/releases/platform-tools' },
  { vendor: 'Samsung', title: 'Smart Switch Official Recovery', url: 'https://www.samsung.com/us/support/owners/app/smart-switch/' },
  { vendor: 'Samsung', title: 'Official Android USB Driver', url: 'https://developer.samsung.com/android-usb-driver' },
  { vendor: 'Motorola', title: 'Software Fix Rescue Tool', url: 'https://en-us.support.motorola.com/app/softwarefix' },
  { vendor: 'Xiaomi', title: 'Official Global Support', url: 'https://www.mi.com/global/support/' },
  { vendor: 'Microsoft', title: 'Windows 11 Official Media', url: 'https://www.microsoft.com/software-download/windows11' },
  { vendor: 'Microsoft', title: 'Windows 10 Official Media', url: 'https://www.microsoft.com/software-download/windows10' },
  { vendor: 'Intel', title: 'Driver & Support Assistant', url: 'https://www.intel.com/content/www/us/en/support/detect.html' },
  { vendor: 'AMD', title: 'Official Drivers & Support', url: 'https://www.amd.com/en/support' },
  { vendor: 'NVIDIA', title: 'Official Driver Downloads', url: 'https://www.nvidia.com/Download/index.aspx' },
  { vendor: 'HP / Dell / Lenovo', title: 'HP Official Drivers', url: 'https://support.hp.com/drivers' },
  { vendor: 'Dell', title: 'Dell Support & Drivers', url: 'https://www.dell.com/support/home/en-us' },
  { vendor: 'Lenovo', title: 'Lenovo PC Support', url: 'https://pcsupport.lenovo.com/' }
];

function readJson(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw ? JSON.parse(raw) : fallback;
  } catch { return fallback; }
}
function writeJson(key, val) {
  localStorage.setItem(key, JSON.stringify(val));
}

function getSettings() {
  return readJson(STORE_KEYS.settings, {
    shopName: 'JMAITHA TECH REPAIR',
    techName: 'Local Operator',
    maskSerials: true,
    bridgeUrl: 'http://127.0.0.1:4720',
    bridgeToken: '',
    theme: 'dark'
  });
}

function maskId(val, shouldMask) {
  const s = String(val || '').trim();
  if (!s) return 'N/A';
  if (!shouldMask || s.length <= 4) return s;
  return '*'.repeat(Math.min(8, s.length - 4)) + s.slice(-4);
}

function formatBytes(b) {
  if (!b || b <= 0) return '0 B';
  const gb = b / (1024 ** 3);
  return gb >= 1 ? `${gb.toFixed(2)} GB` : `${(b / (1024 ** 2)).toFixed(1)} MB`;
}

let toastTimer;
function showToast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.hidden = true; }, 2600);
}

function addLog(source, operation, status, output) {
  const logs = readJson(STORE_KEYS.logs, []);
  logs.unshift({ id: Date.now(), time: new Date().toLocaleString(), source, operation, status, output: String(output).slice(0, 1200) });
  writeJson(STORE_KEYS.logs, logs.slice(0, 80));
  renderLogs();
}

function navigate(view) {
  document.querySelectorAll('.view').forEach((v) => v.classList.toggle('active', v.id === `view-${view}`));
  document.querySelectorAll('.nav-item, .mnav-item').forEach((b) => b.classList.toggle('active', b.dataset.view === view));
  const [title, sub] = VIEW_META[view];
  document.getElementById('pageTitle').textContent = title;
  document.getElementById('pageSubtitle').textContent = sub;
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

async function captureTelemetry(logIt = false) {
  const jobs = readJson(STORE_KEYS.jobs, []);
  const hashes = readJson(STORE_KEYS.hashes, []);
  const online = navigator.onLine;
  const conn = navigator.connection || {};
  let batteryText = 'Unavailable in this browser';
  if (navigator.getBattery) {
    try {
      const bat = await navigator.getBattery();
      batteryText = `${Math.round(bat.level * 100)}% (${bat.charging ? 'Charging' : 'Discharging'})`;
    } catch {}
  }
  let storageText = 'Unavailable';
  if (navigator.storage && navigator.storage.estimate) {
    try {
      const est = await navigator.storage.estimate();
      storageText = `${formatBytes(est.usage)} used of ${formatBytes(est.quota)} quota`;
    } catch {}
  }

  const pill = document.getElementById('netStatusPill');
  pill.textContent = online ? 'Online' : 'Offline Mode';
  pill.className = `pill ${online ? 'ok' : 'warn'}`;

  document.getElementById('kpiGrid').innerHTML = '';
  const kpis = [
    ['Status', online ? 'Online' : 'Offline', 'Local-first PWA'],
    ['CPU Threads', String(navigator.hardwareConcurrency || 'N/A'), 'Reported by OS'],
    ['Repair Jobs', String(jobs.length), `${jobs.filter((j) => j.status !== 'COLLECTED').length} active`],
    ['Verified Hashes', String(hashes.filter((h) => h.status === 'MATCH').length), `${hashes.length} logged`]
  ];
  for (const [t, v, s] of kpis) {
    const card = document.createElement('div');
    card.className = 'card';
    card.innerHTML = `<div class="metric-title"></div><div class="metric-val"></div><div class="metric-sub"></div>`;
    card.querySelector('.metric-title').textContent = t;
    card.querySelector('.metric-val').textContent = v;
    card.querySelector('.metric-sub').textContent = s;
    document.getElementById('kpiGrid').appendChild(card);
  }

  const rows = [
    ['Platform / OS', navigator.platform || 'Unknown'],
    ['Screen', `${window.screen.width} × ${window.screen.height} @ ${window.devicePixelRatio || 1}x`],
    ['Battery', batteryText],
    ['RAM Estimate', navigator.deviceMemory ? `~${navigator.deviceMemory} GB` : 'Hidden by browser'],
    ['Network Type', conn.effectiveType ? `${conn.effectiveType.toUpperCase()} (${conn.downlink || '?'} Mbps)` : (online ? 'Connected' : 'Offline')],
    ['Browser Storage', storageText],
    ['WebUSB Support', navigator.usb ? 'Supported (Chromium)' : 'Not supported in this browser'],
    ['Language / Timezone', `${navigator.language} • ${Intl.DateTimeFormat().resolvedOptions().timeZone}`]
  ];
  const list = document.getElementById('telemetryList');
  list.innerHTML = '';
  for (const [k, v] of rows) {
    const r = document.createElement('div');
    r.className = 'kv-row';
    const ke = document.createElement('span'); ke.className = 'kv-key'; ke.textContent = k;
    const ve = document.createElement('span'); ve.className = 'kv-val'; ve.textContent = v;
    r.append(ke, ve);
    list.appendChild(r);
  }
  document.getElementById('telemetryTime').textContent = new Date().toLocaleTimeString();
  if (logIt) {
    addLog('BROWSER_HOST', 'Device Telemetry Snapshot', 'OK', rows.map(([k, v]) => `${k}: ${v}`).join('\n'));
    showToast('Device scan saved to local logs.');
  }
}

async function listUsbDevices() {
  const notice = document.getElementById('usbSupportNotice');
  const list = document.getElementById('usbDevicesList');
  list.innerHTML = '';
  if (!navigator.usb) {
    notice.textContent = 'WebUSB is unavailable in this browser. Open in Chrome or Edge on a laptop/Android phone for real USB scanning.';
    return;
  }
  notice.textContent = 'WebUSB ready. Click "Pair / Scan USB Device" to grant browser access to a connected USB device.';
  const devices = await navigator.usb.getDevices();
  if (!devices.length) {
    list.innerHTML = '<div class="muted">No USB devices paired with this browser yet.</div>';
    return;
  }
  for (const d of devices) {
    const box = document.createElement('div');
    box.className = 'item-box';
    const title = document.createElement('strong');
    title.textContent = d.productName || 'USB Device';
    const meta = document.createElement('div');
    meta.className = 'muted';
    meta.textContent = `${d.manufacturerName || 'Unknown Vendor'} • VID 0x${d.vendorId.toString(16).padStart(4, '0').toUpperCase()} / PID 0x${d.productId.toString(16).padStart(4, '0').toUpperCase()}`;
    box.append(title, meta);
    list.appendChild(box);
  }
}

function renderRunbooks(container, items, allowBridge = false) {
  container.innerHTML = '';
  for (const rb of items) {
    const card = document.createElement('div');
    card.className = 'card';
    const top = document.createElement('div');
    top.className = 'row-between';
    const title = document.createElement('strong');
    title.textContent = rb.title;
    const pill = document.createElement('span');
    pill.className = `pill ${rb.risk === 'SAFE' ? 'ok' : 'warn'}`;
    pill.textContent = rb.risk;
    top.append(title, pill);

    const desc = document.createElement('p');
    desc.className = 'muted';
    desc.textContent = rb.desc;

    const cmdBox = document.createElement('div');
    cmdBox.className = 'cmd-box';
    const code = document.createElement('code');
    code.textContent = rb.cmd;
    const copyBtn = document.createElement('button');
    copyBtn.className = 'btn';
    copyBtn.textContent = 'Copy';
    copyBtn.addEventListener('click', () => {
      navigator.clipboard?.writeText(rb.cmd);
      showToast('Copied to clipboard.');
    });
    cmdBox.append(code, copyBtn);
    card.append(top, desc, cmdBox);

    if (allowBridge && rb.endpoint) {
      const runBtn = document.createElement('button');
      runBtn.className = 'btn primary spacer-top';
      runBtn.textContent = 'Run via Local Windows Bridge';
      runBtn.addEventListener('click', () => runBridgeEndpoint(rb));
      card.appendChild(runBtn);
    }
    container.appendChild(card);
  }
}

async function runBridgeEndpoint(rb) {
  const s = getSettings();
  const outCard = document.getElementById('winBridgeOutput');
  const pre = document.getElementById('winBridgePre');
  const statusEl = document.getElementById('winBridgeStatus');
  const labelEl = document.getElementById('winBridgeLabel');
  outCard.hidden = false;
  labelEl.textContent = `BRIDGE /api/v1/${rb.endpoint}`;
  statusEl.className = 'pill warn';
  statusEl.textContent = 'RUNNING';
  pre.textContent = 'Connecting to configured localhost Windows Companion Service...';
  try {
    const method = rb.endpoint.startsWith('windows/sfc') || rb.endpoint.startsWith('windows/dism') || rb.endpoint.startsWith('windows/battery') ? 'POST' : 'GET';
    const res = await fetch(`${s.bridgeUrl.replace(/\/$/, '')}/api/v1/${rb.endpoint}`, {
      method,
      headers: s.bridgeToken ? { Authorization: `Bearer ${s.bridgeToken}` } : {}
    });
    const text = await res.text();
    statusEl.className = `pill ${res.ok ? 'ok' : 'err'}`;
    statusEl.textContent = res.ok ? 'OK' : `HTTP ${res.status}`;
    pre.textContent = text;
    addLog('WINDOWS_BRIDGE', rb.title, res.ok ? 'OK' : 'ERROR', text);
  } catch (err) {
    statusEl.className = 'pill err';
    statusEl.textContent = 'OFFLINE';
    const msg = `Unable to reach ${s.bridgeUrl}. Start desktop-companion on Windows or copy the command above directly.`;
    pre.textContent = msg;
    addLog('WINDOWS_BRIDGE', rb.title, 'OFFLINE', msg);
  }
}

function renderPortals(filter = '') {
  const grid = document.getElementById('portalGrid');
  grid.innerHTML = '';
  const q = filter.trim().toLowerCase();
  for (const p of PORTALS.filter((x) => !q || x.vendor.toLowerCase().includes(q) || x.title.toLowerCase().includes(q))) {
    const card = document.createElement('div');
    card.className = 'card';
    card.innerHTML = `<div class="metric-title"></div><strong></strong><div class="spacer-top"></div>`;
    card.querySelector('.metric-title').textContent = p.vendor;
    card.querySelector('strong').textContent = p.title;
    const link = document.createElement('a');
    link.href = p.url;
    link.target = '_blank';
    link.rel = 'noopener noreferrer';
    link.className = 'btn';
    link.style.display = 'inline-block';
    link.style.textDecoration = 'none';
    link.textContent = 'Open Official Portal';
    card.appendChild(link);
    grid.appendChild(card);
  }
}

async function computeSelectedHash() {
  const file = document.getElementById('hashFileInput').files[0];
  if (!file) return showToast('Select a file first.');
  const algo = document.getElementById('hashAlgo').value;
  const purpose = document.getElementById('hashPurpose').value.trim() || 'FIRMWARE';
  const expected = document.getElementById('expectedHash').value.trim().toLowerCase().replace(/\s+/g, '');
  const out = document.getElementById('hashOutput');
  out.hidden = false;
  out.textContent = `Computing ${algo} for ${file.name} locally...`;
  const buf = await file.arrayBuffer();
  const digestBuf = await crypto.subtle.digest(algo, buf);
  const hex = Array.from(new Uint8Array(digestBuf)).map((b) => b.toString(16).padStart(2, '0')).join('');
  const status = !expected ? 'COMPUTED' : expected === hex ? 'MATCH' : 'MISMATCH';
  out.textContent = `File: ${file.name} (${formatBytes(file.size)})\n${algo}: ${hex}\nResult: ${status}`;
  const hashes = readJson(STORE_KEYS.hashes, []);
  hashes.unshift({ id: Date.now(), name: file.name, size: file.size, algo, hex, status, purpose });
  writeJson(STORE_KEYS.hashes, hashes.slice(0, 50));
  addLog('SHA_VERIFIER', `${algo} Check: ${file.name}`, status === 'MISMATCH' ? 'ERROR' : 'OK', `${hex} (${status})`);
  renderHashHistory();
  showToast(status === 'MATCH' ? 'Checksum MATCH verified!' : status === 'MISMATCH' ? 'WARNING: Checksum MISMATCH!' : 'Hash computed locally.');
}

function renderHashHistory() {
  const list = document.getElementById('hashHistoryList');
  const hashes = readJson(STORE_KEYS.hashes, []);
  list.innerHTML = '';
  if (!hashes.length) {
    list.innerHTML = '<div class="muted">No files verified yet.</div>';
    return;
  }
  for (const h of hashes.slice(0, 12)) {
    const box = document.createElement('div');
    box.className = 'item-box';
    const top = document.createElement('div'); top.className = 'row-between';
    const name = document.createElement('strong'); name.textContent = `${h.name} (${h.purpose})`;
    const pill = document.createElement('span'); pill.className = `pill ${h.status === 'MATCH' ? 'ok' : h.status === 'MISMATCH' ? 'err' : ''}`; pill.textContent = h.status;
    top.append(name, pill);
    const meta = document.createElement('div'); meta.className = 'mono-label spacer-top'; meta.style.wordBreak = 'break-all'; meta.textContent = `${h.algo}: ${h.hex}`;
    box.append(top, meta);
    list.appendChild(box);
  }
}

function renderJobs() {
  const s = getSettings();
  const jobs = readJson(STORE_KEYS.jobs, []);
  const list = document.getElementById('jobsList');
  const total = jobs.reduce((acc, j) => acc + Number(j.laborKes || 0) + Number(j.partsKes || 0), 0);
  document.getElementById('revenueLabel').textContent = `Total: KES ${total.toLocaleString('en-US', { minimumFractionDigits: 2 })}`;
  list.innerHTML = '';
  if (!jobs.length) {
    list.innerHTML = '<div class="muted">No repair jobs logged yet.</div>';
    return;
  }
  for (const j of jobs) {
    const box = document.createElement('div');
    box.className = 'item-box';
    const top = document.createElement('div'); top.className = 'row-between wrap';
    const title = document.createElement('strong'); title.textContent = `${j.ref} • ${j.manufacturer} ${j.model} (${j.deviceType})`;
    const sum = (Number(j.laborKes || 0) + Number(j.partsKes || 0)).toFixed(2);
    const pill = document.createElement('span'); pill.className = `pill ${j.status === 'COLLECTED' || j.status === 'READY' ? 'ok' : 'warn'}`; pill.textContent = `${j.status} • KES ${sum}`;
    top.append(title, pill);
    const meta = document.createElement('div'); meta.className = 'muted';
    meta.textContent = `Customer: ${j.customerName} • Serial: ${maskId(j.serial, s.maskSerials)} • Fault: ${j.fault}`;
    const actions = document.createElement('div'); actions.className = 'row-gap spacer-top';
    const nextBtn = document.createElement('button'); nextBtn.className = 'btn'; nextBtn.textContent = 'Mark Ready / Collected';
    nextBtn.addEventListener('click', () => {
      j.status = j.status === 'READY' ? 'COLLECTED' : 'READY';
      writeJson(STORE_KEYS.jobs, jobs);
      renderJobs();
      captureTelemetry();
    });
    const delBtn = document.createElement('button'); delBtn.className = 'btn'; delBtn.textContent = 'Delete';
    delBtn.addEventListener('click', () => {
      writeJson(STORE_KEYS.jobs, jobs.filter((x) => x.id !== j.id));
      renderJobs();
      captureTelemetry();
    });
    actions.append(nextBtn, delBtn);
    box.append(top, meta, actions);
    list.appendChild(box);
  }
}

function renderLogs() {
  const list = document.getElementById('logsList');
  const logs = readJson(STORE_KEYS.logs, []);
  list.innerHTML = '';
  if (!logs.length) {
    list.innerHTML = '<div class="muted">No diagnostic logs recorded.</div>';
    return;
  }
  for (const l of logs.slice(0, 20)) {
    const box = document.createElement('div');
    box.className = 'item-box';
    const top = document.createElement('div'); top.className = 'row-between';
    const t = document.createElement('strong'); t.textContent = `${l.operation} (${l.time})`;
    const p = document.createElement('span'); p.className = `pill ${l.status === 'OK' ? 'ok' : l.status === 'ERROR' || l.status === 'OFFLINE' ? 'err' : 'warn'}`; p.textContent = l.status;
    top.append(t, p);
    const out = document.createElement('pre'); out.className = 'terminal'; out.textContent = l.output;
    box.append(top, out);
    list.appendChild(box);
  }
}

function exportCsv() {
  const s = getSettings();
  const jobs = readJson(STORE_KEYS.jobs, []);
  if (!jobs.length) return showToast('No repair jobs to export.');
  const esc = (v) => `"${String(v ?? '').replace(/"/g, '""')}"`;
  const lines = ['Ref,Customer,Phone,DeviceType,Manufacturer,Model,Serial,Fault,Status,LaborKES,PartsKES,TotalKES'];
  for (const j of jobs) {
    const total = Number(j.laborKes || 0) + Number(j.partsKes || 0);
    lines.push([j.ref, j.customerName, j.phone, j.deviceType, j.manufacturer, j.model, maskId(j.serial, s.maskSerials), j.fault, j.status, j.laborKes, j.partsKes, total].map(esc).join(','));
  }
  const blob = new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8' });
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = `jmaitha_repair_jobs_${Date.now()}.csv`;
  a.click();
  showToast('CSV exported.');
}

function applyTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme);
  document.getElementById('themeToggleBtn').textContent = theme === 'dark' ? 'Light Mode' : 'Dark Mode';
}

// Install prompt support
let deferredPrompt = null;
window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault();
  deferredPrompt = e;
  document.getElementById('installPwaBtn').hidden = false;
});

document.addEventListener('DOMContentLoaded', () => {
  const s = getSettings();
  applyTheme(s.theme);
  document.getElementById('shopNameInput').value = s.shopName;
  document.getElementById('techNameInput').value = s.techName;
  document.getElementById('maskSerialsToggle').checked = s.maskSerials;
  document.getElementById('bridgeUrlInput').value = s.bridgeUrl;
  document.getElementById('bridgeTokenInput').value = s.bridgeToken;

  document.querySelectorAll('[data-view]').forEach((b) => b.addEventListener('click', () => navigate(b.dataset.view)));
  document.querySelectorAll('[data-jump]').forEach((b) => b.addEventListener('click', () => navigate(b.dataset.jump)));

  document.getElementById('themeToggleBtn').addEventListener('click', () => {
    const cur = getSettings();
    cur.theme = cur.theme === 'dark' ? 'light' : 'dark';
    writeJson(STORE_KEYS.settings, cur);
    applyTheme(cur.theme);
  });

  document.getElementById('installPwaBtn').addEventListener('click', async () => {
    if (!deferredPrompt) return;
    deferredPrompt.prompt();
    await deferredPrompt.userChoice;
    deferredPrompt = null;
    document.getElementById('installPwaBtn').hidden = true;
  });

  document.getElementById('scanDeviceBtn').addEventListener('click', () => captureTelemetry(true));
  document.getElementById('usbRefreshBtn').addEventListener('click', listUsbDevices);
  document.getElementById('usbRequestBtn').addEventListener('click', async () => {
    if (!navigator.usb) return showToast('WebUSB requires Chrome or Edge.');
    try {
      await navigator.usb.requestDevice({ filters: [] });
      await listUsbDevices();
    } catch {}
  });

  const winContainer = document.getElementById('winRunbooks');
  renderRunbooks(winContainer, WIN_RUNBOOKS.filter((r) => r.cat === 'DIAGNOSTICS'), true);
  document.querySelectorAll('#winFilterRow .chip').forEach((chip) => {
    chip.addEventListener('click', () => {
      document.querySelectorAll('#winFilterRow .chip').forEach((c) => c.classList.toggle('active', c === chip));
      renderRunbooks(winContainer, WIN_RUNBOOKS.filter((r) => r.cat === chip.dataset.cat), true);
    });
  });

  renderRunbooks(document.getElementById('andRunbooks'), AND_RUNBOOKS, false);
  renderPortals('');
  document.getElementById('portalSearch').addEventListener('input', (e) => renderPortals(e.target.value));
  document.getElementById('computeHashBtn').addEventListener('click', computeSelectedHash);

  document.getElementById('jobForm').addEventListener('submit', (e) => {
    e.preventDefault();
    const f = e.target;
    const jobs = readJson(STORE_KEYS.jobs, []);
    const ref = `JTR-${new Date().getFullYear()}-${String(jobs.length + 1).padStart(4, '0')}`;
    jobs.unshift({
      id: Date.now(), ref, status: 'INTAKE',
      customerName: f.customerName.value.trim(),
      phone: f.phone.value.trim(),
      deviceType: f.deviceType.value,
      manufacturer: f.manufacturer.value.trim(),
      model: f.model.value.trim(),
      serial: f.serial.value.trim(),
      fault: f.fault.value.trim(),
      laborKes: Number(f.laborKes.value || 0),
      partsKes: Number(f.partsKes.value || 0)
    });
    writeJson(STORE_KEYS.jobs, jobs);
    f.reset();
    renderJobs();
    captureTelemetry();
    showToast(`Created repair ticket ${ref}.`);
  });

  document.getElementById('exportCsvBtn').addEventListener('click', exportCsv);
  document.getElementById('printJobsBtn').addEventListener('click', () => window.print());

  document.getElementById('saveSettingsBtn').addEventListener('click', () => {
    const next = {
      ...getSettings(),
      shopName: document.getElementById('shopNameInput').value.trim() || 'JMAITHA TECH REPAIR',
      techName: document.getElementById('techNameInput').value.trim() || 'Local Operator',
      maskSerials: document.getElementById('maskSerialsToggle').checked,
      bridgeUrl: document.getElementById('bridgeUrlInput').value.trim() || 'http://127.0.0.1:4720',
      bridgeToken: document.getElementById('bridgeTokenInput').value.trim()
    };
    writeJson(STORE_KEYS.settings, next);
    renderJobs();
    showToast('Settings saved locally.');
  });

  document.getElementById('testBridgeBtn').addEventListener('click', async () => {
    const cur = getSettings();
    const el = document.getElementById('bridgeStatusText');
    try {
      const res = await fetch(`${cur.bridgeUrl.replace(/\/$/, '')}/api/v1/health`, {
        headers: cur.bridgeToken ? { Authorization: `Bearer ${cur.bridgeToken}` } : {}
      });
      el.textContent = res.ok ? `Connected: ${await res.text()}` : `Bridge returned HTTP ${res.status}`;
    } catch {
      el.textContent = `Offline: cannot reach ${cur.bridgeUrl}`;
    }
  });

  document.getElementById('clearLogsBtn').addEventListener('click', () => {
    writeJson(STORE_KEYS.logs, []);
    renderLogs();
    showToast('Logs cleared.');
  });

  window.addEventListener('online', () => captureTelemetry());
  window.addEventListener('offline', () => captureTelemetry());

  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }

  captureTelemetry();
  listUsbDevices();
  renderHashHistory();
  renderJobs();
  renderLogs();
});
