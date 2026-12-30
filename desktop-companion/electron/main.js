const { app, BrowserWindow, ipcMain, shell, dialog } = require('electron');
const path = require('path');
const fs = require('fs');
const crypto = require('crypto');
const { createLocalServer } = require('../service/server');

let mainWindow = null;
let localService = null;
let connectionInfo = null;

function isSafeHttpsUrl(rawUrl) {
  try {
    const parsed = new URL(rawUrl);
    return parsed.protocol === 'https:';
  } catch {
    return false;
  }
}

async function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1320,
    height: 860,
    minWidth: 980,
    minHeight: 680,
    title: 'JMAITHA TECH REPAIR',
    backgroundColor: '#0A101D',
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });

  await mainWindow.loadFile(path.join(__dirname, '..', 'renderer', 'index.html'));
  mainWindow.on('closed', () => {
    mainWindow = null;
  });
}

ipcMain.handle('jmaitha:get-connection-info', () => connectionInfo);

ipcMain.handle('jmaitha:open-external', async (_event, url) => {
  if (!isSafeHttpsUrl(url)) {
    return { ok: false, error: 'Only verified HTTPS URLs may be opened.' };
  }
  await shell.openExternal(url);
  return { ok: true };
});

ipcMain.handle('jmaitha:hash-file', async () => {
  const result = await dialog.showOpenDialog(mainWindow, {
    title: 'Select Firmware, Driver, or Backup File to Verify',
    properties: ['openFile']
  });
  if (result.canceled || !result.filePaths.length) {
    return { canceled: true };
  }
  const filePath = result.filePaths[0];
  const stat = fs.statSync(filePath);
  const hash = crypto.createHash('sha256');
  await new Promise((resolve, reject) => {
    const stream = fs.createReadStream(filePath);
    stream.on('data', (chunk) => hash.update(chunk));
    stream.on('end', resolve);
    stream.on('error', reject);
  });
  return {
    canceled: false,
    fileName: path.basename(filePath),
    sizeBytes: stat.size,
    algorithm: 'SHA-256',
    digest: hash.digest('hex')
  };
});

app.whenReady().then(async () => {
  const writableRoot = app.isPackaged ? path.dirname(app.getPath('exe')) : path.resolve(__dirname, '..');
  localService = createLocalServer({ dataDir: writableRoot, port: 4720 });
  const info = await localService.start();
  connectionInfo = {
    baseUrl: `http://${info.host}:${info.port}`,
    token: info.sessionToken
  };
  await createWindow();
});

app.on('window-all-closed', async () => {
  if (localService) {
    await localService.stop();
  }
  if (process.platform !== 'darwin') app.quit();
});
