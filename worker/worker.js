// T-Guard Wallet - Cloudflare Worker
// Roles: (1) allow-listed proxy to TronGrid + a few public APIs, (2) authenticated FCM registration,
// (3) cron job that pushes "incoming deposit" notifications.
import { recoverTronSigner } from './tron-verify.js';

const USDT_CONTRACT = 'TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t';
const TRON_ADDR_RE = /^T[1-9A-HJ-NP-Za-km-z]{33}$/;
const MAX_BODY = 100 * 1024;
const SIG_WINDOW_MS = 5 * 60 * 1000;
const KV_TTL = 60 * 60 * 24 * 90; // registrations expire after 90 days without refresh

// TronWeb needs these node endpoints and nothing else.
const POST_ALLOW = new Set([
  '/wallet/getaccount', '/wallet/getaccountresource', '/wallet/getaccountnet', '/wallet/getnowblock',
  '/wallet/getblockbynum', '/wallet/getchainparameters', '/wallet/getcontract', '/wallet/gettransactionbyid',
  '/wallet/gettransactioninfobyid', '/wallet/createtransaction', '/wallet/triggersmartcontract',
  '/wallet/triggerconstantcontract', '/wallet/estimateenergy', '/wallet/broadcasttransaction',
  '/wallet/validateaddress', '/walletsolidity/gettransactionbyid', '/walletsolidity/gettransactioninfobyid',
  '/walletsolidity/getaccount', '/walletsolidity/getnowblock',
]);
const GET_ALLOW = [
  /^\/v1\/accounts\/T[1-9A-HJ-NP-Za-km-z]{33}$/,
  /^\/v1\/accounts\/T[1-9A-HJ-NP-Za-km-z]{33}\/transactions$/,
  /^\/v1\/accounts\/T[1-9A-HJ-NP-Za-km-z]{33}\/transactions\/trc20$/,
  /^\/wallet\/getnowblock$/, /^\/wallet\/getchainparameters$/,
];
const KLINE_INTERVALS = new Set(['1m', '5m', '15m', '30m', '1h', '4h', '12h', '1d', '1w']);
const KLINE_SYMBOLS = new Set(['TRXUSDT', 'BTCUSDT', 'ETHUSDT', 'USDCUSDT']);

// ---------- helpers ----------
function corsFor(request, env) {
  const origin = request.headers.get('Origin') || '';
  const allowed = new Set(['https://localhost', 'capacitor://localhost', 'http://localhost']);
  (env.ALLOWED_ORIGINS || '').split(',').map(s => s.trim()).filter(Boolean).forEach(o => allowed.add(o));
  const h = {
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Accept',
    'Access-Control-Max-Age': '86400',
    'Vary': 'Origin',
  };
  if (allowed.has(origin)) h['Access-Control-Allow-Origin'] = origin;
  return h;
}
function json(obj, status, cors, extra = {}) {
  return new Response(JSON.stringify(obj), {
    status,
    headers: { ...cors, 'Content-Type': 'application/json; charset=utf-8', 'X-Content-Type-Options': 'nosniff', 'Cache-Control': 'no-store', ...extra },
  });
}
async function sha256Hex(s) {
  const d = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s));
  return [...new Uint8Array(d)].map(b => b.toString(16).padStart(2, '0')).join('');
}
// best-effort per-isolate limiter (use a Cloudflare WAF rate-limit rule for hard limits)
const buckets = new Map();
function limited(ip, limit = 400, windowMs = 60000) {
  const now = Date.now();
  let b = buckets.get(ip);
  if (!b || now - b.start > windowMs) { b = { start: now, n: 0 }; buckets.set(ip, b); }
  b.n++;
  if (buckets.size > 5000) for (const [k, v] of buckets) if (now - v.start > windowMs) buckets.delete(k);
  return b.n > limit;
}
async function readJsonBody(request) {
  const len = Number(request.headers.get('Content-Length') || 0);
  if (len > MAX_BODY) throw new Error('too_large');
  const text = await request.text();
  if (text.length > MAX_BODY) throw new Error('too_large');
  return text;
}
async function cachedFetch(request, ctx, url, ttl, headers = {}) {
  const cache = caches.default;
  const key = new Request(url, { method: 'GET' });
  const hit = await cache.match(key);
  if (hit) return hit;
  let res = await fetch(url, { headers: { Accept: 'application/json', ...headers } });
  if (res.status === 429) { await new Promise(r => setTimeout(r, 700)); res = await fetch(url, { headers: { Accept: 'application/json', ...headers } }); }
  const body = await res.text();
  const out = new Response(body, { status: res.status, headers: { 'Content-Type': 'application/json', 'Cache-Control': res.ok ? `public, max-age=${ttl}` : 'no-store' } });
  if (res.ok) ctx.waitUntil(cache.put(key, out.clone()));
  return out;
}
// ---------- TRX price: several providers (Binance often blocks Cloudflare IPs), same output shape ----------
const num0 = v => { const n = parseFloat(v); return Number.isFinite(n) ? n : NaN; };
async function fetchJson(url, extra) {
  const r = await fetch(url, { headers: Object.assign({ Accept: 'application/json', 'User-Agent': 'Mozilla/5.0 (compatible; TGuardWallet/1.0)' }, extra || {}) });
  if (!r.ok) throw new Error('http_' + r.status);
  return r.json();
}
// each provider returns Binance-shaped numbers; first valid one wins (some exchanges block Cloudflare IP ranges)
const PROVIDERS = [
  ['okx', async () => {
    const t = ((await fetchJson('https://www.okx.com/api/v5/market/ticker?instId=TRX-USDT')).data || [])[0];
    const last = num0(t && t.last), open = num0(t && t.open24h);
    return { lastPrice: last, priceChangePercent: open > 0 ? ((last - open) / open) * 100 : 0, highPrice: num0(t && t.high24h), lowPrice: num0(t && t.low24h), quoteVolume: num0(t && t.volCcy24h) };
  }],
  ['kucoin', async () => {
    const t = (await fetchJson('https://api.kucoin.com/api/v1/market/stats?symbol=TRX-USDT')).data || {};
    return { lastPrice: num0(t.last), priceChangePercent: (num0(t.changeRate) || 0) * 100, highPrice: num0(t.high), lowPrice: num0(t.low), quoteVolume: num0(t.volValue) };
  }],
  ['gate', async () => {
    const t = (await fetchJson('https://api.gateio.ws/api/v4/spot/tickers?currency_pair=TRX_USDT'))[0] || {};
    return { lastPrice: num0(t.last), priceChangePercent: num0(t.change_percentage) || 0, highPrice: num0(t.high_24h), lowPrice: num0(t.low_24h), quoteVolume: num0(t.quote_volume) };
  }],
  ['bybit', async () => {
    const t = (((await fetchJson('https://api.bybit.com/v5/market/tickers?category=spot&symbol=TRXUSDT')).result || {}).list || [])[0] || {};
    return { lastPrice: num0(t.lastPrice), priceChangePercent: (num0(t.price24hPcnt) || 0) * 100, highPrice: num0(t.highPrice24h), lowPrice: num0(t.lowPrice24h), quoteVolume: num0(t.turnover24h) };
  }],
  ['kraken', async () => {
    const r = (await fetchJson('https://api.kraken.com/0/public/Ticker?pair=TRXUSD')).result || {};
    const t = r[Object.keys(r)[0]] || {};
    const last = num0(t.c && t.c[0]), open = num0(t.o);
    return { lastPrice: last, priceChangePercent: open > 0 ? ((last - open) / open) * 100 : 0, highPrice: num0(t.h && t.h[1]), lowPrice: num0(t.l && t.l[1]), quoteVolume: num0(t.v && t.v[1]) * last };
  }],
  ['coingecko', async () => {
    const t = (await fetchJson('https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&ids=tron'))[0];
    return { lastPrice: num0(t && t.current_price), priceChangePercent: num0(t && t.price_change_percentage_24h) || 0, highPrice: num0(t && t.high_24h), lowPrice: num0(t && t.low_24h), quoteVolume: num0(t && t.total_volume) };
  }],
  ['binance', async () => {
    const t = await fetchJson('https://api.binance.com/api/v3/ticker/24hr?symbol=TRXUSDT');
    return { lastPrice: num0(t.lastPrice), priceChangePercent: num0(t.priceChangePercent) || 0, highPrice: num0(t.highPrice), lowPrice: num0(t.lowPrice), quoteVolume: num0(t.quoteVolume) };
  }],
];
async function priceResponse(ctx, debug = false) {
  const cache = caches.default;
  const key = new Request('https://price.internal/trx', { method: 'GET' });
  if (!debug) { const hit = await cache.match(key); if (hit) return hit; }
  const tried = [];
  for (const [name, get] of PROVIDERS) {
    try {
      const p = await get();
      if (p && p.lastPrice > 0) {
        for (const k of ['highPrice', 'lowPrice', 'quoteVolume']) if (!Number.isFinite(p[k])) p[k] = 0;
        tried.push(name + ':ok');
        const body = debug ? { ...p, provider: name, tried } : p;
        const out = new Response(JSON.stringify(body), { status: 200, headers: { 'Content-Type': 'application/json', 'Cache-Control': debug ? 'no-store' : 'public, max-age=30' } });
        if (!debug) ctx.waitUntil(cache.put(key, out.clone()));
        return out;
      }
      tried.push(name + ':empty');
    } catch (e) { tried.push(name + ':' + String((e && e.message) || 'err').slice(0, 30)); }
  }
  return new Response(JSON.stringify({ error: 'price_unavailable', tried }), { status: 502, headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' } });
}
function withCors(res, cors) {
  const h = new Headers(res.headers);
  for (const [k, v] of Object.entries(cors)) h.set(k, v);
  h.set('X-Content-Type-Options', 'nosniff');
  return new Response(res.body, { status: res.status, headers: h });
}
function tronHeaders(env) {
  const h = { Accept: 'application/json' };
  if (env.TRONGRID_API_KEY) h['TRON-PRO-API-KEY'] = env.TRONGRID_API_KEY;
  return h;
}

// ---------- FCM registration (authenticated) ----------
async function verifyOwner(address, message, signature) {
  if (!TRON_ADDR_RE.test(address)) return false;
  const signer = await recoverTronSigner(message, signature);
  return signer === address;
}
async function handleRegister(request, env, cors) {
  if (!env.WALLETS_KV) return json({ error: 'server_misconfigured' }, 500, cors);
  let body;
  try { body = JSON.parse(await readJsonBody(request)); } catch (_) { return json({ error: 'bad_request' }, 400, cors); }
  const { address, fcmToken, ts, sig } = body || {};
  if (typeof fcmToken !== 'string' || fcmToken.length < 40 || fcmToken.length > 4096 || !/^[\w:\-.]+$/.test(fcmToken)) return json({ error: 'bad_token' }, 400, cors);
  if (!Number.isFinite(ts) || Math.abs(Date.now() - ts) > SIG_WINDOW_MS) return json({ error: 'stale_request' }, 400, cors);
  const msg = `TGUARD-REGISTER|${address}|${await sha256Hex(fcmToken)}|${ts}`;
  if (!(await verifyOwner(address, msg, sig))) return json({ error: 'bad_signature' }, 401, cors);
  const prev = await env.WALLETS_KV.get(`wallet:${address}`);
  const old = prev ? JSON.parse(prev) : {};
  await env.WALLETS_KV.put(`wallet:${address}`, JSON.stringify({ address, fcmToken, lastChecked: old.lastChecked || Date.now(), sent: old.sent || [] }), { expirationTtl: KV_TTL });
  return json({ ok: true }, 200, cors);
}
async function handleUnregister(request, env, cors) {
  if (!env.WALLETS_KV) return json({ error: 'server_misconfigured' }, 500, cors);
  let body;
  try { body = JSON.parse(await readJsonBody(request)); } catch (_) { return json({ error: 'bad_request' }, 400, cors); }
  const { address, ts, sig } = body || {};
  if (!Number.isFinite(ts) || Math.abs(Date.now() - ts) > SIG_WINDOW_MS) return json({ error: 'stale_request' }, 400, cors);
  if (!(await verifyOwner(address, `TGUARD-UNREGISTER|${address}|${ts}`, sig))) return json({ error: 'bad_signature' }, 401, cors);
  await env.WALLETS_KV.delete(`wallet:${address}`);
  return json({ ok: true }, 200, cors);
}


// Tronscan requires an API key for every request (secret TRONSCAN_API_KEY, set in the Cloudflare dashboard)
const tronscanHeaders = env => (env.TRONSCAN_API_KEY ? { 'TRON-PRO-API-KEY': env.TRONSCAN_API_KEY } : {});

// ---------- token directory: Tronscan top tokens (+ SunSwap list when it is up), normalised, cached 1h ----------
const TRON_ADDR = /^T[1-9A-HJ-NP-Za-km-z]{33}$/;
const safeLogo = u => (typeof u === 'string' && u.startsWith('https://') && u.length < 400) ? u : '';
async function tokenListResponse(ctx, env) {
  const cache = caches.default;
  const key = new Request('https://tguard.internal/token-list-v2');
  const hit = await cache.match(key);
  if (hit) return hit;
  const map = new Map();
  const add = (address, symbol, name, decimals, logo, verified) => {
    if (!TRON_ADDR.test(address || '') || !symbol) return;
    const old = map.get(address);
    if (old) { if (!old.logoURI && logo) old.logoURI = safeLogo(logo); return; }
    map.set(address, { address, symbol: String(symbol).slice(0, 16), name: String(name || symbol).slice(0, 40), decimals: Number(decimals) || 0, logoURI: safeLogo(logo), verified: !!verified });
  };
  const sources = [];
  try {
    const j = await fetchJson('https://list.sunswap.com/tokens');
    const arr = Array.isArray(j) ? j : (j.tokens || j.data || []);
    for (const t of arr) add(t.address || t.contract || t.tokenAddress, t.symbol, t.name, t.decimals, t.logoURI || t.logoUrl || t.logo, true);
    sources.push('sunswap:' + arr.length);
  } catch (e) { sources.push('sunswap:' + String(e && e.message)); }
  try {
    const j = await fetchJson('https://apilist.tronscanapi.com/api/tokens/overview?start=0&limit=150&filter=trc20&verifier=all&order=desc&sort=volume24hInTrx', tronscanHeaders(env));
    let n = 0;
    for (const t of (j.tokens || [])) {
      const rep = String(t.reputation || t.level || '').toLowerCase();
      if (['3', '4', 'unsafe', 'suspicious', 'scam'].includes(rep)) continue;
      const verified = !!(t.vip || t.blueTag || t.isTop);
      if (!verified && Number(t.nrOfTokenHolders || 0) < 1000) continue;
      add(t.contractAddress, t.abbr, t.name, t.decimal, t.imgUrl, verified); n++;
    }
    sources.push('tronscan:' + n);
  } catch (e) { sources.push('tronscan:' + String(e && e.message)); }
  const tokens = [...map.values()];
  const res = new Response(JSON.stringify({ tokens, sources }), { status: 200, headers: { 'Content-Type': 'application/json', 'Cache-Control': tokens.length ? 'public, max-age=3600' : 'no-store' } });
  if (tokens.length) ctx.waitUntil(cache.put(key, res.clone()));
  return res;
}

async function tokenInfoResponse(contract, ctx, env) {
  const cache = caches.default;
  const key = new Request('https://tguard.internal/token-info-v1/' + contract);
  const hit = await cache.match(key);
  if (hit) return hit;
  let out = null;
  try {
    const j = await fetchJson('https://apilist.tronscanapi.com/api/token_trc20?contract=' + contract + '&showAll=1', tronscanHeaders(env));
    const t = (j.trc20_tokens || j.data || [])[0];
    if (t && (t.contract_address || contract) === contract) {
      const level = String(t.level == null ? '' : t.level);
      out = {
        contract, symbol: String(t.symbol || '').slice(0, 16), name: String(t.name || t.symbol || '').slice(0, 40),
        decimals: Number(t.decimals) || 0, logoURI: safeLogo(t.icon_url || t.imgUrl || ''),
        verified: !!(t.vip || t.blueTag || level === '2'), unsafe: ['3', '4'].includes(level), holders: Number(t.holders_count || 0)
      };
    }
  } catch (e) { out = { error: String(e && e.message) }; }
  const ok = out && !out.error;
  const res = new Response(JSON.stringify(out || { error: 'not_found' }), { status: 200, headers: { 'Content-Type': 'application/json', 'Cache-Control': ok ? 'public, max-age=3600' : 'no-store' } });
  if (ok) ctx.waitUntil(cache.put(key, res.clone()));
  return res;
}

// ---------- main fetch ----------
export default {
  async fetch(request, env, ctx) {
    const cors = corsFor(request, env);
    if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: cors });
    const ip = request.headers.get('CF-Connecting-IP') || 'unknown';
    if (limited(ip)) return json({ error: 'rate_limited' }, 429, cors, { 'Retry-After': '30' });

    const url = new URL(request.url);
    const path = url.pathname;

    try {
      if (path === '/' || path === '/health') return json({ ok: true, service: 'tguard-worker' }, 200, cors);

      if (path === '/api/register-fcm' && request.method === 'POST') { if (limited('reg:' + ip, 10)) return json({ error: 'rate_limited' }, 429, cors); return await handleRegister(request, env, cors); }
      if (path === '/api/unregister-fcm' && request.method === 'POST') { if (limited('reg:' + ip, 10)) return json({ error: 'rate_limited' }, 429, cors); return await handleUnregister(request, env, cors); }

      if (path === '/api/fee-config' && request.method === 'GET') {
        const num = (v, d) => { const n = parseFloat(v); return Number.isFinite(n) ? n : d; };
        return json({
          feePercent: Math.min(0.01, Math.max(0, num(env.FEE_PERCENT, 0.005))),
          tierLimit: Math.min(100000, Math.max(100, num(env.TIER_LIMIT, 5000))),
          flatFee: Math.min(50, Math.max(0, num(env.FLAT_FEE, 25))),
        }, 200, cors, { 'Cache-Control': 'public, max-age=60' });
      }

      if (path === '/api/features' && request.method === 'GET') {
        return json({ p2p: String(env.P2P_ENABLED == null ? '0' : env.P2P_ENABLED).trim() === '1' }, 200, cors, { 'Cache-Control': 'public, max-age=60' });
      }
      if (path === '/api/featured-tokens' && request.method === 'GET') {
        let list = [];
        try { list = JSON.parse(env.FEATURED_TOKENS || '[]'); } catch (_) {}
        return json(Array.isArray(list) ? list.slice(0, 50) : [], 200, cors, { 'Cache-Control': 'public, max-age=300' });
      }

      if (path === '/api/price' && request.method === 'GET') {
        return withCors(await priceResponse(ctx, url.searchParams.get('debug') === '1'), cors);
      }
      if (path === '/api/klines' && request.method === 'GET') {
        const symbol = url.searchParams.get('symbol') || 'TRXUSDT';
        const interval = url.searchParams.get('interval') || '1h';
        const limit = Math.min(500, Math.max(1, parseInt(url.searchParams.get('limit') || '100', 10) || 100));
        if (!KLINE_SYMBOLS.has(symbol) || !KLINE_INTERVALS.has(interval)) return json({ error: 'bad_params' }, 400, cors);
        return withCors(await cachedFetch(request, ctx, `https://api.binance.com/api/v3/klines?symbol=${symbol}&interval=${interval}&limit=${limit}`, 60), cors);
      }
      if (path === '/api/token-list' && request.method === 'GET') {
        return withCors(await tokenListResponse(ctx, env), cors);
      }
      if (path === '/api/sunswap-tokens' && request.method === 'GET') {
        return withCors(await cachedFetch(request, ctx, 'https://list.sunswap.com/tokens', 600), cors);
      }
      if (path === '/api/tronscan-search' && request.method === 'GET') {
        const q = (url.searchParams.get('query') || '').slice(0, 64);
        if (!/^[\w .\-]{1,64}$/.test(q)) return json({ error: 'bad_params' }, 400, cors);
        return withCors(await cachedFetch(request, ctx, `https://apilist.tronscanapi.com/api/tokens/overview?start=0&limit=40&filter=trc20&search=${encodeURIComponent(q)}`, 120, tronscanHeaders(env)), cors);
      }
      // one TRC20 token by contract: name, logo and Tronscan verification (used when a contract is pasted in the app)
      if (path === '/api/token-info' && request.method === 'GET') {
        const c = url.searchParams.get('contract') || '';
        if (!TRON_ADDR.test(c)) return json({ error: 'bad_params' }, 400, cors);
        return withCors(await tokenInfoResponse(c, ctx, env), cors);
      }

      // ---- TronGrid proxy (allow-listed) ----
      if (request.method === 'GET') {
        if (!GET_ALLOW.some(re => re.test(path))) return json({ error: 'not_found' }, 404, cors);
        const target = 'https://api.trongrid.io' + path + url.search;
        return withCors(await cachedFetch(request, ctx, target, 5, tronHeaders(env)), cors);
      }
      if (request.method === 'POST') {
        if (!POST_ALLOW.has(path)) return json({ error: 'not_found' }, 404, cors);
        const body = await readJsonBody(request);
        const res = await fetch('https://api.trongrid.io' + path, {
          method: 'POST',
          headers: { ...tronHeaders(env), 'Content-Type': 'application/json' },
          body,
        });
        return withCors(new Response(await res.text(), { status: res.status, headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' } }), cors);
      }
      return json({ error: 'method_not_allowed' }, 405, cors);
    } catch (err) {
      if (String(err && err.message) === 'too_large') return json({ error: 'too_large' }, 413, cors);
      return json({ error: 'server_error' }, 500, cors);
    }
  },

  // ---------- cron: incoming-deposit push notifications ----------
  async scheduled(event, env, ctx) {
    if (!env.WALLETS_KV || !env.FIREBASE_SERVICE_ACCOUNT) return;
    const batch = Math.max(1, Math.min(40, parseInt(env.BATCH || '20', 10) || 20));
    const cursor = (await env.WALLETS_KV.get('meta:cursor')) || undefined;
    const list = await env.WALLETS_KV.list({ prefix: 'wallet:', limit: batch, cursor });
    const nextCursor = list.list_complete ? '' : (list.cursor || '');
    if (nextCursor !== (cursor || '')) { try { await env.WALLETS_KV.put('meta:cursor', nextCursor); } catch (_) {} }
    if (!list.keys.length) return;

    const sa = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT);
    const accessToken = await getFirebaseAccessToken(sa);
    if (!accessToken) return;
    const headers = tronHeaders(env);

    for (const key of list.keys) {
      const raw = await env.WALLETS_KV.get(key.name);
      if (!raw) continue;
      const record = JSON.parse(raw);
      const { address, fcmToken, lastChecked } = record;
      if (!TRON_ADDR_RE.test(address || '')) { await env.WALLETS_KV.delete(key.name); continue; }
      let newestTs = lastChecked || Date.now();
      let dead = false;
      const sent = Array.isArray(record.sent) ? record.sent : [];
      const toSend = [];
      const queue = (id, title, body, data) => { if (id && sent.includes(id)) return; if (id) sent.unshift(id); toSend.push({ title, body, data }); };

      try {
        const r = await fetch(`https://api.trongrid.io/v1/accounts/${address}/transactions/trc20?only_to=true&contract_address=${USDT_CONTRACT}&min_timestamp=${newestTs + 1}&limit=5`, { headers });
        if (r.ok) {
          for (const tx of (await r.json()).data || []) {
            const amount = (Number(tx.value) / 1e6).toFixed(2);
            if (tx.block_timestamp > newestTs) newestTs = tx.block_timestamp;
            queue(String(tx.transaction_id || ''), 'تم استلام حوالة USDT جديدة 💰', `وصلك ${amount} USDT إلى محفظتك في T-Guard Wallet`, { txHash: String(tx.transaction_id || ''), amount, token: 'USDT' });
          }
        }
      } catch (_) {}
      try {
        const r = await fetch(`https://api.trongrid.io/v1/accounts/${address}/transactions?only_to=true&min_timestamp=${newestTs + 1}&limit=5`, { headers });
        if (r.ok) {
          for (const tx of (await r.json()).data || []) {
            const c = tx.raw_data && tx.raw_data.contract && tx.raw_data.contract[0];
            if (c && c.type === 'TransferContract') {
              const amt = (Number((c.parameter && c.parameter.value && c.parameter.value.amount) || 0) / 1e6).toFixed(2);
              const ts = tx.block_timestamp || newestTs;
              if (Number(amt) >= 0.01) {
                if (ts > newestTs) newestTs = ts;
                queue(String(tx.txID || ''), 'تم استلام حوالة TRX جديدة ⚡', `وصلك ${amt} TRX إلى محفظتك في T-Guard Wallet`, { txHash: String(tx.txID || ''), amount: amt, token: 'TRX' });
              }
            }
          }
        }
      } catch (_) {}

      // persist progress BEFORE sending, so a failed save can never cause repeated notifications
      if (newestTs > (lastChecked || 0) || toSend.length) {
        record.lastChecked = newestTs;
        record.sent = sent.slice(0, 30);
        try { await env.WALLETS_KV.put(key.name, JSON.stringify(record), { expirationTtl: KV_TTL }); } catch (_) { continue; }
      }
      for (const m of toSend) {
        const st = await sendFcm(sa.project_id, accessToken, fcmToken, m.title, m.body, m.data);
        if (st === 404 || st === 400) dead = true;
      }
      if (dead) await env.WALLETS_KV.delete(key.name);
    }
  },
};

// ---------- Firebase Cloud Messaging v1 ----------
async function getFirebaseAccessToken(sa) {
  const now = Math.floor(Date.now() / 1000);
  const header = b64url(JSON.stringify({ alg: 'RS256', typ: 'JWT' }));
  const payload = b64url(JSON.stringify({ iss: sa.client_email, scope: 'https://www.googleapis.com/auth/firebase.messaging', aud: 'https://oauth2.googleapis.com/token', iat: now, exp: now + 3600 }));
  const input = `${header}.${payload}`;
  const key = await importPrivateKey(sa.private_key);
  const sig = await crypto.subtle.sign('RSASSA-PKCS1-v1_5', key, new TextEncoder().encode(input));
  const res = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: `grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=${input}.${b64urlBytes(new Uint8Array(sig))}`,
  });
  return (await res.json()).access_token;
}
async function sendFcm(projectId, accessToken, token, title, body, data) {
  const res = await fetch(`https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`, {
    method: 'POST', headers: { Authorization: `Bearer ${accessToken}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ message: { token, notification: { title, body }, android: { priority: 'high', notification: { channel_id: 'tguard_transactions', sound: 'default' } }, data } }),
  });
  return res.status;
}
async function importPrivateKey(pem) {
  const clean = pem.replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, '');
  const bin = atob(clean); const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return crypto.subtle.importKey('pkcs8', bytes.buffer, { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' }, false, ['sign']);
}
function b64url(str) { return btoa(unescape(encodeURIComponent(str))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, ''); }
function b64urlBytes(bytes) { let s = ''; for (let i = 0; i < bytes.length; i++) s += String.fromCharCode(bytes[i]); return btoa(s).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, ''); }
