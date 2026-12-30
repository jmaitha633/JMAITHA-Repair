# JMAITHA Repair — Installable Windows 10 / 11 Desktop PWA

**Smart Tools. Reliable Repairs. Better Devices.**

This `web-app/` folder is a complete, zero-build, installable Progressive Web App designed primarily for Windows 10/11 laptops and desktops (Chrome & Microsoft Edge), paired with the optional authenticated Windows Companion Service in `../desktop-companion/`.

## Install on Windows 10 / 11 (Chrome or Edge)
1. Host `web-app/` over HTTPS (GitHub Pages, Netlify, Vercel, or Cloudflare Pages) — or serve locally with `npx serve .` inside `web-app/`.
2. Open the URL in **Microsoft Edge** or **Google Chrome**.
3. Click **Install on Windows** in the top bar (or the browser's install icon in the address bar) to launch JMAITHA Repair in its own standalone desktop window.

## Connect the Windows Companion Service
```bat
cd desktop-companion
npm install
npm run service
```
Then open **Companion & Security** inside the web app and click **Sign In / Setup Admin Account** (first run bootstraps the salted `scrypt` Admin account in SQLite).

## Key Features
- **Dark Navy & Blue Sidebar + Crisp White/Light Grey Content Area** with collapsible rail, global search, alerts panel, and PWA update notifications.
- **Dashboard:** Real database/storage KPIs, 6 quick actions, companion health, and recent activity.
- **Android Repair Centre:** Covers Samsung, Tecno, Infinix, Itel, Xiaomi, Redmi, Oppo, Vivo, Nokia/HMD, Motorola, Google Pixel, and others with ADB/Fastboot companion detection, WebUSB pairing, troubleshooting guides, and strict anti-FRP/lock-bypass enforcement.
- **Windows Repair Centre:** Allowlisted `sysinfo`, `sfc /verifyonly`, `DISM CheckHealth/ScanHealth`, SMART disk health, PnP problem detection, signed driver inventory, network status, Windows Update hotfixes, battery report, event logs, and **consent-gated** `sfc /scannow`, `DISM RestoreHealth`, and `CHKDSK C: /scan`.
- **Software Repair Toolbox:** Real CBS/DISM/Event/logcat **Log Analyser** and local Web Crypto **SHA-256/SHA-1** firmware & backup verifier.
- **Customers, Devices & Repair Jobs (KES):** Owner-verified device registry, all 8 repair statuses (`Received`, `Diagnosing`, `Awaiting Approval`, `Awaiting Parts`, `Repairing`, `Testing`, `Completed`, `Collected`), CSV export, printable receipts, audit trail, and JSON backup export.

## Verification
```bash
node --test desktop-companion/test/*.test.js
node --check web-app/app.js && node --check web-app/sw.js
```
Note: `better-sqlite3` runtime integration tests run on machines where `npm install` has been executed inside `desktop-companion/`. This AI Studio environment previews Android apps natively and preserves `:app` untouched.
