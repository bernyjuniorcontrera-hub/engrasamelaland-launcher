'use strict';
const L = window.launcher;
const $ = id => document.getElementById(id);

let state = null;

function show(view) {
  $('view-login').classList.toggle('hidden', view !== 'login');
  $('view-home').classList.toggle('hidden', view !== 'home');
}

let skinImg = null; // skin elegida (Image) o null

// Cara del jugador: de su skin si eligió una, si no una cara generada con colores patrios.
function drawHead(name, canvas, useSkin = true) {
  const c = canvas || $('head');
  const ctx = c.getContext('2d');
  ctx.setTransform(c.width / 48, 0, 0, c.height / 48, 0, 0);
  ctx.imageSmoothingEnabled = false;
  ctx.clearRect(0, 0, 48, 48);
  if (skinImg && useSkin) {
    ctx.drawImage(skinImg, 8, 8, 8, 8, 0, 0, 48, 48);
    ctx.drawImage(skinImg, 40, 8, 8, 8, 0, 0, 48, 48);
    return;
  }
  let h = 0;
  for (const c of name) h = (h * 31 + c.charCodeAt(0)) >>> 0;
  const skins = ['#c68642', '#8d5524', '#e0ac69', '#f1c27d', '#a0522d'];
  ctx.fillStyle = skins[h % skins.length];
  ctx.fillRect(0, 0, 48, 48);
  ctx.fillStyle = h & 8 ? '#002D62' : '#ffffff';
  ctx.fillRect(0, 0, 48, 12);
  ctx.fillStyle = '#ffffff'; ctx.fillRect(18, 0, 12, 12);
  ctx.fillStyle = '#ffffff'; ctx.fillRect(6, 24, 12, 6); ctx.fillRect(30, 24, 12, 6);
  ctx.fillStyle = '#1b1b1b'; ctx.fillRect(12, 24, 6, 6); ctx.fillRect(30, 24, 6, 6);
  ctx.fillStyle = '#6b3a2a'; ctx.fillRect(18, 36, 12, 6);
}

// Vista de frente del cuerpo completo a partir de la skin (con capa exterior).
function drawBody(img, model) {
  const c = $('skin-canvas');
  const ctx = c.getContext('2d');
  ctx.imageSmoothingEnabled = false;
  ctx.clearRect(0, 0, c.width, c.height);
  if (!img) {
    ctx.fillStyle = 'rgba(255,255,255,.08)';
    ctx.fillRect(40, 0, 80, 80); ctx.fillRect(40, 80, 80, 120); ctx.fillRect(0, 80, 40, 120);
    ctx.fillRect(120, 80, 40, 120); ctx.fillRect(40, 200, 40, 120); ctx.fillRect(80, 200, 40, 120);
    return;
  }
  const S = 10, legacy = img.height === 32, aw = model === 'slim' ? 3 : 4;
  const part = (sx, sy, w, h, dx, dy, flip) => {
    if (flip) {
      ctx.save(); ctx.translate((dx + w) * S, dy * S); ctx.scale(-1, 1);
      ctx.drawImage(img, sx, sy, w, h, 0, 0, w * S, h * S); ctx.restore();
    } else ctx.drawImage(img, sx, sy, w, h, dx * S, dy * S, w * S, h * S);
  };
  part(8, 8, 8, 8, 4, 0); part(20, 20, 8, 12, 4, 8);
  part(44, 20, aw, 12, 4 - aw, 8);                                   // brazo derecho
  legacy ? part(44, 20, aw, 12, 12, 8, true) : part(36, 52, aw, 12, 12, 8); // brazo izquierdo
  part(4, 20, 4, 12, 4, 20);                                          // pierna derecha
  legacy ? part(4, 20, 4, 12, 8, 20, true) : part(20, 52, 4, 12, 8, 20);
  part(40, 8, 8, 8, 4, 0);                                            // sombrero
  if (!legacy) {
    part(20, 36, 8, 12, 4, 8); part(44, 36, aw, 12, 4 - aw, 8); part(52, 52, aw, 12, 12, 8);
    part(4, 36, 4, 12, 4, 20); part(4, 52, 4, 12, 8, 20);
  }
}

function loadImage(url) {
  return new Promise((ok, bad) => { const i = new Image(); i.onload = () => ok(i); i.onerror = bad; i.src = url; });
}

let skinState = null;
async function renderSkin(sk) {
  skinState = sk;
  skinImg = sk ? await loadImage(sk.dataUrl).catch(() => null) : null;
  drawBody(skinImg, sk ? sk.model : 'classic');
  $('skin-source').textContent = sk ? `Skin: ${sk.source}` : 'Sin skin (Steve/Alex)';
  for (const r of document.querySelectorAll('input[name=skin-model]')) r.checked = r.value === (sk ? sk.model : 'classic');
  $('skin-steps').classList.toggle('hidden', !sk);
  $('skin-steps').classList.toggle('done', !!(sk && sk.applied));
  if (state && state.account) drawHead(state.account.name);
}

function renderHome() {
  const { account, pack, settings } = state;
  $('player-name').textContent = account.name;
  $('in-nombre').value = '';
  drawHead(account.name);
  renderAccountList($('corner-accounts'), state.accounts || [], account.name);
  $('server-name').textContent = pack.name || 'Engrasamelaland';
  $('mc-version').textContent = pack.minecraft;
  $('mod-count').textContent = pack.modCount;
  $('pack-version').textContent = pack.packVersion;
  $('in-ram').value = settings.ramGb || 4;
  $('ram-label').textContent = settings.ramGb || 4;
  $('in-close').checked = !!settings.closeOnLaunch;
  const ram = state.ram;
  if (ram) {
    $('in-ram').max = ram.max;
    $('ram-hint').textContent = `Tu PC tiene ${ram.total} GB. Te recomendamos ${ram.recommended} GB.`;
  }
  $('in-discord').checked = settings.discordPresence !== false;
  $('row-discord').classList.toggle('hidden', !state.discordAvailable);
  renderLinks(pack.links || []);
  if (state.running) setPlaying('running');
}


async function refresh() {
  state = await L.getState();
  if (state.appVersion) $('app-version').textContent = 'v' + state.appVersion;
  if (state.account) {
    show('home');
    renderHome();
    renderSkin(await L.skin.get());
  } else {
    const list = state.accounts || [];
    $('saved-accounts').classList.toggle('hidden', !list.length);
    $('login-hint').textContent = list.length ? 'O escribe un nombre nuevo:' : 'Escribe tu nombre de jugador y listo. No hace falta cuenta.';
    renderAccountList($('saved-list'), list, null);
    show('login');
  }
}

// ---------- lista de cuentas (base de datos de nombres de esta PC) ----------
function renderAccountList(box, accounts, current) {
  box.textContent = '';
  for (const a of accounts) {
    const row = document.createElement('div');
    row.className = 'account-row' + (a.name === current ? ' current' : '');
    const pick = document.createElement('button');
    pick.type = 'button';
    pick.className = 'account-pick';
    pick.title = a.name === current ? 'Estás jugando con este nombre' : 'Jugar con ' + a.name;
    const cv = document.createElement('canvas');
    cv.width = 24; cv.height = 24; cv.className = 'account-head';
    drawHead(a.name, cv, a.name === current);
    const nm = document.createElement('span');
    nm.textContent = a.name;
    pick.append(cv, nm);
    if (a.name === current) { const ok = document.createElement('span'); ok.className = 'account-check'; ok.textContent = '✔'; pick.append(ok); }
    pick.addEventListener('click', async () => {
      if (a.name === current) return;
      const r = await L.login(a.name);
      if (!r.error) await refresh();
    });
    const del = document.createElement('button');
    del.type = 'button';
    del.className = 'account-del';
    del.title = 'Borrar ' + a.name + ' de la lista';
    del.textContent = '✕';
    del.addEventListener('click', async ev => {
      ev.stopPropagation();
      // Primer clic: pide confirmación en el mismo botón. Segundo clic: borra.
      if (!del.classList.contains('armed')) {
        del.classList.add('armed');
        del.textContent = '¿Borrar?';
        setTimeout(() => { del.classList.remove('armed'); del.textContent = '✕'; }, 3000);
        return;
      }
      await L.removeAccount(a.name);
      await refresh();
    });
    row.append(pick, del);
    box.append(row);
  }
}

// ---------- login ----------
$('login-form').addEventListener('submit', async e => {
  e.preventDefault();
  const btn = $('btn-login');
  const err = $('login-error');
  err.classList.add('hidden');
  btn.disabled = true;
  btn.textContent = 'Entrando…';
  const r = await L.login($('in-user').value.trim());
  btn.disabled = false;
  btn.textContent = 'Entrar';
  if (r.error) {
    err.textContent = r.error;
    err.classList.remove('hidden');
    return;
  }
  await refresh();
});

// ---------- jugar ----------
function setPlaying(mode) {
  const btn = $('btn-play');
  $('btn-construir').disabled = mode !== 'idle';
  if (mode === 'idle') {
    btn.disabled = false;
    btn.textContent = 'Jugar';
    $('progress').classList.add('hidden');
    $('btn-cancel').classList.add('hidden');
  } else if (mode === 'busy') {
    btn.disabled = true;
    btn.textContent = 'INSTALANDO';
    $('progress').classList.remove('hidden');
    const cancel = $('btn-cancel');
    cancel.disabled = false;
    cancel.textContent = 'Cancelar descarga';
    cancel.classList.remove('hidden');
  } else if (mode === 'running') {
    btn.disabled = true;
    btn.textContent = 'JUGANDO…';
    $('progress').classList.add('hidden');
    $('btn-cancel').classList.add('hidden');
  }
}

$('btn-cancel').addEventListener('click', async () => {
  const cancel = $('btn-cancel');
  cancel.disabled = true;
  cancel.textContent = 'Cancelando…';
  await L.cancelPlay();
});

async function jugar(modo) {
  $('play-error').classList.add('hidden');
  setPlaying('busy');
  setProgress({ text: 'Preparando…' });
  const r = await L.play(modo);
  if (!r.ok) {
    setPlaying('idle');
    if (r.cancelled) {
      return;
    }
    $('play-error').textContent = r.error;
    $('play-error').classList.remove('hidden');
  }
}

$('btn-play').addEventListener('click', () => jugar());
$('btn-construir').addEventListener('click', () => jugar('construccion'));

function setProgress({ text, done, total }) {
  $('progress-label').textContent = text || '';
  const fill = $('progress-fill');
  if (total) {
    fill.classList.remove('indeterminate');
    fill.style.width = `${Math.round((done / total) * 100)}%`;
    $('progress-count').textContent = `${done}/${total}`;
  } else {
    fill.classList.add('indeterminate');
    $('progress-count').textContent = '';
  }
}

L.on('progress', setProgress);
L.on('game', g => {
  if (g.state === 'starting') setProgress({ text: 'Abriendo Minecraft…' });
  if (g.state === 'running') setPlaying('running');
  if (g.state === 'closed') {
    setPlaying('idle');
    if (g.code) {
      const err = $('play-error');
      err.textContent = `El juego se cerró con un error (código ${g.code}). `;
      const a = document.createElement('a');
      a.href = '#';
      a.textContent = 'Ver el log';
      a.addEventListener('click', ev => { ev.preventDefault(); L.openLog(); });
      err.append(a);
      err.classList.remove('hidden');
    }
  }
});
L.on('logged-out', () => refresh());

// ---------- barra lateral y ajustes ----------
$('btn-logout').addEventListener('click', async () => { await L.logout(); await refresh(); });
$('btn-folder').addEventListener('click', () => L.openFolder());
$('btn-settings').addEventListener('click', () => $('settings').classList.remove('hidden'));

// Esquina inferior: al pasar el mouse sobre la cabeza aparece la tuerca;
// al tocar la tuerca (o la cabeza) se desplaza el menú hacia arriba.
const cornerCluster = $('corner-cluster');
$('btn-gear').addEventListener('click', e => { e.stopPropagation(); cornerCluster.classList.toggle('menu-open'); });
$('corner-head').addEventListener('click', () => cornerCluster.classList.toggle('menu-open'));
document.addEventListener('click', e => { if (!e.target.closest('#corner-cluster')) cornerCluster.classList.remove('menu-open'); });
$('corner-menu').addEventListener('click', e => {
  const id = (e.target.closest('button') || {}).id;
  if (['btn-settings', 'btn-folder', 'btn-logout', 'btn-skin'].includes(id)) cornerCluster.classList.remove('menu-open');
});

// Cambiar el nombre en cualquier momento, sin cerrar sesión.
$('name-form').addEventListener('submit', async e => {
  e.preventDefault();
  const name = $('in-nombre').value.trim();
  const err = $('name-error');
  err.classList.add('hidden');
  if (!/^[A-Za-z0-9_]{3,16}$/.test(name)) {
    err.textContent = 'El nombre tiene que tener de 3 a 16 letras, números o _.';
    err.classList.remove('hidden');
    return;
  }
  if (state && state.account && name === state.account.name) {
    return;
  }
  const r = await L.login(name);
  if (r.error) {
    err.textContent = r.error;
    err.classList.remove('hidden');
    return;
  }
  await refresh();
});

// ---------- skin ----------
function skinError(msg) {
  $('skin-error').textContent = msg || '';
  $('skin-error').classList.toggle('hidden', !msg);
}
const chosenModel = () => (document.querySelector('input[name=skin-model]:checked') || {}).value || 'classic';
$('btn-skin').addEventListener('click', async () => { skinError(); await renderSkin(await L.skin.get()); $('skin-modal').classList.remove('hidden'); });
$('btn-skin-close').addEventListener('click', () => $('skin-modal').classList.add('hidden'));
$('btn-skin-file').addEventListener('click', async () => {
  skinError();
  const r = await L.skin.pickFile(chosenModel());
  if (r.error) return skinError(r.error);
  if (r.skin) await renderSkin(r.skin);
});
$('btn-skin-player').addEventListener('click', async () => {
  skinError();
  const btn = $('btn-skin-player');
  btn.disabled = true; btn.textContent = 'Buscando…';
  const r = await L.skin.fromPlayer($('in-skin-player').value.trim());
  btn.disabled = false; btn.textContent = 'Usar';
  if (r.error) return skinError(r.error);
  await renderSkin(r.skin);
});
for (const r of document.querySelectorAll('input[name=skin-model]')) {
  r.addEventListener('change', async () => { if (skinState) await renderSkin(await L.skin.setModel(r.value)); else drawBody(null); });
}
$('btn-skin-copy').addEventListener('click', async () => { await L.skin.copyPath(); });
$('btn-skin-done').addEventListener('click', async () => { await L.skin.markApplied(); await renderSkin(await L.skin.get()); });
$('btn-skin-clear').addEventListener('click', async () => { await renderSkin(await L.skin.clear()); });


$('btn-settings-close').addEventListener('click', async () => {
  state.settings = await L.setSettings({
    ramGb: Number($('in-ram').value),
    ramChosen: Number($('in-ram').value) !== (state.settings && state.settings.ramGb) || !!(state.settings && state.settings.ramChosen),
    discordPresence: $('in-discord').checked,
    closeOnLaunch: $('in-close').checked,
  });
  $('settings').classList.add('hidden');
});
$('in-ram').addEventListener('input', e => { $('ram-label').textContent = e.target.value; });
$('btn-min').addEventListener('click', () => L.minimize());
$('btn-max').addEventListener('click', async () => {
  const max = await L.maximizeToggle();
  $('btn-max').textContent = max ? '❐' : '□';
});
$('btn-close').addEventListener('click', () => L.close());

refresh();

// ---------- actualización del launcher ----------
// Si hay una versión nueva aparece la nubecita en la esquina; al tocarla se baja e instala sola.
(async () => {
  const u = await L.checkUpdate();
  if (!u) return;
  const btn = $('btn-update');
  btn.title = `Actualizar a la v${u.version} (tienes la v${u.current})`;
  btn.classList.remove('hidden');
})();
$('btn-update').addEventListener('click', async () => {
  const btn = $('btn-update');
  if (btn.classList.contains('busy')) return;
  btn.classList.add('busy');
  btn.title = 'Descargando la actualización…';
  $('update-pct').textContent = '0%';
  $('update-pct').classList.remove('hidden');
  const r = await L.installUpdate();
  if (r && r.error) {
    btn.classList.remove('busy');
    btn.classList.add('failed');
    btn.title = r.error + ' Toca para reintentar.';
    $('update-pct').textContent = '!';
    return;
  }
  btn.title = 'Instalando… el launcher se vuelve a abrir solo';
  $('update-pct').textContent = '✔';
});
L.on('update-progress', ({ percent }) => { $('update-pct').textContent = percent + '%'; });

// ---------- estado del server ----------
// Se revisa cada 10 s (cada 4 s mientras se está prendiendo) y al volver a la ventana.
let serverTimer = null;
let serverBusy = false;
async function refreshServerStatus() {
  if (serverBusy) return;
  serverBusy = true;
  const box = $('server-status');
  let r;
  try { r = await L.serverStatus(); } catch { r = { state: 'unknown' }; }
  serverBusy = false;
  box.dataset.state = r.state;
  $('server-status-text').textContent =
    r.state === 'online' ? `Server abierto: ${r.online} de ${r.max} jugadores`
    : r.state === 'starting' ? 'El server se está prendiendo…'
    : r.state === 'offline' ? 'El server está apagado'
    : 'No se pudo ver el estado del server';
  clearTimeout(serverTimer);
  serverTimer = setTimeout(refreshServerStatus, r.state === 'starting' ? 4000 : 10000);
}
refreshServerStatus();
window.addEventListener('focus', refreshServerStatus);

// ---------- registros y ayuda ----------
$('btn-logs').addEventListener('click', () => L.openLog());
$('btn-help').addEventListener('click', () => $('help-modal').classList.remove('hidden'));
$('btn-help-close').addEventListener('click', () => $('help-modal').classList.add('hidden'));
$('btn-help-discord').addEventListener('click', () => { const d = discordLink(); if (d) L.openLink(d); });

// ---------- redes del evento (barra lateral) ----------
const LINK_ICONS = {
  discord: '<path d="M19.3 5.3A16.6 16.6 0 0 0 15.2 4l-.5 1a15.4 15.4 0 0 0-5.4 0l-.5-1a16.6 16.6 0 0 0-4.1 1.3C2.1 9.2 1.4 13 1.7 16.8a16.8 16.8 0 0 0 5.1 2.6l1.1-1.7a10.8 10.8 0 0 1-1.7-.8l.4-.3a11.9 11.9 0 0 0 10.8 0l.4.3a10.8 10.8 0 0 1-1.7.8l1.1 1.7a16.8 16.8 0 0 0 5.1-2.6c.4-4.4-.7-8.2-3-11.5ZM8.5 14.5c-1 0-1.8-.9-1.8-2s.8-2 1.8-2 1.8.9 1.8 2-.8 2-1.8 2Zm7 0c-1 0-1.8-.9-1.8-2s.8-2 1.8-2 1.8.9 1.8 2-.8 2-1.8 2Z" fill="currentColor"/>',
};
const LINK_NAMES = { discord: 'Discord' };
let currentLinks = [];
function discordLink() { const d = currentLinks.find(l => l.type === 'discord'); return d && d.url; }
function renderLinks(links) {
  currentLinks = links.filter(l => l && l.type === 'discord' && /^https:\/\//.test(l.url || ''));
  const box = $('rail-links');
  box.textContent = '';
  box.classList.toggle('hidden', !currentLinks.length);
  for (const l of currentLinks) {
    const type = 'discord';
    const b = document.createElement('button');
    b.type = 'button';
    b.className = 'rail-link';
    b.title = l.label || LINK_NAMES[type];
    b.setAttribute('aria-label', b.title);
    b.innerHTML = '<svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true">' + LINK_ICONS[type] + '</svg>';
    b.addEventListener('click', () => L.openLink(l.url));
    box.append(b);
  }
  $('btn-help-discord').classList.toggle('hidden', !discordLink());
}
