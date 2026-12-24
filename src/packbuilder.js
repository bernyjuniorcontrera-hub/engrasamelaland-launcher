'use strict';
// Arma el .mrpack a partir de modpack/config.json consultando la API de Modrinth.
// Lo usa el launcher en la PC del jugador (cuando no hay .mrpack publicado) y el script de GitHub Actions.
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const crypto = require('crypto');
const AdmZip = require('adm-zip');

const API = 'https://api.modrinth.com/v2';
const UA = { 'User-Agent': 'EngrasamelalandLauncher/1.0' };

async function api(p, signal) {
  for (let i = 0; i < 4; i++) {
    const res = await fetch(API + p, { headers: UA, signal });
    if (res.status === 429) { await new Promise(r => setTimeout(r, 2000 * (i + 1))); continue; }
    if (res.status === 404) return null;
    if (!res.ok) throw new Error(`Modrinth respondió ${res.status}`);
    return res.json();
  }
  throw new Error('Modrinth no responde, intenta de nuevo en un rato');
}

function pickVersion(versions, pin) {
  if (!versions || !versions.length) return null;
  if (pin) {
    const exacta = versions.find(v => v.version_number === pin);
    if (exacta) return exacta;
    return null; // versión fijada no encontrada: se reporta como faltante
  }
  return versions.find(v => v.version_type === 'release') || versions.find(v => v.version_type === 'beta') || versions[0];
}

// Las dependencias que solo existen para Forge/NeoForge no hacen falta en Fabric.
const FORGE_ONLY = /kotlinlangforge|kotlin-for-forge|forgified/i;

async function resolveFiles(cfg, onStatus = () => {}, signal) {
  const q = loader => `?loaders=${encodeURIComponent(JSON.stringify([loader]))}&game_versions=${encodeURIComponent(JSON.stringify([cfg.minecraft]))}`;
  const files = [];
  const report = { mods: [], datapacks: [], resourcepacks: [], missing: [] };
  const seen = new Set();

  const queue = [...cfg.mods];
  while (queue.length) {
    const id = queue.shift();
    if (seen.has(id)) continue;
    onStatus({ text: `Buscando mods… (${report.mods.length})` });
    const project = await api(`/project/${id}`, signal);
    if (!project) { report.missing.push(`mod ${id} (no existe)`); continue; }
    seen.add(id); seen.add(project.id); seen.add(project.slug);
    if (cfg.loader !== 'neoforge' && FORGE_ONLY.test(project.slug) && project.slug !== 'forgified-fabric-api') continue;
    if ((cfg.skipMods || []).includes(project.slug)) continue; // lo pone el puente (Connector/FAPI) o su equivalente NeoForge
    const pin = (cfg.modPins || {})[project.slug];
    let v = null;
    let viaConnector = false;
    if (cfg.loader === 'neoforge') {
      const neoVs = await api(`/project/${project.id}/version${q('neoforge')}`, signal);
      v = (pin && neoVs.find(x => x.version_number === pin)) || neoVs.find(x => x.version_type === 'release') || neoVs[0] || null;
      if (!v) {
        v = pickVersion(await api(`/project/${project.id}/version${q('fabric')}`, signal), pin);
        viaConnector = !!v;
      }
    } else {
      v = pickVersion(await api(`/project/${project.id}/version${q('fabric')}`, signal), pin);
    }
    if (!v) { report.missing.push(`mod ${project.title} (sin versión ${cfg.minecraft}${(cfg.modPins || {})[project.slug] ? ', fijada ' + cfg.modPins[project.slug] : ''})`); continue; }
    const f = v.files.find(x => x.primary) || v.files[0];
    files.push({
      path: `mods/${f.filename}`,
      hashes: { sha1: f.hashes.sha1, sha512: f.hashes.sha512 },
      env: { client: 'required', server: project.server_side === 'unsupported' ? 'unsupported' : 'required' },
      downloads: [f.url],
      fileSize: f.size,
    });
    report.mods.push(`${project.title} ${v.version_number}${cfg.mods.includes(project.slug) ? '' : ' (dependencia)'}${viaConnector ? ' (via Connector)' : ''}`);
    for (const d of v.dependencies) {
      if (d.dependency_type === 'required' && d.project_id && !seen.has(d.project_id)) queue.push(d.project_id);
    }
  }

  // Mods que no están en Modrinth (p. ej. ports solo en CurseForge): se bajan
  // del CDN indicado verificando SHA-1, igual que el resto de archivos del pack.
  for (const lm of cfg.localMods || []) {
    const hashes = { sha1: lm.sha1 };
    if (lm.sha512) hashes.sha512 = lm.sha512;
    files.push({
      path: `mods/${lm.file}`,
      hashes,
      env: { client: 'required', server: 'required' },
      downloads: [lm.url],
      ...(lm.size ? { fileSize: lm.size } : {}),
    });
    report.mods.push(`${lm.title || lm.file}${lm.version ? ' ' + lm.version : ''} (local/CurseForge)`);
  }

  for (const slug of cfg.datapacks || []) {
    onStatus({ text: `Buscando datapacks… (${report.datapacks.length})` });
    const project = await api(`/project/${slug}`, signal);
    if (!project) { report.missing.push(`datapack ${slug} (no existe)`); continue; }
    const v = pickVersion(await api(`/project/${project.id}/version${q('datapack')}`, signal));
    if (!v) { report.missing.push(`datapack ${project.title} (sin versión ${cfg.minecraft})`); continue; }
    const candidates = v.files.filter(x => x.file_type !== 'required-resource-pack' && x.file_type !== 'optional-resource-pack' && !/resource/i.test(x.filename));
    const f = candidates.find(x => /dp|data/i.test(x.filename)) || candidates.find(x => x.primary) || candidates[0] || v.files[0];
    files.push({
      path: `datapacks/${f.filename}`,
      hashes: { sha1: f.hashes.sha1, sha512: f.hashes.sha512 },
      env: { client: 'required', server: 'unsupported' },
      downloads: [f.url],
      fileSize: f.size,
    });
    report.datapacks.push(`${project.title} ${v.version_number}`);
  }

  for (const rp of cfg.resourcepacks || []) {
    // El SHA-1 viene en la config; el instalador lo comprueba al bajarlo.
    if (rp.sha1) {
      files.push({ path: `resourcepacks/${rp.file}`, hashes: { sha1: rp.sha1 }, env: { client: 'required', server: 'unsupported' }, downloads: [rp.url] });
      report.resourcepacks.push(rp.file);
      continue;
    }
    const res = await fetch(rp.url, { headers: UA, signal });
    if (!res.ok) { report.missing.push(`texture pack ${rp.file} (HTTP ${res.status})`); continue; }
    const buf = Buffer.from(await res.arrayBuffer());
    files.push({
      path: `resourcepacks/${rp.file}`,
      hashes: { sha1: crypto.createHash('sha1').update(buf).digest('hex'), sha512: crypto.createHash('sha512').update(buf).digest('hex') },
      env: { client: 'required', server: 'unsupported' },
      downloads: [rp.url],
      fileSize: buf.length,
    });
    report.resourcepacks.push(rp.file);
  }
  return { files, report };
}

// Escribe el .mrpack en `outFile`. modpackDir = carpeta con config.json y overrides/.
async function buildMrpack({ modpackDir, info, outFile, versionSuffix = '', onStatus, signal }) {
  const cfg = JSON.parse(await fsp.readFile(path.join(modpackDir, 'config.json'), 'utf8'));
  const { files, report } = await resolveFiles(cfg, onStatus, signal);
  const index = {
    formatVersion: 1,
    game: 'minecraft',
    versionId: cfg.version + versionSuffix,
    name: cfg.name,
    summary: cfg.summary,
    ...(cfg.optionsReset ? { optionsReset: String(cfg.optionsReset) } : {}),
    files,
    dependencies: cfg.loader === 'neoforge'
      ? { minecraft: cfg.minecraft, neoforge: cfg.neoforgeVersion }
      : { minecraft: cfg.minecraft, 'fabric-loader': cfg.fabricLoader },
  };
  const zip = new AdmZip();
  zip.addFile('modrinth.index.json', Buffer.from(JSON.stringify(index, null, 2)));
  zip.addFile('bejota.json', Buffer.from(JSON.stringify({ ...(info || {}), packVersion: cfg.version }, null, 2)));
  const overrides = path.join(modpackDir, 'overrides');
  if (fs.existsSync(overrides)) zip.addLocalFolder(overrides, 'overrides');
  await fsp.mkdir(path.dirname(outFile), { recursive: true });
  zip.writeZip(outFile);
  return { cfg, report };
}

// Arma en `outDir` la receta del modo construcción a partir de la del pack (config.json → «construccion»):
// solo los mods de decoración/construcción + extras (WorldEdit), los localMods elegidos y los overrides
// menos lo que no hace falta (FancyMenu, Drippy, jars propios del pack).
async function derivarConstruccion(modpackDir, outDir) {
  const cfg = JSON.parse(await fsp.readFile(path.join(modpackDir, 'config.json'), 'utf8'));
  const c = cfg.construccion;
  if (!c) throw new Error('Este pack no tiene modo construcción');
  const locales = new Set(c.localMods || []);
  const nuevo = {
    ...cfg,
    name: `${cfg.name} (construcción)`,
    version: `${cfg.version}-construccion`,
    mods: [...new Set([...(c.mods || []), ...(c.extraMods || [])])],
    localMods: (cfg.localMods || []).filter(m => locales.has(m.file)),
    datapacks: [],
  };
  delete nuevo.construccion;
  delete nuevo.optionsReset;
  await fsp.rm(outDir, { recursive: true, force: true });
  await fsp.mkdir(outDir, { recursive: true });
  await fsp.writeFile(path.join(outDir, 'config.json'), JSON.stringify(nuevo, null, 2));
  const info = path.join(modpackDir, 'launcher-info.json');
  if (fs.existsSync(info)) await fsp.copyFile(info, path.join(outDir, 'launcher-info.json'));
  const fuera = (c.sinOverrides || []).map(x => x.replace(/\\/g, '/'));
  const src = path.join(modpackDir, 'overrides');
  const copiar = async (rel) => {
    const full = path.join(src, rel);
    for (const name of await fsp.readdir(full)) {
      const r = rel ? `${rel}/${name}` : name;
      const st = await fsp.stat(path.join(src, r));
      if (fuera.some(f => (st.isDirectory() ? r + '/' : r).startsWith(f) || r === f.replace(/\/$/, ''))) continue;
      if (st.isDirectory()) await copiar(r);
      else {
        const dest = path.join(outDir, 'overrides', r);
        await fsp.mkdir(path.dirname(dest), { recursive: true });
        await fsp.copyFile(path.join(src, r), dest);
      }
    }
  };
  if (fs.existsSync(src)) await copiar('');
  return nuevo;
}

// Arma en `outDir` la receta de la prueba del Pincel: el mismo Minecraft y NeoForge del pack, pero
// solo con los jars que lista config.json → «probarPincel».archivos (rutas dentro del modpack) y las
// opciones del juego (idioma). Nada más del pack, para probar el mod aparte.
async function derivarPincel(modpackDir, outDir) {
  const cfg = JSON.parse(await fsp.readFile(path.join(modpackDir, 'config.json'), 'utf8'));
  const c = cfg.probarPincel;
  if (!c || !(c.archivos || []).length) throw new Error('Este pack todavía no trae el mod Pincel para probar');
  await fsp.rm(outDir, { recursive: true, force: true });
  await fsp.mkdir(path.join(outDir, 'overrides', 'mods'), { recursive: true });
  const h = crypto.createHash('sha1');
  for (const rel of c.archivos) {
    const src = path.resolve(modpackDir, rel);
    if (!src.startsWith(path.resolve(modpackDir) + path.sep)) continue; // nada fuera del modpack
    const buf = await fsp.readFile(src);
    h.update(buf);
    await fsp.writeFile(path.join(outDir, 'overrides', 'mods', path.basename(rel)), buf);
  }
  const opciones = path.join(modpackDir, 'overrides', 'options.txt');
  if (fs.existsSync(opciones)) await fsp.copyFile(opciones, path.join(outDir, 'overrides', 'options.txt'));
  const nuevo = {
    name: `${cfg.name} (prueba del Pincel)`,
    // la versión cambia con el jar: así el launcher copia el mod nuevo cada vez que se actualiza
    version: `${cfg.version}-pincel-${h.digest('hex').slice(0, 8)}`,
    summary: 'Minecraft solo con el mod Pincel Medieval, para probarlo aparte',
    minecraft: cfg.minecraft,
    loader: cfg.loader,
    neoforgeVersion: cfg.neoforgeVersion,
    fabricLoader: cfg.fabricLoader,
    mods: [],
    localMods: [],
    datapacks: [],
    resourcepacks: [],
  };
  await fsp.writeFile(path.join(outDir, 'config.json'), JSON.stringify(nuevo, null, 2));
  const info = path.join(modpackDir, 'launcher-info.json');
  if (fs.existsSync(info)) await fsp.copyFile(info, path.join(outDir, 'launcher-info.json'));
  return nuevo;
}

function reportMarkdown(cfg, report) {
  return [
    `# ${cfg.name} ${cfg.version} — Minecraft ${cfg.minecraft} (${cfg.loader === 'neoforge' ? 'NeoForge ' + cfg.neoforgeVersion : 'Fabric ' + cfg.fabricLoader})`,
    '', `## Mods (${report.mods.length})`, ...report.mods.map(m => `- ${m}`),
    '', `## Datapacks (${report.datapacks.length})`, ...report.datapacks.map(m => `- ${m}`),
    '', '## Texture packs', ...report.resourcepacks.map(m => `- ${m}`),
    ...(report.missing.length ? ['', '## ⚠️ No se encontraron', ...report.missing.map(m => `- ${m}`)] : []),
  ].join('\n');
}

module.exports = { buildMrpack, resolveFiles, reportMarkdown, derivarConstruccion, derivarPincel };
