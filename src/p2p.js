/* T-Guard optional feature: "Buy / Sell for cash (P2P)".
   It only OPENS well-known third-party P2P platforms in the system browser. T-Guard never holds funds,
   never signs anything for it and never sends any data to those sites.
   To REMOVE it: set P2P_ENABLED = "0" in wrangler.toml (no app update needed), or delete this file,
   its <script> tag in index.html, the #p2pSection div, and its line in scripts/build-web.mjs. */
(function () {
  'use strict';
  // Links are fixed inside the app on purpose: a server can switch the feature on/off but can never change where it points.
  var PLATFORMS = [
    { id: 'binance', name: 'Binance P2P', url: 'https://p2p.binance.com/' },
    { id: 'okx', name: 'OKX P2P', url: 'https://www.okx.com/p2p-markets' },
    { id: 'bybit', name: 'Bybit P2P', url: 'https://www.bybit.com/fiat/trade/otc/' }
  ];
  var TXT = {
    ar: { btn: 'شراء وبيع بالنقد (P2P)', sub: 'حوّل USDT إلى نقد أو العكس عبر منصة خارجية', title: 'شراء وبيع بالنقد (P2P)',
      intro: 'اختر منصة P2P لتبيع USDT مقابل نقد أو تشتريه. ستُفتح المنصة في المتصفح، وT-Guard لا تتدخل في الصفقة ولا تحتفظ بأموالك.',
      copy: 'نسخ عنواني للاستلام', copied: 'تم نسخ العنوان', open: 'فتح',
      tips_t: 'نصائح أمان', tips: ['لا تحرّر العملات قبل أن يصلك المال فعلاً في حسابك.', 'تعامل داخل المنصة فقط، ولا تنقل المحادثة أو الدفع إلى خارجها.', 'تحقق من اسم صاحب الحساب المطابق لاسم من يدفع لك.', 'لا ترسل USDT مباشرة إلى عنوان تعطيك إياه جهة مجهولة خارج ضمان المنصة.'],
      note: 'المنصات أطراف خارجية، وتوافرها وشروطها تختلف بحسب بلدك.', close: 'إغلاق' },
    en: { btn: 'Buy / Sell for cash (P2P)', sub: 'Turn USDT into cash, or the reverse, on an external platform', title: 'Buy / Sell for cash (P2P)',
      intro: 'Pick a P2P platform to sell USDT for cash or buy it. It opens in your browser. T-Guard does not take part in the trade and never holds your funds.',
      copy: 'Copy my receiving address', copied: 'Address copied', open: 'Open',
      tips_t: 'Safety tips', tips: ['Never release crypto before the money is really in your account.', 'Keep the chat and the payment inside the platform.', 'Make sure the payer\'s account name matches their verified name.', 'Never send USDT directly to an address given by a stranger outside the platform\'s escrow.'],
      note: 'Platforms are third parties; availability and terms depend on your country.', close: 'Close' }
  };
  function L() { return (typeof currentLang !== 'undefined' && currentLang === 'ar') ? TXT.ar : (typeof currentLang === 'undefined' ? TXT.ar : TXT.en); }
  function esc(x) { return String(x).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function $(id) { return document.getElementById(id); }
  var enabled = false;

  function renderEntry() {
    var host = $('p2pSection');
    if (!host) return;
    if (!enabled) { host.innerHTML = ''; return; }
    var s = L();
    host.innerHTML = '<button data-click="openP2P()" class="mt-2.5 w-full py-3 px-4 rounded-2xl glass-card border border-emerald-500/25 hover:bg-slate-800/90 active:scale-[0.98] transition flex items-center gap-3 text-start">' +
      '<span class="w-9 h-9 rounded-xl bg-emerald-500/15 text-emerald-300 flex items-center justify-center shrink-0"><svg class="w-5 h-5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 9V7a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2m2 4h10a2 2 0 002-2v-6a2 2 0 00-2-2H9a2 2 0 00-2 2v6a2 2 0 002 2zm7-5a2 2 0 11-4 0 2 2 0 014 0z"/></svg></span>' +
      '<span class="min-w-0 flex-1"><span class="block text-xs font-extrabold text-slate-100">' + esc(s.btn) + '</span><span class="block text-[10px] text-slate-400 truncate">' + esc(s.sub) + '</span></span>' +
      '<svg class="w-4 h-4 text-slate-500 shrink-0 rtl:rotate-180" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7"/></svg></button>';
  }

  function sheet() {
    var el = $('p2pModal');
    if (!el) {
      el = document.createElement('div');
      el.id = 'p2pModal';
      el.className = 'hidden fixed inset-0 bg-black/80 backdrop-blur-md z-[65] flex items-end sm:items-center justify-center p-4';
      el.setAttribute('data-backdrop', 'p2pModal');
      document.body.appendChild(el);
    }
    return el;
  }

  window.openP2P = function () {
    if (!enabled) return;
    var s = L(), el = sheet();
    var rows = PLATFORMS.map(function (p) {
      return '<button data-click="p2pGo(\'' + p.id + '\')" class="w-full flex items-center justify-between gap-3 px-4 py-3 rounded-2xl bg-white/5 border border-white/10 active:scale-[0.98] transition"><span class="text-sm font-extrabold text-slate-100">' + esc(p.name) + '</span><span class="text-[11px] font-bold text-emerald-300 flex items-center gap-1">' + esc(s.open) + '<svg class="w-3.5 h-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14"/></svg></span></button>';
    }).join('');
    var tips = s.tips.map(function (x) { return '<li>' + esc(x) + '</li>'; }).join('');
    el.innerHTML = '<div class="w-full max-w-md glass-card rounded-3xl p-5 space-y-3 max-h-[88vh] overflow-y-auto" dir="' + (s === TXT.en ? 'ltr' : 'rtl') + '">' +
      '<div class="flex items-center justify-between"><h3 class="text-sm font-extrabold text-slate-100">' + esc(s.title) + '</h3><button data-click="closeP2P()" class="w-8 h-8 rounded-xl bg-white/5 text-slate-300 flex items-center justify-center" aria-label="' + esc(s.close) + '">✕</button></div>' +
      '<p class="text-[11px] text-slate-400 leading-relaxed">' + esc(s.intro) + '</p>' +
      '<div class="space-y-2">' + rows + '</div>' +
      '<button data-click="p2pCopyAddr()" class="w-full py-2.5 rounded-2xl border border-emerald-500/30 text-emerald-300 text-xs font-extrabold active:scale-[0.98] transition">' + esc(s.copy) + '</button>' +
      '<div class="rounded-2xl bg-amber-500/10 border border-amber-500/20 p-3"><p class="text-[11px] font-extrabold text-amber-300 mb-1">' + esc(s.tips_t) + '</p><ul class="text-[11px] text-amber-100/80 space-y-1 list-disc ps-4">' + tips + '</ul></div>' +
      '<p class="text-[10px] text-slate-500">' + esc(s.note) + '</p></div>';
    el.classList.remove('hidden');
  };
  window.closeP2P = function () { var el = $('p2pModal'); if (el) el.classList.add('hidden'); };
  window.p2pGo = function (id) {
    for (var i = 0; i < PLATFORMS.length; i++) if (PLATFORMS[i].id === id) { window.open(PLATFORMS[i].url, '_blank', 'noopener'); return; }
  };
  window.p2pCopyAddr = function () {
    var a = (typeof currentAddress !== 'undefined') ? currentAddress : '';
    if (!a) return;
    try { if (navigator.clipboard) navigator.clipboard.writeText(a).catch(function () {}); } catch (_) {}
    if (typeof showToast === 'function') showToast(L().copied);
  };

  async function init() {
    try {
      var res = await fetch(WORKER_URL + '/api/features');
      if (!res.ok) return;
      var d = await res.json();
      enabled = d && d.p2p === true;   // hidden unless the server explicitly says true
    } catch (_) { enabled = false; }
    renderEntry();
    if (typeof changeLanguage === 'function') {
      var orig = changeLanguage;
      window.changeLanguage = function () { var r = orig.apply(this, arguments); try { renderEntry(); } catch (_) {} return r; };
    }
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init); else init();
})();
