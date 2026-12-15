/* T-Guard features: bundled token logos, contacts (Activity tab), transaction details, backup screen, paste button.
   Loaded after app.js/extras.js. No inline handlers (CSP): everything is wired through data-click. */
(function () {
  'use strict';
  var TRON_ADDR = /T[1-9A-HJ-NP-Za-km-z]{33}/;
  function $(id) { return document.getElementById(id); }
  function esc(x) { return (typeof escapeHtml === 'function') ? escapeHtml(String(x == null ? '' : x)) : String(x == null ? '' : x).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function short(a, n) { a = String(a || ''); n = n || 6; return a.length > 2 * n + 3 ? a.slice(0, n) + '...' + a.slice(-5) : a; }
  function validAddr(a) { try { return !!(tronWebInstance && tronWebInstance.isAddress(a)); } catch (_) { return false; } }
  function copyText(text) {
    try { if (navigator.clipboard) navigator.clipboard.writeText(text).catch(function () {}); } catch (_) {}
    showToast(t('td_copied'));
  }

  /* ---------------- bundled token logos (keyed by CONTRACT, so a fake token can't borrow a real logo) ---------------- */
  var G = {
    USDT: ['#26A17B', '<path fill="#fff" d="M9 8.2h14v3.1h-5.4v1.1c3.4.2 5.9.9 5.9 1.8s-2.5 1.6-5.9 1.8V24h-3.2v-8c-3.4-.2-5.9-.9-5.9-1.8s2.5-1.6 5.9-1.8v-1.1H9zm7 7.6c3 0 4.9-.5 4.9-.8 0-.3-1.9-.8-4.9-.8s-4.9.5-4.9.8c0 .3 1.900.8 4.900.8z"/>'],
    TRX: ['#EB0029', '<path fill="none" stroke="#fff" stroke-width="1.8" stroke-linejoin="round" d="M8 9l15.5 3L17 23.5zM8 9l9 6.5m6.500-3.500L17 15.500m0 8L17 15.500"/>'],
    ETH: ['#627EEA', '<path fill="#fff" d="M16 6l-6 10 6 3.600 6-3.600z" opacity=".95"/><path fill="#fff" d="M16 20.800L10 17.300 16 26l6-8.700z" opacity=".75"/>'],
    USDC: ['#2775CA', '<circle cx="16" cy="16" r="8.500" fill="none" stroke="#fff" stroke-width="1.800"/><text x="16" y="20.500" text-anchor="middle" font-size="12" font-weight="800" fill="#fff" font-family="sans-serif">$</text>'],
    WBTC: ['#F09242', '<text x="16" y="21.500" text-anchor="middle" font-size="15" font-weight="800" fill="#fff" font-family="sans-serif">B</text><path stroke="#fff" stroke-width="1.600" d="M14 8.500v2m3-2v2m-3 11v2m3-2v2"/>'],
    TUSD: ['#1A5AFF', '<path fill="#fff" d="M9 9h14v3.600h-5.200V23h-3.600V12.600H9z"/>'],
    USDD: ['#1B6B50', '<path fill="none" stroke="#fff" stroke-width="2.200" d="M11 9h5a7 7 0 010 14h-5zM8.500 16h4"/>'],
    BTT: ['#222222', '<circle cx="16" cy="16" r="7.500" fill="none" stroke="#fff" stroke-width="2"/><circle cx="16" cy="16" r="2.600" fill="#fff"/>'],
    SUN: ['#F5A400', '<circle cx="16" cy="16" r="4.400" fill="#fff"/><path stroke="#fff" stroke-width="2" stroke-linecap="round" d="M16 6.500v3m0 13v3m9.500-9.500h-3m-13 0h-3m18.200-6.700l-2.100 2.100m-9.200 9.200l-2.100 2.100m0-13.400l2.100 2.100m9.200 9.200l2.100 2.100"/>'],
    JST: ['#D9393F', '<path fill="#fff" d="M17.500 8.500h3.600v9.400c0 3.600-2.400 5.800-5.800 5.800-2 0-3.700-.7-4.800-2l2.200-2.300c.7.700 1.500 1 2.300 1 1.400 0 2.500-.8 2.500-2.600z"/>'],
    WIN: ['#F4A01B', '<path fill="#fff" d="M8 10h3l2 7.500L15 10h2l2 7.500L21 10h3l-3.600 12h-2.400L16 15.500 14 22h-2.400z"/>'],
    NFT: ['#0F1A2E', '<path fill="#fff" d="M10 23V9h3l6 8.600V9h3v14h-3l-6-8.600V23z"/>']
  };
  var CONTRACT_SYM = {};
  function buildMap() {
    try { CONTRACT_SYM[USDT_CONTRACT] = 'USDT'; } catch (_) {}
    CONTRACT_SYM['TRX'] = 'TRX';
    try { DEFAULT_TRC20_DIRECTORY.forEach(function (d) { if (d.verified && G[d.symbol]) CONTRACT_SYM[d.contract] = d.symbol; }); } catch (_) {}
  }
  var HUES = ['#6366F1', '#0EA5E9', '#14B8A6', '#F59E0B', '#EC4899', '#8B5CF6', '#10B981', '#F97316'];
  function hue(sym) { var h = 0; for (var i = 0; i < sym.length; i++) h = (h * 31 + sym.charCodeAt(i)) >>> 0; return HUES[h % HUES.length]; }
  function svgIcon(bg, inner, px) {
    return '<svg width="' + px + '" height="' + px + '" viewBox="0 0 32 32" class="rounded-full shrink-0 shadow-lg" style="box-shadow:0 0 0 1px rgba(255,255,255,.18)" aria-hidden="true"><circle cx="16" cy="16" r="16" fill="' + bg + '"/><circle cx="16" cy="12" r="15" fill="#fff" opacity=".06"/>' + inner + '</svg>';
  }
  window.tokenAvatarHtml = function (tok, px) {
    if (!Object.keys(CONTRACT_SYM).length) buildMap();
    var sym = CONTRACT_SYM[tok && tok.contract];
    if (sym && G[sym]) return svgIcon(G[sym][0], G[sym][1], px);
    var letters = esc(String((tok && tok.symbol) || '?').slice(0, 3).toUpperCase());
    var fs = letters.length > 2 ? 9.5 : 12;
    return svgIcon(hue(String((tok && tok.symbol) || '?')), '<text x="16" y="' + (16 + fs * 0.36) + '" text-anchor="middle" font-size="' + fs + '" font-weight="800" fill="#fff" font-family="sans-serif">' + letters + '</text>', px);
  };

  /* ---------------- paste button ---------------- */
  window.pasteRecipient = function () {
    var input = $('sendToInput'); if (!input) return;
    function fail(reason) { input.focus(); showToast(t('toast_paste_fail') + ' (' + reason + ')'); }
    function apply(text) {
      var m = String(text || '').match(TRON_ADDR);
      if (!m) return showToast(t('toast_paste_invalid') + (text ? '' : ' (empty)'));
      if (!validAddr(m[0])) return showToast(t('toast_paste_invalid'));
      input.value = m[0];
      handleRecipientAddressChange();
    }
    var nat = null;
    try { nat = (typeof getCapacitorPlugin === 'function') ? getCapacitorPlugin('TGClipboard') : null; } catch (_) {}
    if (nat && typeof nat.read === 'function') {
      nat.read().then(function (r) { apply(r && r.value); }, function (e) { fail('native:' + String((e && (e.message || e.code)) || 'err').slice(0, 24)); });
      return;
    }
    try {
      if (navigator.clipboard && navigator.clipboard.readText) {
        navigator.clipboard.readText().then(apply, function () { fail('web-denied, no-native'); });
        return;
      }
    } catch (_) {}
    fail('no-api');
  };

  /* ---------------- sheet helper ---------------- */
  function ensureSheet(id) {
    var el = $(id);
    if (!el) {
      el = document.createElement('div');
      el.id = id;
      el.className = 'hidden fixed inset-0 bg-black/80 backdrop-blur-md z-[65] flex items-end sm:items-center justify-center p-4';
      el.setAttribute('data-backdrop', id);
      document.body.appendChild(el);
    }
    return el;
  }
  function closeSheet(id) { var el = $(id); if (el) el.classList.add('hidden'); }
  window.closeTxDetail = function () { closeSheet('txDetailModal'); };
  window.closeContactEdit = function () { closeSheet('contactEditModal'); };

  /* ---------------- transaction details ---------------- */
  var localeMap = { ar: 'ar-EG', en: 'en-US', de: 'de-DE', ru: 'ru-RU' };
  function row(label, valueHtml, extra) {
    return '<div class="flex items-start justify-between gap-3 py-3 border-b border-white/5 text-xs"><span class="text-slate-400 shrink-0">' + esc(label) + '</span><span class="flex items-center gap-2 font-bold text-slate-100 min-w-0">' + valueHtml + (extra || '') + '</span></div>';
  }
  var iconBtn = 'w-7 h-7 rounded-lg bg-white/5 border border-white/10 text-slate-300 flex items-center justify-center active:scale-90 transition shrink-0';
  var copySvg = '<svg class="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M8 16H6a2 2 0 01-2-2V6a2 2 0 012-2h8a2 2 0 012 2v2m-6 12h8a2 2 0 002-2v-8a2 2 0 00-2-2h-8a2 2 0 00-2 2v8a2 2 0 002 2z"/></svg>';
  var extSvg = '<svg class="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14"/></svg>';
  var curTx = null;
  window.openTxDetail = function (idx) {
    var tx = (typeof allCachedTransactions !== 'undefined') ? allCachedTransactions[idx] : null;
    if (!tx) return;
    curTx = tx;
    var el = ensureSheet('txDetailModal');
    var sym = esc(tx.symbol), inn = !!tx.isIncoming;
    var date = new Date(tx.timestamp).toLocaleString(localeMap[currentLang] || 'en-US', { year: 'numeric', month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
    var contact = getSavedContacts().filter(function (c) { return c.address === tx.peer; })[0];
    var peerHtml = (contact ? '<span class="text-amber-300">' + esc(contact.name) + '</span>' : '') + '<span class="font-mono ltr text-[11px] text-slate-300 truncate">' + esc(short(tx.peer)) + '</span>';
    var html = '<div class="lang-sheet-3d animate-sheet w-full max-w-md rounded-3xl p-5 relative max-h-[88vh] overflow-y-auto">' +
      '<div class="w-12 h-1.5 rounded-full bg-amber-400/30 mx-auto mb-3"></div>' +
      '<div class="flex items-center justify-between mb-4"><h3 class="text-base font-extrabold text-white">' + esc(t(inn ? 'td_title_in' : 'td_title_out')) + ' ' + sym + '</h3>' +
      '<button data-click="closeTxDetail()" class="w-8 h-8 rounded-xl bg-white/5 hover:bg-white/10 border border-white/10 text-slate-300 flex items-center justify-center text-sm active:scale-90 transition">✕</button></div>' +
      '<div class="flex items-center gap-3 mb-2">' +
        '<div class="w-12 h-12 rounded-2xl flex items-center justify-center text-xl font-bold ' + (inn ? 'bg-emerald-500/15 text-emerald-400' : 'bg-amber-500/15 text-amber-400') + '">' + (inn ? '↓' : '↑') + '</div>' +
        '<div class="ltr"><div class="text-2xl font-extrabold ' + (inn ? 'text-emerald-400' : 'text-white') + '">' + (inn ? '+' : '-') + Number(tx.amount).toFixed(2) + ' <span class="text-base text-slate-300">' + sym + '</span></div>' +
        '<div class="text-[11px] text-slate-400 font-mono">' + esc(short(tx.peer)) + '</div></div></div>' +
      row(t('td_date'), '<span class="ltr">' + esc(date) + '</span>') +
      row(t(inn ? 'td_from' : 'td_to'), peerHtml, '<button data-click="txCopyPeer()" class="' + iconBtn + '" aria-label="copy">' + copySvg + '</button>') +
      (tx.id ? row(t('td_txid'), '<span class="font-mono ltr text-[11px] text-slate-300 truncate">' + esc(short(tx.id, 6)) + '</span>',
        '<button data-click="txCopyId()" class="' + iconBtn + '" aria-label="copy">' + copySvg + '</button><button data-click="txOpenExplorer()" class="' + iconBtn + '" aria-label="explorer">' + extSvg + '</button>') : '') +
      row(t('td_network'), '<span class="flex items-center gap-1.5"><span class="w-4 h-4 rounded-full bg-[#EB0029] inline-block"></span>Tron</span>') +
      (tx.fee > 0 ? row(t('td_fee'), '<span class="ltr">' + esc(Number(tx.fee).toFixed(4).replace(/0+$/, '').replace(/\.$/, '')) + ' TRX</span>') : '') +
      row(t('td_status'), '<span class="px-2 py-0.5 rounded-lg bg-emerald-500/15 text-emerald-400 text-[11px]">✓ ' + esc(t('td_confirmed')) + '</span>') +
      '<div class="grid grid-cols-1 gap-2.5 pt-4">' +
        (tx.id ? '<button data-click="txOpenExplorer()" class="w-full py-3 rounded-2xl gold-gradient text-slate-950 font-extrabold text-xs active:scale-[0.98] transition">' + esc(t('td_explorer')) + '</button>' : '') +
        (!contact ? '<button data-click="txSaveContact()" class="w-full py-3 rounded-2xl lang-pill-3d text-amber-300 font-extrabold text-xs active:scale-[0.98] transition">' + esc(t('ct_save_as')) + '</button>' : '') +
      '</div></div>';
    el.innerHTML = html;
    el.classList.remove('hidden');
  };
  window.txCopyPeer = function () { if (curTx) copyText(curTx.peer); };
  window.txCopyId = function () { if (curTx && curTx.id) copyText(curTx.id); };
  window.txOpenExplorer = function () {
    if (!curTx || !/^[0-9a-fA-F]{64}$/.test(curTx.id || '')) return;
    window.open('https://tronscan.org/#/transaction/' + curTx.id, '_blank', 'noopener');
  };
  window.txSaveContact = function () { if (curTx) { closeTxDetail(); openContactEdit(-1, curTx.peer); } };

  /* ---------------- contacts (Activity tab) ---------------- */
  function saveContacts(list) { localStorage.setItem(CONTACTS_STORAGE_KEY, JSON.stringify(list)); }
  var plusSvg = '';
  window.renderContacts = function () {
    var box = $('contactsSection'); if (!box) return;
    var list = getSavedContacts();
    var body = !list.length
      ? '<div class="text-center text-[11px] text-slate-500 py-3">' + esc(t('ct_empty')) + '</div>'
      : list.map(function (c, i) {
        return '<div class="flex items-center justify-between gap-2 bg-slate-900/80 border border-white/5 rounded-2xl px-3 py-2.5">' +
          '<div class="flex items-center gap-2.5 min-w-0"><div class="w-9 h-9 rounded-full bg-gradient-to-br from-amber-400/30 to-emerald-500/20 border border-white/10 flex items-center justify-center text-sm font-extrabold text-amber-200 shrink-0">' + esc(String(c.name || '?').trim().charAt(0).toUpperCase()) + '</div>' +
          '<div class="min-w-0"><div class="text-xs font-extrabold text-slate-100 truncate">' + esc(c.name) + '</div><div class="text-[10px] font-mono text-slate-400 ltr truncate">' + esc(short(c.address)) + '</div></div></div>' +
          '<div class="flex items-center gap-1.5 shrink-0">' +
            '<button data-click="contactSend(' + i + ')" class="px-2.5 py-1.5 rounded-xl emerald-gradient text-white text-[10px] font-extrabold active:scale-95 transition">' + esc(t('ct_send')) + '</button>' +
            '<button data-click="contactCopy(' + i + ')" class="' + iconBtn + '" aria-label="copy">' + copySvg + '</button>' +
            '<button data-click="openContactEdit(' + i + ')" class="' + iconBtn + '" aria-label="edit"><svg class="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.200 5.200l3.600 3.600M4 20l4.500-1 10-10a2.500 2.500 0 00-3.600-3.600l-10 10z"/></svg></button>' +
          '</div></div>';
      }).join('');
    box.innerHTML = '<div class="glass-card rounded-3xl p-4 space-y-3 mb-4">' +
      '<div class="flex items-center justify-between"><h3 class="text-sm font-extrabold text-slate-200 flex items-center gap-2"><span class="text-amber-400">★</span>' + esc(t('ct_title')) + ' <span class="text-[10px] text-slate-500 font-bold">' + list.length + '</span></h3>' +
      '<button data-click="openContactEdit(-1)" class="px-2.5 py-1 rounded-xl bg-emerald-500/15 text-emerald-300 text-[11px] font-extrabold active:scale-95 transition">' + esc(t('ct_add')) + '</button></div>' +
      '<div class="space-y-2 max-h-72 overflow-y-auto">' + body + '</div></div>';
  };
  window.contactCopy = function (i) { var c = getSavedContacts()[i]; if (c) copyText(c.address); };
  window.contactSend = function (i) {
    var c = getSavedContacts()[i]; if (!c) return;
    openSendModal('USDT');
    var inp = $('sendToInput'); if (inp) { inp.value = c.address; handleRecipientAddressChange(); }
  };
  var editIdx = -1;
  window.openContactEdit = function (i, prefillAddr) {
    editIdx = (typeof i === 'number') ? i : -1;
    var c = editIdx >= 0 ? getSavedContacts()[editIdx] : null;
    var el = ensureSheet('contactEditModal');
    el.innerHTML = '<div class="lang-sheet-3d animate-sheet w-full max-w-md rounded-3xl p-5 space-y-4">' +
      '<div class="w-12 h-1.5 rounded-full bg-amber-400/30 mx-auto"></div>' +
      '<div class="flex items-center justify-between"><h3 class="text-base font-extrabold text-white">' + esc(t(c ? 'ct_edit' : 'ct_new')) + '</h3>' +
      '<button data-click="closeContactEdit()" class="w-8 h-8 rounded-xl bg-white/5 border border-white/10 text-slate-300 flex items-center justify-center text-sm">✕</button></div>' +
      '<div class="space-y-1.5"><label class="text-[11px] text-slate-400 font-bold">' + esc(t('ct_name')) + '</label>' +
      '<input id="ceName" type="text" maxlength="40" autocomplete="off" class="w-full px-3.5 py-3 rounded-2xl bg-slate-900/95 border border-slate-700/80 text-sm focus:outline-none focus:border-amber-400" /></div>' +
      '<div class="space-y-1.5"><label class="text-[11px] text-slate-400 font-bold">' + esc(t('ct_addr')) + '</label>' +
      '<input id="ceAddr" type="text" autocomplete="off" autocapitalize="off" spellcheck="false" placeholder="T..." class="w-full px-3.5 py-3 rounded-2xl bg-slate-900/95 border border-slate-700/80 text-xs font-mono ltr focus:outline-none focus:border-amber-400" /></div>' +
      '<div class="flex gap-2.5 pt-1"><button data-click="saveContactEdit()" class="flex-1 py-3 rounded-2xl gold-gradient text-slate-950 font-extrabold text-xs active:scale-[0.98] transition">' + esc(t('btn_save')) + '</button>' +
      (c ? '<button data-click="deleteContactEdit()" class="px-4 py-3 rounded-2xl bg-red-500/15 border border-red-500/30 text-red-300 font-extrabold text-xs active:scale-[0.98] transition">' + esc(t('ct_delete')) + '</button>' : '') +
      '</div></div>';
    el.classList.remove('hidden');
    $('ceName').value = c ? c.name : '';
    $('ceAddr').value = c ? c.address : (prefillAddr || '');
  };
  window.saveContactEdit = function () {
    var name = ($('ceName').value || '').trim(), addr = ($('ceAddr').value || '').trim();
    if (!name) return showToast(t('ct_name_req'));
    if (!validAddr(addr)) return showToast(t('toast_invalid_addr'));
    var list = getSavedContacts();
    var clash = list.findIndex(function (c, i) { return c.address === addr && i !== editIdx; });
    if (clash >= 0) return showToast(t('ct_dup'));
    if (editIdx >= 0 && list[editIdx]) list[editIdx] = { name: name, address: addr }; else list.unshift({ name: name, address: addr });
    saveContacts(list); closeContactEdit(); renderContacts(); showToast(t('ct_saved'));
  };
  window.deleteContactEdit = function () {
    if (editIdx < 0) return;
    if (!confirm(t('ct_confirm_del'))) return;
    var list = getSavedContacts(); list.splice(editIdx, 1); saveContacts(list);
    closeContactEdit(); renderContacts(); showToast(t('ct_deleted'));
  };
  // keep the list in sync when the send-modal address book changes it
  ['saveCurrentRecipientContact', 'deleteSavedContact'].forEach(function (n) {
    var orig = window[n]; if (typeof orig !== 'function') return;
    window[n] = function () { var r = orig.apply(this, arguments); try { renderContacts(); } catch (_) {} return r; };
  });

  /* ---------------- backup screen (PIN first) ---------------- */
  window.openBackup = function () {
    openPinOverlay('verify_action', function () {
      var m = $('backupModal'); if (m) { m.classList.remove('hidden'); m.scrollTop = 0; }
    }, true, false);
  };
  window.closeBackup = function () {
    var m = $('backupModal'); if (m) m.classList.add('hidden');
    try { hideSecretsNow(); } catch (_) {}
  };

  function init() { buildMap(); renderContacts(); }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init); else init();
  // re-render localized content when the language changes
  var origLang = window.changeLanguage;
  if (typeof origLang === 'function') window.changeLanguage = function () { var r = origLang.apply(this, arguments); try { renderContacts(); } catch (_) {} return r; };
})();
