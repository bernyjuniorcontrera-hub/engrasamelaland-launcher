'use strict';
// Pruebas sin internet de las partes que no descargan nada.
const assert = require('assert');
const os = require('os');
const path = require('path');
const fs = require('fs');
const AdmZip = require('adm-zip');
const { Installer, ruleAllows, mavenPath } = require('../src/installer');
const { writeServersDat } = require('../src/serversdat');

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

  // cuentas offline: mismo UUID que calcula Minecraft
  const auth = require('../src/auth');
  assert.strictEqual(auth.offlineUuid('Notch'), 'b50ad385-829d-3141-a216-7e7d7539ba7f');
  assert.throws(() => auth.login('a'), /3 a 16/);
  assert.throws(() => auth.login('con espacio'), /3 a 16/);
  assert.strictEqual(auth.login('Pepe_RD').name, 'Pepe_RD');

  // Layouts de FancyMenu/Drippy (modpack): llaves balanceadas, ids únicos,
  // assets referenciados existentes en overrides y botón Jugar al server correcto.
  const raiz = path.resolve(__dirname, '..');
  const layout = (rel) => fs.readFileSync(path.join(raiz, rel), 'utf8');
  const info = JSON.parse(layout('launcher-info.json'));
  for (const [rel, identificador] of [
    ['modpack/overrides/config/fancymenu/customization/engrasamelaland_titulo.txt', 'title_screen'],
    ['modpack/overrides/config/fancymenu/customization/engrasamelaland_carga.txt', 'drippy_loading_overlay'],
  ]) {
    const t = layout(rel);
    assert.strictEqual((t.match(/{/g) || []).length, (t.match(/}/g) || []).length, rel + ': llaves desbalanceadas');
    assert.ok(t.includes(`identifier = ${identificador}`), rel + ': identificador ' + identificador);
    const ids = [...t.matchAll(/instance_identifier = (.+)/g)].map(m => m[1].trim());
    assert.strictEqual(new Set(ids).size, ids.length, rel + ': instance_identifier duplicado');
    for (const a of [...new Set([...t.matchAll(/\[source:local\]([^\s}]+)/g)].map(m => m[1].split('?')[0].split('#')[0]))]) {
      assert.ok(fs.existsSync(path.join(raiz, 'modpack/overrides', a)), rel + ': falta el asset ' + a);
    }
  }
  const titulo = layout('modpack/overrides/config/fancymenu/customization/engrasamelaland_titulo.txt');
  assert.ok(titulo.includes(`[action_type:joinserver] = ${info.server.address}`), 'Jugar debe entrar a ' + info.server.address);
  assert.ok(titulo.includes('background_type = video'), 'el fondo del título debe ser el video (WATERMeDIA)');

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
  assert.ok(tabCfg.includes('%animation:saludo%') && /^saludo:/m.test(tabAnim), 'TAB: la animación saludo debe estar definida');
  assert.ok(tabCfg.includes('187.4.216.112:25565'), 'TAB: debe mostrar la IP del server');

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

  // Pantallas con personalización activada y layouts de entrada al server:
  // sin la clase en customizablemenus.txt, FancyMenu ignora el layout de esa pantalla.
  // El editor de FancyMenu guarda las clases con nombres intermediary
  // (net.minecraft.class_442 = TitleScreen, etc.) en vez de los nombres Mojang:
  // el archivo del pack es el que genera el editor al guardar los layouts.
  const menus = layout('modpack/overrides/config/fancymenu/customizablemenus.txt');
  const registradas = [...menus.matchAll(/^net\.minecraft\.class_\d+ \{/gm)].length;
  assert.ok(registradas >= 20, 'customizablemenus.txt: faltan pantallas registradas (' + registradas + ')');
  assert.ok(menus.includes('de.keksuccino.drippyloadingscreen.customization.DrippyOverlayScreen'), 'customizablemenus.txt debe activar DrippyOverlayScreen');
  assert.ok(menus.includes('net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen'), 'customizablemenus.txt debe activar la pantalla de Sodium');
  for (const [archivo, identificador] of [
    ['engrasamelaland_entrada.txt', 'level_loading_screen'],
    ['engrasamelaland_recibiendo.txt', 'receiving_level_screen'],
    ['engrasamelaland_servidores.txt', 'join_multiplayer_screen'],
    ['engrasamelaland_crearmundo.txt', 'create_world_screen'],
    ['engrasamelaland_elegirmundo.txt', 'select_world_screen'],
    ['engrasamelaland_editarmundo.txt', 'edit_world_screen'],
    ['engrasamelaland_generica.txt', 'generic_dirt_message_screen'],
    ['engrasamelaland_opc_video.txt', 'video_settings_screen'],
    ['engrasamelaland_opc_sodium.txt', 'net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen'],
    ['engrasamelaland_opc_sonido.txt', 'sound_options_screen'],
    ['engrasamelaland_opc_controles.txt', 'controls_screen'],
    ['engrasamelaland_opc_teclas.txt', 'key_binds_screen'],
    ['engrasamelaland_opc_chat.txt', 'chat_options_screen'],
    ['engrasamelaland_opc_accesibilidad.txt', 'accessibility_options_screen'],
    ['engrasamelaland_opc_mouse.txt', 'mouse_settings_screen'],
    ['engrasamelaland_opc_online.txt', 'online_options_screen'],
    ['engrasamelaland_opc_idioma.txt', 'language_select_screen'],
    ['engrasamelaland_opc_skin.txt', 'skin_customization_screen'],
    ['engrasamelaland_opc_packs.txt', 'pack_selection_screen'],
    ['engrasamelaland_desconectado.txt', 'disconnected_screen'],
    ['engrasamelaland_conectar.txt', 'connect_screen'],
    ['engrasamelaland_progreso.txt', 'progress_screen'],
    ['engrasamelaland_opciones.txt', 'options_screen'],
  ]) {
    const t = layout('modpack/overrides/config/fancymenu/customization/' + archivo);
    assert.ok(t.includes(`identifier = ${identificador}`), archivo + ': identificador ' + identificador);
    assert.ok(t.includes('carga.png') || t.includes('fondo.png') || t.includes('fondo-oscura.png') || t.includes('fondo-difuminado.png'), archivo + ': debe usar una imagen custom');
  }
  // Los deep_element necesitan el formato completo (ancla, tamaño, contenedor);
  // con solo is_hidden el constructor los ignora y el widget queda visible.
  assert.ok(titulo.includes('element_loading_requirement_container_identifier'), 'deep_element incompleto en el layout del título');

  // Menú de pausa custom (mismo estilo del título) y logo ancho en el launcher.
  const pausa = layout('modpack/overrides/config/fancymenu/customization/engrasamelaland_pausa.txt');
  assert.ok(pausa.includes('identifier = pause_screen'), 'pausa: identificador pause_screen');
  assert.ok(pausa.includes('titulo.png'), 'pausa: debe llevar el logo ancho de la serie');
  assert.ok(pausa.includes('pause_return_to_game_button'), 'pausa: falta el botón volver al juego');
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
