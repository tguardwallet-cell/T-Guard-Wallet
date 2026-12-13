// Minimal, dependency-free verification of TRON "signMessageV2" signatures.
// keccak256 + secp256k1 public-key recovery + base58check, all with BigInt.

const P = 0xfffffffffffffffffffffffffffffffffffffffffffffffffffffffefffffc2fn;
const N = 0xfffffffffffffffffffffffffffffffebaaedce6af48a03bbfd25e8cd0364141n;
const GX = 0x79be667ef9dcbbac55a06295ce870b07029bfcdb2dce28d959f2815b16f81798n;
const GY = 0x483ada7726a3c4655da4fbfc0e1108a8fd17b448a68554199c47d08ffb10d4b8n;

const mod = (a, m = P) => { const r = a % m; return r >= 0n ? r : r + m; };
function inv(a, m = P) {
  let [lm, hm, low, high] = [1n, 0n, mod(a, m), m];
  while (low > 1n) { const q = high / low; [lm, hm, low, high] = [hm - lm * q, lm, high - low * q, low]; }
  return mod(lm, m);
}
function add(p1, p2) {
  if (!p1) return p2; if (!p2) return p1;
  const [x1, y1] = p1, [x2, y2] = p2;
  if (x1 === x2) { if (mod(y1 + y2) === 0n) return null; return dbl(p1); }
  const l = mod((y2 - y1) * inv(x2 - x1));
  const x3 = mod(l * l - x1 - x2);
  return [x3, mod(l * (x1 - x3) - y1)];
}
function dbl([x, y]) {
  const l = mod(3n * x * x * inv(2n * y));
  const x3 = mod(l * l - 2n * x);
  return [x3, mod(l * (x - x3) - y)];
}
function mul(pt, k) {
  let r = null, a = pt;
  while (k > 0n) { if (k & 1n) r = add(r, a); a = dbl(a); k >>= 1n; }
  return r;
}
function powmod(b, e, m) { let r = 1n; b = mod(b, m); while (e > 0n) { if (e & 1n) r = (r * b) % m; b = (b * b) % m; e >>= 1n; } return r; }

// ---- keccak256 ----
const RC = [0x0000000000000001n, 0x0000000000008082n, 0x800000000000808an, 0x8000000080008000n, 0x000000000000808bn, 0x0000000080000001n, 0x8000000080008081n, 0x8000000000008009n, 0x000000000000008an, 0x0000000000000088n, 0x0000000080008009n, 0x000000008000000an, 0x000000008000808bn, 0x800000000000008bn, 0x8000000000008089n, 0x8000000000008003n, 0x8000000000008002n, 0x8000000000000080n, 0x000000000000800an, 0x800000008000000an, 0x8000000080008081n, 0x8000000000008080n, 0x0000000080000001n, 0x8000000080008008n];
const ROT = [[0, 36, 3, 41, 18], [1, 44, 10, 45, 2], [62, 6, 43, 15, 61], [28, 55, 25, 21, 56], [27, 20, 39, 8, 14]];
const M64 = (1n << 64n) - 1n;
const rotl = (x, n) => n === 0 ? x : ((x << BigInt(n)) | (x >> BigInt(64 - n))) & M64;
function keccakF(s) {
  for (let r = 0; r < 24; r++) {
    const C = [], D = [];
    for (let x = 0; x < 5; x++) C[x] = s[x] ^ s[x + 5] ^ s[x + 10] ^ s[x + 15] ^ s[x + 20];
    for (let x = 0; x < 5; x++) D[x] = C[(x + 4) % 5] ^ rotl(C[(x + 1) % 5], 1);
    for (let i = 0; i < 25; i++) s[i] ^= D[i % 5];
    const B = new Array(25);
    for (let x = 0; x < 5; x++) for (let y = 0; y < 5; y++) B[y + 5 * ((2 * x + 3 * y) % 5)] = rotl(s[x + 5 * y], ROT[x][y]);
    for (let x = 0; x < 5; x++) for (let y = 0; y < 5; y++) s[x + 5 * y] = B[x + 5 * y] ^ (~B[(x + 1) % 5 + 5 * y] & M64 & B[(x + 2) % 5 + 5 * y]);
    s[0] ^= RC[r];
  }
}
export function keccak256(bytes) {
  const rate = 136, s = new Array(25).fill(0n);
  const padLen = rate - (bytes.length % rate);
  const m = new Uint8Array(bytes.length + padLen); m.set(bytes); m[bytes.length] ^= 0x01; m[m.length - 1] ^= 0x80;
  for (let off = 0; off < m.length; off += rate) {
    for (let i = 0; i < rate / 8; i++) { let v = 0n; for (let j = 7; j >= 0; j--) v = (v << 8n) | BigInt(m[off + i * 8 + j]); s[i] ^= v; }
    keccakF(s);
  }
  const out = new Uint8Array(32);
  for (let i = 0; i < 4; i++) { let v = s[i]; for (let j = 0; j < 8; j++) { out[i * 8 + j] = Number(v & 0xffn); v >>= 8n; } }
  return out;
}

// ---- base58check ----
const ALPHA = '123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz';
async function sha256(b) { return new Uint8Array(await crypto.subtle.digest('SHA-256', b)); }
export async function base58check(payload) {
  const c = (await sha256(await sha256(payload))).slice(0, 4);
  const full = new Uint8Array(payload.length + 4); full.set(payload); full.set(c, payload.length);
  let n = 0n; for (const b of full) n = (n << 8n) | BigInt(b);
  let s = ''; while (n > 0n) { s = ALPHA[Number(n % 58n)] + s; n /= 58n; }
  for (const b of full) { if (b === 0) s = '1' + s; else break; }
  return s;
}

const hex = (b) => [...b].map(x => x.toString(16).padStart(2, '0')).join('');
const unhex = (h) => { const o = new Uint8Array(h.length / 2); for (let i = 0; i < o.length; i++) o[i] = parseInt(h.substr(i * 2, 2), 16); return o; };
const big = (b) => BigInt('0x' + hex(b));

/** Returns the base58 TRON address that signed `message`, or null. */
export async function recoverTronSigner(message, sigHex) {
  try {
    sigHex = String(sigHex).replace(/^0x/i, '');
    if (!/^[0-9a-fA-F]{130}$/.test(sigHex)) return null;
    const sig = unhex(sigHex);
    const r = big(sig.slice(0, 32)), s = big(sig.slice(32, 64));
    let v = sig[64]; if (v >= 27) v -= 27;
    if (v !== 0 && v !== 1) return null;
    if (r <= 0n || r >= N || s <= 0n || s >= N) return null;
    const msg = new TextEncoder().encode(String(message));
    const prefix = new TextEncoder().encode('\x19TRON Signed Message:\n' + msg.length);
    const buf = new Uint8Array(prefix.length + msg.length); buf.set(prefix); buf.set(msg, prefix.length);
    const e = big(keccak256(buf));
    // R from r
    const y2 = mod(r ** 3n + 7n);
    let y = powmod(y2, (P + 1n) / 4n, P);
    if (mod(y * y) !== y2) return null;
    if ((y & 1n) !== BigInt(v)) y = P - y;
    const R = [r, y];
    const rinv = inv(r, N);
    const sR = mul(R, s);
    const eG = mul([GX, GY], mod(-e, N));
    const Q = mul(add(sR, eG), rinv);
    if (!Q) return null;
    const pub = new Uint8Array(64); pub.set(unhex(Q[0].toString(16).padStart(64, '0'))); pub.set(unhex(Q[1].toString(16).padStart(64, '0')), 32);
    const h = keccak256(pub);
    const addr = new Uint8Array(21); addr[0] = 0x41; addr.set(h.slice(12), 1);
    return await base58check(addr);
  } catch (_) { return null; }
}
