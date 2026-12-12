const USDT_CONTRACT = 'TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t';
const ALLOWED_ORIGINS = ['https://localhost', 'capacitor://localhost', 'http://localhost'];
const ALLOWED_GET_PREFIXES = [
  '/v1/accounts/',
  '/api/fee-config',
  '/api/featured-tokens'
];
const ALLOWED_POST_PATHS = [
  '/api/register-fcm',
  '/wallet/getaccountresource',
  '/wallet/broadcasttransaction'
];
const MAX_BODY_BYTES = 16384;
const MAX_TIMESTAMP_DRIFT_MS = 300000;
const NINETY_DAYS_MS = 90 * 24 * 60 * 60 * 1000;

function getCorsHeaders(request) {
  const origin = request.headers.get('Origin') || '';
  const allowedOrigin = ALLOWED_ORIGINS.includes(origin) ? origin : ALLOWED_ORIGINS[0];
  return {
    'Access-Control-Allow-Origin': allowedOrigin,
    'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Accept',
    'Vary': 'Origin'
  };
}

function isAllowedGetPath(pathname) {
  return ALLOWED_GET_PREFIXES.some((prefix) => pathname.startsWith(prefix));
}

function isValidTronAddress(addr) {
  return typeof addr === 'string' && /^T[1-9A-HJ-NP-Za-km-z]{33}$/.test(addr);
}

function isAccountBalancePath(pathname) {
  return /^\/v1\/accounts\/T[1-9A-HJ-NP-Za-km-z]{33}$/.test(pathname);
}

async function verifySignatureStub(address, fcmToken, timestamp, signature) {
  if (!isValidTronAddress(address) || typeof fcmToken !== 'string' || fcmToken.length < 20) {
    return false;
  }
  if (typeof timestamp !== 'number' || Math.abs(Date.now() - timestamp) > MAX_TIMESTAMP_DRIFT_MS) {
    return false;
  }
  return typeof signature === 'string' && /^[0-9a-fA-F]{128,132}$/.test(signature.trim());
}

async function hashTokenFingerprint(token) {
  const buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(token));
  return Array.from(new Uint8Array(buf)).map((b) => b.toString(16).padStart(2, '0')).join('').slice(0, 24);
}

export default {
  async fetch(request, env, ctx) {
    const corsHeaders = getCorsHeaders(request);

    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: corsHeaders });
    }

    if (request.method !== 'GET' && request.method !== 'POST') {
      return new Response(JSON.stringify({ error: 'Method not allowed' }), {
        status: 405,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' }
      });
    }

    const contentLength = Number(request.headers.get('Content-Length') || '0');
    if (contentLength > MAX_BODY_BYTES) {
      return new Response(JSON.stringify({ error: 'Payload too large' }), {
        status: 413,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' }
      });
    }

    const url = new URL(request.url);

    if (url.pathname === '/api/register-fcm' && request.method === 'POST') {
      try {
        const rawBody = await request.text();
        if (rawBody.length > MAX_BODY_BYTES) {
          return new Response(JSON.stringify({ error: 'Payload too large' }), {
            status: 413,
            headers: { ...corsHeaders, 'Content-Type': 'application/json' }
          });
        }
        const { address, fcmToken, timestamp, signature } = JSON.parse(rawBody || '{}');
        const validSig = await verifySignatureStub(address, fcmToken, Number(timestamp), signature);
        if (!validSig) {
          return new Response(JSON.stringify({ error: 'Unauthorized registration' }), {
            status: 401,
            headers: { ...corsHeaders, 'Content-Type': 'application/json' }
          });
        }
        if (!env.WALLETS_KV) {
          return new Response(JSON.stringify({ error: 'Service unavailable' }), {
            status: 503,
            headers: { ...corsHeaders, 'Content-Type': 'application/json' }
          });
        }

        const existingRaw = await env.WALLETS_KV.get(`wallet:${address}`);
        const existing = existingRaw ? JSON.parse(existingRaw) : {};
        const tokenFp = await hashTokenFingerprint(fcmToken);
        const now = Date.now();
        const record = {
          address,
          fcmToken,
          tokenFp,
          lastChecked: existing.lastChecked || now,
          expiresAt: now + NINETY_DAYS_MS
        };
        await env.WALLETS_KV.put(`wallet:${address}`, JSON.stringify(record));

        return new Response(JSON.stringify({ ok: true }), {
          status: 200,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' }
        });
      } catch (_) {
        return new Response(JSON.stringify({ error: 'Request failed' }), {
          status: 500,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' }
        });
      }
    }

    if (url.pathname === '/api/fee-config' && request.method === 'GET') {
      const feeConfig = {
        feePercent: env.FEE_PERCENT ? parseFloat(env.FEE_PERCENT) : 0.005,
        minFee: env.MIN_FEE ? parseFloat(env.MIN_FEE) : 0.50,
        maxFee: env.MAX_FEE ? parseFloat(env.MAX_FEE) : 25.00,
        feeAddress: env.FEE_ADDRESS || ''
      };
      return new Response(JSON.stringify(feeConfig), {
        status: 200,
        headers: {
          ...corsHeaders,
          'Content-Type': 'application/json',
          'Cache-Control': 'public, max-age=60'
        }
      });
    }

    if (url.pathname === '/api/featured-tokens' && request.method === 'GET') {
      return new Response(JSON.stringify([]), {
        status: 200,
        headers: {
          ...corsHeaders,
          'Content-Type': 'application/json',
          'Cache-Control': 'public, max-age=60'
        }
      });
    }

    if (request.method === 'GET') {
      if (!isAllowedGetPath(url.pathname)) {
        return new Response(JSON.stringify({ error: 'Forbidden path' }), {
          status: 403,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' }
        });
      }

      const targetUrl = 'https://api.trongrid.io' + url.pathname + url.search;
      const skipCache = isAccountBalancePath(url.pathname);

      if (!skipCache) {
        const cache = caches.default;
        const cacheKey = new Request(targetUrl, { method: 'GET' });
        const cachedResponse = await cache.match(cacheKey);
        if (cachedResponse) {
          return cachedResponse;
        }
      }

      const proxyHeaders = new Headers({ Accept: 'application/json' });
      if (env.TRONGRID_API_KEY) {
        proxyHeaders.set('TRON-PRO-API-KEY', env.TRONGRID_API_KEY);
      }

      const controller = new AbortController();
      const timeoutId = setTimeout(() => controller.abort(), 8000);
      try {
        const response = await fetch(targetUrl, {
          method: 'GET',
          headers: proxyHeaders,
          signal: controller.signal
        });
        const body = await response.text();
        const finalResponse = new Response(body, {
          status: response.status,
          headers: {
            ...corsHeaders,
            'Content-Type': response.headers.get('Content-Type') || 'application/json',
            'Cache-Control': (!skipCache && response.ok) ? 'public, max-age=5' : 'no-store'
          }
        });
        if (!skipCache && response.ok) {
          ctx.waitUntil(caches.default.put(new Request(targetUrl, { method: 'GET' }), finalResponse.clone()));
        }
        return finalResponse;
      } catch (_) {
        return new Response(JSON.stringify({ error: 'Upstream timeout' }), {
          status: 504,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' }
        });
      } finally {
        clearTimeout(timeoutId);
      }
    }

    if (!ALLOWED_POST_PATHS.includes(url.pathname)) {
      return new Response(JSON.stringify({ error: 'Forbidden path' }), {
        status: 403,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' }
      });
    }

    try {
      const rawBody = await request.text();
      if (rawBody.length > MAX_BODY_BYTES) {
        return new Response(JSON.stringify({ error: 'Payload too large' }), {
          status: 413,
          headers: { ...corsHeaders, 'Content-Type': 'application/json' }
        });
      }
      const proxyHeaders = new Headers({
        Accept: 'application/json',
        'Content-Type': 'application/json'
      });
      if (env.TRONGRID_API_KEY) {
        proxyHeaders.set('TRON-PRO-API-KEY', env.TRONGRID_API_KEY);
      }

      const controller = new AbortController();
      const timeoutId = setTimeout(() => controller.abort(), 8000);
      const response = await fetch('https://api.trongrid.io' + url.pathname + url.search, {
        method: 'POST',
        headers: proxyHeaders,
        body: rawBody,
        signal: controller.signal
      });
      clearTimeout(timeoutId);
      return new Response(await response.text(), {
        status: response.status,
        headers: {
          ...corsHeaders,
          'Content-Type': response.headers.get('Content-Type') || 'application/json'
        }
      });
    } catch (_) {
      return new Response(JSON.stringify({ error: 'Broadcast failed' }), {
        status: 502,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' }
      });
    }
  },

  async scheduled(event, env, ctx) {
    if (!env.WALLETS_KV || !env.FIREBASE_SERVICE_ACCOUNT) return;

    const list = await env.WALLETS_KV.list({ prefix: 'wallet:', limit: 50 });
    if (!list.keys.length) return;

    const accessToken = await getFirebaseAccessToken(env.FIREBASE_SERVICE_ACCOUNT);
    const serviceAccount = JSON.parse(env.FIREBASE_SERVICE_ACCOUNT);
    const headers = { Accept: 'application/json' };
    if (env.TRONGRID_API_KEY) headers['TRON-PRO-API-KEY'] = env.TRONGRID_API_KEY;

    const now = Date.now();
    for (const key of list.keys) {
      const raw = await env.WALLETS_KV.get(key.name);
      if (!raw) continue;
      const record = JSON.parse(raw);
      if (record.expiresAt && now > record.expiresAt) {
        await env.WALLETS_KV.delete(key.name);
        continue;
      }

      const { address, fcmToken, lastChecked } = record;
      let newestTs = lastChecked || now;

      try {
        const trc20Url = `https://api.trongrid.io/v1/accounts/${address}/transactions/trc20?only_to=true&contract_address=${USDT_CONTRACT}&min_timestamp=${newestTs + 1}&limit=5`;
        const res = await fetch(trc20Url, { headers });
        if (res.ok) {
          const json = await res.json();
          for (const tx of json.data || []) {
            const amount = (Number(tx.value) / 1e6).toFixed(2);
            if (tx.block_timestamp > newestTs) newestTs = tx.block_timestamp;
            await sendFcmNotification(
              serviceAccount.project_id,
              accessToken,
              fcmToken,
              'تم استلام حوالة USDT جديدة',
              `وصلك ${amount} USDT إلى محفظتك في T-Guard Wallet`,
              { txHash: tx.transaction_id, amount, token: 'USDT' }
            );
          }
        }
      } catch (_) {}

      try {
        const trxUrl = `https://api.trongrid.io/v1/accounts/${address}/transactions?only_to=true&min_timestamp=${newestTs + 1}&limit=5`;
        const resTrx = await fetch(trxUrl, { headers });
        if (resTrx.ok) {
          const jsonTrx = await resTrx.json();
          for (const tx of jsonTrx.data || []) {
            const contract = tx.raw_data && tx.raw_data.contract && tx.raw_data.contract[0];
            if (contract && contract.type === 'TransferContract') {
              const val = contract.parameter && contract.parameter.value ? contract.parameter.value : {};
              const amountTrx = (Number(val.amount || 0) / 1e6).toFixed(2);
              const ts = tx.block_timestamp || newestTs;
              if (Number(amountTrx) >= 0.01) {
                if (ts > newestTs) newestTs = ts;
                await sendFcmNotification(
                  serviceAccount.project_id,
                  accessToken,
                  fcmToken,
                  'تم استلام حوالة TRX جديدة',
                  `وصلك ${amountTrx} TRX إلى محفظتك في T-Guard Wallet`,
                  { txHash: tx.txID || '', amount: amountTrx, token: 'TRX' }
                );
              }
            }
          }
        }
      } catch (_) {}

      if (newestTs > (lastChecked || 0)) {
        record.lastChecked = newestTs;
        await env.WALLETS_KV.put(key.name, JSON.stringify(record));
      }
    }
  }
};

async function getFirebaseAccessToken(serviceAccountJson) {
  const sa = JSON.parse(serviceAccountJson);
  const now = Math.floor(Date.now() / 1000);
  const header = b64url(JSON.stringify({ alg: 'RS256', typ: 'JWT' }));
  const payload = b64url(JSON.stringify({
    iss: sa.client_email,
    scope: 'https://www.googleapis.com/auth/firebase.messaging',
    aud: 'https://oauth2.googleapis.com/token',
    iat: now,
    exp: now + 3600
  }));

  const signingInput = `${header}.${payload}`;
  const key = await importPrivateKey(sa.private_key);
  const signature = await crypto.subtle.sign(
    'RSASSA-PKCS1-v1_5',
    key,
    new TextEncoder().encode(signingInput)
  );
  const jwt = `${signingInput}.${b64urlBytes(new Uint8Array(signature))}`;

  const tokenRes = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: `grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=${jwt}`
  });
  const tokenData = await tokenRes.json();
  return tokenData.access_token;
}

async function sendFcmNotification(projectId, accessToken, fcmToken, title, body, data) {
  await fetch(`https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${accessToken}`,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      message: {
        token: fcmToken,
        notification: { title, body },
        android: {
          priority: 'high',
          notification: {
            channel_id: 'tguard_transactions',
            sound: 'default'
          }
        },
        data
      }
    })
  });
}

async function importPrivateKey(pem) {
  const clean = pem.replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, '');
  const binary = atob(clean);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return crypto.subtle.importKey(
    'pkcs8',
    bytes.buffer,
    { name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256' },
    false,
    ['sign']
  );
}

function b64url(str) {
  return btoa(unescape(encodeURIComponent(str))).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function b64urlBytes(bytes) {
  let binary = '';
  for (let i = 0; i < bytes.length; i++) binary += String.fromCharCode(bytes[i]);
  return btoa(binary).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}
