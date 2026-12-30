const STORE = {
  customers: 'jtr_customers_v2',
  devices: 'jtr_devices_v2',
  jobs: 'jtr_jobs_v2',
  audits: 'jtr_audits_v2',
  cfg: 'jtr_cfg_v2',
  session: 'jtr_session_v2'
};

const REPAIR_STATUSES = [
  'Received', 'Diagnosing', 'Awaiting Approval', 'Awaiting Parts',
  'Repairing', 'Testing', 'Completed', 'Collected'
];

const VIEW_META = {
  dashboard: ['Dashboard', 'Real database statistics, quick actions, and live system health.'],
  android: ['Android Device Repair Centre', 'USB / ADB / Fastboot detection, diagnostics, and owner-authorized recovery.'],
  windows: ['Windows Laptop Repair Centre', 'Allowlisted SFC, DISM, CHKDSK, SMART, drivers, and recovery tools.'],
  toolbox: ['Software Repair Toolbox', 'Real log analyser, SHA-256 verifier, and servicing checklists.'],
  firmware: ['Official Firmware & Drivers', 'Verified manufacturer HTTPS portals — never unofficial mirrors.'],
  customers: ['Customers & Devices', 'Owner-verified device registry linked to customer profiles.'],
  jobs: ['Repair Jobs (KES)', '8-stage repair workflow, KES billing, CSV export & printable receipts.'],
  audit: ['Logs & Audit Trail', 'Diagnostic history, security events, and database backups.'],
  settings: ['Companion Service & Security', 'Localhost bridge config, RBAC authentication, and command allowlist.']
};

const ANDROID_OEMS = [
  ['Samsung', 'Smart Switch & Official USB Driver'],
  ['Tecno', 'Transsion Official Support / OTA'],
  ['Infinix', 'Transsion Official Support / OTA'],
  ['Itel', 'Transsion Official Support / OTA'],
  ['Xiaomi', 'MIUI/HyperOS Official Updater'],
  ['Redmi', 'Xiaomi Official Global Support'],
  ['Oppo', 'ColorOS Official Support'],
  ['Vivo', 'Funtouch/OriginOS Official Support'],
  ['Nokia / HMD', 'HMD Official Device Support'],
  ['Motorola', 'Software Fix Official Rescue'],
  ['Google Pixel', 'Android Flash Tool & OTA'],
  ['Other Android', 'Built-in System Updater & ADB']
];

const WIN_OPS = [
  { cat: 'DIAGNOSTIC', key: 'windows/sysinfo', risk: 'SAFE', admin: false, title: 'System & Hardware Inventory', desc: 'Reads manufacturer, model, Windows build, CPU, RAM, and BIOS.', cmd: 'Get-ComputerInfo (allowlisted fields)' },
  { cat: 'DIAGNOSTIC', key: 'windows/sfc-verify', risk: 'SAFE', admin: true, title: 'System File Checker (Verify Only)', desc: 'Scans protected Windows files without modifying them.', cmd: 'sfc /verifyonly' },
  { cat: 'DIAGNOSTIC', key: 'windows/dism-check', risk: 'SAFE', admin: true, title: 'DISM CheckHealth', desc: 'Quick check for Windows component store corruption flags.', cmd: 'DISM /Online /Cleanup-Image /CheckHealth' },
  { cat: 'DIAGNOSTIC', key: 'windows/dism-scan', risk: 'SAFE', admin: true, title: 'DISM ScanHealth', desc: 'Deep scan of Windows component store health.', cmd: 'DISM /Online /Cleanup-Image /ScanHealth' },
  { cat: 'DIAGNOSTIC', key: 'windows/disk-health', risk: 'SAFE', admin: false, title: 'Disk Health & SMART Status', desc: 'Checks physical drive operational status before any repair.', cmd: 'Get-PhysicalDisk' },
  { cat: 'DIAGNOSTIC', key: 'windows/device-problems', risk: 'SAFE', admin: false, title: 'Device Manager Problem Devices', desc: 'Identifies missing drivers or hardware error codes.', cmd: "Get-PnpDevice | Where Status -ne 'OK'" },
  { cat: 'DIAGNOSTIC', key: 'windows/drivers', risk: 'SAFE', admin: false, title: 'Signed Driver Inventory', desc: 'Enumerates installed PnP signed drivers and versions.', cmd: 'Get-CimInstance Win32_PnPSignedDriver' },
  { cat: 'DIAGNOSTIC', key: 'windows/network', risk: 'SAFE', admin: false, title: 'Network Adapter Diagnostics', desc: 'Reads adapter states and link speeds.', cmd: 'Get-NetAdapter' },
  { cat: 'DIAGNOSTIC', key: 'windows/update-status', risk: 'SAFE', admin: false, title: 'Windows Update Status & Hotfixes', desc: 'Checks wuauserv status and latest installed updates.', cmd: 'Get-Service wuauserv; Get-HotFix' },
  { cat: 'DIAGNOSTIC', key: 'windows/battery-report', risk: 'SAFE', admin: false, title: 'Laptop Battery Health Report', desc: 'Generates official HTML battery wear report.', cmd: 'powercfg /batteryreport' },
  { cat: 'DIAGNOSTIC', key: 'windows/event-errors', risk: 'SAFE', admin: false, title: 'Critical System Events (Last 25)', desc: 'Inspects recent Kernel-Power, disk, and crash events.', cmd: 'Get-WinEvent -Level 1,2 -MaxEvents 25' },
  { cat: 'REPAIR', key: 'windows/sfc-scannow', risk: 'CAUTION', admin: true, consent: true, title: 'SFC /scannow System File Repair', desc: 'Replaces corrupted protected Windows files from component store. Back up customer data first.', cmd: 'sfc /scannow' },
  { cat: 'REPAIR', key: 'windows/dism-restore', risk: 'CAUTION', admin: true, consent: true, title: 'DISM RestoreHealth Repair', desc: 'Repairs Windows component store via Windows Update. Requires AC power & internet.', cmd: 'DISM /Online /Cleanup-Image /RestoreHealth' },
  { cat: 'REPAIR', key: 'windows/chkdsk-scan', risk: 'CAUTION', admin: true, consent: true, title: 'CHKDSK C: /scan (Online NTFS)', desc: 'Verify SMART disk health first — never stress a failing drive before backup.', cmd: 'chkdsk C: /scan' },
  { cat: 'RECOVERY', key: null, risk: 'SAFE', admin: false, title: 'Windows Recovery Environment (WinRE)', desc: 'Startup Repair, Safe Mode, and System Restore without wiping user data.', cmd: 'shutdown /r /o /f /t 0' },
  { cat: 'RECOVERY', key: null, risk: 'SAFE', admin: false, title: 'Official Microsoft Account Password Reset', desc: 'Legitimate owner recovery via account.live.com/password/reset. Never bypass passwords or BitLocker.', cmd: 'https://account.live.com/password/reset' }
];

const OFFICIAL_PORTALS = [
  { vendor: 'Google Pixel', cat: 'Android Firmware', title: 'Android Factory Images & Flash Tool', url: 'https://developers.google.com/android/images' },
  { vendor: 'Google Android', cat: 'Platform Tools', title: 'Official ADB, Fastboot & USB Driver', url: 'https://developer.android.com/tools/releases/platform-tools' },
  { vendor: 'Samsung', cat: 'Android Firmware', title: 'Smart Switch Emergency Recovery', url: 'https://www.samsung.com/us/support/owners/app/smart-switch/' },
  { vendor: 'Samsung', cat: 'Drivers', title: 'Samsung Android USB Driver', url: 'https://developer.samsung.com/android-usb-driver' },
  { vendor: 'Motorola', cat: 'Android Firmware', title: 'Motorola Software Fix', url: 'https://en-us.support.motorola.com/app/softwarefix' },
  { vendor: 'Nokia / HMD', cat: 'Android Support', title: 'HMD Official Device Support', url: 'https://www.hmd.com/en_int/support' },
  { vendor: 'Xiaomi / Redmi', cat: 'Android Firmware', title: 'Xiaomi Global Official Support', url: 'https://www.mi.com/global/support/' },
  { vendor: 'Microsoft', cat: 'Windows OS', title: 'Windows 11 Official Media', url: 'https://www.microsoft.com/software-download/windows11' },
  { vendor: 'Microsoft', cat: 'Windows OS', title: 'Windows 10 Official Media', url: 'https://www.microsoft.com/software-download/windows10' },
  { vendor: 'Intel', cat: 'Windows Drivers', title: 'Intel Driver & Support Assistant', url: 'https://www.intel.com/content/www/us/en/support/detect.html' },
  { vendor: 'AMD', cat: 'Windows Drivers', title: 'AMD Official Drivers', url: 'https://www.amd.com/en/support' },
  { vendor: 'NVIDIA', cat: 'Windows Drivers', title: 'NVIDIA Official Drivers', url: 'https://www.nvidia.com/Download/index.aspx' },
  { vendor: 'HP', cat: 'OEM Support', title: 'HP Software & Drivers', url: 'https://support.hp.com/drivers' },
  { vendor: 'Dell', cat: 'OEM Support', title: 'Dell Drivers & Downloads', url: 'https://www.dell.com/support/home/en-us' },
  { vendor: 'Lenovo', cat: 'OEM Support', title: 'Lenovo PC Support', url: 'https://pcsupport.lenovo.com/' }
];

const ANDROID_GUIDES = [
  ['Bootloop & Stuck Logo Triage', 'Inspect stuck buttons and battery → boot Safe Mode → wipe cache partition only (if available). Warn owner before any factory reset.'],
  ['App Crashes & Slow Performance', 'Clear affected app cache, verify free storage (>15% free), check pending Google Play / OEM OS updates.'],
  ['Failed OTA / Software Update', 'Confirm battery >50%, verify exact model & region variant, use official OEM recovery tool (Smart Switch / Software Fix / Flash Tool).'],
  ['FRP / Account Lock / MDM Policy', 'Strictly NO bypasses. Direct rightful owner to accounts.google.com/signin/recovery, OEM account recovery, or their organisation IT admin.']
];

const TOOLBOX_ITEMS = [
  ['Android ADB & Fastboot', 'Official Platform Tools checked live via companion service.'],
  ['Windows SFC / DISM / CHKDSK', 'Allowlisted execution with explicit technician confirmation.'],
  ['Driver Management', 'Signed PnP driver inventory + official OEM download links.'],
  ['Backup Verification', 'SHA-256 checksum recorded before high-impact repairs.'],
  ['Log Analyser', 'Real pattern parser for CBS, DISM, Event Log & logcat errors.'],
  ['Version & Update Checker', 'PWA Service Worker detects new releases automatically.']
];

const rj = (k, f) => { try { return JSON.parse(localStorage.getItem(k)) ?? f; } catch { return f; } };
const wj = (k, v) => localStorage.setItem(k, JSON.stringify(v));
const getCfg = () => rj(STORE.cfg, { bridgeUrl: 'http://127.0.0.1:4720', bridgeToken: '', maskIds: true });
const getSession = () => rj(STORE.session, null);
const maskId = (s) => {
  const str = String(s || '').trim();
  if (!str) return 'N/A';
  if (!getCfg().maskIds || str.length <= 4) return str;
  return '*'.repeat(Math.min(8, str.length - 4)) + str.slice(-4);
};

let companionOnline = false;
let companionHealth = null;
let pendingOp = null;
let toastTimer;

function toast(msg) {
  const el = document.getElementById('toast');
  el.textContent = msg;
  el.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.hidden = true; }, 2800);
}

function addLocalAudit(action, target, status, details = '') {
  const sess = getSession();
  const list = rj(STORE.audits, []);
  list.unshift({
    id: Date.now(),
    time: new Date().toLocaleString(),
    actor: sess?.user?.username || 'local-operator',
    action, target, status, details: String(details).slice(0, 600)
  });
  wj(STORE.audits, list.slice(0, 150));
}

function authHeader() {
  const sess = getSession();
  const cfg = getCfg();
  const tok = sess?.token || cfg.bridgeToken;
  return tok ? { Authorization: `Bearer ${tok}` } : {};
}

async function companionFetch(path, options = {}) {
  const base = getCfg().bridgeUrl.replace(/\/$/, '');
  const res = await fetch(`${base}${path}`, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...authHeader(), ...(options.headers || {}) }
  });
  const text = await res.text();
  let json = null;
  try { json = JSON.parse(text); } catch {}
  return { ok: res.ok, status: res.status, data: json, raw: text };
}

async function refreshCompanionHealth() {
  const led = document.getElementById('companionLed');
  const txt = document.getElementById('companionChipText');
  try {
    const r = await companionFetch('/api/v1/health');
    if (r.ok) {
      companionOnline = true;
      companionHealth = r.data;
      led.className = 'status-led ok';
      txt.textContent = 'Companion Online';
    } else {
      companionOnline = false;
      companionHealth = r.status === 401 ? { authError: true } : null;
      led.className = 'status-led err';
      txt.textContent = r.status === 401 ? 'Sign In Required' : `Bridge HTTP ${r.status}`;
    }
  } catch {
    companionOnline = false;
    companionHealth = null;
    led.className = 'status-led err';
    txt.textContent = 'Companion Offline';
  }
  renderDashboard();
  renderNotifications();
}

function navigate(view) {
  document.querySelectorAll('.view').forEach((v) => v.classList.toggle('active', v.id === `view-${view}`));
  document.querySelectorAll('.nav-item').forEach((b) => b.classList.toggle('active', b.dataset.view === view));
  const [title, sub] = VIEW_META[view];
  document.getElementById('pageTitle').textContent = title;
  document.getElementById('pageSubtitle').textContent = sub;
  document.getElementById('sidebar').classList.remove('open');
  document.getElementById('searchResults').hidden = true;
  if (view === 'audit') renderAudit();
  if (view === 'settings') loadAllowlist();
}

function renderDashboard() {
  const devices = rj(STORE.devices, []);
  const jobs = rj(STORE.jobs, []);
  const customers = rj(STORE.customers, []);
  const pending = jobs.filter((j) => !['Completed', 'Collected'].includes(j.status)).length;
  const completed = jobs.filter((j) => ['Completed', 'Collected'].includes(j.status)).length;
  const needing = jobs.filter((j) => ['Received', 'Diagnosing', 'Awaiting Approval'].includes(j.status)).length;
  const stats = companionHealth?.stats;

  const kpis = [
    ['Registered Devices', stats ? stats.totalDevices : devices.length, `${customers.length} customers`],
    ['Requiring Repair', needing, 'Active intake/triage'],
    ['Completed Repairs', stats ? stats.completedJobs : completed, 'Ready or collected'],
    ['Pending Jobs', stats ? stats.pendingJobs : pending, `${jobs.length} local tickets`],
    ['Companion Service', companionOnline ? 'Online' : 'Offline', companionOnline ? companionHealth.platform : '127.0.0.1:4720'],
    ['Platform Tools', companionOnline ? `ADB:${companionHealth.adbAvailable ? 'OK' : 'No'} FB:${companionHealth.fastbootAvailable ? 'OK' : 'No'}` : 'Check Bridge', 'Official binaries']
  ];
  const grid = document.getElementById('dashboardKpis');
  grid.innerHTML = '';
  for (const [l, v, s] of kpis) {
    const el = document.createElement('div');
    el.className = 'kpi';
    el.innerHTML = `<div class="kpi-label"></div><div class="kpi-value"></div><div class="kpi-sub"></div>`;
    el.querySelector('.kpi-label').textContent = l;
    el.querySelector('.kpi-value').textContent = String(v);
    el.querySelector('.kpi-sub').textContent = s;
    grid.appendChild(el);
  }

  const hl = document.getElementById('healthList');
  hl.innerHTML = '';
  const rows = [
    ['Browser Network', navigator.onLine ? 'Online' : 'Offline (PWA Cached)'],
    ['CPU Threads', String(navigator.hardwareConcurrency || 'N/A')],
    ['WebUSB API', navigator.usb ? 'Supported' : 'Use Chrome/Edge'],
    ['Companion Status', companionOnline ? `Connected v${companionHealth.version}` : (companionHealth?.authError ? 'Auth required — sign in' : 'Offline')],
    ['Allowlisted Commands', companionOnline ? `${companionHealth.allowlistCount} fixed execFile ops` : '16 defined in allowlist']
  ];
  for (const [k, v] of rows) {
    const r = document.createElement('div'); r.className = 'kv-row';
    const ke = document.createElement('span'); ke.textContent = k;
    const ve = document.createElement('span'); ve.textContent = v;
    r.append(ke, ve); hl.appendChild(r);
  }

  const ra = document.getElementById('recentActivityList');
  const audits = rj(STORE.audits, []).slice(0, 5);
  ra.innerHTML = audits.length ? '' : '<div class="muted">No activity recorded yet. Run a scan or create a repair ticket.</div>';
  for (const a of audits) {
    const b = document.createElement('div'); b.className = 'item-box';
    b.innerHTML = `<div class="row-between"><strong></strong><span class="badge ${a.status === 'OK' ? 'ok' : a.status === 'ERROR' || a.status === 'OFFLINE' ? 'err' : 'warn'}"></span></div><div class="muted"></div>`;
    b.querySelector('strong').textContent = a.action;
    b.querySelector('.badge').textContent = a.status;
    b.querySelector('.muted').textContent = `${a.time} • ${a.target}`;
    ra.appendChild(b);
  }
}

function renderNotifications() {
  const alerts = [];
  if (!companionOnline) alerts.push({ type: 'warn', text: companionHealth?.authError ? 'Companion service requires sign-in.' : 'Windows Companion Service is offline (local-only mode active).' });
  const waiting = rj(STORE.jobs, []).filter((j) => j.status === 'Awaiting Approval').length;
  if (waiting) alerts.push({ type: 'info', text: `${waiting} repair job(s) awaiting customer approval.` });
  const parts = rj(STORE.jobs, []).filter((j) => j.status === 'Awaiting Parts').length;
  if (parts) alerts.push({ type: 'info', text: `${parts} repair job(s) awaiting parts.` });
  document.getElementById('notifCount').textContent = String(alerts.length);
  const list = document.getElementById('notifList');
  list.innerHTML = alerts.length ? '' : '<div class="muted">All clear — no active alerts.</div>';
  for (const al of alerts) {
    const d = document.createElement('div');
    d.className = `alert ${al.type}`;
    d.textContent = al.text;
    list.appendChild(d);
  }
}

function openConfirmModal(op) {
  pendingOp = op;
  document.getElementById('confirmTitle').textContent = `Confirm: ${op.title}`;
  document.getElementById('confirmBody').textContent = `${op.desc} ${op.admin ? 'Requires Windows Administrator privileges.' : ''} Risk level: ${op.risk}.`;
  document.getElementById('confirmCmd').textContent = op.cmd;
  document.getElementById('confirmCheck').checked = false;
  document.getElementById('confirmProceedBtn').disabled = true;
  document.getElementById('confirmModal').hidden = false;
}

async function executeConfirmedOp(op) {
  if (!op.key) {
    if (op.cmd.startsWith('https://')) window.open(op.cmd, '_blank', 'noopener');
    else { navigator.clipboard?.writeText(op.cmd); toast('Guidance copied to clipboard.'); }
    return;
  }
  const card = document.getElementById('winResultCard');
  const out = document.getElementById('winResultOutput');
  const st = document.getElementById('winResultStatus');
  document.getElementById('winResultTitle').textContent = op.title;
  card.hidden = false;
  st.className = 'badge warn';
  st.textContent = 'RUNNING';
  out.textContent = `Executing allowlisted endpoint /api/v1/${op.key}...`;
  try {
    const isPost = op.key.includes('sfc') || op.key.includes('dism') || op.key.includes('battery') || op.key.includes('chkdsk');
    const r = await companionFetch(`/api/v1/${op.key}`, {
      method: isPost ? 'POST' : 'GET',
      body: isPost ? JSON.stringify({ confirmed: true }) : undefined
    });
    st.className = `badge ${r.ok ? 'ok' : 'err'}`;
    st.textContent = r.ok ? 'OK' : `HTTP ${r.status}`;
    out.textContent = r.data?.output || r.data?.error || r.raw;
    addLocalAudit(`EXEC_${op.key}`, op.title, r.ok ? 'OK' : 'ERROR', out.textContent);
  } catch {
    st.className = 'badge err';
    st.textContent = 'OFFLINE';
    out.textContent = `Companion service unreachable at ${getCfg().bridgeUrl}. Start desktop-companion on Windows 10/11 and verify your Bearer token / login.`;
    addLocalAudit(`EXEC_${op.key}`, op.title, 'OFFLINE', out.textContent);
  }
  renderDashboard();
}

function renderWinOps(cat = 'DIAGNOSTIC') {
  const grid = document.getElementById('winOpsGrid');
  grid.innerHTML = '';
  for (const op of WIN_OPS.filter((x) => x.cat === cat)) {
    const c = document.createElement('div'); c.className = 'card';
    c.innerHTML = `<div class="row-between"><strong></strong><span class="badge ${op.risk === 'SAFE' ? 'ok' : 'warn'}"></span></div><p class="muted"></p><pre class="terminal-box spacer-sm"></pre><div class="row-gap spacer-sm"></div>`;
    c.querySelector('strong').textContent = op.title;
    c.querySelector('.badge').textContent = `${op.risk}${op.admin ? ' • ADMIN' : ''}`;
    c.querySelector('p').textContent = op.desc;
    c.querySelector('pre').textContent = op.cmd;
    const actions = c.querySelector('.row-gap');
    const copy = document.createElement('button'); copy.className = 'btn small'; copy.textContent = 'Copy';
    copy.addEventListener('click', () => { navigator.clipboard?.writeText(op.cmd); toast('Command copied.'); });
    actions.appendChild(copy);
    if (op.key) {
      const run = document.createElement('button'); run.className = 'btn small primary'; run.textContent = 'Run via Companion';
      run.addEventListener('click', () => openConfirmModal(op));
      actions.appendChild(run);
    }
    grid.appendChild(c);
  }
}

function renderFirmware(filter = '') {
  const q = filter.toLowerCase();
  const grid = document.getElementById('fwGrid');
  grid.innerHTML = '';
  for (const p of OFFICIAL_PORTALS.filter((x) => !q || x.vendor.toLowerCase().includes(q) || x.title.toLowerCase().includes(q) || x.cat.toLowerCase().includes(q))) {
    const c = document.createElement('div'); c.className = 'card';
    c.innerHTML = `<div class="badge blue"></div><h2 class="spacer-sm"></h2><p class="muted"></p><div class="spacer-sm"></div>`;
    c.querySelector('.badge').textContent = p.cat;
    c.querySelector('h2').textContent = `${p.vendor} — ${p.title}`;
    c.querySelector('p').textContent = 'Verify exact model, region variant, and published SHA-256 before installation.';
    const a = document.createElement('a'); a.href = p.url; a.target = '_blank'; a.rel = 'noopener noreferrer'; a.className = 'btn small'; a.style.textDecoration = 'none'; a.textContent = 'Open Official HTTPS Portal';
    c.lastElementChild.appendChild(a);
    grid.appendChild(c);
  }
}

function analyzeLogContent(text) {
  const rules = [
    { re: /Kernel-Power.*41|Event ID[:\s]*41/i, sev: 'err', msg: 'Kernel-Power 41 detected — unexpected shutdown, power loss, PSU, or overheating.' },
    { re: /WHEA-Logger|Machine Check/i, sev: 'err', msg: 'WHEA hardware error detected — inspect CPU, RAM, or motherboard stability.' },
    { re: /Ntfs|bad block|I\/O device error|disk.*warning|Unhealthy/i, sev: 'err', msg: 'Storage/NTFS fault detected — BACK UP USER DATA IMMEDIATELY before repairs.' },
    { re: /found corrupt files|cannot repair member file|SR.*Cannot repair/i, sev: 'warn', msg: 'SFC/CBS corruption detected — run DISM RestoreHealth before SFC /scannow.' },
    { re: /0x8007|0x8024|WU_E_/i, sev: 'warn', msg: 'Windows Update error code detected — check network, free disk space, and DISM health.' },
    { re: /FATAL EXCEPTION|ANR in|AndroidRuntime/i, sev: 'warn', msg: 'Android app crash/ANR signature detected — clear app cache or inspect conflicting update.' },
    { re: /unauthorized|device offline/i, sev: 'warn', msg: 'ADB authorization/offline issue — unlock phone, accept RSA prompt, or swap USB data cable.' },
    { re: /did not find any integrity violations/i, sev: 'ok', msg: 'SFC confirmed no Windows system file integrity violations.' }
  ];
  const hits = rules.filter((r) => r.re.test(text));
  const out = document.getElementById('logAnalysisResult');
  out.innerHTML = '';
  if (!text.trim()) { out.innerHTML = '<div class="muted">Enter or select a log file to analyse.</div>'; return; }
  if (!hits.length) {
    out.innerHTML = `<div class="alert info">No known fault signatures matched in ${text.length.toLocaleString()} characters. Review manually for device-specific errors.</div>`;
  } else {
    for (const h of hits) {
      const div = document.createElement('div');
      div.className = `alert ${h.sev === 'ok' ? 'info' : 'warn'}`;
      div.textContent = h.msg;
      out.appendChild(div);
    }
  }
  addLocalAudit('LOG_ANALYSIS', 'Log Parser', 'OK', `${hits.length} finding(s) across ${text.length} chars`);
}

function renderCustomersAndDevices() {
  const customers = rj(STORE.customers, []);
  const devices = rj(STORE.devices, []);
  document.getElementById('custCount').textContent = String(customers.length);
  document.getElementById('devCount').textContent = String(devices.length);

  for (const selId of ['deviceCustomerSelect', 'jobCustomerSelect']) {
    const sel = document.getElementById(selId);
    sel.innerHTML = '<option value="">Walk-in / Unassigned</option>';
    for (const c of customers) {
      const opt = document.createElement('option'); opt.value = c.id; opt.textContent = `${c.fullName} (${c.phone})`;
      sel.appendChild(opt);
    }
  }

  const cl = document.getElementById('customersList');
  cl.innerHTML = customers.length ? '' : '<div class="muted">No customers registered yet.</div>';
  for (const c of customers) {
    const b = document.createElement('div'); b.className = 'item-box';
    b.innerHTML = `<strong></strong><div class="muted"></div>`;
    b.querySelector('strong').textContent = c.fullName;
    b.querySelector('.muted').textContent = `${c.phone}${c.email ? ' • ' + c.email : ''}${c.address ? ' • ' + c.address : ''}`;
    cl.appendChild(b);
  }

  const dl = document.getElementById('devicesList');
  dl.innerHTML = devices.length ? '' : '<div class="muted">No devices registered yet.</div>';
  for (const d of devices) {
    const b = document.createElement('div'); b.className = 'item-box';
    b.innerHTML = `<div class="row-between"><strong></strong><span class="badge blue"></span></div><div class="muted"></div>`;
    b.querySelector('strong').textContent = `${d.manufacturer} ${d.model} ${d.variant || ''}`.trim();
    b.querySelector('.badge').textContent = d.deviceType;
    b.querySelector('.muted').textContent = `Serial: ${maskId(d.serialOrImei)} • Ownership: ${d.ownershipConfirmed ? 'Confirmed' : 'Pending'}`;
    dl.appendChild(b);
  }
}

function renderJobs() {
  const filter = document.getElementById('jobStatusFilter').value;
  const jobs = rj(STORE.jobs, []).filter((j) => filter === 'ALL' || j.status === filter);
  const customers = rj(STORE.customers, []);
  const wrap = document.getElementById('jobsTableWrap');
  if (!jobs.length) { wrap.innerHTML = '<div class="muted">No repair jobs match this filter.</div>'; return; }
  const table = document.createElement('table');
  table.innerHTML = '<thead><tr><th>Ref</th><th>Customer</th><th>Device</th><th>Problem</th><th>Total (KES)</th><th>Status</th><th>Actions</th></tr></thead><tbody></tbody>';
  const tb = table.querySelector('tbody');
  for (const j of jobs) {
    const cust = customers.find((c) => String(c.id) === String(j.customerId));
    const total = (Number(j.laborKes || 0) + Number(j.partsKes || 0)).toFixed(2);
    const tr = document.createElement('tr');
    const c1 = document.createElement('td'); c1.textContent = j.ref;
    const c2 = document.createElement('td'); c2.textContent = cust?.fullName || 'Walk-in';
    const c3 = document.createElement('td'); c3.textContent = `${j.manufacturer} ${j.model} (${j.deviceType})`;
    const c4 = document.createElement('td'); c4.textContent = j.reportedProblem;
    const c5 = document.createElement('td'); c5.textContent = `KES ${total}`;
    const c6 = document.createElement('td');
    const sel = document.createElement('select'); sel.className = 'input'; sel.style.minWidth = '145px';
    for (const s of REPAIR_STATUSES) {
      const o = document.createElement('option'); o.value = s; o.textContent = s; o.selected = s === j.status;
      sel.appendChild(o);
    }
    sel.addEventListener('change', () => {
      const all = rj(STORE.jobs, []);
      const idx = all.findIndex((x) => x.id === j.id);
      if (idx >= 0) {
        all[idx].status = sel.value;
        wj(STORE.jobs, all);
        addLocalAudit('JOB_STATUS', j.ref, 'OK', `Status changed to ${sel.value}`);
        renderDashboard(); renderNotifications();
      }
    });
    c6.appendChild(sel);
    const c7 = document.createElement('td');
    const del = document.createElement('button'); del.className = 'btn small'; del.textContent = 'Delete';
    del.addEventListener('click', () => {
      wj(STORE.jobs, rj(STORE.jobs, []).filter((x) => x.id !== j.id));
      renderJobs(); renderDashboard();
    });
    c7.appendChild(del);
    tr.append(c1, c2, c3, c4, c5, c6, c7);
    tb.appendChild(tr);
  }
  wrap.innerHTML = ''; wrap.appendChild(table);
}

function renderAudit() {
  const list = document.getElementById('auditList');
  const audits = rj(STORE.audits, []);
  list.innerHTML = audits.length ? '' : '<div class="muted">No audit events recorded yet.</div>';
  for (const a of audits.slice(0, 60)) {
    const b = document.createElement('div'); b.className = 'item-box';
    b.innerHTML = `<div class="row-between"><strong></strong><span class="badge ${a.status === 'OK' ? 'ok' : a.status === 'ERROR' || a.status === 'OFFLINE' ? 'err' : 'warn'}"></span></div><div class="muted"></div>`;
    b.querySelector('strong').textContent = `${a.action} • ${a.target}`;
    b.querySelector('.badge').textContent = a.status;
    b.querySelector('.muted').textContent = `${a.time} • Actor: ${a.actor}${a.details ? ' — ' + a.details : ''}`;
    list.appendChild(b);
  }
}

function loadAllowlist() {
  const grid = document.getElementById('allowlistGrid');
  grid.innerHTML = '';
  for (const op of WIN_OPS.filter((x) => x.key)) {
    const b = document.createElement('div'); b.className = 'item-box';
    b.innerHTML = `<div class="row-between"><strong></strong><span class="badge ${op.risk === 'SAFE' ? 'ok' : 'warn'}"></span></div><div class="muted"></div><div class="mono spacer-sm" style="font-size:11.5px"></div>`;
    b.querySelector('strong').textContent = `/api/v1/${op.key}`;
    b.querySelector('.badge').textContent = op.risk;
    b.querySelector('.muted').textContent = op.desc;
    b.querySelector('.mono').textContent = op.cmd;
    grid.appendChild(b);
  }
}

function updateAuthUI() {
  const sess = getSession();
  const badge = document.getElementById('userRoleBadge');
  const summary = document.getElementById('authStateSummary');
  const authBtn = document.getElementById('authBtn');
  const logoutBtn = document.getElementById('logoutBtn');
  if (sess?.user) {
    badge.textContent = `${sess.user.displayName} (${sess.user.role})`;
    summary.textContent = `Authenticated as ${sess.user.username} • Role: ${sess.user.role}`;
    authBtn.textContent = sess.user.role;
    logoutBtn.hidden = false;
  } else {
    badge.textContent = 'Offline Local Operator';
    summary.textContent = 'Not signed in — operating in local offline browser mode.';
    authBtn.textContent = 'Sign In';
    logoutBtn.hidden = true;
  }
}

function wireGlobalSearch(q) {
  const box = document.getElementById('searchResults');
  const term = q.trim().toLowerCase();
  if (!term) { box.hidden = true; return; }
  const hits = [];
  for (const j of rj(STORE.jobs, [])) {
    if (`${j.ref} ${j.manufacturer} ${j.model} ${j.reportedProblem}`.toLowerCase().includes(term)) hits.push({ label: `Job ${j.ref}: ${j.manufacturer} ${j.model}`, view: 'jobs' });
  }
  for (const c of rj(STORE.customers, [])) {
    if (`${c.fullName} ${c.phone}`.toLowerCase().includes(term)) hits.push({ label: `Customer: ${c.fullName}`, view: 'customers' });
  }
  for (const o of WIN_OPS) {
    if (`${o.title} ${o.cmd}`.toLowerCase().includes(term)) hits.push({ label: `Windows: ${o.title}`, view: 'windows' });
  }
  for (const p of OFFICIAL_PORTALS) {
    if (`${p.vendor} ${p.title}`.toLowerCase().includes(term)) hits.push({ label: `Portal: ${p.vendor} — ${p.title}`, view: 'firmware' });
  }
  box.innerHTML = hits.length ? '' : '<div class="muted">No matches found.</div>';
  for (const h of hits.slice(0, 12)) {
    const b = document.createElement('button'); b.className = 'btn small'; b.style.width = '100%'; b.style.textAlign = 'left'; b.style.marginBottom = '6px'; b.textContent = h.label;
    b.addEventListener('click', () => { navigate(h.view); });
    box.appendChild(b);
  }
  box.hidden = false;
}

let deferredInstall = null;
window.addEventListener('beforeinstallprompt', (e) => {
  e.preventDefault();
  deferredInstall = e;
  document.getElementById('installPwaBtn').hidden = false;
});

document.addEventListener('DOMContentLoaded', () => {
  const cfg = getCfg();
  document.getElementById('cfgBridgeUrl').value = cfg.bridgeUrl;
  document.getElementById('cfgBridgeToken').value = cfg.bridgeToken;
  document.getElementById('cfgMaskIds').checked = cfg.maskIds;

  // Populate OEMs, guides, toolbox, status filter
  const oemGrid = document.getElementById('oemGrid');
  for (const [m, note] of ANDROID_OEMS) {
    const d = document.createElement('div'); d.className = 'oem-card';
    d.innerHTML = `<div></div><span></span>`; d.querySelector('div').textContent = m; d.querySelector('span').textContent = note;
    oemGrid.appendChild(d);
  }
  const ag = document.getElementById('androidGuidesList');
  for (const [t, d] of ANDROID_GUIDES) {
    const box = document.createElement('div'); box.className = 'item-box';
    box.innerHTML = `<strong></strong><div class="muted"></div>`;
    box.querySelector('strong').textContent = t; box.querySelector('.muted').textContent = d;
    ag.appendChild(box);
  }
  const tc = document.getElementById('toolboxChecklist');
  for (const [t, d] of TOOLBOX_ITEMS) {
    const box = document.createElement('div'); box.className = 'item-box';
    box.innerHTML = `<strong></strong><div class="muted"></div>`;
    box.querySelector('strong').textContent = t; box.querySelector('.muted').textContent = d;
    tc.appendChild(box);
  }
  const sf = document.getElementById('jobStatusFilter');
  for (const s of REPAIR_STATUSES) { const o = document.createElement('option'); o.value = s; o.textContent = s; sf.appendChild(o); }

  document.querySelectorAll('[data-view], [data-jump]').forEach((b) =>
    b.addEventListener('click', () => navigate(b.dataset.view || b.dataset.jump))
  );
  document.getElementById('collapseBtn').addEventListener('click', () => document.getElementById('appLayout').classList.toggle('collapsed'));
  document.getElementById('mobileMenuBtn').addEventListener('click', () => document.getElementById('sidebar').classList.toggle('open'));
  document.getElementById('globalSearch').addEventListener('input', (e) => wireGlobalSearch(e.target.value));
  document.getElementById('notifBtn').addEventListener('click', () => { const p = document.getElementById('notifPanel'); p.hidden = !p.hidden; });
  document.getElementById('closeNotifBtn').addEventListener('click', () => { document.getElementById('notifPanel').hidden = true; });
  document.getElementById('refreshHealthBtn').addEventListener('click', refreshCompanionHealth);
  document.getElementById('refreshAuditBtn').addEventListener('click', renderAudit);

  document.getElementById('installPwaBtn').addEventListener('click', async () => {
    if (!deferredInstall) return;
    deferredInstall.prompt();
    await deferredInstall.userChoice;
    deferredInstall = null;
    document.getElementById('installPwaBtn').hidden = true;
  });

  // Android scans
  document.getElementById('scanAdbBtn').addEventListener('click', async () => {
    const out = document.getElementById('androidDetectOutput');
    out.textContent = 'Querying ADB via Windows Companion Service...';
    try {
      const r = await companionFetch('/api/v1/android/adb-devices');
      out.textContent = r.data?.output || r.data?.error || r.raw;
    } catch { out.textContent = 'Companion Service offline. Install/start desktop-companion on Windows 10/11 or use Pair WebUSB Device.'; }
  });
  document.getElementById('scanFastbootBtn').addEventListener('click', async () => {
    const out = document.getElementById('androidDetectOutput');
    out.textContent = 'Querying Fastboot via Windows Companion Service...';
    try {
      const r = await companionFetch('/api/v1/android/fastboot-devices');
      out.textContent = r.data?.output || r.data?.error || r.raw;
    } catch { out.textContent = 'Companion Service offline. Ensure desktop-companion and official fastboot binary are installed.'; }
  });
  document.getElementById('scanWebUsbBtn').addEventListener('click', async () => {
    const out = document.getElementById('androidDetectOutput');
    if (!navigator.usb) { out.textContent = 'WebUSB is supported only in Chrome or Microsoft Edge.'; return; }
    try {
      const dev = await navigator.usb.requestDevice({ filters: [] });
      out.textContent = `Connected USB Device:\nProduct: ${dev.productName || 'Unknown'}\nManufacturer: ${dev.manufacturerName || 'Unknown'}\nVID: 0x${dev.vendorId.toString(16).padStart(4, '0').toUpperCase()}  PID: 0x${dev.productId.toString(16).padStart(4, '0').toUpperCase()}`;
      addLocalAudit('WEBUSB_CONNECT', dev.productName || 'USB Device', 'OK', out.textContent);
    } catch (e) { out.textContent = `WebUSB selection cancelled: ${e.message}`; }
  });

  // Windows ops & filters
  renderWinOps('DIAGNOSTIC');
  document.querySelectorAll('#winCatFilters .chip').forEach((c) => {
    c.addEventListener('click', () => {
      document.querySelectorAll('#winCatFilters .chip').forEach((x) => x.classList.toggle('active', x === c));
      renderWinOps(c.dataset.cat);
    });
  });

  // Confirm modal
  document.getElementById('confirmCheck').addEventListener('change', (e) => {
    document.getElementById('confirmProceedBtn').disabled = !e.target.checked;
  });
  document.getElementById('confirmCancelBtn').addEventListener('click', () => { document.getElementById('confirmModal').hidden = true; pendingOp = null; });
  document.getElementById('confirmProceedBtn').addEventListener('click', () => {
    const op = pendingOp;
    document.getElementById('confirmModal').hidden = true;
    pendingOp = null;
    if (op) executeConfirmedOp(op);
  });

  // Firmware search
  renderFirmware('');
  document.getElementById('fwSearch').addEventListener('input', (e) => renderFirmware(e.target.value));

  // Log analyser
  document.getElementById('logFileInput').addEventListener('change', async (e) => {
    const f = e.target.files[0]; if (!f) return;
    document.getElementById('logTextInput').value = await f.text();
  });
  document.getElementById('analyzeLogBtn').addEventListener('click', () => analyzeLogContent(document.getElementById('logTextInput').value));

  // SHA-256 verifier
  document.getElementById('runVerifyBtn').addEventListener('click', async () => {
    const f = document.getElementById('verifyFile').files[0];
    if (!f) return toast('Choose a file first.');
    const algo = document.getElementById('verifyAlgo').value;
    const expected = document.getElementById('verifyExpected').value.trim().toLowerCase().replace(/\s+/g, '');
    const out = document.getElementById('verifyResult'); out.hidden = false;
    out.textContent = `Hashing ${f.name} locally...`;
    const buf = await f.arrayBuffer();
    const digest = await crypto.subtle.digest(algo, buf);
    const hex = Array.from(new Uint8Array(digest)).map((b) => b.toString(16).padStart(2, '0')).join('');
    const status = !expected ? 'COMPUTED' : expected === hex ? 'MATCH (VERIFIED)' : 'MISMATCH — DO NOT USE';
    out.textContent = `File: ${f.name}\n${algo}: ${hex}\nResult: ${status}`;
    addLocalAudit('INTEGRITY_CHECK', f.name, status.startsWith('MISMATCH') ? 'ERROR' : 'OK', `${algo}: ${hex}`);
  });

  // Customer / Device / Job forms
  document.getElementById('customerForm').addEventListener('submit', (e) => {
    e.preventDefault(); const f = e.target;
    const list = rj(STORE.customers, []);
    list.unshift({ id: Date.now(), fullName: f.fullName.value.trim(), phone: f.phone.value.trim(), email: f.email.value.trim(), address: f.address.value.trim() });
    wj(STORE.customers, list);
    addLocalAudit('CUSTOMER_CREATED', f.fullName.value.trim(), 'OK');
    f.reset(); renderCustomersAndDevices(); renderDashboard(); toast('Customer registered.');
  });
  document.getElementById('deviceForm').addEventListener('submit', (e) => {
    e.preventDefault(); const f = e.target;
    const list = rj(STORE.devices, []);
    list.unshift({ id: Date.now(), customerId: f.customerId.value, deviceType: f.deviceType.value, manufacturer: f.manufacturer.value.trim(), model: f.model.value.trim(), variant: f.variant.value.trim(), serialOrImei: f.serialOrImei.value.trim(), ownershipConfirmed: f.ownershipConfirmed.checked });
    wj(STORE.devices, list);
    addLocalAudit('DEVICE_REGISTERED', `${f.manufacturer.value} ${f.model.value}`, 'OK');
    f.reset(); renderCustomersAndDevices(); renderDashboard(); toast('Device registered.');
  });
  document.getElementById('jobForm').addEventListener('submit', (e) => {
    e.preventDefault(); const f = e.target;
    const list = rj(STORE.jobs, []);
    const ref = `JTR-${new Date().getFullYear()}-${String(list.length + 1).padStart(4, '0')}`;
    list.unshift({ id: Date.now(), ref, customerId: f.customerId.value, deviceType: f.deviceType.value, manufacturer: f.manufacturer.value.trim(), model: f.model.value.trim(), reportedProblem: f.reportedProblem.value.trim(), laborKes: Number(f.laborKes.value || 0), partsKes: Number(f.partsKes.value || 0), status: 'Received' });
    wj(STORE.jobs, list);
    addLocalAudit('JOB_CREATED', ref, 'OK', f.reportedProblem.value.trim());
    f.reset(); renderJobs(); renderDashboard(); renderNotifications(); toast(`Created ${ref}.`);
  });
  document.getElementById('jobStatusFilter').addEventListener('change', renderJobs);
  document.getElementById('printReceiptBtn').addEventListener('click', () => window.print());
  document.getElementById('exportJobsCsvBtn').addEventListener('click', () => {
    const jobs = rj(STORE.jobs, []);
    if (!jobs.length) return toast('No jobs to export.');
    const esc = (v) => `"${String(v ?? '').replace(/"/g, '""')}"`;
    const csv = ['Ref,DeviceType,Manufacturer,Model,Problem,LaborKES,PartsKES,Status']
      .concat(jobs.map((j) => [j.ref, j.deviceType, j.manufacturer, j.model, j.reportedProblem, j.laborKes, j.partsKes, j.status].map(esc).join(','))).join('\n');
    const a = document.createElement('a'); a.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv' })); a.download = 'jmaitha_repair_jobs.csv'; a.click();
  });

  // Backup export
  document.getElementById('exportDbBackupBtn').addEventListener('click', () => {
    const snapshot = { exportedAt: new Date().toISOString(), customers: rj(STORE.customers, []), devices: rj(STORE.devices, []), jobs: rj(STORE.jobs, []), audits: rj(STORE.audits, []) };
    const a = document.createElement('a'); a.href = URL.createObjectURL(new Blob([JSON.stringify(snapshot, null, 2)], { type: 'application/json' })); a.download = `jmaitha_backup_${Date.now()}.json`; a.click();
    toast('Local JSON backup exported.');
  });

  // Settings
  document.getElementById('saveCfgBtn').addEventListener('click', () => {
    wj(STORE.cfg, { bridgeUrl: document.getElementById('cfgBridgeUrl').value.trim() || 'http://127.0.0.1:4720', bridgeToken: document.getElementById('cfgBridgeToken').value.trim(), maskIds: document.getElementById('cfgMaskIds').checked });
    renderCustomersAndDevices(); refreshCompanionHealth(); toast('Configuration saved.');
  });
  document.getElementById('testCfgBtn').addEventListener('click', refreshCompanionHealth);

  // Auth modal (connects to companion service /api/v1/auth/*)
  let authSetupMode = false;
  async function openAuth() {
    document.getElementById('authModal').hidden = false;
    try {
      const r = await fetch(`${getCfg().bridgeUrl.replace(/\/$/, '')}/api/v1/auth/status`);
      const st = await r.json();
      authSetupMode = !st.initialized;
    } catch { authSetupMode = false; }
    document.getElementById('authModalTitle').textContent = authSetupMode ? 'First-Run: Create Admin Account' : 'Sign In to Companion Service';
    document.getElementById('authDisplayName').hidden = !authSetupMode;
    document.getElementById('authSubmitBtn').textContent = authSetupMode ? 'Create Admin' : 'Sign In';
  }
  document.getElementById('authBtn').addEventListener('click', openAuth);
  document.getElementById('openAuthModalBtn').addEventListener('click', openAuth);
  document.getElementById('authCancelBtn').addEventListener('click', () => { document.getElementById('authModal').hidden = true; });
  document.getElementById('authForm').addEventListener('submit', async (e) => {
    e.preventDefault(); const f = e.target;
    try {
      if (authSetupMode) {
        const s = await companionFetch('/api/v1/auth/setup', { method: 'POST', body: JSON.stringify({ username: f.username.value, displayName: f.displayName.value || f.username.value, password: f.password.value }) });
        if (!s.ok) return toast(s.data?.error || 'Setup failed');
      }
      const r = await companionFetch('/api/v1/auth/login', { method: 'POST', body: JSON.stringify({ username: f.username.value, password: f.password.value }) });
      if (!r.ok) return toast(r.data?.error || 'Invalid credentials');
      wj(STORE.session, r.data);
      document.getElementById('authModal').hidden = true;
      f.reset(); updateAuthUI(); refreshCompanionHealth(); toast(`Signed in as ${r.data.user.displayName}.`);
    } catch { toast('Companion Service offline — start it on Windows first.'); }
  });
  document.getElementById('logoutBtn').addEventListener('click', async () => {
    try { await companionFetch('/api/v1/auth/logout', { method: 'POST' }); } catch {}
    localStorage.removeItem(STORE.session); updateAuthUI(); refreshCompanionHealth(); toast('Signed out.');
  });

  // Network indicator
  const syncNet = () => {
    const b = document.getElementById('networkBadge');
    b.textContent = navigator.onLine ? 'Online' : 'Offline';
    b.className = `badge ${navigator.onLine ? 'ok' : 'warn'}`;
  };
  window.addEventListener('online', syncNet); window.addEventListener('offline', syncNet); syncNet();

  // Service worker + update notification banner
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./sw.js').then((reg) => {
      reg.addEventListener('updatefound', () => {
        const nw = reg.installing;
        nw?.addEventListener('statechange', () => {
          if (nw.state === 'installed' && navigator.serviceWorker.controller) {
            document.getElementById('updateBanner').hidden = false;
            document.getElementById('reloadUpdateBtn').addEventListener('click', () => nw.postMessage({ type: 'SKIP_WAITING' }));
          }
        });
      });
    }).catch(() => {});
    navigator.serviceWorker.addEventListener('controllerchange', () => window.location.reload());
  }

  updateAuthUI();
  renderCustomersAndDevices();
  renderJobs();
  renderDashboard();
  renderNotifications();
  refreshCompanionHealth();
});
