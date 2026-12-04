const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('electronAPI', {
  isElectron: true,
  testDbConnection: (jackConfig) => ipcRenderer.invoke('hanger:testDbConnection', jackConfig),
  pollJackRecords: (jackConfig, lastId, batchSize) => ipcRenderer.invoke('hanger:pollJackRecords', { jackConfig, lastId, batchSize }),
  pushToCloud: (options) => ipcRenderer.invoke('hanger:pushToCloud', options),
  pingCloud: (options) => ipcRenderer.invoke('hanger:pingCloud', options),
  getAutoLaunch: () => ipcRenderer.invoke('hanger:getAutoLaunch'),
  setAutoLaunch: (enabled) => ipcRenderer.invoke('hanger:setAutoLaunch', enabled),
});

