/* T-Guard: fingerprint unlock next to the PIN.
   The PIN is stored only as ciphertext from the TGBiometric plugin (Android Keystore key usable only right
   after a STRONG biometric check, destroyed when fingerprints change). A successful scan decrypts the PIN and
   feeds it into the normal PIN path, so lockout counters, vault decryption and everything else stay the same. */
(function () {
  'use strict';
  var KEY = 'tg_bio_v1';
  var EXTRA = {
    ar: { set_bio_label: 'الفتح بالبصمة', set_bio_hint: 'استخدم بصمتك بدل إدخال الرمز', pin_use_bio: 'استخدم البصمة',
      bio_prompt_title: 'تأكيد الهوية', bio_prompt_sub: 'المس مستشعر البصمة', bio_enable_sub: 'المس المستشعر لتفعيل الفتح بالبصمة', bio_use_pin: 'استخدم الرمز',
      toast_bio_on: 'تم تفعيل الفتح بالبصمة', toast_bio_off: 'تم إيقاف الفتح بالبصمة', toast_bio_na: 'البصمة غير متاحة، أو لا توجد بصمة مسجلة في الجهاز',
      toast_bio_invalid: 'تغيّرت البصمات المسجلة في جهازك، فأوقفنا الفتح بالبصمة. أدخل الرمز ثم أعد تفعيلها',
      toast_bio_reset: 'تغيّر الرمز، فأوقفنا الفتح بالبصمة. أعد تفعيلها من الإعدادات', toast_bio_fail: 'تعذّر استخدام البصمة، أدخل الرمز' },
    en: { set_bio_label: 'Fingerprint unlock', set_bio_hint: 'Use your fingerprint instead of typing the PIN', pin_use_bio: 'Use fingerprint',
      bio_prompt_title: 'Confirm it\'s you', bio_prompt_sub: 'Touch the fingerprint sensor', bio_enable_sub: 'Touch the sensor to turn on fingerprint unlock', bio_use_pin: 'Use PIN',
      toast_bio_on: 'Fingerprint unlock is on', toast_bio_off: 'Fingerprint unlock is off', toast_bio_na: 'Fingerprint is not available, or no fingerprint is enrolled on this device',
      toast_bio_invalid: 'Your device fingerprints changed, so fingerprint unlock was turned off. Enter your PIN, then turn it on again',
      toast_bio_reset: 'Your PIN changed, so fingerprint unlock was turned off. Turn it on again in Settings', toast_bio_fail: 'Fingerprint could not be used, enter your PIN' }
  };
  Object.keys(EXTRA).forEach(function (l) { if (TRANSLATIONS[l]) Object.assign(TRANSLATIONS[l], EXTRA[l]); });

  function $(id) { return document.getElementById(id); }
  function P() { try { return getCapacitorPlugin('TGBiometric'); } catch (_) { return null; } }
  function blob() { try { return localStorage.getItem(KEY) || ''; } catch (_) { return ''; } }
  function isOn() { return !!blob(); }
  var available = false, busy = false, lastPin = null;

  async function turnOff(silentMsgKey) {
    try { localStorage.removeItem(KEY); } catch (_) {}
    try { var p = P(); if (p) await p.disable(); } catch (_) {}
    var btn = $('pinBioBtn'); if (btn) btn.classList.add('hidden');
    paint();
    if (silentMsgKey) showToast(t(silentMsgKey));
  }

  function paint() {
    var row = $('bioRow'), b = $('bioToggle');
    if (row) row.classList.toggle('hidden', !(available || isOn()));
    if (b) {
      var on = isOn();
      b.setAttribute('dir', 'ltr');
      b.classList.toggle('emerald-gradient', on);
      b.classList.toggle('bg-slate-800', !on);
      b.classList.toggle('border', !on);
      b.classList.toggle('border-white/10', !on);
      b.setAttribute('aria-pressed', on ? 'true' : 'false');
      var k = b.firstElementChild; if (k) k.classList.toggle('translate-x-5', on);
    }
  }

  // remember the PIN for a few seconds after it was verified, only so the "turn on" step can encrypt it
  ['verifyPin', 'unlockWithPin'].forEach(function (name) {
    var orig = window[name];
    if (typeof orig !== 'function') return;
    window[name] = async function (pin) {
      var r = await orig.apply(this, arguments);
      lastPin = { pin: String(pin), ts: Date.now() };
      return r;
    };
  });
  function takePin() { var x = lastPin; lastPin = null; return (x && Date.now() - x.ts < 15000) ? x.pin : ''; }

  // a new PIN makes the stored one useless: switch fingerprint off and say so
  if (typeof window.createVaultWithPin === 'function') {
    var origCreate = window.createVaultWithPin;
    window.createVaultWithPin = async function () {
      var r = await origCreate.apply(this, arguments);
      if (isOn()) await turnOff('toast_bio_reset');
      return r;
    };
  }

  window.toggleBiometric = async function () {
    if (isOn()) { await turnOff('toast_bio_off'); return; }
    var p = P();
    if (!p) return showToast(t('toast_bio_na'));
    try { var st = await p.status(); if (!st || !st.available) return showToast(t('toast_bio_na')); }
    catch (_) { return showToast(t('toast_bio_na')); }
    openPinOverlay('verify_action', async function () {
      var pin = takePin();
      if (!pin) return;
      try {
        var r = await p.enable({ secret: pin, title: t('bio_prompt_title'), subtitle: t('bio_enable_sub'), cancel: t('pin_cancel') });
        if (r && r.value) { localStorage.setItem(KEY, r.value); showToast(t('toast_bio_on')); }
      } catch (e) {
        if (!/cancelled/.test(String(e && e.message))) showToast(t('toast_bio_fail'));
      }
      paint();
    }, true, false);
  };

  window.bioUnlockNow = async function () {
    var p = P(), b = blob();
    if (busy || !p || !b) return;
    if (pinBusy) return;
    busy = true;
    try {
      var r = await p.unlock({ value: b, title: t('bio_prompt_title'), subtitle: t('bio_prompt_sub'), cancel: t('bio_use_pin') });
      var pin = String((r && r.value) || '');
      if (!new RegExp('^\\d{' + PIN_LEN + '}$').test(pin)) throw new Error('bad_secret');
      var ov = $('pinOverlay');
      if (!ov || ov.classList.contains('hidden')) return;
      pinBuffer = pin; renderPinDots();
      await evaluatePinInput();
      lastPin = null;
      // still on the PIN screen after a decrypted PIN => it no longer matches (PIN changed elsewhere)
      if (ov && !ov.classList.contains('hidden') && !pinBusy) await turnOff('toast_bio_reset');
    } catch (e) {
      var m = String((e && e.message) || e);
      if (/invalidated|no_key/.test(m)) await turnOff('toast_bio_invalid');
      else if (!/cancelled/.test(m)) showToast(t('toast_bio_fail'));
    } finally { busy = false; }
  };

  // show the fingerprint button on the PIN screen and start the scan automatically
  var origOpen = window.openPinOverlay;
  if (typeof origOpen === 'function') {
    window.openPinOverlay = function (mode) {
      var r = origOpen.apply(this, arguments);
      var use = isOn() && !!P() && (mode === 'unlock' || mode === 'verify_action');
      var btn = $('pinBioBtn'); if (btn) btn.classList.toggle('hidden', !use);
      if (use) setTimeout(function () { window.bioUnlockNow(); }, 250);
      return r;
    };
  }

  // the scan can't start while the app is in the background; start it when the user comes back to the PIN screen
  document.addEventListener('visibilitychange', function () {
    if (document.visibilityState !== 'visible' || !isOn()) return;
    var ov = $('pinOverlay'), btn = $('pinBioBtn');
    if (ov && !ov.classList.contains('hidden') && btn && !btn.classList.contains('hidden')) setTimeout(function () { window.bioUnlockNow(); }, 300);
  });

  async function init() {
    var p = P();
    if (p) { try { var st = await p.status(); available = !!(st && st.available); } catch (_) { available = false; } }
    paint();
    if (typeof changeLanguage === 'function') {
      var orig = changeLanguage;
      window.changeLanguage = function () { var r = orig.apply(this, arguments); try { paint(); } catch (_) {} return r; };
    }
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init); else init();
})();
