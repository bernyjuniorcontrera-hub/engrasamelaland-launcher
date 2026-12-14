'use strict';
// Utilidades de red: JSON, descargas con verificación SHA-1 y cola con concurrencia.
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const crypto = require('crypto');
const { Readable } = require('stream');
const { pipeline } = require('stream/promises');

const UA = 'BejotaLauncher/1.0 (+https://github.com)';

async function fetchJson(url, opts = {}) {
  const res = await fetch(url, { ...opts, headers: { 'User-Agent': UA, ...(opts.headers || {}) } });
  const text = await res.text();
  let body = null;
  try { body = text ? JSON.parse(text) : null; } catch { /* no JSON */ }
  if (!res.ok) {
    const err = new Error((body && (body.errorMessage || body.error)) || `HTTP ${res.status} en ${url}`);
    err.status = res.status;
    err.body = body;
    throw err;
  }
  return body;
}

async function sha1File(file) {
  const hash = crypto.createHash('sha1');
  await pipeline(fs.createReadStream(file), hash);
  return hash.digest('hex');
}

async function fileOk(file, sha1, size) {
  try {
    const st = await fsp.stat(file);
    if (size && st.size !== size) return false;
    if (sha1) return (await sha1File(file)) === sha1.toLowerCase();
    return st.size > 0;
  } catch {
    return false;
  }
}

// ---------- cancelación ----------
function cancelledError() {
  const e = new Error('Descarga cancelada');
  e.code = 'CANCELLED';
  return e;
}
function isCancelled(e, signal) {
  return (signal && signal.aborted) || (e && (e.code === 'CANCELLED' || e.name === 'AbortError'));
}
function throwIfAborted(signal) {
  if (signal && signal.aborted) throw cancelledError();
}

// Descarga a un .part y lo renombra; reintenta 3 veces (o abandona si cancelan).
async function download(url, dest, { sha1, size, signal } = {}) {
  throwIfAborted(signal);
  if (await fileOk(dest, sha1, size)) return false;
  await fsp.mkdir(path.dirname(dest), { recursive: true });
  let lastErr;
  for (let attempt = 1; attempt <= 3; attempt++) {
    throwIfAborted(signal);
    const tmp = `${dest}.part`;
    try {
      const res = await fetch(url, { headers: { 'User-Agent': UA }, signal });
      if (!res.ok || !res.body) throw new Error(`HTTP ${res.status} descargando ${url}`);
      await pipeline(Readable.fromWeb(res.body), fs.createWriteStream(tmp));
      throwIfAborted(signal);
      if (sha1) {
        const got = await sha1File(tmp);
        if (got !== sha1.toLowerCase()) throw new Error(`Archivo dañado (${path.basename(dest)})`);
      }
      await fsp.rename(tmp, dest);
      return true;
    } catch (e) {
      lastErr = e;
      await fsp.rm(tmp, { force: true });
      if (isCancelled(e, signal)) throw cancelledError();
      await new Promise(r => setTimeout(r, 800 * attempt));
    }
  }
  throw lastErr;
}

// Ejecuta tareas con N en paralelo y reporta progreso (hechas, total).
async function runPool(tasks, concurrency, onProgress, signal) {
  throwIfAborted(signal);
  let done = 0;
  let i = 0;
  const total = tasks.length;
  const worker = async () => {
    while (i < total) {
      throwIfAborted(signal);
      const t = tasks[i++];
      await t();
      done++;
      if (onProgress) onProgress(done, total);
    }
  };
  await Promise.all(Array.from({ length: Math.min(concurrency, total) || 1 }, worker));
}

module.exports = { fetchJson, download, runPool, fileOk, sha1File, cancelledError, isCancelled, throwIfAborted };
