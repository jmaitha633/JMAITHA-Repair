let conn = null;

const VIEW_META = {
  dashboard: ['Dashboard', 'Live host telemetry, local service status, and repair workflow.'],
  windows: ['Windows Repair Centre', 'Stage 2 read-only diagnostics via strict execFile allowlist.'],
  android: ['Android Repair Centre', 'Official ADB/Fastboot device detection and account recovery portals.'],
  firmware: ['Firmware & Drivers Centre', 'Verified official OEM HTTPS download portals.'],
  backup: ['Backup & SHA-256 Verifier', 'Verify downloaded firmware or backup archive checksums locally.'],
  sessions: ['Repair Jobs (KES)', 'Local SQLite customer intake and service ticket registry.'],
  history: ['Diagnostic History', 'Persisted output logs from allowlisted operations.'],
  security: ['Security Allowlist', 'Fixed executable allowlist enforced by 127.0.0.1 service.']
};

const WINDOWS_DIAGS = [
  { key: 'windows/sysinfo', label: 'System & Hardware Inventory' },
  { key: 'windows/sfc-verify', label: 'SFC /verifyonly (Admin)' },
  { key: 'windows/dism-check', label: 'DISM CheckHealth (Admin)' },
  { key: 'windows/dism-scan', label: 'DISM ScanHealth (Admin)' },
  { key: 'windows/disk-health', label: 'Disk SMART Health' },
  { key: 'windows/device-problems', label: 'Device Manager Problems' },
  { key: 'windows/battery-report', label: 'Battery Health Report' },
  { key: 'windows/event-errors', label: 'Critical System Events' }
];

const OFFICIAL_PORTALS = [
  { name: 'Google Pixel Factory Images & OTA', url: 'https://developers.google.com/android/images' },
  { name: 'Android Platform Tools (ADB & Fastboot)', url: 'https://developer.android.com/tools/releases/platform-tools' },
  { name: 'Samsung Smart Switch Official Recovery', url: 'https://www.samsung.com/us/support/owners/app/smart-switch/' },
  { name: 'Samsung Android USB Driver', url: 'https://developer.samsung.com/android-usb-driver' },
  { name: 'Motorola Software Fix', url: 'https://en-us.support.motorola.com/app/softwarefix' },
  { name: 'Microsoft Windows 11 Media Download', url: 'https://www.microsoft.com/software-download/windows11' },
  { name: 'Microsoft Windows 10 Media Download', url: 'https://www.microsoft.com/software-download/windows10' },
  { name: 'Intel Driver & Support Assistant', url: 'https://www.intel.com/content/www/us/en/support/detect.html' },
  { name: 'AMD Drivers & Support', url: 'https://www.amd.com/en/support' },
  { name: 'NVIDIA Official Drivers', url: 'https://www.nvidia.com/Download/index.aspx' }
];

function fmtBytes(bytes) {
  if (!bytes || bytes <= 0) return '0 B';
  const gb = bytes / (1024 ** 3);
  return gb >= 1 ? `${gb.toFixed(2)} GB` : `${(bytes / (1024 ** 2)).toFixed(1)} MB`;
}

async function apiFetch(path, options = {}) {
  const res = await fetch(`${conn.baseUrl}${path}`, {
    ...options,
    headers: {
      'Authorization': `Bearer ${conn.token}`,
      'Content-Type': 'application/json',
      ...(options.headers || {})
    }
  });
  const data = await res.json();
  return { ok: res.ok, status: res.status, data };
}

function setPill(el, text, cls) {
  el.textContent = text;
  el.className = `pill ${cls || ''}`.trim();
}

function renderKv(container, rows) {
  container.innerHTML = '';
  for (const [k, v] of rows) {
    const row = document.createElement('div');
    row.className = 'kv-row';
    const keyEl = document.createElement('span');
    keyEl.className = 'kv-key';
    keyEl.textContent = k;
    const valEl = document.createElement('span');
    valEl.className = 'kv-val';
    valEl.textContent = v;
    row.append(keyEl, valEl);
    container.appendChild(row);
  }
}

async function loadHealth() {
  const pill = document.getElementById('serviceStatusPill');
  const metricGrid = document.getElementById('metricGrid');
  const hostInfo = document.getElementById('hostInfoTable');
  try {
    const { ok, data } = await apiFetch('/api/v1/health');
    if (!ok) {
      setPill(pill, 'Service Error', 'err');
      return;
    }
    setPill(pill, 'Service Online', 'ok');
    metricGrid.innerHTML = '';
    const metrics = [
      ['Host OS', data.platform, data.arch],
      ['ADB Tool', data.adbAvailable ? 'Installed' : 'Missing', 'Platform Tools'],
      ['Fastboot Tool', data.fastbootAvailable ? 'Installed' : 'Missing', 'Platform Tools'],
      ['Allowlist', `${data.allowlistCount} routes`, 'Fixed execFile only']
    ];
    for (const [title, val, sub] of metrics) {
      const card = document.createElement('div');
      card.className = 'card';
      card.innerHTML = `<div class="metric-title"></div><div class="metric-val"></div><div class="metric-sub"></div>`;
      card.querySelector('.metric-title').textContent = title;
      card.querySelector('.metric-val').textContent = val;
      card.querySelector('.metric-sub').textContent = sub;
      metricGrid.appendChild(card);
    }
    renderKv(hostInfo, [
      ['Hostname', data.hostname],
      ['Platform', `${data.platform} (${data.arch})`],
      ['Memory (Free / Total)', `${fmtBytes(data.freeMemBytes)} / ${fmtBytes(data.totalMemBytes)}`],
      ['System Uptime', `${Math.floor(data.uptimeSeconds / 60)} minutes`],
      ['Service Endpoint', conn.baseUrl]
    ]);
  } catch (err) {
    setPill(pill, 'Offline', 'err');
  }
}

async function runDiagnostic(endpoint, target) {
  const pre = document.getElementById(target === 'android' ? 'andOutputPre' : 'winOutputPre');
  const label = document.getElementById(target === 'android' ? 'andOutputLabel' : 'winOutputLabel');
  const statusEl = document.getElementById(target === 'android' ? 'andOutputStatus' : 'winOutputStatus');

  label.textContent = `RUNNING /api/v1/${endpoint}`;
  setPill(statusEl, 'RUNNING', 'warn');
  pre.textContent = 'Executing allowlisted command...';

  const method = endpoint.startsWith('windows/sfc') ||
    endpoint.startsWith('windows/dism') ||
    endpoint.startsWith('windows/battery') ? 'POST' : 'GET';

  try {
    const { data } = await apiFetch(`/api/v1/${endpoint}`, { method });
    setPill(statusEl, data.status || 'DONE', data.ok ? 'ok' : 'err');
    pre.textContent = data.output || JSON.stringify(data, null, 2);
  } catch (err) {
    setPill(statusEl, 'ERROR', 'err');
    pre.textContent = err.message;
  }
}

async function loadHistory() {
  const container = document.getElementById('historyList');
  const { ok, data } = await apiFetch('/api/v1/history');
  container.innerHTML = '';
  if (!ok || !data.items.length) {
    container.textContent = 'No diagnostic operations logged yet.';
    return;
  }
  for (const item of data.items) {
    const div = document.createElement('div');
    div.className = 'log-item';
    const hdr = document.createElement('div');
    hdr.className = 'row-between';
    hdr.innerHTML = `<strong></strong><span class="pill ${item.status === 'OK' ? 'ok' : 'err'}"></span>`;
    hdr.querySelector('strong').textContent = `${item.endpoint} • ${item.created_at}`;
    hdr.querySelector('.pill').textContent = item.status;
    const pre = document.createElement('pre');
    pre.className = 'terminal';
    pre.textContent = item.output;
    div.append(hdr, pre);
    container.appendChild(div);
  }
}

async function loadSessions() {
  const wrap = document.getElementById('sessionsList');
  const { ok, data } = await apiFetch('/api/v1/sessions');
  if (!ok || !data.items.length) {
    wrap.textContent = 'No repair tickets saved yet.';
    return;
  }
  const table = document.createElement('table');
  table.innerHTML = '<thead><tr><th>Ref</th><th>Customer</th><th>Device</th><th>Fault</th><th>KES</th><th>Status</th></tr></thead><tbody></tbody>';
  const tbody = table.querySelector('tbody');
  for (const s of data.items) {
    const tr = document.createElement('tr');
    const cells = [
      s.reference_no,
      s.customer_name,
      `${s.manufacturer || ''} ${s.model} (${s.device_type})`.trim(),
      s.problem_description,
      `KES ${Number(s.charge_kes || 0).toFixed(2)}`,
      s.status
    ];
    for (const c of cells) {
      const td = document.createElement('td');
      td.textContent = c;
      tr.appendChild(td);
    }
    tbody.appendChild(tr);
  }
  wrap.innerHTML = '';
  wrap.appendChild(table);
}

async function loadAllowlist() {
  const container = document.getElementById('allowlistTable');
  const { ok, data } = await apiFetch('/api/v1/allowlist');
  container.innerHTML = '';
  if (!ok) return;
  for (const entry of data.items) {
    const div = document.createElement('div');
    div.className = 'log-item';
    div.innerHTML = `<strong></strong><div class="muted"></div>`;
    div.querySelector('strong').textContent = `${entry.method} /api/v1/${entry.key} (${entry.platform})`;
    div.querySelector('.muted').textContent = `execFile('${entry.exe}', ${JSON.stringify(entry.args)})`;
    container.appendChild(div);
  }
}

function wireNavigation() {
  document.querySelectorAll('.nav-item').forEach((btn) => {
    btn.addEventListener('click', () => {
      const view = btn.dataset.view;
      document.querySelectorAll('.nav-item').forEach((b) => b.classList.toggle('active', b === btn));
      document.querySelectorAll('.view').forEach((v) => v.classList.toggle('active', v.id === `view-${view}`));
      const [title, sub] = VIEW_META[view];
      document.getElementById('pageTitle').textContent = title;
      document.getElementById('pageSubtitle').textContent = sub;
      if (view === 'history') loadHistory();
      if (view === 'sessions') loadSessions();
      if (view === 'security') loadAllowlist();
    });
  });
}

function wireActions() {
  const winGrid = document.getElementById('windowsDiagButtons');
  for (const d of WINDOWS_DIAGS) {
    const b = document.createElement('button');
    b.className = 'btn';
    b.textContent = d.label;
    b.addEventListener('click', () => runDiagnostic(d.key, 'windows'));
    winGrid.appendChild(b);
  }

  document.querySelectorAll('[data-endpoint]').forEach((btn) => {
    btn.addEventListener('click', () => runDiagnostic(btn.dataset.endpoint, btn.dataset.target));
  });

  document.querySelectorAll('[data-url]').forEach((btn) => {
    btn.addEventListener('click', () => window.jmaithaBridge.openExternalSafe(btn.dataset.url));
  });

  const portalList = document.getElementById('portalList');
  for (const p of OFFICIAL_PORTALS) {
    const item = document.createElement('div');
    item.className = 'portal-item row-between';
    const span = document.createElement('span');
    span.textContent = p.name;
    const btn = document.createElement('button');
    btn.className = 'btn';
    btn.textContent = 'Open HTTPS Portal';
    btn.addEventListener('click', () => window.jmaithaBridge.openExternalSafe(p.url));
    item.append(span, btn);
    portalList.appendChild(item);
  }

  document.getElementById('hashFileBtn').addEventListener('click', async () => {
    const box = document.getElementById('hashResultBox');
    const expected = document.getElementById('expectedHashInput').value.trim().toLowerCase().replace(/\s+/g, '');
    const res = await window.jmaithaBridge.computeFileSha256();
    if (res.canceled) return;
    const status = !expected ? 'COMPUTED' : expected === res.digest ? 'MATCH (VERIFIED)' : 'MISMATCH — DO NOT USE';
    box.textContent = `File: ${res.fileName} (${fmtBytes(res.sizeBytes)})\nSHA-256: ${res.digest}\nResult: ${status}`;
  });

  document.getElementById('sessionForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const form = e.target;
    const payload = {
      customerName: form.customerName.value,
      deviceType: form.deviceType.value,
      manufacturer: form.manufacturer.value,
      model: form.model.value,
      chargeKes: Number(form.chargeKes.value || 0),
      problemDescription: form.problemDescription.value
    };
    const { ok } = await apiFetch('/api/v1/sessions', {
      method: 'POST',
      body: JSON.stringify(payload)
    });
    if (ok) {
      form.reset();
      loadSessions();
    }
  });

  document.getElementById('refreshBtn').addEventListener('click', loadHealth);
}

window.addEventListener('DOMContentLoaded', async () => {
  conn = await window.jmaithaBridge.getConnectionInfo();
  wireNavigation();
  wireActions();
  await loadHealth();
});
