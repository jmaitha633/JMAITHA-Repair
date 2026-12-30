# JMAITHA TECH REPAIR — Responsive Web App (PWA) for Laptop & Phone

This `web-app/` folder is a **zero-build, offline-first Progressive Web App** that installs and runs cleanly on both **laptops** (Chrome, Edge, Safari, Firefox) and **phones** (Android & iOS "Add to Home Screen").

## Deploy Live in 1 Minute (Free Static Hosting)
Because this AI Studio workspace is locked to the **Android** build runtime, push this repository to GitHub and deploy the `web-app/` folder as a static site on any host:
- **GitHub Pages:** Settings → Pages → Source: deploy from branch (folder `/web-app` or publish via Actions).
- **Netlify:** Drag and drop the `web-app/` folder at `app.netlify.com/drop` or connect GitHub with publish directory `web-app`.
- **Vercel / Cloudflare Pages:** Connect your GitHub repo and set Output Directory to `web-app` (no build command needed).

## Run Locally
```bash
cd web-app
npx serve .
```
Open `http://localhost:3000` in any laptop or phone browser.

## What Works Natively in the Browser
- Real device/browser telemetry (OS, screen, battery where supported, network status, storage quota, CPU threads, WebUSB support).
- Real WebUSB device scanner (Chrome/Edge on laptop & Android).
- Real private SHA-256 / SHA-1 file checksum verifier (`crypto.subtle.digest` — files never leave your device).
- Windows 10/11 Stage 2 diagnostic runbooks (`sfc`, `DISM`, SMART, battery report, PnP errors, WinRE, official Microsoft recovery) & Android repair runbooks with copy buttons.
- Searchable official manufacturer firmware & driver HTTPS directory.
- Offline **KES** repair ticket manager, privacy-masked serials/IMEIs, CSV export, printable reports, and dark/light mode.
- Optional connection to `../desktop-companion/` (`127.0.0.1:4720`) to run allowlisted Windows diagnostics from the laptop browser.
