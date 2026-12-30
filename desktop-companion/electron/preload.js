const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('jmaithaBridge', {
  getConnectionInfo: () => ipcRenderer.invoke('jmaitha:get-connection-info'),
  openExternalSafe: (url) => ipcRenderer.invoke('jmaitha:open-external', url),
  computeFileSha256: () => ipcRenderer.invoke('jmaitha:hash-file')
});
