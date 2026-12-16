import assert from 'assert';
import worker from '../worker/worker.js';
import { readFileSync } from 'fs';
const store = new Map();
const env = { WALLETS_KV: { get: async k => store.get(k) ?? null, put: async (k, v) => { store.set(k, v); }, delete: async k => store.delete(k) }, FEE_PERCENT: '0.5' };
globalThis.caches = { default: { match: async () => undefined, put: async () => {} } };
const ctx = { waitUntil() {} };
const call = (path, init = {}, headers = {}) => worker.fetch(new Request('https://w.test' + path, { ...init, headers: { Origin: 'https://localhost', 'CF-Connecting-IP': '1.2.3.' + Math.floor(Math.random()*250), ...headers } }), env, ctx);
// CORS
let r = await call('/health'); assert.strictEqual(r.status, 200); assert.strictEqual(r.headers.get('Access-Control-Allow-Origin'), 'https://localhost');
r = await call('/health', {}, { Origin: 'https://evil.example' }); assert(!r.headers.get('Access-Control-Allow-Origin'));
// proxy allowlist
r = await call('/wallet/createaccount', { method: 'POST', body: '{}' }); assert.strictEqual(r.status, 404);
r = await call('/v1/blocks/x'); assert.strictEqual(r.status, 404);
// fee config is clamped
r = await call('/api/fee-config'); assert.strictEqual((await r.json()).feePercent, 0.01);
// features flag: off unless explicitly "1"
r = await call('/api/features'); assert.strictEqual((await r.json()).p2p, false);
env.P2P_ENABLED = '1'; r = await call('/api/features'); assert.strictEqual((await r.json()).p2p, true);
env.P2P_ENABLED = '0'; r = await call('/api/features'); assert.strictEqual((await r.json()).p2p, false); delete env.P2P_ENABLED;
// klines param validation
r = await call('/api/klines?symbol=EVIL&interval=1h'); assert.strictEqual(r.status, 400);
// registration: real signature OK, wrong signer / stale rejected
const v = JSON.parse(readFileSync(new URL('./tron_vectors.json', import.meta.url)))[1];
const { recoverTronSigner } = await import('../worker/tron-verify.js');
const token = 'f'.repeat(30) + ':' + 'A'.repeat(60);
const sha = async s => [...new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s)))].map(b=>b.toString(16).padStart(2,'0')).join('');
// our vector signs a different message, so build a fresh one signed by python-equivalent: reuse vector 0 message to prove rejection paths
const ts = Date.now();
const post = (b) => call('/api/register-fcm', { method: 'POST', body: JSON.stringify(b) });
r = await post({ address: v.addr, fcmToken: token, ts, sig: '0x' + v.r_s + '1b' }); assert.strictEqual(r.status, 401);           // signature for another message
r = await post({ address: v.addr, fcmToken: token, ts: ts - 3600000, sig: '0x' + v.r_s + '1b' }); assert.strictEqual(r.status, 400); // stale
r = await post({ address: 'not-an-address', fcmToken: token, ts, sig: '0x00' }); assert.strictEqual(r.status, 401);
r = await post({ address: v.addr, fcmToken: 'short', ts, sig: '' }); assert.strictEqual(r.status, 400);
assert.strictEqual(store.size, 0);
// positive path: genuine signature over the exact message the app will build
import { execFileSync } from 'child_process';
const th = await sha(token); const ts2 = Date.now();
const [addr, rs] = execFileSync('python3', [new URL('./sign.py', import.meta.url).pathname, 'sign', `TGUARD-REGISTER|{ADDR}|${th}|${ts2}`]).toString().trim().split(' ');
let ok = 0, lastRes;
for (const rec of ['1b', '1c']) { lastRes = await post({ address: addr, fcmToken: token, ts: ts2, sig: '0x' + rs + rec }); if (lastRes.status === 200) ok++; }
assert.strictEqual(ok, 1); assert(store.has('wallet:' + addr));
// replay with different token is rejected (signature binds the token hash)
r = await post({ address: addr, fcmToken: token.replace('A', 'B'), ts: ts2, sig: '0x' + rs + '1b' }); assert.strictEqual(r.status, 401);
// unregister requires a signature too
r = await call('/api/unregister-fcm', { method: 'POST', body: JSON.stringify({ address: addr, ts: ts2, sig: '0x' + rs + '1b' }) }); assert.strictEqual(r.status, 401); assert(store.has('wallet:' + addr));
const ts3 = Date.now();
const [, rs3] = execFileSync('python3', [new URL('./sign.py', import.meta.url).pathname, 'sign', `TGUARD-UNREGISTER|{ADDR}|${ts3}`]).toString().trim().split(' ');
let del = 0; for (const rec of ['1b','1c']) { const x = await call('/api/unregister-fcm', { method: 'POST', body: JSON.stringify({ address: addr, ts: ts3, sig: '0x' + rs3 + rec }) }); if (x.status === 200) del++; }
assert.strictEqual(del, 1); assert(!store.has('wallet:' + addr));
console.log('worker tests OK');

// price: falls through blocked providers and normalises
{
  const realFetch = globalThis.fetch;
  globalThis.fetch = async (u) => {
    u = String(u);
    if (u.includes('okx.com') || u.includes('kucoin') || u.includes('gateio') || u.includes('bybit') || u.includes('kraken')) return new Response('blocked', { status: 403 });
    if (u.includes('coingecko')) return new Response(JSON.stringify([{ current_price: 0.28, high_24h: 0.29, low_24h: 0.27, total_volume: 123456789, price_change_percentage_24h: 1.5 }]), { status: 200 });
    return new Response('x', { status: 500 });
  };
  const pr = await call('/api/price'); const pj = await pr.json();
  globalThis.fetch = realFetch;
  assert.strictEqual(pr.status, 200); assert.strictEqual(pj.lastPrice, 0.28); assert.strictEqual(pj.highPrice, 0.29); assert.strictEqual(pj.quoteVolume, 123456789);
}
console.log('price fallback OK');
