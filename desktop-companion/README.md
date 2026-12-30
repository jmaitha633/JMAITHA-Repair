# JMAITHA TECH REPAIR — Windows Desktop App (Electron + Node.js + SQLite)

## Important Environment Note
This AI Studio workspace is an **Android** build environment, so the live emulator previews the Kotlin/Jetpack Compose Android companion app (`:app`). The full **Windows Desktop App** (Stage 1 + Stage 2) lives inside this `desktop-companion/` folder ready to run or package on Windows 10/11.

## Quick Start on Windows 10 / 11
Double-click `start-windows.bat`, or run:
```bat
cd desktop-companion
npm install
npm start
```
The Electron shell automatically starts the local Node.js service on `127.0.0.1:4720` with a freshly generated Bearer session token passed over isolated IPC.

## Build Portable USB `.exe` & Installer
```bat
cd desktop-companion
npm install
npm run build:win
```
Outputs to `desktop-companion/dist/`:
- `JmaithaTechRepair.exe` (portable executable for USB flash drives)
- `JmaithaTechRepair-1.0.0-nsis.exe` (optional Windows installer)

## Run Security Tests
```bash
node --test test/security.test.js
```

## Implemented in Windows App (Stage 1 + Stage 2)
- Sandboxed Electron desktop shell (`contextIsolation: true`, `nodeIntegration: false`, strict CSP)
- Localhost-only Node.js HTTP API (`127.0.0.1:4720`) with constant-time Bearer token authentication
- Fixed-argument `execFile` allowlist (zero arbitrary shell injection):
  - Windows System & Hardware Inventory (`Get-ComputerInfo`)
  - `sfc /verifyonly` (requires Administrator)
  - `DISM /Online /Cleanup-Image /CheckHealth` and `/ScanHealth` (requires Administrator)
  - `Get-PhysicalDisk` SMART disk health
  - `Get-PnpDevice` Device Manager problem detection
  - `powercfg /batteryreport`
  - `Get-WinEvent` critical System event errors
  - `adb devices -l` and `fastboot devices`
- Native SHA-256 firmware/backup file integrity verifier dialog
- SQLite (`config/jmaitha_companion.db`) diagnostic log and KES repair ticket intake registry
- Official HTTPS-only firmware, driver, and account recovery portals

## Requirements & Honest Limitations
- Place official Android Platform Tools (`adb.exe`, `fastboot.exe`) on `PATH` or in `android-platform-tools/`.
- Run as Windows Administrator for `sfc /verifyonly` and `DISM` health checks.
- Electron packaging (`npm run build:win`) must be run on Windows (or a Windows CI runner) to build native `better-sqlite3` and `.exe` binaries.
- Never bypasses FRP, Google/Samsung locks, Windows passwords, BitLocker, or MDM controls.
