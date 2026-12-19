'use strict';
const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('launcher', {
  minimize: () => ipcRenderer.invoke('win:minimize'),
  maximizeToggle: () => ipcRenderer.invoke('win:maximize'),
  close: () => ipcRenderer.invoke('win:close'),
  getState: () => ipcRenderer.invoke('state:get'),
  login: name => ipcRenderer.invoke('auth:login', { name }),
  logout: () => ipcRenderer.invoke('auth:logout'),
  removeAccount: name => ipcRenderer.invoke('auth:remove', { name }),
  setSettings: s => ipcRenderer.invoke('settings:set', s),
  play: (modo) => ipcRenderer.invoke('play', { modo }),
  checkUpdate: () => ipcRenderer.invoke('update:check'),
  serverStatus: () => ipcRenderer.invoke('server:status'),
  installUpdate: () => ipcRenderer.invoke('update:install'),
  cancelPlay: () => ipcRenderer.invoke('play:cancel'),
  openFolder: () => ipcRenderer.invoke('open:folder'),
  openLog: () => ipcRenderer.invoke('open:log'),
  openLink: url => ipcRenderer.invoke('open:link', url),
  skin: {
    get: () => ipcRenderer.invoke('skin:get'),
    pickFile: model => ipcRenderer.invoke('skin:pickFile', { model }),
    fromPlayer: name => ipcRenderer.invoke('skin:fromPlayer', { name }),
    setModel: model => ipcRenderer.invoke('skin:setModel', { model }),
    clear: () => ipcRenderer.invoke('skin:clear'),
    copyPath: () => ipcRenderer.invoke('skin:copyPath'),
    markApplied: () => ipcRenderer.invoke('skin:markApplied'),
  },
  on: (channel, cb) => {
    const ok = ['progress', 'game', 'logged-out', 'update-progress'];
    if (ok.includes(channel)) ipcRenderer.on(channel, (_e, data) => cb(data));
  },
});
