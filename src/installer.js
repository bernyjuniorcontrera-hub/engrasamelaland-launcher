'use strict';
// Instala Minecraft + Fabric + Java + mods del pack, y arma los argumentos para lanzar.
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const os = require('os');
const { fetchJson, download, runPool, fileOk, throwIfAborted, isCancelled, cancelledError } = require('./net');
const { spawn } = require('child_process');

const MOJANG_MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const JAVA_MANIFEST = 'https://launchermeta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json';
const FABRIC_META = 'https://meta.fabricmc.net/v2';


const OS_NAME = process.platform === 'win32' ? 'windows' : process.platform === 'darwin' ? 'osx' : 'linux';
const ARCH = process.arch; // x64, arm64, ia32

// ---------- reglas de Mojang ----------
function ruleAllows(rules, features = {}) {
  if (!rules || !rules.length) return true;
  let allowed = false;
  for (const r of rules) {
    let match = true;
    if (r.os) {
      if (r.os.name && r.os.name !== OS_NAME) match = false;
      if (r.os.arch) {
        const a = r.os.arch === 'x86' ? 'ia32' : r.os.arch;
        if (a !== ARCH) match = false;
      }
    }
    if (r.features) {
      for (const [k, v] of Object.entries(r.features)) if (!!features[k] !== v) match = false;
    }
    if (match) allowed = r.action === 'allow';
  }
  return allowed;
}

function mavenPath(name) {
  // group:artifact:version[:classifier][@ext]
  let ext = 'jar';
  let n = name;
  if (n.includes('@')) [n, ext] = n.split('@');
  const [group, artifact, version, classifier] = n.split(':');
  const file = `${artifact}-${version}${classifier ? `-${classifier}` : ''}.${ext}`;
  return path.posix.join(...group.split('.'), artifact, version, file);
}

function libKey(name) {
  const p = name.split(':');
  return `${p[0]}:${p[1]}${p[3] ? `:${p[3]}` : ''}`;
}

// Los nativos de LWJGL vienen como librerías "natives-windows", "natives-windows-arm64", etc.
function nativeFitsArch(name) {
  const cls = name.split(':')[3] || '';
  if (!cls.startsWith('natives-')) return true;
  if (cls.endsWith('-arm64')) return ARCH === 'arm64';
  if (cls.endsWith('-x86')) return ARCH === 'ia32';
  return ARCH === 'x64';
}

class Installer {
  // opts.gameDir: carpeta del juego dentro de root (por defecto «game»).
  // opts.stateDir: dónde guardar las marcas de configs/opciones/mods aplicados (por defecto root).
  // El modo construcción usa las suyas para no mezclarse con el juego normal.
  constructor(root, onStatus, opts = {}) {
    this.root = root; // carpeta base (.engrasamelaland)
    this.stateDir = opts.stateDir || root;
    this.onStatus = onStatus || (() => {});
    // Cancelación: el botón cancela esta descarga y todo lo demás sigue limpio
    // (lo ya bajado queda guardado y la próxima vez se salta).
    this.controller = new AbortController();
    this.dirs = {
      versions: path.join(root, 'versions'),
      libraries: path.join(root, 'libraries'),
      assets: path.join(root, 'assets'),
      runtime: path.join(root, 'runtime'),
      game: path.join(root, opts.gameDir || 'game'),
      natives: path.join(root, 'natives'),
    };
  }

  status(text, done, total) {
    this.onStatus({ text, done, total });
  }

  get signal() { return this.controller.signal; }
  cancel() { this.controller.abort(); }
  checkCancelled() { throwIfAborted(this.controller.signal); }

  // ---------- Minecraft vanilla ----------
  async vanillaJson(mcVersion, signal) {
    const dir = path.join(this.dirs.versions, mcVersion);
    const file = path.join(dir, `${mcVersion}.json`);
    try {
      return JSON.parse(await fsp.readFile(file, 'utf8'));
    } catch { /* descargar */ }
    throwIfAborted(signal);
    const manifest = await fetchJson(MOJANG_MANIFEST, { signal });
    const entry = manifest.versions.find(v => v.id === mcVersion);
    if (!entry) throw new Error(`Mojang no tiene la versión ${mcVersion}`);
    await download(entry.url, file, { sha1: entry.sha1, signal });
    return JSON.parse(await fsp.readFile(file, 'utf8'));
  }

  async fabricJson(mcVersion, loaderVersion, signal) {
    const id = `fabric-${mcVersion}-${loaderVersion}`;
    const file = path.join(this.dirs.versions, id, `${id}.json`);
    try {
      return JSON.parse(await fsp.readFile(file, 'utf8'));
    } catch { /* descargar */ }
    throwIfAborted(signal);
    const json = await fetchJson(`${FABRIC_META}/versions/loader/${mcVersion}/${loaderVersion}/profile/json`, { signal });
    await fsp.mkdir(path.dirname(file), { recursive: true });
    await fsp.writeFile(file, JSON.stringify(json, null, 2));
    return json;
  }

  async neoForgeJson(mcVersion, neoVersion, signal, javaExe) {
    const id = `neoforge-${neoVersion}`;
    const file = path.join(this.dirs.versions, id, `${id}.json`);
    try {
      return JSON.parse(await fsp.readFile(file, 'utf8'));
    } catch { /* instalar con el instalador oficial */ }
    throwIfAborted(signal);
    this.status('Instalando NeoForge…');
    const prof = path.join(this.root, 'launcher_profiles.json');
    if (!(await fileOk(prof))) await fsp.writeFile(prof, JSON.stringify({ profiles: {}, settings: {}, version: 3 }));
    const installerJar = path.join(this.root, `.neoforge-installer-${neoVersion}.jar`);
    await download(`https://maven.neoforged.net/releases/net/neoforged/neoforge/${neoVersion}/neoforge-${neoVersion}-installer.jar`, installerJar, { signal });
    const logFile = path.join(this.root, `neoforge-installer-${neoVersion}.log`);
    await new Promise((resolve, reject) => {
      const out = fs.createWriteStream(logFile);
      const proc = spawn(javaExe, ['-jar', installerJar, '--installClient', this.root], { windowsHide: true });
      proc.stdout.pipe(out); proc.stderr.pipe(out);
      const onAbort = () => { try { proc.kill(); } catch {} };
      if (signal) signal.addEventListener('abort', onAbort, { once: true });
      proc.on('error', reject);
      proc.on('close', code => {
        out.end();
        if (signal) signal.removeEventListener('abort', onAbort);
        if (code === 0) resolve();
        else reject(new Error(`El instalador de NeoForge salió con código ${code} (ver ${path.basename(logFile)})`));
      });
    });
    return JSON.parse(await fsp.readFile(file, 'utf8'));
  }

  async installClient(vanilla, signal) {
    const jar = path.join(this.dirs.versions, vanilla.id, `${vanilla.id}.jar`);
    const d = vanilla.downloads.client;
    this.status('Descargando Minecraft…');
    await download(d.url, jar, { sha1: d.sha1, size: d.size, signal });
    return jar;
  }

  // Devuelve la lista de librerías (vanilla + fabric) ya filtrada y sin duplicados.
  resolveLibraries(vanilla, fabric) {
    const out = new Map();
    for (const lib of fabric.libraries || []) {
      const p = mavenPath(lib.name);
      const base = (lib.url || 'https://maven.fabricmc.net/').replace(/\/?$/, '/');
      out.set(libKey(lib.name), { name: lib.name, path: p, url: base + p, sha1: lib.sha1, size: lib.size });
    }
    for (const lib of vanilla.libraries || []) {
      if (!ruleAllows(lib.rules)) continue;
      if (!nativeFitsArch(lib.name)) continue;
      const key = libKey(lib.name);
      if (out.has(key)) continue; // Fabric manda (p. ej. ASM)
      const art = lib.downloads && lib.downloads.artifact;
      if (art) out.set(key, { name: lib.name, path: art.path, url: art.url, sha1: art.sha1, size: art.size });
      // Formato viejo de nativos (classifiers), por si acaso.
      if (lib.natives && lib.natives[OS_NAME] && lib.downloads && lib.downloads.classifiers) {
        const cls = lib.natives[OS_NAME].replace('${arch}', ARCH === 'ia32' ? '32' : '64');
        const c = lib.downloads.classifiers[cls];
        if (c) out.set(`${key}:${cls}`, { name: `${lib.name}:${cls}`, path: c.path, url: c.url, sha1: c.sha1, size: c.size, extract: true });
      }
    }
    return [...out.values()];
  }

  async installLibraries(libs, signal) {
    const tasks = libs.map(l => () => download(l.url, path.join(this.dirs.libraries, l.path), { sha1: l.sha1, size: l.size, signal }));
    await runPool(tasks, 8, (d, t) => this.status('Descargando librerías…', d, t), signal);
  }

  async installAssets(vanilla, signal) {
    const idx = vanilla.assetIndex;
    const idxFile = path.join(this.dirs.assets, 'indexes', `${idx.id}.json`);
    await download(idx.url, idxFile, { sha1: idx.sha1, size: idx.size, signal });
    const index = JSON.parse(await fsp.readFile(idxFile, 'utf8'));
    const objects = Object.values(index.objects);
    const seen = new Set();
    const tasks = [];
    for (const o of objects) {
      if (seen.has(o.hash)) continue;
      seen.add(o.hash);
      const sub = o.hash.slice(0, 2);
      tasks.push(() => download(`https://resources.download.minecraft.net/${sub}/${o.hash}`,
        path.join(this.dirs.assets, 'objects', sub, o.hash), { size: o.size, sha1: o.hash, signal }));
    }
    await runPool(tasks, 16, (d, t) => this.status('Descargando sonidos y texturas…', d, t), signal);
  }

  // ---------- Java (runtime oficial de Mojang) ----------
  javaPlatformKey() {
    if (process.platform === 'win32') return ARCH === 'arm64' ? 'windows-arm64' : ARCH === 'ia32' ? 'windows-x86' : 'windows-x64';
    if (process.platform === 'darwin') return ARCH === 'arm64' ? 'mac-os-arm64' : 'mac-os';
    return ARCH === 'ia32' ? 'linux-i386' : 'linux';
  }

  async installJava(component, signal) {
    const dir = path.join(this.dirs.runtime, component);
    const exe = process.platform === 'win32' ? path.join(dir, 'bin', 'javaw.exe')
      : process.platform === 'darwin' ? path.join(dir, 'jre.bundle', 'Contents', 'Home', 'bin', 'java')
        : path.join(dir, 'bin', 'java');
    const marker = path.join(dir, '.ok');
    if (await fileOk(marker) && await fileOk(exe)) return exe;

    this.status('Buscando Java…');
    const all = await fetchJson(JAVA_MANIFEST, { signal });
    const list = (all[this.javaPlatformKey()] || {})[component];
    if (!list || !list.length) throw new Error(`No hay Java "${component}" para este sistema`);
    const manifest = await fetchJson(list[0].manifest.url, { signal });
    const files = Object.entries(manifest.files);
    const tasks = [];
    for (const [rel, info] of files) {
      const target = path.join(dir, rel);
      if (info.type === 'directory') { await fsp.mkdir(target, { recursive: true }); continue; }
      if (info.type !== 'file') continue; // los links solo existen en mac/linux
      const raw = info.downloads.raw;
      tasks.push(async () => {
        await download(raw.url, target, { sha1: raw.sha1, size: raw.size, signal });
        if (info.executable && process.platform !== 'win32') await fsp.chmod(target, 0o755);
      });
    }
    await runPool(tasks, 8, (d, t) => this.status('Descargando Java…', d, t), signal);
    await fsp.writeFile(marker, list[0].version.name || 'ok');
    return exe;
  }

  // ---------- modpack .mrpack (formato de Modrinth) ----------
  static readMrpack(file) {
    const AdmZip = require('adm-zip');
    const zip = new AdmZip(file);
    const entry = zip.getEntry('modrinth.index.json');
    if (!entry) throw new Error('El .mrpack no tiene modrinth.index.json');
    const index = JSON.parse(zip.readAsText(entry));
    if (index.game !== 'minecraft') throw new Error('El .mrpack no es de Minecraft');
    const deps = index.dependencies || {};
    if (!deps.minecraft) throw new Error('El .mrpack no dice la versión de Minecraft');
    if (deps.neoforge) return { zip, index, minecraft: deps.minecraft, loader: deps.neoforge, loaderType: 'neoforge' };
    if (!deps['fabric-loader']) throw new Error('El pack no dice su cargador (Fabric/NeoForge)');
    return { zip, index, minecraft: deps.minecraft, loader: deps['fabric-loader'], loaderType: 'fabric' };
  }

  safeJoin(rel) {
    const dest = path.resolve(this.dirs.game, rel);
    if (!dest.startsWith(path.resolve(this.dirs.game) + path.sep)) throw new Error(`Ruta no permitida en el pack: ${rel}`);
    return dest;
  }

  async installMrpack(mr, signal) {
    const { zip, index } = mr;
    const wanted = new Set();
    const tasks = [];
    for (const f of index.files || []) {
      if (f.env && f.env.client === 'unsupported') continue;
      const dest = this.safeJoin(f.path);
      wanted.add(f.path.replace(/\\/g, '/'));
      const urls = f.downloads || [];
      tasks.push(async () => {
        let err;
        for (const u of urls) {
          throwIfAborted(signal);
          try { await download(u, dest, { sha1: f.hashes && f.hashes.sha1, size: f.fileSize, signal }); return; } catch (e) { if (isCancelled(e, signal)) throw cancelledError(); err = e; }
        }
        throw err || new Error(`Sin link de descarga para ${f.path}`);
      });
    }
    await runPool(tasks, 6, (d, t) => this.status('Descargando mods…', d, t), signal);

    // overrides/ y client-overrides/ se copian a la carpeta del juego.
    // Las opciones del jugador no se pisan si ya existen.
    // Las configs del pack (Sodium, menús…) solo se copian cuando cambia la versión del modpack;
    // entre versiones solo se reponen las que falten, para no pisar lo que el jugador ajustó.
    const keep = new Set(['options.txt', 'servers.dat']);
    const stampFile = path.join(this.stateDir, 'configs-aplicadas.txt');
    const packVersion = String(index.versionId || '');
    let lastApplied = '';
    await fsp.mkdir(this.stateDir, { recursive: true });
    try { lastApplied = (await fsp.readFile(stampFile, 'utf8')).trim(); } catch { /* primera vez */ }
    const newPackVersion = !packVersion || packVersion !== lastApplied;
    for (const prefix of ['overrides/', 'client-overrides/']) {
      for (const e of zip.getEntries()) {
        if (e.isDirectory || !e.entryName.startsWith(prefix)) continue;
        const rel = e.entryName.slice(prefix.length);
        const dest = this.safeJoin(rel);
        if (keep.has(rel) && await fileOk(dest)) {
          // Las opciones del jugador se respetan, pero los texture packs del pack se activan.
          if (rel === 'options.txt') {
            const packOpts = e.getData().toString('utf8');
            // Reinicio de opciones pedido por el pack: una vez por cada optionsReset nuevo,
            // las opciones del jugador se reemplazan enteras por las del pack.
            const resetId = String(index.optionsReset || '');
            const resetStamp = path.join(this.stateDir, 'opciones-aplicadas.txt');
            let lastReset = '';
            try { lastReset = (await fsp.readFile(resetStamp, 'utf8')).trim(); } catch { /* primera vez */ }
            if (resetId && resetId !== lastReset) {
              await fsp.writeFile(dest, packOpts);
              await fsp.writeFile(resetStamp, resetId);
              await fsp.writeFile(path.join(this.stateDir, 'teclas-aplicadas.txt'), keybindsId(packOpts));
              continue;
            }
            let out = mergeResourcePacks(await fsp.readFile(dest, 'utf8'), packOpts);
            // Teclas del pack (organizadas para teclado 60%): se aplican una vez por cada
            // juego de teclas nuevo; si el jugador las cambia después, se respetan.
            const keysStamp = path.join(this.stateDir, 'teclas-aplicadas.txt');
            const keysId = keybindsId(packOpts);
            let lastKeys = '';
            try { lastKeys = (await fsp.readFile(keysStamp, 'utf8')).trim(); } catch { /* primera vez */ }
            if (keysId && keysId !== lastKeys) {
              out = mergeKeybinds(out, packOpts);
              await fsp.writeFile(keysStamp, keysId);
            }
            await fsp.writeFile(dest, out);
          }
          continue;
        }
        if (rel === 'options.txt' && index.optionsReset) {
          await fsp.writeFile(path.join(this.stateDir, 'opciones-aplicadas.txt'), String(index.optionsReset));
        }
        if (rel.startsWith('mods/')) wanted.add(rel);
        if (!newPackVersion && !rel.startsWith('mods/') && await fileOk(dest)) continue;
        await fsp.mkdir(path.dirname(dest), { recursive: true });
        await fsp.writeFile(dest, e.getData());
      }
    }
    if (packVersion) await fsp.writeFile(stampFile, packVersion);

    // Borra lo que el launcher puso antes y ya no está en el pack (mods viejos).
    const listFile = path.join(this.stateDir, 'managed-files.json');
    let managed = [];
    try { managed = JSON.parse(await fsp.readFile(listFile, 'utf8')); } catch { /* primera vez */ }
    for (const rel of managed) {
      if (!wanted.has(rel)) await fsp.rm(this.safeJoin(rel), { force: true });
    }
    await fsp.writeFile(listFile, JSON.stringify([...wanted], null, 2));
  }

  async writeDefaults(pack) {
    // Deja el server en la lista de multijugador con la dirección actual en cada instalación:
    // si la IP cambió, la entrada guardada se actualiza sola (sin tocar los demás servers).
    if (!pack.server || !pack.server.address) return;
    const dat = path.join(this.dirs.game, 'servers.dat');
    const { ensureServerEntry } = require('./serversdat');
    await ensureServerEntry(dat, pack.server.name || pack.name, pack.server.address);
    await fsp.writeFile(path.join(this.root, '.server-added'), '1').catch(() => {});
  }

  // ---------- todo junto ----------
  // pack = info del launcher (server, nombre); mr = .mrpack leído con readMrpack
  async install(pack, mr) {
    const signal = this.controller.signal;
    try {
      for (const d of Object.values(this.dirs)) await fsp.mkdir(d, { recursive: true });
      const vanilla = await this.vanillaJson(mr.minecraft, signal);
      const java = await this.installJava((vanilla.javaVersion && vanilla.javaVersion.component) || 'java-runtime-delta', signal);
      this.checkCancelled();
      const isNeo = mr.loaderType === 'neoforge';
      const fabric = isNeo
        ? await this.neoForgeJson(mr.minecraft, mr.loader, signal, java)
        : await this.fabricJson(mr.minecraft, mr.loader, signal);
      const clientJar = isNeo ? null : await this.installClient(vanilla, signal);
      const libs = this.resolveLibraries(vanilla, fabric);
      this.checkCancelled();
      await this.installLibraries(libs, signal);
      this.checkCancelled();
      await this.extractOldNatives(libs);
      await this.installAssets(vanilla, signal);
      this.checkCancelled();
      await this.installMrpack(mr, signal);
      this.checkCancelled();
      await this.writeDefaults(pack);
      return { vanilla, fabric, clientJar, libs, java, versionId: isNeo ? `neoforge-${mr.loader}` : `fabric-${mr.minecraft}-${mr.loader}`, loaderType: mr.loaderType || 'fabric' };
    } catch (e) {
      if (isCancelled(e, signal)) throw cancelledError();
      throw e;
    }
  }

  async extractOldNatives(libs) {
    const old = libs.filter(l => l.extract);
    if (!old.length) return;
    const AdmZip = require('adm-zip');
    for (const l of old) {
      const zip = new AdmZip(path.join(this.dirs.libraries, l.path));
      for (const e of zip.getEntries()) {
        if (e.isDirectory || e.entryName.startsWith('META-INF')) continue;
        zip.extractEntryTo(e, this.dirs.natives, false, true);
      }
    }
  }

  // ---------- argumentos de lanzamiento ----------
  buildArgs(ctx, account, settings, pack) {
    const { vanilla, fabric, clientJar, libs } = ctx;
    const sep = process.platform === 'win32' ? ';' : ':';
    const classpath = [...libs.filter(l => !l.extract).map(l => path.join(this.dirs.libraries, l.path)), ...(clientJar ? [clientJar] : [])].join(sep);
    const vars = {
      auth_player_name: account.name,
      version_name: ctx.versionId,
      game_directory: this.dirs.game,
      assets_root: this.dirs.assets,
      game_assets: this.dirs.assets,
      assets_index_name: vanilla.assetIndex.id,
      auth_uuid: account.uuid,
      auth_access_token: account.accessToken,
      auth_session: account.accessToken,
      clientid: '',
      auth_xuid: '',
      user_type: 'legacy',
      user_properties: '{}',
      version_type: pack.name,
      natives_directory: this.dirs.natives,
      launcher_name: 'BejotaLauncher',
      launcher_version: '1.0',
      classpath,
      classpath_separator: sep,
      library_directory: this.dirs.libraries,
      quickPlayMultiplayer: (pack.server && pack.server.address) || '',
      quickPlayPath: path.join(this.root, 'quickplay.json'),
      resolution_width: String(Math.max(1280, Number(settings.width) || 0)),
      resolution_height: String(Math.max(720, Number(settings.height) || 0)),
    };
    const autoJoin = false; // Sin auto-entrada: se entra a mano desde la lista de servidores
    const features = { has_custom_resolution: true, is_quick_play_multiplayer: autoJoin };
    const fill = s => s.replace(/\$\{([^}]+)\}/g, (m, k) => (k in vars ? vars[k] : m));
    const expand = arr => {
      const out = [];
      for (const a of arr || []) {
        if (typeof a === 'string') { out.push(fill(a)); continue; }
        if (!ruleAllows(a.rules, features)) continue;
        for (const v of [].concat(a.value)) out.push(fill(v));
      }
      return out;
    };

    const ram = Math.max(2, Number(settings.ramGb) || 4);
    const jvm = [
      `-Xmx${ram}G`,
      `-Xms${Math.min(2, ram)}G`,
      ...expand(vanilla.arguments && vanilla.arguments.jvm),
      ...expand(fabric.arguments && fabric.arguments.jvm),
    ];
    let game = [
      ...expand(vanilla.arguments && vanilla.arguments.game),
      ...expand(fabric.arguments && fabric.arguments.game),
    ];
    if (!vanilla.arguments && vanilla.minecraftArguments) game = vanilla.minecraftArguments.split(' ').map(fill);
    return [...jvm, fabric.mainClass || vanilla.mainClass, ...game];
  }
}

// Agrega a resourcePacks del jugador los packs que trae el modpack (sin quitar los suyos).
// Huella de las teclas del pack: cambia solo cuando cambian las teclas.
function keybindsId(packOptions) {
  const lines = packOptions.split(/\r?\n/).filter(l => l.startsWith('key_')).sort();
  return lines.length ? require('crypto').createHash('sha1').update(lines.join('\n')).digest('hex') : '';
}

// Copia las líneas key_ del pack sobre las del jugador (las que el pack no trae se quedan).
function mergeKeybinds(userOptions, packOptions) {
  const want = new Map();
  for (const l of packOptions.split(/\r?\n/)) {
    const m = /^(key_[^:]+):(.*)$/.exec(l);
    if (m) want.set(m[1], l);
  }
  const seen = new Set();
  const out = userOptions.split(/\r?\n/).map(l => {
    const m = /^(key_[^:]+):/.exec(l);
    if (m && want.has(m[1])) { seen.add(m[1]); return want.get(m[1]); }
    return l;
  });
  while (out.length && out[out.length - 1] === '') out.pop();
  for (const [k, l] of want) if (!seen.has(k)) out.push(l);
  return out.join('\n') + '\n';
}

function mergeResourcePacks(userOptions, packOptions) {
  const read = txt => {
    const m = /^resourcePacks:(.*)$/m.exec(txt);
    try { return m ? JSON.parse(m[1]) : null; } catch { return null; }
  };
  const want = read(packOptions);
  if (!want) return userOptions;
  const have = read(userOptions) || ['vanilla'];
  const merged = [...have];
  for (const p of want) if (!merged.includes(p)) merged.push(p);
  const line = `resourcePacks:${JSON.stringify(merged)}`;
  let out = /^resourcePacks:.*$/m.test(userOptions) ? userOptions.replace(/^resourcePacks:.*$/m, line) : `${userOptions.replace(/\s*$/, '')}\n${line}\n`;
  // Si el juego lo marcó como incompatible antes, se le da otra oportunidad.
  out = out.replace(/^incompatibleResourcePacks:(.*)$/m, (all, list) => {
    try { return `incompatibleResourcePacks:${JSON.stringify(JSON.parse(list).filter(p => !want.includes(p)))}`; } catch { return all; }
  });
  return out;
}

module.exports = { mergeKeybinds, keybindsId, Installer, mergeResourcePacks, ruleAllows, mavenPath, resolveTestHooks: { nativeFitsArch, libKey } };
