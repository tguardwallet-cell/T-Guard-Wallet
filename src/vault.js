/* T-Guard Vault: PIN-derived AES-256-GCM encryption for wallet secrets.
 * Pure WebCrypto - no DOM, so it can be unit-tested in Node. */
(function (root) {
  'use strict';
  var PBKDF2_ITER = 600000;          // OWASP 2023 minimum for PBKDF2-HMAC-SHA256
  var te = new TextEncoder(), td = new TextDecoder();
  var subtle = (root.crypto || {}).subtle;

  function b64(buf) { var b = new Uint8Array(buf), s = ''; for (var i = 0; i < b.length; i++) s += String.fromCharCode(b[i]); return btoa(s); }
  function unb64(s) { var r = atob(s), b = new Uint8Array(r.length); for (var i = 0; i < r.length; i++) b[i] = r.charCodeAt(i); return b; }

  async function deriveKey(pin, salt, iter) {
    var base = await subtle.importKey('raw', te.encode(String(pin)), 'PBKDF2', false, ['deriveKey']);
    return subtle.deriveKey({ name: 'PBKDF2', salt: salt, iterations: iter, hash: 'SHA-256' }, base,
      { name: 'AES-GCM', length: 256 }, false, ['encrypt', 'decrypt']);
  }

  async function encryptWithKey(obj, key, saltB64, iter) {
    var iv = root.crypto.getRandomValues(new Uint8Array(12));
    var ct = await subtle.encrypt({ name: 'AES-GCM', iv: iv, additionalData: te.encode('tguard-vault-v2') }, key, te.encode(JSON.stringify(obj)));
    return JSON.stringify({ v: 2, it: iter, s: saltB64, i: b64(iv), c: b64(ct) });
  }

  var Vault = {
    ITER: PBKDF2_ITER,
    /** Create a brand-new vault. Returns { blob, key }. */
    async create(obj, pin) {
      var salt = root.crypto.getRandomValues(new Uint8Array(16));
      var saltB64 = b64(salt);
      var key = await deriveKey(pin, salt, PBKDF2_ITER);
      return { blob: await encryptWithKey(obj, key, saltB64, PBKDF2_ITER), key: key, salt: saltB64, it: PBKDF2_ITER };
    },
    /** Open a vault. Throws Error('BAD_PIN') when the PIN is wrong or data was tampered with. */
    async open(blob, pin) {
      var p = JSON.parse(blob);
      if (!p || p.v !== 2) throw new Error('BAD_VAULT');
      var it = Number(p.it);
      if (!(it >= 100000 && it <= 5000000)) throw new Error('BAD_VAULT');
      var key = await deriveKey(pin, unb64(p.s), it);
      var pt;
      try {
        pt = await subtle.decrypt({ name: 'AES-GCM', iv: unb64(p.i), additionalData: te.encode('tguard-vault-v2') }, key, unb64(p.c));
      } catch (_) { throw new Error('BAD_PIN'); }
      return { data: JSON.parse(td.decode(pt)), key: key, salt: p.s, it: it };
    },
    /** Re-encrypt with an already derived key (fresh IV each time). */
    async save(obj, session) { return encryptWithKey(obj, session.key, session.salt, session.it); },

    /* ---- PIN policy ---- */
    isWeakPin(pin) {
      pin = String(pin);
      if (!/^\d{6}$/.test(pin)) return true;
      if (/^(\d)\1{5}$/.test(pin)) return true;                       // 111111
      var asc = '0123456789', desc = '9876543210';
      if (asc.indexOf(pin) !== -1 || desc.indexOf(pin) !== -1) return true; // 123456 / 654321
      if (/^(\d\d)\1\1$/.test(pin) || /^(\d\d\d)\1$/.test(pin)) return true; // 121212 / 123123
      return ['000000', '123123', '112233', '101010', '696969', '654321', '121212', '159753', '147258', '202020'].indexOf(pin) !== -1;
    },

    /* ---- Failed-attempt throttling (state kept by caller; returns new state) ---- */
    lockSeconds(fails) {
      if (fails < 5) return 0;
      return Math.min(3600, 30 * Math.pow(2, fails - 5));            // 30s,60s,2m,4m ... 1h
    }
  };

  if (typeof module !== 'undefined' && module.exports) module.exports = Vault; else root.TGVault = Vault;
})(typeof globalThis !== 'undefined' ? globalThis : window);
