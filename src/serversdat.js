'use strict';
// Escribe/actualiza un servers.dat (NBT sin comprimir) con el servidor del evento
// en la lista de multijugador, sin tocar los demás servidores que el jugador tenga guardados.
const fsp = require('fs').promises;
const path = require('path');

function str(s) {
  const b = Buffer.from(s, 'utf8');
  const len = Buffer.alloc(2);
  len.writeUInt16BE(b.length);
  return Buffer.concat([len, b]);
}

function tag(type, name, payload) {
  return Buffer.concat([Buffer.from([type]), str(name), payload]);
}

function serverEntryNode(name, ip) {
  return {
    type: 10, // compound
    value: [
      ['name', { type: 8, value: name }],
      ['ip', { type: 8, value: ip }],
      ['acceptTextures', { type: 1, value: 1 }],
    ],
  };
}

async function writeServersDat(file, name, ip) {
  const TAG_END = Buffer.from([0]);
  const server = Buffer.concat([
    tag(8, 'name', str(name)),
    tag(8, 'ip', str(ip)),
    tag(1, 'acceptTextures', Buffer.from([1])),
    TAG_END,
  ]);
  const count = Buffer.alloc(4);
  count.writeInt32BE(1);
  const list = Buffer.concat([Buffer.from([10]), count, server]); // lista de compounds
  const root = Buffer.concat([tag(10, '', Buffer.concat([tag(9, 'servers', list), TAG_END]))]);
  await fsp.mkdir(path.dirname(file), { recursive: true });
  await fsp.writeFile(file, root);
}

// ---------- NBT mínimo (leer y reescribir conservando las demás entradas) ----------
class Reader {
  constructor(buf) { this.buf = buf; this.off = 0; }
  byte() { const v = this.buf.readInt8(this.off); this.off += 1; return v; }
  ubyte() { const v = this.buf.readUInt8(this.off); this.off += 1; return v; }
  short() { const v = this.buf.readInt16BE(this.off); this.off += 2; return v; }
  int() { const v = this.buf.readInt32BE(this.off); this.off += 4; return v; }
  long() { const v = this.buf.readBigInt64BE(this.off); this.off += 8; return v; }
  float() { const v = this.buf.readFloatBE(this.off); this.off += 4; return v; }
  double() { const v = this.buf.readDoubleBE(this.off); this.off += 8; return v; }
  bytes(n) {
    if (n < 0 || this.off + n > this.buf.length) throw new Error('NBT cortado');
    const b = Buffer.from(this.buf.subarray(this.off, this.off + n));
    this.off += n;
    return b;
  }
  string() {
    const len = this.buf.readUInt16BE(this.off);
    this.off += 2;
    return this.bytes(len).toString('utf8');
  }
}

function readPayload(r, type) {
  switch (type) {
    case 1: return { type, value: r.byte() };
    case 2: return { type, value: r.short() };
    case 3: return { type, value: r.int() };
    case 4: return { type, value: r.long() };
    case 5: return { type, value: r.float() };
    case 6: return { type, value: r.double() };
    case 7: return { type, value: r.bytes(r.int()) };
    case 8: return { type, value: r.string() };
    case 9: {
      const elemType = r.ubyte();
      const count = r.int();
      const items = [];
      for (let i = 0; i < count; i++) items.push(readPayload(r, elemType));
      return { type, value: { elemType, items } };
    }
    case 10: {
      const entries = [];
      for (;;) {
        const t = r.ubyte();
        if (t === 0) break;
        entries.push([r.string(), readPayload(r, t)]);
      }
      return { type, value: entries };
    }
    case 11: {
      const n = r.int();
      const items = [];
      for (let i = 0; i < n; i++) items.push({ type: 3, value: r.int() });
      return { type, value: items };
    }
    case 12: {
      const n = r.int();
      const items = [];
      for (let i = 0; i < n; i++) items.push({ type: 4, value: r.long() });
      return { type, value: items };
    }
    default: throw new Error('NBT tipo desconocido ' + type);
  }
}

function parseRoot(buf) {
  const r = new Reader(buf);
  if (r.ubyte() !== 10) throw new Error('La raíz del NBT no es compound');
  const name = r.string();
  const root = readPayload(r, 10);
  root.name = name;
  return root;
}

function fixed(size, fn) {
  const b = Buffer.alloc(size);
  fn(b);
  return b;
}

function encodePayload(node, out) {
  switch (node.type) {
    case 1: out.push(fixed(1, b => b.writeInt8(node.value, 0))); break;
    case 2: out.push(fixed(2, b => b.writeInt16BE(node.value, 0))); break;
    case 3: out.push(fixed(4, b => b.writeInt32BE(node.value, 0))); break;
    case 4: out.push(fixed(8, b => b.writeBigInt64BE(BigInt(node.value), 0))); break;
    case 5: out.push(fixed(4, b => b.writeFloatBE(node.value, 0))); break;
    case 6: out.push(fixed(8, b => b.writeDoubleBE(node.value, 0))); break;
    case 7: out.push(fixed(4, b => b.writeInt32BE(node.value.length, 0)), node.value); break;
    case 8: out.push(str(node.value)); break;
    case 9: {
      out.push(Buffer.from([node.value.elemType]));
      out.push(fixed(4, b => b.writeInt32BE(node.value.items.length, 0)));
      for (const item of node.value.items) encodePayload(item, out);
      break;
    }
    case 10: {
      for (const [name, child] of node.value) {
        out.push(Buffer.from([child.type]), str(name));
        encodePayload(child, out);
      }
      out.push(Buffer.from([0]));
      break;
    }
    case 11: {
      out.push(fixed(4, b => b.writeInt32BE(node.value.length, 0)));
      for (const item of node.value) out.push(fixed(4, b => b.writeInt32BE(item.value, 0)));
      break;
    }
    case 12: {
      out.push(fixed(4, b => b.writeInt32BE(node.value.length, 0)));
      for (const item of node.value) out.push(fixed(8, b => b.writeBigInt64BE(BigInt(item.value), 0)));
      break;
    }
    default: throw new Error('NBT tipo desconocido ' + node.type);
  }
}

function encodeRoot(root) {
  const out = [Buffer.from([10]), str(root.name || '')];
  encodePayload(root, out);
  return Buffer.concat(out);
}

function compoundGet(node, name) {
  if (!node || node.type !== 10) return undefined;
  const found = node.value.find(([k]) => k === name);
  return found ? found[1] : undefined;
}

function serversList(root) {
  const list = compoundGet(root, 'servers');
  return list && list.type === 9 ? list : undefined;
}

// Deja la entrada del server con la dirección actual: la actualiza si ya está
// (conservando el resto de su lista) y la agrega si no está.
async function ensureServerEntry(file, name, ip) {
  let buf;
  try {
    buf = await fsp.readFile(file);
  } catch {
    await writeServersDat(file, name, ip);
    return;
  }
  let root;
  try {
    root = parseRoot(buf);
  } catch {
    await writeServersDat(file, name, ip);
    return;
  }
  const list = serversList(root);
  if (!list || list.value.elemType !== 10) {
    await writeServersDat(file, name, ip);
    return;
  }
  let found = false;
  for (const entry of list.value.items) {
    const nameNode = compoundGet(entry, 'name');
    if (nameNode && nameNode.type === 8 && nameNode.value === name) {
      const ipNode = compoundGet(entry, 'ip');
      if (ipNode && ipNode.type === 8) ipNode.value = ip;
      else entry.value.push(['ip', { type: 8, value: ip }]);
      found = true;
    }
  }
  if (!found) list.value.items.push(serverEntryNode(name, ip));
  await fsp.mkdir(path.dirname(file), { recursive: true });
  await fsp.writeFile(file, encodeRoot(root));
}

module.exports = {
  writeServersDat,
  ensureServerEntry,
  _test: { parseRoot, encodeRoot, serversList, compoundGet, serverEntryNode },
};
