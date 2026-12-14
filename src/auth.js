'use strict';
// Cuentas offline: solo nombre. El UUID es el mismo que calcula Minecraft para jugadores sin cuenta
// (UUID v3 de "OfflinePlayer:<nombre>"), así el server te reconoce siempre igual.
const crypto = require('crypto');

const NAME_RE = /^[A-Za-z0-9_]{3,16}$/;

function offlineUuid(name) {
  const hash = crypto.createHash('md5').update(`OfflinePlayer:${name}`, 'utf8').digest();
  hash[6] = (hash[6] & 0x0f) | 0x30; // versión 3
  hash[8] = (hash[8] & 0x3f) | 0x80; // variante RFC 4122
  const h = hash.toString('hex');
  return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
}

function login(name) {
  const n = String(name || '').trim();
  if (!NAME_RE.test(n)) {
    throw new Error('El nombre debe tener de 3 a 16 caracteres: letras, números o _');
  }
  return { name: n, uuid: offlineUuid(n), accessToken: '0', offline: true };
}

module.exports = { login, offlineUuid, NAME_RE };
