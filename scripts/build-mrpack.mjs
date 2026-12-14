// Arma dist/Engrasamelaland.mrpack desde modpack/config.json usando la API de Modrinth.
// Uso: node scripts/build-mrpack.mjs   (lo corre GitHub Actions en cada cambio del pack)
import fs from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { buildMrpack, reportMarkdown } = require('../src/packbuilder.js');
const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const info = JSON.parse(await fs.readFile(path.join(ROOT, 'launcher-info.json'), 'utf8'));
const cfg0 = JSON.parse(await fs.readFile(path.join(ROOT, 'modpack', 'config.json'), 'utf8'));

const { cfg, report } = await buildMrpack({
  modpackDir: path.join(ROOT, 'modpack'),
  info,
  outFile: path.join(ROOT, 'dist', `${cfg0.name}.mrpack`),
  versionSuffix: process.env.GITHUB_RUN_NUMBER ? `.${process.env.GITHUB_RUN_NUMBER}` : '',
});
const md = reportMarkdown(cfg, report);
await fs.writeFile(path.join(ROOT, 'dist', 'CONTENIDO.md'), md);
console.log(md);
if (report.missing.length && process.env.STRICT === '1') process.exit(1);
