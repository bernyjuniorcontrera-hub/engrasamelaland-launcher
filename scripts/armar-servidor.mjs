// Arma el paquete del server (mods + config + datapacks) desde lo publicado en GitHub.
// Uso: node armar-servidor.mjs <carpeta del repo en la rama fuente> <carpeta de salida>
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';

const [src, out] = process.argv.slice(2);
const pack = JSON.parse(fs.readFileSync(path.join(src, 'modpack/config.json'), 'utf8'));
const server = JSON.parse(fs.readFileSync(path.join(src, 'server/mods-servidor.json'), 'utf8'));
const API = 'https://api.modrinth.com/v2';
const UA = { 'User-Agent': 'engrasamelaland-launcher/servidor (github actions)' };
const q = l => `?loaders=${encodeURIComponent(JSON.stringify([l]))}&game_versions=${encodeURIComponent(JSON.stringify([pack.minecraft]))}`;

async function api(p) {
  for (let i = 0; i < 6; i++) {
    const r = await fetch(API + p, { headers: UA });
    if (r.status === 429) { await new Promise(s => setTimeout(s, 3000 * (i + 1))); continue; }
    if (r.status === 404) return null;
    if (!r.ok) throw new Error(`Modrinth ${r.status} en ${p}`);
    return r.json();
  }
  throw new Error('Modrinth no responde');
}
async function bajar(url, destino, sha1) {
  for (let i = 0; i < 4; i++) {
    const r = await fetch(url, { headers: UA, redirect: 'follow' });
    if (r.ok) {
      const buf = Buffer.from(await r.arrayBuffer());
      const h = crypto.createHash('sha1').update(buf).digest('hex');
      if (sha1 && h !== sha1) throw new Error(`SHA-1 distinto en ${url}`);
      fs.writeFileSync(destino, buf); return;
    }
    await new Promise(s => setTimeout(s, 2000 * (i + 1)));
  }
  throw new Error(`No se pudo bajar ${url}`);
}

const modsDir = path.join(out, 'mods');
fs.mkdirSync(modsDir, { recursive: true });
const lista = [], faltan = [], saltados = [];

// 1) Jars propios/modificados del pack (overrides/mods), menos los que son solo de cliente.
const SOLO_CLIENTE_JAR = /^(OverflowingBars|drippyloadingscreen|engrasxpcolor)/i;
const SLUG_DE_JAR = { puzzleslib: 'puzzles-lib', treasure2: 'treasure2', gottschcore: 'gottschcore', engrasacoins: 'engrasacoins' };
const slugsYaPuestos = new Set();
for (const f of fs.readdirSync(path.join(src, 'modpack/overrides/mods'))) {
  if (SOLO_CLIENTE_JAR.test(f)) { saltados.push(`${f} (solo cliente)`); continue; }
  fs.copyFileSync(path.join(src, 'modpack/overrides/mods', f), path.join(modsDir, f));
  const base = f.split(/[-_]/)[0].toLowerCase();
  if (SLUG_DE_JAR[base]) slugsYaPuestos.add(SLUG_DE_JAR[base]);
  lista.push(`${f} (del pack)`);
}

// 2) Mods que no estan en Modrinth (CurseForge/GitHub), igual que el launcher.
const idsLocales = new Set(), titulosLocales = new Set();
for (const lm of pack.localMods || []) {
  await bajar(lm.url, path.join(modsDir, lm.file), lm.sha1);
  const id = (lm.url || '').match(/cdn\.modrinth\.com\/data\/([^/]+)\//)?.[1];
  if (id) idsLocales.add(id);
  titulosLocales.add((lm.title || '').toLowerCase());
  lista.push(`${lm.file} (local)`);
}

// 3) Mods de Modrinth de la lista del server + sus dependencias obligatorias.
const soloCliente = new Set(server.soloCliente || []);
const skip = new Set(pack.skipMods || []);
const vistos = new Set();
const cola = server.mods.map(s => ({ id: s, dep: false }));
while (cola.length) {
  const { id, dep } = cola.shift();
  if (vistos.has(id)) continue;
  const p = await api(`/project/${id}`);
  if (!p) { faltan.push(`${id} (no existe en Modrinth)`); vistos.add(id); continue; }
  vistos.add(id); vistos.add(p.id); vistos.add(p.slug);
  if (slugsYaPuestos.has(p.slug) || idsLocales.has(p.id) || titulosLocales.has(p.title.toLowerCase())) continue;
  if (skip.has(p.slug) || soloCliente.has(p.slug)) { saltados.push(`${p.title} (solo cliente o puente)`); continue; }
  if (dep && p.server_side === 'unsupported') { saltados.push(`${p.title} (dependencia solo de cliente)`); continue; }
  const pin = (pack.modPins || {})[p.slug];
  const neo = await api(`/project/${p.id}/version${q('neoforge')}`) || [];
  let v = (pin && neo.find(x => x.version_number === pin)) || neo.find(x => x.version_type === 'release') || neo[0];
  let conector = false;
  if (!v) {
    const fab = await api(`/project/${p.id}/version${q('fabric')}`) || [];
    v = (pin && fab.find(x => x.version_number === pin)) || fab.find(x => x.version_type === 'release') || fab[0];
    conector = !!v;
  }
  if (!v) { faltan.push(`${p.title} (sin version ${pack.minecraft})`); continue; }
  const f = v.files.find(x => x.primary) || v.files[0];
  await bajar(f.url, path.join(modsDir, f.filename), f.hashes.sha1);
  lista.push(`${p.title} ${v.version_number}${dep ? ' (dependencia)' : ''}${conector ? ' (via Connector)' : ''}`);
  for (const d of v.dependencies) if (d.dependency_type === 'required' && d.project_id && !vistos.has(d.project_id)) cola.push({ id: d.project_id, dep: true });
}

// 4) Config del server y datapacks del mundo.
// Primero la config del pack (la misma que tienen los jugadores; p. ej. Dramatic Doors sin puertas con agua),
// luego encima la propia del server (TAB, Styled Chat).
fs.cpSync(path.join(src, 'modpack/overrides/config'), path.join(out, 'config'), { recursive: true });
fs.cpSync(path.join(src, 'server/config'), path.join(out, 'config'), { recursive: true });
const dp = path.join(out, 'world/datapacks');
fs.mkdirSync(dp, { recursive: true });
fs.cpSync(path.join(src, 'server/datapacks'), dp, { recursive: true });
for (const slug of pack.datapacks || []) {
  const p = await api(`/project/${slug}`);
  const vs = p && await api(`/project/${p.id}/version${q('datapack')}`);
  const v = vs && (vs.find(x => x.version_type === 'release') || vs[0]);
  if (!v) { faltan.push(`datapack ${slug}`); continue; }
  const cand = v.files.filter(x => !/resource/i.test(x.filename) && !String(x.file_type || '').includes('resource-pack'));
  const f = cand.find(x => /dp|data/i.test(x.filename)) || cand.find(x => x.primary) || cand[0];
  await bajar(f.url, path.join(dp, f.filename), f.hashes.sha1);
  lista.push(`datapack ${f.filename}`);
}

fs.writeFileSync(path.join(out, 'MODS-DEL-PAQUETE.txt'),
  `Paquete del server Engrasamelaland (modpack ${pack.version}, NeoForge ${pack.neoforgeVersion})\n\n` +
  `${fs.readdirSync(modsDir).length} jars en mods/\n\n` + lista.join('\n') +
  `\n\nNo van en el server:\n` + saltados.join('\n') + (faltan.length ? `\n\nFALTAN:\n${faltan.join('\n')}` : '') + '\n');
console.log(lista.length, 'cosas;', fs.readdirSync(modsDir).length, 'jars');
for (const s of saltados) console.log('saltado:', s);
if (faltan.length) { for (const f of faltan) console.log('::error::Falta ' + f); process.exit(1); }
