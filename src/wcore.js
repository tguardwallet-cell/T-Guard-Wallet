/* T-Guard: Wallet Core phase 1 — read-only check that the native engine (Trust Wallet Core, C++/Rust) derives
   exactly the same TRON address as the current wallet. It changes nothing: no storage of secrets, no signing.
   The result appears as one line in Settings > Security check. */
(function () {
  'use strict';
  var EXTRA = {
    ar: { chk_wc_ok: 'المحرك الأصلي (Wallet Core): العنوان مطابق', chk_wc_bad: 'المحرك الأصلي (Wallet Core): العنوان غير مطابق', chk_wc_na: 'المحرك الأصلي (Wallet Core): لم يُحمَّل', chk_wc_wait: 'المحرك الأصلي (Wallet Core): جارٍ الفحص…', chk_wc_err: 'المحرك الأصلي (Wallet Core): تعذّر الفحص ({e})' },
    en: { chk_wc_ok: 'Native engine (Wallet Core): address matches', chk_wc_bad: 'Native engine (Wallet Core): address does NOT match', chk_wc_na: 'Native engine (Wallet Core): not loaded', chk_wc_wait: 'Native engine (Wallet Core): checking…', chk_wc_err: 'Native engine (Wallet Core): check failed ({e})' }
  };
  Object.keys(EXTRA).forEach(function (l) { if (TRANSLATIONS[l]) Object.assign(TRANSLATIONS[l], EXTRA[l]); });

  function P() { try { return getCapacitorPlugin('TGWalletCore'); } catch (_) { return null; } }
  var state = { addr: '', status: '', err: '' }, running = false;

  async function check() {
    var p = P();
    if (!p || running || typeof currentAddress === 'undefined' || !currentAddress) return;
    if (state.addr === currentAddress && state.status && state.status !== 'wait') return;
    var mn = (typeof currentMnemonic !== 'undefined' && currentMnemonic) ? String(currentMnemonic).trim() : '';
    var pk = (typeof currentPrivateKey !== 'undefined' && currentPrivateKey) ? String(currentPrivateKey) : '';
    if (!mn && !pk) return;
    running = true; state = { addr: currentAddress, status: 'wait', err: '' }; paint();
    try {
      var info = await p.info();
      if (!info || !info.loaded) { state.status = 'na'; return; }
      var r = await p.tronAddress(mn ? { mnemonic: mn } : { privateKey: pk });
      state.status = (r && r.address === state.addr) ? 'ok' : 'bad';
    } catch (e) {
      state.status = 'err'; state.err = String((e && e.message) || e).slice(0, 30);
    } finally { running = false; paint(); }
  }

  function line() {
    if (!P() || !state.status || (typeof currentAddress !== 'undefined' && state.addr !== currentAddress)) return null;
    if (state.status === 'ok') return [true, t('chk_wc_ok')];
    if (state.status === 'wait') return [true, t('chk_wc_wait')];
    if (state.status === 'na') return [false, t('chk_wc_na')];
    if (state.status === 'bad') return [false, t('chk_wc_bad')];
    return [false, t('chk_wc_err').replace('{e}', state.err)];
  }

  var orig = window.renderSecurityCheckup;
  function paint() { try { if (typeof window.renderSecurityCheckup === 'function') window.renderSecurityCheckup(); } catch (_) {} }
  window.renderSecurityCheckup = function () {
    var r = typeof orig === 'function' ? orig.apply(this, arguments) : undefined;
    var ul = document.getElementById('securityCheckup'), l = line();
    if (ul && l) {
      var li = document.createElement('li');
      li.className = 'flex items-start gap-2 ' + (l[0] ? 'text-emerald-400' : 'text-amber-400');
      var i = document.createElement('span'); i.className = 'font-extrabold shrink-0'; i.textContent = l[0] ? '✓' : '!';
      var s = document.createElement('span'); s.className = 'text-slate-300'; s.textContent = l[1];
      li.appendChild(i); li.appendChild(s); ul.appendChild(li);
    }
    return r;
  };

  // runs once per wallet after it is unlocked (and again if the user switches wallet)
  setInterval(check, 3000);
})();
