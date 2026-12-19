'use strict';
// Pruebas sin internet de las partes que no descargan nada.
const assert = require('assert');
const os = require('os');
const path = require('path');
const fs = require('fs');
const AdmZip = require('adm-zip');
const { Installer, ruleAllows, mavenPath } = require('../src/installer');
const { writeServersDat, ensureServerEntry, _test: sdatTest } = require('../src/serversdat');

(async () => {
  const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'bejota-'));

  // mavenPath
  assert.strictEqual(mavenPath('net.fabricmc:fabric-loader:0.20.1'), 'net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar');
  assert.strictEqual(mavenPath('org.lwjgl:lwjgl:3.3.3:natives-windows'), 'org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3-natives-windows.jar');

  // reglas
  const osName = process.platform === 'win32' ? 'windows' : process.platform === 'darwin' ? 'osx' : 'linux';
  assert.strictEqual(ruleAllows([{ action: 'allow', os: { name: osName } }]), true);
  assert.strictEqual(ruleAllows([{ action: 'allow', os: { name: 'nada' } }]), false);
  assert.strictEqual(ruleAllows([{ action: 'allow', features: { is_demo_user: true } }]), false);

  // .mrpack de prueba
  const mr = path.join(tmp, 'test.mrpack');
  const z = new AdmZip();
  z.addFile('modrinth.index.json', Buffer.from(JSON.stringify({
    formatVersion: 1, game: 'minecraft', versionId: '1.0.0', name: 'BejotaMC',
    files: [{ path: 'mods/a.jar', hashes: { sha1: 'x', sha512: 'y' }, downloads: ['https://cdn.modrinth.com/a.jar'], fileSize: 1 }],
    dependencies: { minecraft: '26.3', 'fabric-loader': '0.20.1' },
  })));
  z.addFile('overrides/config/x.txt', Buffer.from('hola'));
  z.writeZip(mr);
  const read = Installer.readMrpack(mr);
  assert.strictEqual(read.minecraft, '26.3');
  assert.strictEqual(read.loader, '0.20.1');

  const inst = new Installer(path.join(tmp, 'root'));
  assert.throws(() => inst.safeJoin('../../evil.txt'), /no permitida/);
  assert.ok(inst.safeJoin('mods/a.jar').endsWith(path.join('game', 'mods', 'a.jar')));

  // modo construcción: carpeta de juego y de estado aparte
  const instC = new Installer(path.join(tmp, 'root'), null, { gameDir: 'construccion', stateDir: path.join(tmp, 'root', 'construccion-estado') });
  assert.ok(instC.safeJoin('mods/a.jar').endsWith(path.join('construccion', 'mods', 'a.jar')));
  assert.strictEqual(instC.stateDir, path.join(tmp, 'root', 'construccion-estado'));

  // librerías + argumentos
  const vanilla = {
    id: '26.3', mainClass: 'net.minecraft.client.main.Main', assetIndex: { id: '34' },
    libraries: [
      { name: 'org.ow2.asm:asm:9.0', downloads: { artifact: { path: 'org/ow2/asm/asm/9.0/asm-9.0.jar', url: 'u', sha1: 's', size: 1 } } },
      { name: `org.lwjgl:lwjgl:3.3.3:natives-${osName === 'osx' ? 'macos' : osName}`, rules: [{ action: 'allow', os: { name: osName } }], downloads: { artifact: { path: 'n.jar', url: 'u', sha1: 's', size: 1 } } },
      { name: 'org.lwjgl:lwjgl:3.3.3:natives-otro', rules: [{ action: 'allow', os: { name: 'nada' } }], downloads: { artifact: { path: 'x.jar', url: 'u', sha1: 's', size: 1 } } },
    ],
    arguments: {
      game: ['--username', '${auth_player_name}', '--uuid', '${auth_uuid}', '--accessToken', '${auth_access_token}', '--assetIndex', '${assets_index_name}',
        { rules: [{ action: 'allow', features: { is_demo_user: true } }], value: '--demo' },
        { rules: [{ action: 'allow', features: { is_quick_play_multiplayer: true } }], value: ['--quickPlayMultiplayer', '${quickPlayMultiplayer}'] }],
      jvm: ['-cp', '${classpath}', { rules: [{ action: 'allow', os: { name: osName } }], value: ['-Dos=ok'] }],
    },
  };
  const fabric = { mainClass: 'net.fabricmc.loader.impl.launch.knot.KnotClient', libraries: [{ name: 'org.ow2.asm:asm:9.8', url: 'https://maven.fabricmc.net/' }], arguments: { jvm: ['-DFabricMcEmu= net.minecraft.client.main.Main '] } };
  const libs = inst.resolveLibraries(vanilla, fabric);
  assert.strictEqual(libs.filter(l => l.name.startsWith('org.ow2.asm:asm')).length, 1, 'ASM duplicado');
  assert.ok(libs.find(l => l.name === 'org.ow2.asm:asm:9.8'), 'Fabric debe ganar en ASM');
  assert.ok(!libs.find(l => l.name.endsWith('natives-otro')), 'nativos de otro sistema');

  const args = inst.buildArgs({ vanilla, fabric, clientJar: 'client.jar', libs, authlib: 'authlib.jar' },
    { name: 'Pepe', uuid: 'u-u', accessToken: 'tok' }, { ramGb: 6, autoJoin: true },
    { name: 'BejotaMC', minecraft: '26.3', loader: { version: '0.20.1' }, server: { address: 'BejotaMC.aternos.me' } });
  assert.ok(args.includes('-Xmx6G'));
  assert.ok(!args.some(a => a.includes('authlib')));
  assert.ok(args.includes('Pepe') && args.includes('tok') && args.includes('34'));
  assert.ok(!args.includes('--demo'));
  assert.ok(args.includes('-Dos=ok'));
  assert.strictEqual(args[args.indexOf('-Dos=ok') + 1], '-DFabricMcEmu= net.minecraft.client.main.Main ');
  assert.ok(args.includes('net.fabricmc.loader.impl.launch.knot.KnotClient'));
  assert.ok(args.indexOf('net.fabricmc.loader.impl.launch.knot.KnotClient') < args.indexOf('--username'), 'mainClass antes que args del juego');
  assert.ok(!args.includes('--quickPlayMultiplayer'), 'sin auto-entrada aunque settings.autoJoin venga en true');
  const cp = args[args.indexOf('-cp') + 1];
  assert.ok(cp.endsWith('client.jar') && !cp.includes('${'));

  // servers.dat: el NBT tiene que empezar con un compound sin nombre
  const dat = path.join(tmp, 'servers.dat');
  await writeServersDat(dat, 'BejotaMC', 'BejotaMC.aternos.me');
  const buf = fs.readFileSync(dat);
  assert.strictEqual(buf[0], 10);
  assert.ok(buf.includes(Buffer.from('BejotaMC.aternos.me')));

  // ensureServerEntry: actualiza la IP de nuestra entrada sin tocar las demás
  const sdat2 = path.join(tmp, 'servers2.dat');
  const root0 = {
    type: 10, name: '',
    value: [['servers', {
      type: 9,
      value: {
        elemType: 10,
        items: [
          sdatTest.serverEntryNode('Engrasamelaland', 'Engrasamelaland.aternos.me'),
          sdatTest.serverEntryNode('OtroServer', '1.2.3.4:25565'),
        ],
      },
    }]],
  };
  fs.writeFileSync(sdat2, sdatTest.encodeRoot(root0));
  await ensureServerEntry(sdat2, 'Engrasamelaland', '187.4.216.112:25565');
  const list1 = sdatTest.serversList(sdatTest.parseRoot(fs.readFileSync(sdat2))).value.items;
  assert.strictEqual(list1.length, 2);
  const byName = (n) => list1.map(e => sdatTest.compoundGet(e, n).value);
  assert.deepStrictEqual(byName('name'), ['Engrasamelaland', 'OtroServer']);
  assert.deepStrictEqual(byName('ip'), ['187.4.216.112:25565', '1.2.3.4:25565']);
  // si la entrada no está, se agrega al final; si el archivo no existe, se crea
  await ensureServerEntry(sdat2, 'NuevoServer', '9.9.9.9:25565');
  const list2 = sdatTest.serversList(sdatTest.parseRoot(fs.readFileSync(sdat2))).value.items;
  assert.strictEqual(list2.length, 3);
  assert.strictEqual(sdatTest.compoundGet(list2[2], 'ip').value, '9.9.9.9:25565');
  const fresh = path.join(tmp, 'servers3.dat');
  await ensureServerEntry(fresh, 'Engrasamelaland', '187.4.216.112:25565');
  assert.ok(fs.readFileSync(fresh).includes(Buffer.from('187.4.216.112:25565')));

  // cuentas offline: mismo UUID que calcula Minecraft
  const auth = require('../src/auth');
  assert.strictEqual(auth.offlineUuid('Notch'), 'b50ad385-829d-3141-a216-7e7d7539ba7f');
  assert.throws(() => auth.login('a'), /3 a 16/);
  assert.throws(() => auth.login('con espacio'), /3 a 16/);
  assert.strictEqual(auth.login('Pepe_RD').name, 'Pepe_RD');

  const raiz = path.resolve(__dirname, '..');
  const layout = (rel) => fs.readFileSync(path.join(raiz, rel), 'utf8');

  // Server (Hostinger): TAB + Styled Chat con la estética del evento.
  const sc = JSON.parse(layout('server/config/styledchat/config.json'));
  assert.strictEqual(sc.CONFIG_VERSION_DONT_TOUCH_THIS, 3, 'StyledChat: versión de config');
  for (const k of ['chat', 'joined_the_game', 'joined_for_first_time', 'left_game']) {
    assert.ok(typeof sc.default.message_formats[k] === 'string' && sc.default.message_formats[k].length > 0, 'StyledChat: falta ' + k);
  }
  assert.ok(sc.default.message_formats.chat.includes('>RD<'), 'StyledChat: el chat debe llevar la marca RD');
  const tabCfg = layout('server/config/tab/config.yml');
  const tabAnim = layout('server/config/tab/animations.yml');
  assert.ok(tabCfg.includes('designs:') && tabCfg.includes('default:'), 'TAB: falta el diseño default');
  assert.ok(/^saludo:/m.test(tabAnim), 'TAB: la animación saludo debe estar definida');
  // TAB estilo Dedsafio: logo (glifo  del resourcepack) en la cabecera y barras de ping visibles.
  assert.ok(tabCfg.includes('\\ue000'), 'TAB: la cabecera debe llevar el logo (\\ue000)');
  assert.ok(/^playerlist-objective:\s*\n\s+enabled: false/m.test(tabCfg), 'TAB: playerlist-objective apagado para ver las barras de ping');
  const fuente = new AdmZip(path.join(raiz, 'modpack/overrides/resourcepacks/Engrasamelaland-botones.zip'));
  const fuenteDefault = JSON.parse(fuente.readAsText('assets/minecraft/font/default.json'));
  assert.ok(fuenteDefault.providers.some(p => (p.chars || []).join('').includes('')), 'resourcepack: falta el glifo del logo del TAB');
  assert.ok(fuente.getEntry('assets/engrasamelaland/textures/font/tab_logo.png'), 'resourcepack: falta tab_logo.png');

  // Teclas para teclado 60%: el pack no usa teclas que un 60% no tiene,
  // y el launcher las aplica una vez sin borrar las teclas que el pack no trae.
  const { mergeKeybinds, keybindsId } = require('../src/installer');
  const optsPack = layout('modpack/overrides/options.txt');
  const sin60 = /^key_[^:]+:key\.keyboard\.(keypad\.|up$|down$|left$|right$|page\.|delete|insert|home|end|f(5|6|7|9|12)$)/m;
  assert.ok(!sin60.test(optsPack), 'options.txt del pack: hay teclas que un teclado 60% no tiene');
  assert.ok(optsPack.includes('key_key.togglePerspective:key.keyboard.p'), 'la cámara (F5) debe ir en P');
  const mezcla = mergeKeybinds('version:1\nkey_key.jump:key.keyboard.space\nkey_key.otra:key.keyboard.z\n', 'key_key.jump:key.keyboard.j\nkey_key.nueva:key.keyboard.h\n');
  assert.ok(mezcla.includes('key_key.jump:key.keyboard.j') && mezcla.includes('key_key.otra:key.keyboard.z') && mezcla.includes('key_key.nueva:key.keyboard.h'), 'mergeKeybinds');
  assert.ok(keybindsId(optsPack) && keybindsId(optsPack) === keybindsId(optsPack + '\nfov:0'), 'keybindsId solo depende de las teclas');
  {
    const cfgPack = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'modpack', 'config.json'), 'utf8'));
    assert.ok(cfgPack.optionsReset, 'el pack pide reiniciar opciones una vez');
    assert.ok(/^renderDistance:16$/m.test(optsPack) && /^lang:es_mx$/m.test(optsPack), 'opciones predeterminadas de Berny');
    assert.ok(!/gamma_creatures/.test(optsPack), 'sin teclas de Gamma Creatures');
    const inst = fs.readFileSync(path.join(__dirname, '..', 'src', 'installer.js'), 'utf8');
    assert.ok(inst.includes('opciones-aplicadas.txt') && inst.includes('index.optionsReset'), 'installer aplica optionsReset');
    assert.ok(fs.readFileSync(path.join(__dirname, '..', 'src', 'packbuilder.js'), 'utf8').includes('optionsReset'), 'packbuilder pasa optionsReset');
  }

  // FancyMenu + Drippy: layouts, assets referenciados, Jugar al server y pantallas registradas.
  const info = JSON.parse(layout('launcher-info.json'));
  const fm = 'modpack/overrides/config/fancymenu/';
  for (const f of fs.readdirSync(path.join(raiz, fm, 'customization'))) {
    const t = layout(fm + 'customization/' + f);
    const ids = [...t.matchAll(/instance_identifier = (.+)/g)].map(m => m[1].trim());
    assert.strictEqual(new Set(ids).size, ids.length, f + ': instance_identifier duplicado');
    for (const a of new Set([...t.matchAll(/\[source:local\]([^\s}]+)/g)].map(m => m[1]))) {
      assert.ok(fs.existsSync(path.join(raiz, 'modpack/overrides', a)), f + ': falta el asset ' + a);
    }
  }
  const tituloFm = layout(fm + 'customization/engrasamelaland_titulo.txt');
  assert.ok(tituloFm.includes(`[action_type:joinserver] = ${info.server.address}`), 'Jugar debe entrar a ' + info.server.address);
  const pausaFm = layout(fm + 'customization/engrasamelaland_pausa.txt');
  assert.ok(pausaFm.includes('[action_type:disconnect_server_or_world] = title_screen'), 'Desconectar debe volver al título');
  const menusFm = layout(fm + 'customizablemenus.txt');
  for (const c of ['class_442', 'class_433', 'class_412', 'class_434', 'class_3928', 'DrippyOverlayScreen']) {
    assert.ok(menusFm.includes(c), 'customizablemenus.txt: falta ' + c);
  }
  const drippyOpts = layout('modpack/overrides/config/drippyloadingscreen/options.txt');
  const logoCarga = /early_loading_logo_texture_path = '([^']+)'/.exec(drippyOpts)[1];
  assert.ok(fs.existsSync(path.join(raiz, 'modpack/overrides', logoCarga)), 'Drippy: falta el logo de carga ' + logoCarga);
  assert.ok(layout('modpack/overrides/config/fml.toml').includes('earlyWindowProvider = "drippy_early_window"'), 'fml.toml: falta el cargador de Drippy');

  // Cancelación de descargas: con la señal abortada no se baja nada ni se ejecutan tareas.
  const { download, runPool } = require('../src/net');
  const ac = new AbortController(); ac.abort();
  await assert.rejects(download('https://ejemplo.invalid/archivo.jar', path.join(tmp, 'cancelado.jar'), { signal: ac.signal }), /cancelada/i);
  let corrio = false;
  await assert.rejects(runPool([async () => { corrio = true; }], 1, null, ac.signal), /cancelada/i);
  assert.strictEqual(corrio, false, 'runPool no debe ejecutar tareas canceladas');
  const instCancel = new Installer(path.join(tmp, 'raiz-cancel'));
  instCancel.cancel();
  await assert.rejects(instCancel.install({ server: { name: 'x', address: 'x' } }, Installer.readMrpack(mr)), /cancelada/i);

  // Interfaz: botón de cancelar, cambiar nombre sin cerrar sesión y logo nuevo.
  const html = layout('renderer/index.html');
  const appjs = layout('renderer/app.js');
  const mainjs = layout('main.js');
  const preloadjs = layout('preload.js');
  assert.ok(html.includes('id="btn-cancel"'), 'falta el botón de cancelar');
  assert.ok(appjs.includes('cancelPlay') && preloadjs.includes('play:cancel') && mainjs.includes("'play:cancel'"), 'cancelar no está conectado de punta a punta');
  assert.ok(html.includes('id="name-form"') && appjs.includes("$('name-form')"), 'falta cambiar el nombre en la barra lateral');
  assert.ok(html.includes('id="corner-cluster"') && html.includes('id="btn-gear"'), 'falta el cluster de la esquina (cabeza + tuerca)');
  assert.ok(html.includes('id="btn-max"') && mainjs.includes("'win:maximize'"), 'falta el botón maximizar/restaurar');
  assert.ok(html.includes('id="corner-menu"') && html.includes('id="corner-head"'), 'falta el menú desplegable de la esquina');
  assert.ok(fs.existsSync(path.join(raiz, 'build/icon.png')), 'falta el ícono del ejecutable');
  assert.ok(fs.existsSync(path.join(raiz, 'renderer/img/logo-e.png')), 'falta renderer/img/logo-e.png');
  const iconBuf = fs.readFileSync(path.join(raiz, 'build/icon.png'));
  assert.strictEqual(iconBuf.readUInt32BE(16), 512, 'el ícono debe ser 512x512');
  assert.strictEqual(iconBuf.readUInt32BE(20), 512, 'el ícono debe ser 512x512');

  // Logo ancho en el launcher.
  assert.ok(fs.existsSync(path.join(raiz, 'renderer/img/logo.png')), 'falta renderer/img/logo.png (logo de antes)');
  assert.ok(html.includes('img/logo.png'), 'el logo principal del launcher debe ser el wordmark de Engrasamelaland');
  assert.ok(fs.existsSync(path.join(raiz, 'renderer/img/logo-silhouette.png')), 'falta renderer/img/logo-silhouette.png');
  assert.ok(html.includes('img/logo-bejota.png') && fs.existsSync(path.join(raiz, 'renderer/img/logo-bejota.png')), 'falta el logo Bejota Studios arriba');

  // Los assets se descargan verificando el SHA-1 del índice: sin eso, un archivo
  // corrupto del mismo tamaño pasa y rompe el juego (fuente por defecto en negro).
  assert.ok(layout('src/installer.js').includes('sha1: o.hash'), 'installAssets debe verificar el SHA-1 de cada asset');

  // options.txt: se activan los texture packs del pack sin borrar los del jugador
{
  const { mergeResourcePacks } = require('../src/installer');
  const user = 'fov:0.5\nresourcePacks:["vanilla","file/mio.zip"]\nincompatibleResourcePacks:["file/BejotaMC-texturas.zip"]\nlang:es_es\n';
  const out = mergeResourcePacks(user, 'resourcePacks:["vanilla","file/BejotaMC-texturas.zip"]\n');
  assert.ok(out.includes('resourcePacks:["vanilla","file/mio.zip","file/BejotaMC-texturas.zip"]'), out);
  assert.ok(out.includes('incompatibleResourcePacks:[]'), out);
  assert.ok(out.includes('fov:0.5') && out.includes('lang:es_es'));
  assert.strictEqual(mergeResourcePacks(out, 'resourcePacks:["vanilla","file/BejotaMC-texturas.zip"]'), out);
}

console.log('Todas las pruebas pasaron ✔');
})().catch(e => { console.error(e); process.exit(1); });
