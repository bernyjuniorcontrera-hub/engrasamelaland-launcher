// Completa sha1/sha512/size de los localMods (mods solo de CurseForge) que no los tengan,
// bajándolos del CDN. Lo corre GitHub Actions antes de armar modpack.zip.
import fs from 'node:fs';
import crypto from 'node:crypto';

const ruta = 'modpack/config.json';
const cfg = JSON.parse(fs.readFileSync(ruta, 'utf8'));
let cambios = 0;
for (const lm of cfg.localMods || []) {
  if (lm.sha1 && lm.sha512 && lm.size) continue;
  const r = await fetch(lm.url, { headers: { 'User-Agent': 'engrasamelaland-launcher/ci' } });
  if (!r.ok) throw new Error(`No se pudo bajar ${lm.file}: HTTP ${r.status} (${lm.url})`);
  const buf = Buffer.from(await r.arrayBuffer());
  lm.sha1 = crypto.createHash('sha1').update(buf).digest('hex');
  lm.sha512 = crypto.createHash('sha512').update(buf).digest('hex');
  lm.size = buf.length;
  console.log(`${lm.file}: ${lm.size} bytes, sha1 ${lm.sha1}`);
  cambios++;
}
if (cambios) fs.writeFileSync(ruta, JSON.stringify(cfg, null, 2) + '\n');
console.log(`localMods completados: ${cambios}`);
