// Discord Rich Presence sin librerías: habla con la app de Discord por su canal local (IPC).
// Si Discord no está abierto o no hay ID de aplicación, no hace nada y no molesta.
const net = require('net');
const path = require('path');
const crypto = require('crypto');

const OP_HANDSHAKE = 0;
const OP_FRAME = 1;
const OP_CLOSE = 2;

function pipePath(i) {
  if (process.env.DISCORD_IPC_PATH) return `${process.env.DISCORD_IPC_PATH}-${i}`; // para pruebas
  if (process.platform === 'win32') return `\\\\?\\pipe\\discord-ipc-${i}`;
  const base = process.env.XDG_RUNTIME_DIR || process.env.TMPDIR || process.env.TMP || '/tmp';
  return path.join(base, `discord-ipc-${i}`);
}

function encode(op, data) {
  const json = Buffer.from(JSON.stringify(data), 'utf8');
  const head = Buffer.alloc(8);
  head.writeInt32LE(op, 0);
  head.writeInt32LE(json.length, 4);
  return Buffer.concat([head, json]);
}

class DiscordPresence {
  constructor(clientId, { retryMs = 20000 } = {}) {
    this.clientId = String(clientId || '').trim();
    this.retryMs = retryMs;
    this.sock = null;
    this.ready = false;
    this.enabled = false;
    this.activity = null;
    this.buf = Buffer.alloc(0);
    this.timer = null;
  }

  get available() { return /^\d{15,25}$/.test(this.clientId); }

  start() {
    if (!this.available || this.enabled) return;
    this.enabled = true;
    this._connect(0);
  }

  stop() {
    this.enabled = false;
    clearTimeout(this.timer);
    if (this.sock) {
      try { if (this.ready) this.sock.write(encode(OP_FRAME, { cmd: 'SET_ACTIVITY', args: { pid: process.pid }, nonce: crypto.randomUUID() })); } catch { /* da igual */ }
      this.sock.destroy();
    }
    this.sock = null;
    this.ready = false;
  }

  // activity = { details, state, startTimestamp, largeImageKey, largeImageText, buttons:[{label,url}] }
  set(activity) {
    this.activity = activity;
    this._send();
  }

  _connect(i) {
    if (!this.enabled) return;
    if (i > 9) return this._retry();
    const sock = net.connect(pipePath(i));
    let opened = false;
    sock.once('connect', () => {
      opened = true;
      this.sock = sock;
      this.buf = Buffer.alloc(0);
      sock.write(encode(OP_HANDSHAKE, { v: 1, client_id: this.clientId }));
    });
    sock.on('data', d => this._onData(d));
    sock.on('error', () => { if (!opened) this._connect(i + 1); });
    sock.on('close', () => {
      if (!opened) return;
      this.sock = null;
      this.ready = false;
      this._retry();
    });
  }

  _retry() {
    clearTimeout(this.timer);
    if (this.enabled) this.timer = setTimeout(() => this._connect(0), this.retryMs);
  }

  _onData(d) {
    this.buf = Buffer.concat([this.buf, d]);
    while (this.buf.length >= 8) {
      const op = this.buf.readInt32LE(0);
      const len = this.buf.readInt32LE(4);
      if (this.buf.length < 8 + len) return;
      let msg = null;
      try { msg = JSON.parse(this.buf.slice(8, 8 + len).toString('utf8')); } catch { /* ignora */ }
      this.buf = this.buf.slice(8 + len);
      if (op === OP_CLOSE) { if (this.sock) this.sock.destroy(); return; }
      if (msg && msg.evt === 'READY') { this.ready = true; this._send(); }
    }
  }

  _send() {
    if (!this.ready || !this.sock || !this.activity) return;
    const a = this.activity;
    const activity = {
      details: a.details,
      state: a.state,
      instance: false,
    };
    if (a.startTimestamp) activity.timestamps = { start: Math.floor(a.startTimestamp / 1000) };
    if (a.largeImageKey) activity.assets = { large_image: a.largeImageKey, large_text: a.largeImageText || undefined };
    const buttons = (a.buttons || []).filter(b => b && b.label && /^https:\/\//.test(b.url)).slice(0, 2);
    if (buttons.length) activity.buttons = buttons;
    try {
      this.sock.write(encode(OP_FRAME, { cmd: 'SET_ACTIVITY', args: { pid: process.pid, activity }, nonce: crypto.randomUUID() }));
    } catch { /* se reintenta al reconectar */ }
  }
}

module.exports = { DiscordPresence, _test: { encode, pipePath } };
