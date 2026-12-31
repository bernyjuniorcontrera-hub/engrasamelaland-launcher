'use strict';
// Solo para la prueba en la nube: arma el pack, lo instala con el mismo código del launcher y abre el juego.
// Uso: node scripts/abrir-juego-prueba.js instalar|abrir
const path = require('path');
const fs = require('fs');
const { spawn } = require('child_process');
const { Installer } = require('../src/installer');
const { buildMrpack } = require('../src/packbuilder');
const auth = require('../src/auth');
const ROOT = '/tmp/juego';
const MR = path.join(ROOT, 'prueba.mrpack');
(async () => {
  if (process.argv[2] === 'instalar') {
    const r = await buildMrpack({ modpackDir: path.join(__dirname, '../modpack'), info: {}, outFile: MR, onStatus: () => {} });
    fs.mkdirSync('/tmp/l', { recursive: true });
    fs.writeFileSync('/tmp/l/versiones.json', JSON.stringify(r.report, null, 1));
    if (r.report.missing.length) console.log('FALTAN', r.report.missing);
  }
  const inst = new Installer(ROOT, () => {});
  const mr = Installer.readMrpack(MR);
  const pack = { name: mr.index.name, packVersion: mr.index.versionId, minecraft: mr.minecraft, loader: { type: mr.loaderType, version: mr.loader } };
  const ctx = await inst.install(pack, mr);
  console.log('mods instalados:', fs.readdirSync(path.join(ROOT, 'game/mods')).length);
  if (process.argv[2] !== 'abrir') return;
  const args = inst.buildArgs(ctx, auth.login('Prueba'), { ramGb: 6, width: 1920, height: 1080 }, pack);
  spawn(ctx.java, process.env.MENU ? args : [...args, '--quickPlayMultiplayer', '127.0.0.1:25565'], { cwd: inst.dirs.game, stdio: 'inherit' }).on('exit', c => { console.log('salida', c); process.exit(0); });
})().catch(e => { console.error(e); process.exit(1); });
