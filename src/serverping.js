// Pregunta al server de Minecraft si está abierto y cuántos jugadores hay
// (el mismo «Server List Ping» que usa la lista de servidores del juego).
const net = require('net');
const dns = require('dns').promises;

function varInt(n) {
  const out = [];
  do {
    let b = n & 0x7f;
    n >>>= 7;
    if (n !== 0) b |= 0x80;
    out.push(b);
  } while (n !== 0);
  return Buffer.from(out);
}

function readVarInt(buf, offset) {
  let value = 0, size = 0, b;
  do {
    if (offset + size >= buf.length) return null; // faltan bytes todavía
    b = buf[offset + size];
    value |= (b & 0x7f) << (7 * size);
    size++;
    if (size > 5) throw new Error('VarInt demasiado largo');
  } while (b & 0x80);
  return { value, size };
}

function packet(id, payload) {
  const body = Buffer.concat([varInt(id), payload]);
  return Buffer.concat([varInt(body.length), body]);
}

function str(s) {
  const b = Buffer.from(s, 'utf8');
  return Buffer.concat([varInt(b.length), b]);
}

// Los servers de Aternos se encuentran por un registro SRV (_minecraft._tcp).
async function resolve(host, port) {
  if (port) return { host, port };
  try {
    const [srv] = await dns.resolveSrv(`_minecraft._tcp.${host}`);
    if (srv) return { host: srv.name, port: srv.port };
  } catch { /* sin SRV: puerto normal */ }
  await dns.lookup(host); // si ni esto resuelve, no hay internet: «no se pudo ver»
  return { host, port: 25565 };
}

function textOf(description) {
  if (!description) return '';
  if (typeof description === 'string') return description;
  let t = description.text || '';
  for (const e of description.extra || []) t += textOf(e);
  return t;
}

// Devuelve { state: 'online' | 'starting' | 'offline' | 'unknown', online, max }.
async function pingServer(address, { timeoutMs = 6000 } = {}) {
  const [h, p] = String(address).split(':');
  let target;
  try { target = await resolve(h, p ? Number(p) : 0); } catch { return { state: 'unknown' }; }

  return new Promise(resolveP => {
    let done = false;
    let buf = Buffer.alloc(0);
    const finish = r => { if (done) return; done = true; sock.destroy(); resolveP(r); };
    const sock = net.connect(target.port, target.host);
    // Con Aternos apagado la conexión se queda callada o contesta cosas raras: eso es «apagado».
    // «No se pudo ver» queda solo para cuando no hay internet (falla el DNS, arriba).
    sock.setTimeout(timeoutMs, () => finish({ state: 'offline' }));
    sock.on('end', () => finish({ state: 'offline' }));
    sock.on('error', () => finish({ state: 'offline' }));
    sock.on('connect', () => {
      const port = Buffer.alloc(2); port.writeUInt16BE(target.port);
      // Handshake (protocolo 767 = 1.21.1, siguiente estado 1 = status) + pedido de estado.
      sock.write(packet(0x00, Buffer.concat([varInt(767), str(h), port, varInt(1)])));
      sock.write(packet(0x00, Buffer.alloc(0)));
    });
    sock.on('data', chunk => {
      buf = Buffer.concat([buf, chunk]);
      try {
        const len = readVarInt(buf, 0); if (!len) return;
        if (buf.length < len.size + len.value) return; // espera el resto
        let off = len.size;
        const id = readVarInt(buf, off); off += id.size;
        const jlen = readVarInt(buf, off); off += jlen.size;
        const json = JSON.parse(buf.slice(off, off + jlen.value).toString('utf8'));
        const motd = textOf(json.description).toLowerCase();
        const version = String((json.version && json.version.name) || '').toLowerCase();
        // Aternos contesta aunque el server esté apagado, con «offline» en el MOTD o la versión.
        // Mientras Aternos lo prende (cola, preparando, iniciando) también contesta con un texto.
        if (/starting|loading|preparing|queue|waiting|iniciando|cargando|preparando|en cola|esperando/.test(motd + ' ' + version)) return finish({ state: 'starting' });
        const apagado = /offline|apagado|desconectado/.test(motd + ' ' + version) || (json.version && json.version.protocol === -1);
        if (apagado) return finish({ state: 'offline' });
        finish({ state: 'online', online: (json.players && json.players.online) || 0, max: (json.players && json.players.max) || 0 });
      } catch {
        finish({ state: 'offline' });
      }
    });
  });
}

module.exports = { pingServer, _test: { varInt, readVarInt, textOf } };
