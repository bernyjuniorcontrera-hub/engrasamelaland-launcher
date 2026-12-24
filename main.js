'use strict';
const { app, BrowserWindow, ipcMain, shell, safeStorage, dialog, clipboard } = require('electron');
const path = require('path');
const fs = require('fs');
const fsp = fs.promises;
const { spawn } = require('child_process');
const { Installer } = require('./src/installer');
const auth = require('./src/auth');
const { fetchJson, download, isCancelled, cancelledError } = require('./src/net');

const config = require('./config.json');
const bundledInfo = require('./launcher-info.json');
// En la app empaquetada el .mrpack va en resources/ (extraResources); en desarrollo, en la carpeta del proyecto.
const BUNDLED_MRPACK = app.isPackaged
  ? path.join(process.resourcesPath, 'pack.mrpack')
  : path.join(__dirname, 'pack.mrpack');
const MODPACK_DIR = app.isPackaged ? path.join(process.resourcesPath, 'modpack') : path.join(__dirname, 'modpack');
const { buildMrpack, derivarConstruccion, derivarPincel } = require('./src/packbuilder');
const { pingServer } = require('./src/serverping');
const { DiscordPresence } = require('./src/discordrpc');
const os = require('os');

// El nombre visible del launcher es «Bejota Studios», pero la carpeta de datos
// (donde safeStorage guarda la cuenta) se queda en la de antes para no perder
// el nombre ni los ajustes de quienes ya lo usaban.
try { app.setPath('userData', path.join(app.getPath('appData'), 'Engrasamelaland Launcher')); } catch { /* sin cambios */ }

const ROOT = path.join(app.getPath('appData'), config.dataFolder || '.engrasamelaland');
const STORE = path.join(ROOT, 'launcher.json');

let win;
let gameProcess = null;
let busy = false;
let currentInstaller = null; // para poder cancelar la descarga en curso

// ---------- almacenamiento ----------
async function readStore() {
  try {
    const s = JSON.parse(await fsp.readFile(STORE, 'utf8'));
    if (s.account && s.account.enc && safeStorage.isEncryptionAvailable()) {
      s.account = JSON.parse(safeStorage.decryptString(Buffer.from(s.account.enc, 'base64')));
    }
    if (s.accounts && s.accounts.enc && safeStorage.isEncryptionAvailable()) {
      s.accounts = JSON.parse(safeStorage.decryptString(Buffer.from(s.accounts.enc, 'base64')));
    }
    // Base de datos de cuentas de esta PC: lista de nombres guardados.
    // Las instalaciones viejas solo tenían una cuenta: se pasa a la lista.
    s.settings = s.settings || {};
    if (!s.settings.ramChosen) s.settings.ramGb = recommendedRam();
    if (s.settings.discordPresence === undefined) s.settings.discordPresence = true;
    if (!Array.isArray(s.accounts)) s.accounts = s.account ? [{ name: s.account.name, uuid: s.account.uuid, lastUsed: Date.now() }] : [];
    return s;
  } catch {
    return { settings: { ramGb: recommendedRam(), autoJoin: false, closeOnLaunch: false, discordPresence: true }, accounts: [] };
  }
}

async function writeStore(s) {
  const copy = { ...s };
  if (copy.account && safeStorage.isEncryptionAvailable()) {
    copy.account = { enc: safeStorage.encryptString(JSON.stringify(copy.account)).toString('base64') };
  }
  if (Array.isArray(copy.accounts) && safeStorage.isEncryptionAvailable()) {
    copy.accounts = { enc: safeStorage.encryptString(JSON.stringify(copy.accounts)).toString('base64') };
  }
  await fsp.mkdir(ROOT, { recursive: true });
  await fsp.writeFile(STORE, JSON.stringify(copy, null, 2));
}

// ---------- actualizaciones (GitHub) ----------
// En el repo de GitHub se publican dos cosas:
//  - Release «modpack» (prerelease): modpack.zip con config.json + overrides/ + launcher-info.json.
//    Al darle a JUGAR el launcher la baja y arma el pack con esa lista: así llegan los mods nuevos.
//  - Releases vX.Y.Z (la «latest»): el instalador del launcher. Al abrir, si hay una más nueva, avisa.
const UPDATE_REPO = config.updateRepo || '';
const RELEASES = UPDATE_REPO ? `https://github.com/${UPDATE_REPO}/releases` : '';
const REMOTE_DIR = () => path.join(ROOT, 'modpack-remoto');

// Carpeta con la receta del modpack: la publicada (si ya se bajó alguna vez) o la que trae el launcher.
function modpackSourceDir() {
  return fs.existsSync(path.join(REMOTE_DIR(), 'config.json')) ? REMOTE_DIR() : MODPACK_DIR;
}

// Baja la receta publicada. Sin internet o si falla, sigue con la última que tenga.
async function syncModpackSource(signal) {
  if (!RELEASES) return MODPACK_DIR;
  const zipFile = path.join(ROOT, 'modpack-remoto.zip');
  try {
    await fsp.mkdir(ROOT, { recursive: true });
    await fsp.rm(zipFile, { force: true });
    await download(`${RELEASES}/download/modpack/modpack.zip?t=${Date.now()}`, zipFile, { signal });
    const AdmZip = require('adm-zip');
    const zip = new AdmZip(zipFile);
    if (!zip.getEntry('config.json')) throw new Error('modpack.zip sin config.json');
    const tmp = REMOTE_DIR() + '.tmp';
    await fsp.rm(tmp, { recursive: true, force: true });
    for (const e of zip.getEntries()) {
      if (e.isDirectory) continue;
      const dest = path.resolve(tmp, e.entryName);
      if (!dest.startsWith(path.resolve(tmp) + path.sep)) continue; // nada fuera de la carpeta
      await fsp.mkdir(path.dirname(dest), { recursive: true });
      await fsp.writeFile(dest, e.getData());
    }
    await fsp.rm(REMOTE_DIR(), { recursive: true, force: true });
    await fsp.rename(tmp, REMOTE_DIR());
  } catch (e) {
    if (isCancelled(e, signal)) throw cancelledError();
  }
  return modpackSourceDir();
}

let packSyncPromise = null;
// La receta publicada se baja una sola vez por arranque: así la IP que se usa para
// revisar el estado del server es la actual, aunque el jugador no haya jugado
// desde que cambió (la receta guardada antes puede traer la IP vieja).
function ensurePackSynced() {
  if (!packSyncPromise) packSyncPromise = syncModpackSource().catch(() => MODPACK_DIR);
  return packSyncPromise;
}

// RAM: cuánta tiene la PC y cuánta conviene darle al juego (deja el resto a Windows).
function totalRamGb() { return Math.round(os.totalmem() / 1024 ** 3); }
function recommendedRam() {
  const t = totalRamGb();
  if (t <= 6) return 2;
  if (t <= 8) return 3;
  if (t <= 12) return 4;
  if (t <= 16) return 6;
  return 8;
}
function maxRam() { return Math.max(2, Math.min(16, totalRamGb() - 2)); }

function readText(file) {
  try { return fs.readFileSync(file, 'utf8').trim(); } catch { return ''; }
}

// Huella de la receta del modpack (config.json + overrides/): cambia con cualquier mod, config o menú.
function recipeSignature(dir) {
  try {
    const crypto = require('crypto');
    const h = crypto.createHash('sha1').update(app.getVersion());
    const walk = d => {
      for (const name of fs.readdirSync(d).sort()) {
        const full = path.join(d, name);
        if (fs.statSync(full).isDirectory()) walk(full);
        else h.update(path.relative(dir, full).replace(/\\/g, '/')).update(fs.readFileSync(full));
      }
    };
    walk(dir);
    return h.digest('hex');
  } catch { return ''; }
}

function readInfo(dir) {
  try { return JSON.parse(fs.readFileSync(path.join(dir, 'launcher-info.json'), 'utf8')); } catch { return null; }
}

async function loadPack() {
  if (RELEASES) return readInfo(modpackSourceDir()) || bundledInfo;
  if (!config.infoUrl) return bundledInfo;
  try {
    return await fetchJson(`${config.infoUrl}?t=${Date.now()}`);
  } catch {
    return bundledInfo; // sin internet: usa la info que viene adentro
  }
}

// Consigue el .mrpack: el publicado en internet (si hay URL), si no el que viene en el launcher,
// y si no lo arma aquí mismo desde modpack/config.json con la API de Modrinth.
const LOCAL_MRPACK = () => path.join(ROOT, 'pack-local.mrpack');

// Instancias aparte, cada una con su propia carpeta de juego y su receta derivada de la del pack:
// - construccion: solo mods de decoración (ya no tiene botón, se deja por si vuelve).
// - pincel: solo el mod Pincel Medieval, para probarlo sin el resto del pack.
const MODOS = {
  construccion: {
    gameDir: 'construccion',
    stateDir: () => path.join(ROOT, 'construccion-estado'),
    receta: () => path.join(ROOT, 'modpack-construccion'),
    mrpack: () => path.join(ROOT, 'pack-construccion.mrpack'),
    derivar: (base, dir) => derivarConstruccion(base, dir),
    texto: 'Preparando el modo construcción…',
    nombre: 'el modo construcción',
  },
  pincel: {
    gameDir: 'probar-pincel',
    stateDir: () => path.join(ROOT, 'probar-pincel-estado'),
    receta: () => path.join(ROOT, 'modpack-probar-pincel'),
    mrpack: () => path.join(ROOT, 'pack-probar-pincel.mrpack'),
    derivar: (base, dir) => derivarPincel(base, dir),
    texto: 'Preparando la prueba del Pincel…',
    nombre: 'la prueba del Pincel',
  },
};

async function getMrpackModo(modo, signal) {
  const out = modo.mrpack();
  const stamp = out + '.origen';
  try {
    send('progress', { text: 'Buscando actualizaciones del pack…' });
    const base = await syncModpackSource(signal);
    const dir = modo.receta();
    await modo.derivar(base, dir);
    const firma = recipeSignature(dir);
    if (fs.existsSync(out) && firma && readText(stamp) === firma) return out;
    send('progress', { text: modo.texto });
    const tmp = out + '.tmp';
    await buildMrpack({ modpackDir: dir, info: readInfo(dir) || bundledInfo, outFile: tmp, onStatus: s => send('progress', s), signal });
    await fsp.rename(tmp, out);
    if (firma) await fsp.writeFile(stamp, firma);
    return out;
  } catch (e) {
    if (isCancelled(e, signal)) throw cancelledError();
    if (fs.existsSync(out)) return out;
    throw new Error(`No pude armar ${modo.nombre}: ` + (e.message || e));
  }
}

async function getMrpack(signal) {
  if (config.mrpackUrl) {
    const cached = path.join(ROOT, 'pack.mrpack');
    try {
      await fsp.rm(cached, { force: true });
      await download(`${config.mrpackUrl}${config.mrpackUrl.includes('?') ? '&' : '?'}t=${Date.now()}`, cached, { signal });
      return cached;
    } catch (e) {
      if (isCancelled(e, signal)) throw cancelledError();
      if (fs.existsSync(cached)) return cached;
    }
  }
  if (!RELEASES && fs.existsSync(BUNDLED_MRPACK)) return BUNDLED_MRPACK;

  const out = LOCAL_MRPACK();
  const stamp = out + '.origen';
  try {
    send('progress', { text: 'Buscando actualizaciones del pack…' });
    const dir = await syncModpackSource(signal);
    // Si la receta no cambió desde la última vez, se reusa la lista ya armada (no consulta Modrinth).
    const firma = recipeSignature(dir);
    if (fs.existsSync(out) && firma && readText(stamp) === firma) return out;
    send('progress', { text: 'Preparando la lista del modpack…' });
    const tmp = out + '.tmp';
    await buildMrpack({ modpackDir: dir, info: readInfo(dir) || bundledInfo, outFile: tmp, onStatus: s => send('progress', s), signal });
    await fsp.rename(tmp, out);
    if (firma) await fsp.writeFile(stamp, firma);
    return out;
  } catch (e) {
    if (isCancelled(e, signal)) throw cancelledError();
    if (fs.existsSync(out)) return out; // sin internet: usa la última lista armada
    throw new Error('No pude armar el modpack: ' + (e.message || e));
  }
}

function currentMrpackFile() {
  if (fs.existsSync(LOCAL_MRPACK())) return LOCAL_MRPACK();
  if (config.mrpackUrl && fs.existsSync(path.join(ROOT, 'pack.mrpack'))) return path.join(ROOT, 'pack.mrpack');
  if (fs.existsSync(BUNDLED_MRPACK)) return BUNDLED_MRPACK;
  if (fs.existsSync(LOCAL_MRPACK())) return LOCAL_MRPACK();
  return null;
}

function packSummary() {
  try {
    const file = currentMrpackFile();
    if (!file) {
      const cfg = JSON.parse(fs.readFileSync(path.join(modpackSourceDir(), 'config.json'), 'utf8'));
      return { packVersion: cfg.version, minecraft: cfg.minecraft, modCount: cfg.mods.length };
    }
    const { index, minecraft } = Installer.readMrpack(file);
    return { packVersion: index.versionId, minecraft, modCount: (index.files || []).filter(f => f.path.startsWith('mods/')).length };
  } catch {
    return { packVersion: '?', minecraft: '?', modCount: 0 };
  }
}

function send(channel, data) {
  if (win && !win.isDestroyed()) win.webContents.send(channel, data);
}

// ---------- ventana ----------
function createWindow() {
  win = new BrowserWindow({
    width: 1100,
    height: 660,
    minWidth: 900,
    minHeight: 560,
    frame: false,
    backgroundColor: '#0f1115',
    title: 'Bejota Studios',
    icon: path.join(__dirname, 'build', 'icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
    },
  });
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https:\/\//.test(url)) shell.openExternal(url);
    return { action: 'deny' };
  });
}

app.whenReady().then(createWindow);

// ---------- Discord Rich Presence ----------
const presence = new DiscordPresence(config.discordClientId);
let presenceInfo = bundledInfo;
function presenceButtons() {
  const discord = (presenceInfo.links || []).find(l => l.type === 'discord' && l.url);
  return discord ? [{ label: 'Unirse al Discord', url: discord.url }] : [];
}
function presenceLauncher() {
  presence.set({ details: 'En el launcher', state: presenceInfo.name || 'Engrasamelaland', startTimestamp: Date.now(), largeImageKey: 'logo', largeImageText: presenceInfo.name || 'Engrasamelaland', buttons: presenceButtons() });
}
function presenceGame() {
  presence.set({ details: 'Jugando ' + (presenceInfo.name || 'Engrasamelaland'), state: 'Minecraft 1.21.1 con Fabric', startTimestamp: Date.now(), largeImageKey: 'logo', largeImageText: presenceInfo.name || 'Engrasamelaland', buttons: presenceButtons() });
}
function applyPresenceSetting(settings) {
  if (settings && settings.discordPresence === false) return presence.stop();
  presence.start();
  if (gameProcess) presenceGame(); else presenceLauncher();
}
app.whenReady().then(async () => {
  try { presenceInfo = await loadPack(); } catch { /* usa la que trae el launcher */ }
  const store = await readStore();
  applyPresenceSetting(store.settings);
});
app.on('before-quit', () => presence.stop());

// ---------- estado del server (debajo de Jugar) ----------
ipcMain.handle('server:status', async () => {
  await ensurePackSynced().catch(() => {});
  const pack = await loadPack().catch(() => bundledInfo);
  const address = pack && pack.server && pack.server.address;
  if (!address) return { state: 'unknown' };
  return pingServer(address);
});

// ---------- actualización del launcher ----------
function isNewer(a, b) {
  const pa = String(a).split('.').map(n => parseInt(n, 10) || 0);
  const pb = String(b).split('.').map(n => parseInt(n, 10) || 0);
  for (let i = 0; i < 3; i++) if ((pa[i] || 0) !== (pb[i] || 0)) return (pa[i] || 0) > (pb[i] || 0);
  return false;
}

let pendingUpdate = null;

ipcMain.handle('update:check', async () => {
  if (!UPDATE_REPO || !app.isPackaged) return null;
  try {
    const rel = await fetchJson(`https://api.github.com/repos/${UPDATE_REPO}/releases/latest`);
    const version = String(rel.tag_name || '').replace(/^v/i, '');
    const asset = (rel.assets || []).find(a => /\.exe$/i.test(a.name));
    if (!version || !asset || !isNewer(version, app.getVersion())) return null;
    pendingUpdate = { version, url: asset.browser_download_url, size: asset.size };
    return { version, current: app.getVersion(), notes: String(rel.body || '').slice(0, 400) };
  } catch {
    return null; // sin internet o GitHub no responde: se sigue normal
  }
});

ipcMain.handle('update:install', async () => {
  if (!pendingUpdate) return { error: 'No hay ninguna actualización pendiente.' };
  if (gameProcess) return { error: 'Cierra Minecraft antes de actualizar el launcher.' };
  const file = path.join(app.getPath('temp'), `BejotaStudios-${pendingUpdate.version}.exe`);
  try {
    const res = await fetch(pendingUpdate.url, { headers: { 'User-Agent': 'BejotaLauncher' } });
    if (!res.ok || !res.body) throw new Error('HTTP ' + res.status);
    const total = pendingUpdate.size || Number(res.headers.get('content-length')) || 0;
    const out = fs.createWriteStream(file + '.part');
    let got = 0;
    const reader = res.body.getReader();
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      got += value.length;
      if (!out.write(Buffer.from(value))) await new Promise(r => out.once('drain', r));
      if (total) send('update-progress', { percent: Math.floor((got / total) * 100) });
    }
    await new Promise((r, j) => out.end(err => (err ? j(err) : r())));
    if (total && got !== total) throw new Error('La descarga quedó incompleta');
    await fsp.rename(file + '.part', file);
  } catch (e) {
    await fsp.rm(file + '.part', { force: true });
    return { error: 'No se pudo descargar la actualización: ' + (e.message || e) };
  }
  // El instalador corre en silencio (/S), reemplaza el launcher y lo vuelve a abrir.
  spawn(file, ['/S'], { detached: true, stdio: 'ignore' }).unref();
  setTimeout(() => app.quit(), 400);
  return { ok: true };
});
app.on('window-all-closed', () => app.quit());

// ---------- IPC ----------
ipcMain.handle('win:minimize', () => win.minimize());
ipcMain.handle('win:maximize', () => {
  if (!win || win.isDestroyed()) return false;
  if (win.isMaximized()) win.unmaximize(); else win.maximize();
  return win.isMaximized();
});
ipcMain.handle('win:close', () => win.close());

ipcMain.handle('state:get', async () => {
  const store = await readStore();
  const pack = await loadPack();
  return {
    account: store.account ? { name: store.account.name, uuid: store.account.uuid } : null,
    accounts: listAccounts(store),
    settings: store.settings,
    pack: { name: pack.name, news: pack.news || [], links: pack.links || [], server: pack.server, ...packSummary() },
    installedVersion: store.installedPack || null,
    running: !!gameProcess,
    appVersion: app.getVersion(),
    ram: { total: totalRamGb(), recommended: recommendedRam(), max: maxRam() },
    discordAvailable: presence.available,
  };
});

ipcMain.handle('auth:login', async (_e, { name }) => {
  let account;
  try {
    account = auth.login(name);
  } catch (e) {
    return { error: e.message };
  }
  const store = await readStore();
  store.account = account;
  rememberAccount(store, account);
  await writeStore(store);
  return { account: { name: account.name, uuid: account.uuid }, accounts: listAccounts(store) };
});

// Cerrar sesión: vuelve a la pantalla de entrada, pero el nombre queda en la lista.
ipcMain.handle('auth:logout', async () => {
  const store = await readStore();
  delete store.account;
  await writeStore(store);
});

// Borrar un nombre de la lista de esta PC.
ipcMain.handle('auth:remove', async (_e, { name }) => {
  const store = await readStore();
  const key = String(name || '').toLowerCase();
  store.accounts = store.accounts.filter(a => a.name.toLowerCase() !== key);
  if (store.account && store.account.name.toLowerCase() === key) delete store.account;
  await writeStore(store);
  return { account: store.account ? { name: store.account.name, uuid: store.account.uuid } : null, accounts: listAccounts(store) };
});

function rememberAccount(store, account) {
  const key = account.name.toLowerCase();
  store.accounts = store.accounts.filter(a => a.name.toLowerCase() !== key);
  store.accounts.unshift({ name: account.name, uuid: account.uuid, lastUsed: Date.now() });
  store.accounts = store.accounts.slice(0, 20);
}

function listAccounts(store) {
  return [...store.accounts]
    .sort((a, b) => (b.lastUsed || 0) - (a.lastUsed || 0))
    .map(a => ({ name: a.name, uuid: a.uuid }));
}

ipcMain.handle('settings:set', async (_e, settings) => {
  const store = await readStore();
  store.settings = { ...store.settings, ...settings };
  await writeStore(store);
  applyPresenceSetting(store.settings);
  return store.settings;
});

ipcMain.handle('open:folder', async () => {
  await fsp.mkdir(path.join(ROOT, 'game'), { recursive: true });
  shell.openPath(path.join(ROOT, 'game'));
});

ipcMain.handle('play:cancel', async () => {
  if (currentInstaller) currentInstaller.cancel();
  return { ok: true };
});

ipcMain.handle('play', async (_e, opciones) => {
  const modo = (opciones && MODOS[opciones.modo]) || null;
  if (busy || gameProcess) return { ok: false, error: 'El juego ya se está abriendo' };
  busy = true;
  try {
    let store = await readStore();
    if (!store.account) throw new Error('Primero escribe tu nombre de jugador');
    const account = auth.login(store.account.name);

    const info = await loadPack();
    send('progress', { text: 'Buscando actualizaciones del pack…' });
    const installer = modo
      ? new Installer(ROOT, s => send('progress', s), { gameDir: modo.gameDir, stateDir: modo.stateDir() })
      : new Installer(ROOT, s => send('progress', s));
    currentInstaller = installer;
    const mr = Installer.readMrpack(modo ? await getMrpackModo(modo, installer.signal) : await getMrpack(installer.signal));
    const pack = {
      name: info.name || mr.index.name,
      server: modo === MODOS.pincel ? null : info.server, // la prueba del Pincel es solo un mundo de un jugador
      packVersion: mr.index.versionId,
      minecraft: mr.minecraft,
      loader: { type: mr.loaderType || 'fabric', version: mr.loader },
    };
    const ctx = await installer.install(pack, mr);
    // Releer el store: el jugador pudo cambiar su nombre mientras descargaba
    // y no se debe perder ese cambio al guardar.
    store = await readStore();
    if (!modo) store.installedPack = pack.packVersion;
    await writeStore(store);

    if (store.skin && !store.skin.applied && fs.existsSync(store.skin.file)) {
      clipboard.writeText(store.skin.file);
    }
    send('progress', { text: 'Abriendo Minecraft…' });
    const args = installer.buildArgs(ctx, account, store.settings || {}, pack);
    const logFile = path.join(ROOT, 'ultimo-juego.log');
    const log = fs.createWriteStream(logFile);
    gameProcess = spawn(ctx.java, args, { cwd: installer.dirs.game, windowsHide: true });
    gameProcess.stdout.pipe(log);
    gameProcess.stderr.pipe(log);
    let shown = false;
    gameProcess.stdout.on('data', d => {
      if (!shown && /Setting user|LWJGL|Backend library/.test(String(d))) {
        shown = true;
        send('game', { state: 'running' });
        presenceGame();
        if (store.settings && store.settings.closeOnLaunch) win.hide();
      }
    });
    gameProcess.on('exit', code => {
      gameProcess = null;
      presenceLauncher();
      if (win.isDestroyed()) return;
      win.show();
      send('game', { state: 'closed', code, log: code ? logFile : null });
    });
    send('game', { state: 'starting' });
    return { ok: true };
  } catch (e) {
    if (currentInstaller && isCancelled(e, currentInstaller.signal)) {
      return { ok: false, cancelled: true, error: 'Descarga cancelada.' };
    }
    return { ok: false, error: e.message || String(e) };
  } finally {
    busy = false;
    currentInstaller = null;
  }
});

// ---------- skins (las aplica FabricTailor dentro del server) ----------
const SKIN_FILE = () => path.join(ROOT, 'game', 'skins', 'mi-skin.png');

function pngSize(buf) {
  const sig = '89504e470d0a1a0a';
  if (buf.length < 24 || buf.subarray(0, 8).toString('hex') !== sig) return null;
  return { w: buf.readUInt32BE(16), h: buf.readUInt32BE(20) };
}

async function saveSkin(buf, model, source) {
  const size = pngSize(buf);
  if (!size || size.w !== 64 || (size.h !== 64 && size.h !== 32)) {
    throw new Error('La skin tiene que ser un PNG de 64x64 (o 64x32), como las de Minecraft.');
  }
  await fsp.mkdir(path.dirname(SKIN_FILE()), { recursive: true });
  await fsp.writeFile(SKIN_FILE(), buf);
  const store = await readStore();
  store.skin = { model, source, file: SKIN_FILE(), changedAt: Date.now(), applied: false };
  await writeStore(store);
  return skinState(store);
}

function skinState(store) {
  if (!store.skin || !fs.existsSync(store.skin.file)) return null;
  const data = fs.readFileSync(store.skin.file).toString('base64');
  return { ...store.skin, dataUrl: 'data:image/png;base64,' + data };
}

ipcMain.handle('skin:get', async () => skinState(await readStore()));

ipcMain.handle('skin:pickFile', async (_e, { model }) => {
  const r = await dialog.showOpenDialog(win, {
    title: 'Elige tu skin (PNG de 64x64)',
    filters: [{ name: 'Skin de Minecraft', extensions: ['png'] }],
    properties: ['openFile'],
  });
  if (r.canceled || !r.filePaths[0]) return { canceled: true };
  try {
    return { skin: await saveSkin(await fsp.readFile(r.filePaths[0]), model === 'slim' ? 'slim' : 'classic', path.basename(r.filePaths[0])) };
  } catch (e) { return { error: e.message }; }
});

ipcMain.handle('skin:fromPlayer', async (_e, { name }) => {
  try {
    if (!auth.NAME_RE.test(String(name || '').trim())) throw new Error('Escribe un nombre de jugador válido');
    const prof = await fetchJson('https://api.mojang.com/users/profiles/minecraft/' + encodeURIComponent(name.trim()));
    const ses = await fetchJson('https://sessionserver.mojang.com/session/minecraft/profile/' + prof.id);
    const tex = JSON.parse(Buffer.from(ses.properties.find(p => p.name === 'textures').value, 'base64').toString());
    const skin = tex.textures && tex.textures.SKIN;
    if (!skin) throw new Error('Ese jugador no tiene skin propia');
    const tmp = SKIN_FILE() + '.part';
    await fsp.mkdir(path.dirname(tmp), { recursive: true });
    await download(skin.url.replace(/^http:/, 'https:'), tmp, {});
    const buf = await fsp.readFile(tmp);
    await fsp.rm(tmp, { force: true });
    const model = skin.metadata && skin.metadata.model === 'slim' ? 'slim' : 'classic';
    return { skin: await saveSkin(buf, model, 'jugador ' + prof.name) };
  } catch (e) {
    return { error: /404|204|Unexpected end/.test(String(e.message)) ? 'No encontré a ese jugador' : e.message };
  }
});

ipcMain.handle('skin:setModel', async (_e, { model }) => {
  const store = await readStore();
  if (!store.skin) return null;
  store.skin.model = model === 'slim' ? 'slim' : 'classic';
  store.skin.applied = false;
  await writeStore(store);
  return skinState(store);
});

ipcMain.handle('skin:clear', async () => {
  const store = await readStore();
  delete store.skin;
  await writeStore(store);
  await fsp.rm(SKIN_FILE(), { force: true });
  return null;
});

ipcMain.handle('skin:copyPath', async () => {
  const store = await readStore();
  if (!store.skin) return false;
  clipboard.writeText(store.skin.file);
  return true;
});

ipcMain.handle('skin:markApplied', async () => {
  const store = await readStore();
  if (store.skin) { store.skin.applied = true; await writeStore(store); }
  return true;
});

ipcMain.handle('open:log', async () => {
  const file = path.join(ROOT, 'ultimo-juego.log');
  if (fs.existsSync(file)) shell.showItemInFolder(file);
  else { await fsp.mkdir(ROOT, { recursive: true }); shell.openPath(ROOT); }
});

// Enlaces de las redes del evento: solo https.
ipcMain.handle('open:link', async (_e, url) => {
  if (typeof url === 'string' && /^https:\/\//.test(url)) shell.openExternal(url);
});
