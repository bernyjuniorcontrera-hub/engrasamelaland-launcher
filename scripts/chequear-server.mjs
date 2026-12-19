// Compara los mods del modpack (modpack/config.json) con los del server (server/mods-servidor.json)
// usando lo que Modrinth dice de cada mod:
//  - server_side "required" y no está en el server  -> ERROR (el mod no funcionaría / no se podría entrar)
//  - client_side "required" en el server y no está en el modpack -> ERROR (los jugadores no podrían entrar)
// Un slug que Modrinth no conoce solo da un aviso.
import fs from 'node:fs';

const pack = JSON.parse(fs.readFileSync('modpack/config.json', 'utf8'));
const server = JSON.parse(fs.readFileSync('server/mods-servidor.json', 'utf8'));
const UA = { 'User-Agent': 'engrasamelaland-launcher/chequeo (github actions)' };

async function proyectos(slugs) {
  const out = new Map();
  for (let i = 0; i < slugs.length; i += 80) {
    const lote = slugs.slice(i, i + 80);
    const r = await fetch('https://api.modrinth.com/v2/projects?ids=' + encodeURIComponent(JSON.stringify(lote)), { headers: UA });
    if (!r.ok) throw new Error('Modrinth respondió ' + r.status);
    for (const p of await r.json()) out.set(p.slug, p);
  }
  return out;
}

const packSlugs = [...new Set(pack.mods)];
const serverSlugs = [...new Set(server.mods)];
const info = await proyectos([...new Set([...packSlugs, ...serverSlugs])]);
const idDe = slug => { const p = info.get(slug) || [...info.values()].find(x => x.id === slug); return p ? p.id : null; };
const packIds = new Set(packSlugs.map(idDe).filter(Boolean));
// Los mods locales (CurseForge/GitHub) también van en el pack aunque no estén
// en la lista de slugs: se reconocen por el id de Modrinth en su URL o por el título.
for (const lm of pack.localMods || []) {
  const byId = (lm.url || '').match(/cdn\.modrinth\.com\/data\/([^/]+)\//)?.[1];
  const p = (byId && [...info.values()].find(x => x.id === byId)) || [...info.values()].find(x => x.title === lm.title);
  if (p) packIds.add(p.id);
}
// Los jars que van dentro de modpack/overrides/mods (p. ej. Treasure2 modificado) también están en el pack:
// se reconocen porque el nombre del archivo empieza por el slug del mod.
const enOverrides = fs.existsSync('modpack/overrides/mods')
  ? fs.readdirSync('modpack/overrides/mods').map(f => f.toLowerCase()) : [];
for (const slug of serverSlugs) {
  if (enOverrides.some(f => f.startsWith(slug.toLowerCase() + '-'))) { const id = idDe(slug); if (id) packIds.add(id); }
}
const serverIds = new Set(serverSlugs.map(idDe).filter(Boolean));

const errores = [], avisos = [];
for (const slug of [...packSlugs, ...serverSlugs]) if (!idDe(slug)) avisos.push(`«${slug}» no existe en Modrinth (revisa el nombre).`);

const soloCliente = new Set(server.soloCliente || []);
for (const slug of packSlugs) {
  const p = info.get(slug); if (!p || soloCliente.has(slug)) continue;
  if (p.server_side === 'required' && !serverIds.has(p.id))
    errores.push(`«${p.title}» (${slug}) está en el modpack y es obligatorio en el server, pero no está en el server.`);
}
for (const slug of serverSlugs) {
  const p = info.get(slug); if (!p) continue;
  if (p.client_side === 'required' && !packIds.has(p.id))
    errores.push(`«${p.title}» (${slug}) está en el server y los jugadores también lo necesitan, pero no está en el modpack.`);
}

for (const a of avisos) console.log('::warning::' + a);
for (const e of errores) console.log('::error::' + e);
console.log(`Revisados ${packSlugs.length} mods del modpack y ${serverSlugs.length} del server: ${errores.length} problema(s), ${avisos.length} aviso(s).`);
if (errores.length) process.exit(1);
