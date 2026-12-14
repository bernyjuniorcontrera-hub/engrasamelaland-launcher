'use strict';
// Escribe un servers.dat (NBT sin comprimir) con un solo servidor en la lista de multijugador.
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

module.exports = { writeServersDat };
