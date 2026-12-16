    function escapeHtml(value) {
      return String(value ?? '')
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
    }

    const WORKER_URL = 'https://sweet-haze-9d25t-guardwallet.tguardwallet.workers.dev';
    const USDT_CONTRACT = 'TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t';
    const SUNSWAP_V2_ROUTER = 'TKzxdSv2FZKQrEqkKVgp5DcwEXBEKMg2Ax';
    const WTRX_CONTRACT = 'TNUC9Qb1rRpS5CbWLmNMxXBjyFoydXjWFR';

    const APP_VERSION = '1.3.7';
    const VAULT_KEY = 'tg_vault_v2';          // PIN-encrypted (AES-256-GCM) + Android-Keystore-wrapped
    const PIN_STATE_KEY = 'tg_pin_state_v2';  // failed-attempt counter (not secret)
    const SETTINGS_KEY = 'tg_settings_v2';
    const PIN_LEN = 6;
    const LANG_STORAGE_KEY = 'trc20_wallet_lang_v1';
    const CONTACTS_STORAGE_KEY = 'trc20_wallet_contacts_v1';
    const PRIVACY_MODE_KEY = 'trc20_privacy_mode_v3';
    const CUSTOM_TOKENS_KEY = 'trc20_custom_tokens_v1';
    const LAST_NOTIFIED_TX_KEY = 'tguard_last_notified_tx_v1';
    const NOTIFIED_TX_LIST_KEY = 'tguard_notified_tx_ids_v1';
    const FCM_TOKEN_KEY = 'tguard_fcm_token_v1';

    // Fixed in the app: the server can never redirect fees to another address.
    const DEVELOPER_FEE_WALLET = 'TDdBpp4B9LFNAgPqPpBab18fBgMGX4eRgJ';
    let feeConfig = { feePercent: 0.005, tierLimit: 5000, flatFee: 25 };
    const FEE_TRX = 1.00;
    const SWAP_PLATFORM_FEE_PCT = 0.003;

    const OFFICIAL_PROTECTED_CONTRACTS = {
      'USDT': 'TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t',
      'TETHER': 'TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t',
      'TETHER USD': 'TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t',
      'USDD': 'TPYmHEhy5n8TCEfYGqW2rPxsghSfzghPDn',
      'USDC': 'TEkxiTehnzSmSe2XqrBj4w32RUN966rdz8',
      'TUSD': 'TUpMhErZL2fhh4sVNULAbNKLokS4GjC1F4',
      'BTT': 'TAFjULxiVgT4qWk6UZwjqwZXTSaGaqnVp4',
      'SUN': 'TSSMHYeV2uE9qYH95DqyoCuNCzEL1NvU3S',
      'JST': 'TCFLL5dx5ZJdKnWuesXxi1VPwjLVmWZZy9',
      'WIN': 'TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7',
      'NFT': 'TFczxzPhnThNSqr5by8tvxsdCFRRz6cPNq',
      'WBTC': 'TXpw8XeWYeTUd4quDskoUqeQPowRh4jY65',
      'BTC': 'TXpw8XeWYeTUd4quDskoUqeQPowRh4jY65',
      'ETH': 'THb4CqiFdwNHsWsQCs4JhzwjMWys4aqCbF',
      'WTRX': 'TNUC9Qb1rRpS5CbWLmNMxXBjyFoydXjWFR'
    };

    function isImpersonatorToken(symbol, name, contractAddr) {
      const symKey = String(symbol || '').trim().toUpperCase();
      const nameKey = String(name || '').trim().toUpperCase();
      if (symKey === 'TRX' || nameKey === 'TRON') return true;
      if (OFFICIAL_PROTECTED_CONTRACTS[symKey] && OFFICIAL_PROTECTED_CONTRACTS[symKey] !== contractAddr) return true;
      if (OFFICIAL_PROTECTED_CONTRACTS[nameKey] && OFFICIAL_PROTECTED_CONTRACTS[nameKey] !== contractAddr) return true;
      return false;
    }

    const DEFAULT_TRC20_DIRECTORY = [
      { symbol: 'USDD', name: 'Decentralized USD', contract: 'TPYmHEhy5n8TCEfYGqW2rPxsghSfzghPDn', decimals: 18, featured: true, verified: true, price: 1.00, color: 'emerald-gradient' },
      { symbol: 'BTT', name: 'BitTorrent', contract: 'TAFjULxiVgT4qWk6UZwjqwZXTSaGaqnVp4', decimals: 18, featured: true, verified: true, price: 0.0000012, color: 'gold-gradient' },
      { symbol: 'SUN', name: 'SUN Token', contract: 'TSSMHYeV2uE9qYH95DqyoCuNCzEL1NvU3S', decimals: 18, featured: true, verified: true, price: 0.024, color: 'tron-ruby-gradient' },
      { symbol: 'JST', name: 'JUST Governance', contract: 'TCFLL5dx5ZJdKnWuesXxi1VPwjLVmWZZy9', decimals: 18, featured: true, verified: true, price: 0.036, color: 'indigo-token-gradient' },
      { symbol: 'USDC', name: 'USD Coin (TRC20)', contract: 'TEkxiTehnzSmSe2XqrBj4w32RUN966rdz8', decimals: 6, featured: true, verified: true, price: 1.00, color: 'indigo-token-gradient' },
      { symbol: 'WIN', name: 'WINkLink', contract: 'TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7', decimals: 6, featured: false, verified: true, price: 0.00011, color: 'gold-gradient' },
      { symbol: 'NFT', name: 'APENFT', contract: 'TFczxzPhnThNSqr5by8tvxsdCFRRz6cPNq', decimals: 6, featured: false, verified: true, price: 0.0000005, color: 'indigo-token-gradient' },
      { symbol: 'TUSD', name: 'TrueUSD', contract: 'TUpMhErZL2fhh4sVNULAbNKLokS4GjC1F4', decimals: 18, featured: false, verified: true, price: 1.00, color: 'emerald-gradient' },
      { symbol: 'WBTC', name: 'Wrapped Bitcoin', contract: 'TXpw8XeWYeTUd4quDskoUqeQPowRh4jY65', decimals: 8, featured: true, verified: true, price: 96000, color: 'gold-gradient' },
      { symbol: 'ETH', name: 'Ethereum (TRON)', contract: 'THb4CqiFdwNHsWsQCs4JhzwjMWys4aqCbF', decimals: 18, featured: true, verified: true, price: 3400, color: 'indigo-token-gradient' }
    ];

    let tokenDirectory = [...DEFAULT_TRC20_DIRECTORY];
    let liveSearchResults = [];
    let enabledCustomTokens = [];
    let customBalancesMap = {};
    let directoryFilterMode = 'all';
    let detectedContractCandidate = null;
    let contractLookupTimer = null;
    let liveApiSearchTimer = null;
    let depositWatcherInterval = null;
    let bannerHideTimer = null;
    let pushListenersBound = false;

    let swapFromAssetObj = { symbol: 'TRX', contract: 'TRX', decimals: 6 };
    let swapToAssetObj = { symbol: 'USDT', contract: USDT_CONTRACT, decimals: 6 };
    let swapPickerTarget = 'from';
    let swapQuoteTimer = null;
    let latestLiveSwapOut = 0;

    let currentLang = 'ar';
    let isPrivacyHidden = false;
    try {
      currentLang = localStorage.getItem(LANG_STORAGE_KEY) || 'ar';
      isPrivacyHidden = localStorage.getItem(PRIVACY_MODE_KEY) === '1';
    } catch (_) {}

    let tronWebInstance = null;
    let walletsList = [];
    let activeWalletObj = null;
    let currentAddress = '';
    let currentPrivateKey = '';
    let currentMnemonic = '';
    let currentUsdtBalance = 0;
    let currentTrxBalance = 0;
    let currentTrxMarketPrice = 0;
    let currentTrx24hChange = 0;
    let allCachedTransactions = [];
    let selectedSendAsset = 'USDT';
    let activeDetailAsset = 'USDT';
    let activeChartInterval = '24h';
    let activeChartPoints = [];
    let pkVisible = false;
    let isOnlineState = false;
    let lastReceiptText = '';
    let lastReceiptData = null;
    let qrStream = null;
    let qrScanTimer = null;
    let gasCheckDebounce = null;
    let autoLockTimer = null;
    let activeMainTab = 'wallet';

    let pinMode = 'unlock';
    let pinBuffer = '';
    let tempSetupPin = '';
    let pendingPinCallback = null;
    let cachedPinHash = '';          // truthy ('vault') once a PIN-encrypted vault exists
    let vaultSession = null;         // { key, salt, it } only while unlocked
    let vaultActiveId = null;
    let pinBusy = false;
    let clipboardTimer = null;
    let secretHideTimer = null;
    let hiddenAt = 0;
    let appSettings = { autoLockMs: 120000, hideOnStart: false, pushEnabled: true, backupDone: {} };

    function calculateDynamicUsdtFee(amount) {
      const amt = Number(amount) || 0;
      if (amt <= 0) return 0;
      // 0.5% up to the tier limit (5000), flat 25 USDT above it
      const raw = amt <= feeConfig.tierLimit ? amt * feeConfig.feePercent : feeConfig.flatFee;
      return Math.round(raw * 100) / 100;
    }

    // ---- Service fee is collected in TRX (a plain TRX transfer burns no energy, unlike a second USDT transfer) ----
    const FEE_PRICE_MIN = 0.02, FEE_PRICE_MAX = 5;           // sanity bounds for the TRX/USD price used to convert fees
    const LAST_PRICE_KEY = 'tg_last_trx_price_v1';
    const PENDING_FEE_KEY = 'tg_pending_fee_v1';
    const okPrice = (p) => Number.isFinite(p) && p >= FEE_PRICE_MIN && p <= FEE_PRICE_MAX;
    function feeTrxPrice() {
      const p = Number(currentTrxMarketPrice);
      if (okPrice(p)) return p;
      try {
        const last = JSON.parse(localStorage.getItem(LAST_PRICE_KEY) || 'null');
        if (last && okPrice(Number(last.p)) && Date.now() - Number(last.ts) < 6 * 3600 * 1000) return Number(last.p);
      } catch (_) {}
      return 0;
    }
    function usdFeeToTrx(usd) {
      const p = feeTrxPrice();
      if (!p || !(usd > 0)) return 0;
      return Math.ceil((usd / p) * 100) / 100;
    }
    function loadPendingItems() {
      try {
        const m = JSON.parse(localStorage.getItem(PENDING_FEE_KEY) || '{}');
        const list = Array.isArray(m[currentAddress]) ? m[currentAddress] : [];
        return list.filter(x => x && Number(x.trx) > 0 && Number(x.trx) < 100000).map(x => ({ trx: Number(x.trx), txid: String(x.txid || ''), ts: Number(x.ts) || 0 }));
      } catch (_) { return []; }
    }
    function savePendingItems(list) {
      try {
        const m = JSON.parse(localStorage.getItem(PENDING_FEE_KEY) || '{}');
        if (list.length) m[currentAddress] = list; else delete m[currentAddress];
        localStorage.setItem(PENDING_FEE_KEY, JSON.stringify(m));
      } catch (_) {}
    }
    function getPendingFeeTrx() {
      return Math.round(loadPendingItems().reduce((s, x) => s + x.trx, 0) * 1e6) / 1e6;
    }
    // Did an earlier fee transfer that reported a failure actually reach the chain? (avoids charging twice)
    async function pendingTxState(it) {
      if (!it.txid) return 'missing';
      if (Date.now() - it.ts < 120000) return 'unknown';      // could still land; decide later
      try {
        const r = await tronWebInstance.trx.getTransaction(it.txid);
        if (r && r.txID) return (r.ret && r.ret[0] && r.ret[0].contractRet === 'SUCCESS') ? 'landed' : 'missing';
        return 'missing';
      } catch (e) {
        return /not ?found/i.test(String((e && e.message) || e)) ? 'missing' : 'unknown';
      }
    }
    function computeSendFeePlan(asset, amount) {
      if (currentAddress === DEVELOPER_FEE_WALLET) return { usd: 0, fee: 0, pending: 0, trxTotal: 0, needPrice: false };
      const pending = getPendingFeeTrx();
      let usd = 0, fee = FEE_TRX, needPrice = false;
      if (asset === 'USDT') {
        usd = calculateDynamicUsdtFee(amount);
        fee = usdFeeToTrx(usd);
        needPrice = usd > 0 && !fee;
      }
      return { usd, fee, pending, trxTotal: Math.round((fee + pending) * 1e6) / 1e6, needPrice };
    }
    // Collects the fee (plus, when shown to the user, earlier uncollected fees). Never throws.
    // On failure the amount is remembered and shown on the next send instead of being silently dropped.
    async function collectServiceFee(feeTrx, includePending) {
      if (currentAddress === DEVELOPER_FEE_WALLET) return true;
      const keep = [], take = [];
      for (const it of loadPendingItems()) {
        if (!includePending) { keep.push(it); continue; }
        const st = await pendingTxState(it);
        if (st === 'landed') continue;
        if (st === 'missing') take.push(it); else keep.push(it);
      }
      const total = Math.round(((Number(feeTrx) || 0) + take.reduce((s, x) => s + x.trx, 0)) * 1e6) / 1e6;
      if (total <= 0) { savePendingItems(keep); return true; }
      let txid = '';
      try {
        const tx = await buildVerifiedTrxTransfer(DEVELOPER_FEE_WALLET, Math.round(total * 1e6));
        txid = (tx && tx.txID) || '';
        await signAndBroadcast(tx);
        savePendingItems(keep);
        return true;
      } catch (_) {
        keep.push({ trx: total, txid, ts: Date.now() });
        savePendingItems(keep);
        return false;
      }
    }

    function applyPrivacyUI() {
      const openIcon = document.getElementById('eyeOpenIcon');
      const closedIcon = document.getElementById('eyeClosedIcon');
      if (openIcon && closedIcon) {
        openIcon.classList.toggle('hidden', isPrivacyHidden);
        closedIcon.classList.toggle('hidden', !isPrivacyHidden);
      }
      renderBalanceDisplays();
    }

    function togglePrivacyMode() {
      isPrivacyHidden = !isPrivacyHidden;
      try { localStorage.setItem(PRIVACY_MODE_KEY, isPrivacyHidden ? '1' : '0'); } catch (_) {}
      applyPrivacyUI();
    }

    function renderBalanceDisplays() {
      const uEl = document.getElementById('usdtBalance');
      const tEl = document.getElementById('trxBalance');
      const rUsdtAmt = document.getElementById('tokenRowUsdtAmt');
      const rUsdtUsd = document.getElementById('tokenRowUsdtUsd');
      const rTrxAmt = document.getElementById('tokenRowTrxAmt');
      const rTrxUsd = document.getElementById('tokenRowTrxUsd');
      const trxUsdValEl = document.getElementById('trxUsdValue');

      if (isPrivacyHidden) {
        if (uEl) uEl.textContent = '••••';
        if (tEl) tEl.textContent = '••••';
        if (rUsdtAmt) rUsdtAmt.textContent = '••••';
        if (rUsdtUsd) rUsdtUsd.textContent = '••••';
        if (rTrxAmt) rTrxAmt.textContent = '••••';
        if (rTrxUsd) rTrxUsd.textContent = '••••';
        if (trxUsdValEl) trxUsdValEl.textContent = '••••';
      } else {
        if (uEl) uEl.textContent = currentUsdtBalance.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
        if (tEl) tEl.textContent = currentTrxBalance.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
        if (rUsdtAmt) rUsdtAmt.textContent = currentUsdtBalance.toFixed(2);
        if (rUsdtUsd) rUsdtUsd.textContent = '$' + currentUsdtBalance.toFixed(2);
        if (rTrxAmt) rTrxAmt.textContent = currentTrxBalance.toFixed(2);
        const trxUsd = currentTrxBalance * (currentTrxMarketPrice || 0);
        if (rTrxUsd) rTrxUsd.textContent = '$' + trxUsd.toFixed(2);
        if (trxUsdValEl) trxUsdValEl.textContent = '$' + trxUsd.toFixed(2);
      }
    }

    async function fetchAccountResources() {
      if (!currentAddress) return;
      try {
        const res = await fetch(`${WORKER_URL}/wallet/getaccountresource`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ address: currentAddress, visible: true })
        });
        if (!res.ok) return;
        const data = await res.json();
        const freeNetLimit = Number(data.freeNetLimit || 600);
        const freeNetUsed = Number(data.freeNetUsed || 0);
        const netLimit = Number(data.NetLimit || 0);
        const netUsed = Number(data.NetUsed || 0);
        const totalBwAvail = Math.max(0, (freeNetLimit - freeNetUsed) + (netLimit - netUsed));
        const totalBwMax = Math.max(600, freeNetLimit + netLimit);

        const energyLimit = Number(data.EnergyLimit || 0);
        const energyUsed = Number(data.EnergyUsed || 0);
        const totalEnergyAvail = Math.max(0, energyLimit - energyUsed);

        const bwText = document.getElementById('bwText');
        const bwBar = document.getElementById('bwBar');
        if (bwText) bwText.textContent = `${Math.round(totalBwAvail)} / ${Math.round(totalBwMax)}`;
        if (bwBar) bwBar.style.width = `${Math.min(100, Math.max(0, (totalBwAvail / totalBwMax) * 100))}%`;

        const enText = document.getElementById('energyText');
        const enBar = document.getElementById('energyBar');
        if (enText) enText.textContent = `${Math.round(totalEnergyAvail)} / ${Math.round(energyLimit)}`;
        if (enBar) enBar.style.width = energyLimit > 0 ? `${Math.min(100, Math.max(0, (totalEnergyAvail / energyLimit) * 100))}%` : '0%';
      } catch (_) {}
    }


    async function fetchRemoteFeeConfig() {
      try {
        const res = await fetch(`${WORKER_URL}/api/fee-config`);
        if (!res.ok) return;
        const cfg = await res.json();
        // The server may tune the fee but can never exceed hard caps built into the app,
        // and it can never change who receives the fee.
        const clamp = (v, lo, hi, d) => (typeof v === 'number' && isFinite(v)) ? Math.min(hi, Math.max(lo, v)) : d;
        feeConfig.feePercent = clamp(cfg.feePercent, 0, 0.01, feeConfig.feePercent);
        feeConfig.tierLimit = clamp(cfg.tierLimit, 100, 100000, feeConfig.tierLimit);
        feeConfig.flatFee = clamp(cfg.flatFee, 0, 50, feeConfig.flatFee);
      } catch (_) {}
    }

    function exportTransactionsCSV() {
      if (!allCachedTransactions.length) return showToast(t('no_tx'));
      const rows = ['Type,Asset,Amount,Address,Date'];
      allCachedTransactions.forEach(tx => {
        const d = new Date(tx.timestamp).toISOString();
        rows.push(`${tx.isIncoming ? 'IN' : 'OUT'},${tx.symbol},${tx.amount},${tx.peer},${d}`);
      });
      const blob = new Blob([rows.join('\n')], { type: 'text/csv;charset=utf-8;' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'TGuard-Transactions.csv';
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
      showToast(t('toast_csv_ok'));
    }

    const MINI_FLAGS = {
      ar: `<svg viewBox="0 0 36 36" class="w-full h-full"><rect width="36" height="36" fill="#006C35"/><path d="M9 13h18v2.5H9zm2 4h14v2H11z" fill="#fff" opacity="0.9"/><path d="M10 23.5h16l-1.5 1.8H11.5z" fill="#fff"/></svg>`,
      en: `<svg viewBox="0 0 36 36" class="w-full h-full"><rect width="36" height="36" fill="#B22234"/><path d="M0 5h36v3H0zm0 6h36v3H0zm0 6h36v3H0zm0 6h36v3H0zm0 6h36v3H0z" fill="#fff"/><rect width="17" height="19" fill="#3C3B6E"/></svg>`,
      de: `<svg viewBox="0 0 36 36" class="w-full h-full"><rect width="36" height="12" y="0" fill="#111827"/><rect width="36" height="12" y="12" fill="#DD0000"/><rect width="36" height="12" y="24" fill="#FFCE00"/></svg>`,
      ru: `<svg viewBox="0 0 36 36" class="w-full h-full"><rect width="36" height="12" y="0" fill="#F8FAFC"/><rect width="36" height="12" y="12" fill="#0039A6"/><rect width="36" height="12" y="24" fill="#D52B1E"/></svg>`
    };

    const LANG_META = {
      ar: { code: 'AR', native: 'العربية' },
      en: { code: 'EN', native: 'English' },
      de: { code: 'DE', native: 'Deutsch' },
      ru: { code: 'RU', native: 'Русский' }
    };

    const TRANSLATIONS = {
      ar: {
        dir: 'rtl', lang_modal_title: 'اختر لغة الواجهة', lang_modal_sub: 'تتغير اللغة والاتجاه فوراً بدقة عالية', lang_active_badge: 'مفعّلة ✓', lang_select_badge: 'اختيار',
        token_mgr_title: 'إدارة والبحث عن العملات', scam_shield_sub: 'محمي بفلتر مكافحة الاحتيال وانتحال الأسماء', token_search_ph: 'ابحث عن أي عملة موثّقة أو الصق عقد T...',
        contract_detected: 'فحص العقد الذكي TRC20', btn_add_token: '+ إضافة', filter_all: 'الكل', filter_verified: '✓ الموثّقة', filter_enabled: 'المفعّلة',
        unverified_contract_warn: '⚠️ تنبيه: هذا العقد غير موثّق رسمياً؛ تأكد من مصدره قبل التعامل لتجنب العملات الوهمية.',
        toast_scam_blocked: '🛡️ تم حظر العقد: ينتحل اسم عملة رسمية!',
        btn_manage_tokens: 'إدارة العملات', home_search_ph: 'ابحث في العملات الموثّقة أو الصق عقداً...', btn_explore_all: 'بحث آمن', toast_token_added: 'تمت إضافة العملة إلى محفظتك!', toast_token_removed: 'تم إخفاء العملة',
        app_title: 'T-Guard Wallet', status_online: 'متصل', status_offline: 'غير متصل', proxy_active: 'نشط ومشفر',
        welcome_title: 'مرحباً بك في T-Guard Wallet', welcome_desc: 'أنشئ محفظة جديدة بعبارة استرداد (12 كلمة) أو استورد محفظتك الحالية.',
        btn_create_wallet: '+ إنشاء محفظة جديدة (12 كلمة)', btn_import_wallet: 'استيراد (12 كلمة أو المفتاح الخاص)', label_enter_pk: 'أدخل 12 كلمة (Seed Phrase) أو المفتاح الخاص:', btn_confirm_import: 'تأكيد الاستيراد',
        total_usdt_label: 'إجمالي رصيد USDT المتاح', btn_refresh: 'تحديث', trx_gas_label: 'رصيد ترون (TRX / الرسوم):', btn_send_short: 'إرسال', unified_addr_label: 'عنوانك الموحد:', btn_copy: 'نسخ',
        btn_send_asset: 'إرسال عملة', btn_receive_qr: 'استلام', btn_swap: 'مبادلة', tokens_section_title: 'الرموز المميزة',
        mw_title: 'إدارة المحافظ (Multi-Wallet)', mw_sub: 'بدّل بين محافظك أو أضف محفظة جديدة', mw_btn_create: '+ محفظة جديدة (12 كلمة)', mw_btn_import: 'استيراد محفظة', mw_name_ph: 'اسم المحفظة (مثلاً: محفظة العمل)', mw_secret_ph: 'أدخل 12 كلمة أو المفتاح الخاص (64 حرفاً)...',
        swap_title: 'مبادلة فورية ذكية', swap_sub: 'حوّل أي عملة رقمية إلى USDT بلمسة واحدة', swap_from: 'تبيع (من):', swap_to_est: 'تستلم (إلى):', swap_route_label: 'مسار السيولة الذكي:', btn_confirm_swap: 'تأكيد المبادلة الفورية',
        chart_live_price: 'السعر المباشر في السوق', chart_your_balance: 'رصيدك الحالي', chart_cloud_loading: 'جاري مزامنة الشارت من السحابة...', chart_contract_label: 'نوع الأصل / العقد:', chart_send_prefix: 'إرسال', chart_history_prefix: 'سجل معاملات',
        recent_tx_title: 'آخر العمليات (USDT و TRX)', btn_view_all: 'عرض الكل', loading_tx: 'جاري تحميل السجل...', no_tx: 'لا توجد نتائج موثّقة مطابقة.', tx_in: 'استلام', tx_out: 'إرسال',
        trx_price_label: 'سعر عملة TRON (TRX)', trx_usd_val_label: 'قيمة رصيدك من TRX', full_tx_title: 'سجل المعاملات الكامل', btn_refresh_log: 'تحديث', btn_export_csv: 'تصدير CSV',
        sec_lang_title: 'الأمان واللغة', settings_lang_label: 'لغة التطبيق', settings_notif_label: 'إشعارات استلام الأموال', btn_test_notif: 'تجربة الإشعار', settings_pin_label: 'قفل الحماية (PIN & Auto-Lock)', pin_enabled: 'مفعّل (قفل تلقائي دقيقتين)', pin_disabled: 'غير مفعّل', btn_change_pin: 'تعيين / تغيير', btn_disable_pin: 'إيقاف',
        backup_title: 'النسخ الاحتياطي (12 كلمة والمفتاح)', backup_desc: 'احفظ عبارة الاسترداد أو المفتاح الخاص بأمان', pk_label: 'المفتاح الخاص (Private Key):', btn_show: 'إظهار', btn_hide: 'إخفاء', btn_copy_pk: 'نسخ المفتاح الخاص للحفظ',
        info_title: 'معلومات المحفظة والشبكة', supported_assets: 'العملات المدعومة', proxy_status: 'حالة الخادم الوسيط', privacy_policy_link: 'سياسة الخصوصية', btn_view_policy: 'عرض', app_version: 'إصدار التطبيق',
        btn_logout: 'تسجيل الخروج وحذف المحافظ من هذا الجهاز', nav_wallet: 'المحفظة', nav_activity: 'السجل والأسعار', nav_settings: 'الإعدادات',
        send_modal_title: 'إرسال أموال (شبكة TRON)', recipient_label: 'عنوان المستلم (يبدأ بحرف T):', btn_contacts: 'جهات الاتصال', btn_scan_qr: 'مسح QR', saved_contacts_title: 'دفتر العناوين المحفوظة', btn_new_contact: '+ حفظ الحالي', contact_name_ph: 'اسم المستلم', btn_save: 'حفظ', no_contacts: 'لا توجد عناوين محفوظة بعد.', toast_contact_saved: 'تم حفظ العنوان!',
        btn_paste: 'لصق', toast_paste_fail: 'اضغط مطولاً داخل الحقل ثم اختر لصق', toast_paste_invalid: 'لا يوجد عنوان TRON صالح في الحافظة', backup_warn: 'لا تشارك هذه البيانات مع أحد ولا تصوّرها. من يملكها يملك أموالك.',
        ct_title: 'جهات الاتصال', ct_add: '+ إضافة', ct_empty: 'لا توجد جهات اتصال بعد. أضف جهة لتسهيل الإرسال لاحقاً.', ct_name: 'الاسم', ct_addr: 'عنوان TRON', ct_edit: 'تعديل جهة اتصال', ct_new: 'جهة اتصال جديدة', ct_send: 'إرسال', ct_copy: 'نسخ', ct_delete: 'حذف', ct_confirm_del: 'حذف هذه الجهة؟', ct_saved: 'تم حفظ جهة الاتصال', ct_deleted: 'تم الحذف', ct_dup: 'هذا العنوان محفوظ مسبقاً', ct_name_req: 'اكتب اسماً للجهة', ct_save_as: 'حفظ كجهة اتصال', ct_cancel: 'إلغاء',
        td_title_in: 'استلام', td_title_out: 'إرسال', td_date: 'التاريخ', td_from: 'المرسل', td_to: 'المستلم', td_txid: 'رقم العملية', td_network: 'الشبكة', td_fee: 'رسوم الشبكة', td_status: 'الحالة', td_confirmed: 'مؤكدة', td_explorer: 'عرض على Tronscan', td_copied: 'تم النسخ', td_contact: 'جهة الاتصال',
        network_gas_label: 'طاقة الشبكة المقدّرة:', gas_checking: 'جاري الفحص...', gas_existing: '~14 TRX (عنوان مفعّل)', gas_new_wallet: '~28 TRX (عنوان جديد)', gas_trx_transfer: '~1.1 TRX',
        scan_modal_title: 'مسح رمز الاستجابة (QR)', scan_modal_hint: 'وجّه الكاميرا نحو رمز QR الخاص بعنوان محفظة TRON', toast_camera_err: 'تعذّر فتح الكاميرا', toast_qr_detected: 'تم التقاط العنوان!',
        receipt_title: 'تم التحويل بنجاح', receipt_to: 'إلى العنوان:', receipt_fee: 'رسوم الخدمة:', receipt_date: 'التاريخ والوقت:', receipt_txid: 'رقم العملية (TXID):', btn_share_receipt_img: 'مشاركة كصورة', btn_copy_receipt: 'نسخ النص', toast_receipt_copied: 'تم نسخ الإيصال!', toast_receipt_saved: 'تم حفظ صورة الإيصال!',
        btn_max: 'الحد الأقصى', amount_avail: 'المبلغ (المتاح:', service_fee_label: 'رسوم الخدمة (المنصة):', total_deduct_label: 'الإجمالي المخصوم:', note_usdt: 'الرسوم تُدفع بـ TRX.', note_trx: 'ملاحظة: تحويل TRX يخصم رسوم الخدمة + ~1.1 TRX للشبكة.', btn_confirm_send: 'تأكيد وإرسال الآن', btn_sending: 'جاري التنفيذ...',
        receive_modal_title: 'استلام USDT و TRX', unified_badge: 'عنوان موحد يدعم USDT (TRC20) و TRX معاً', receive_gas_hint: 'لشحن طاقة الرسوم، أرسل عملة TRX إلى هذا العنوان نفسه:', btn_copy_unified: 'نسخ العنوان الموحد',
        pin_enter_title: 'أدخل رمز الحماية (PIN)', pin_enter_sub: 'أدخل الرمز المكون من 4 أرقام للمتابعة', pin_setup_title: 'تعيين رمز حماية جديد (PIN)', pin_setup_sub: 'اختر 4 أرقام لحماية محفظتك', pin_confirm_title: 'تأكيد رمز الحماية (PIN)', pin_confirm_sub: 'أعد إدخال الرمز للتأكيد', pin_cancel: 'إلغاء', pin_skip: 'تخطي حالياً',
        toast_pin_set: 'تم تفعيل قفل الحماية!', toast_pin_mismatch: 'الرمزان غير متطابقين', toast_pin_wrong: 'رمز PIN غير صحيح', toast_pin_off: 'تم إيقاف القفل', toast_copied_addr: 'تم نسخ العنوان!', toast_copied_pk: 'تم نسخ المفتاح!', toast_copied_seed: 'تم نسخ عبارة الاسترداد!',
        toast_invalid_addr: 'عنوان المستلم غير صحيح', toast_insufficient: 'الرصيد غير كافٍ', toast_low_gas: 'رصيد TRX غير كافٍ للرسوم', toast_low_gas_fee: 'رصيد TRX غير كافٍ للطاقة ورسوم الخدمة (المطلوب تقريباً {n} TRX)', toast_fee_price: 'تعذّر جلب سعر TRX لحساب الرسوم. تحقق من الاتصال وحاول مجدداً', toast_fee_deferred: 'تم الإرسال، لكن تعذّر تحصيل رسوم الخدمة. ستظهر في العملية القادمة', toast_fee_token_fail: 'تمت المبادلة، لكن تعذّر تحصيل رسوم الخدمة', pending_fee_label: 'رسوم سابقة لم تُحصّل:', toast_sent_ok: 'تم الإرسال بنجاح!', toast_sent_fail: 'فشلت العملية: تأكد من رصيد TRX والسيولة', toast_csv_ok: 'تم تصدير كشف الحساب CSV!', confirm_logout: 'هل أنت متأكد؟ احفظ مفاتيحك قبل الخروج!'
      },
      en: {
        dir: 'ltr', lang_modal_title: 'Select App Language', lang_modal_sub: 'Instant interface & layout switch', lang_active_badge: 'Active ✓', lang_select_badge: 'Select',
        token_mgr_title: 'Manage & Search Tokens', scam_shield_sub: 'Protected by Anti-Scam & Impersonation Shield', token_search_ph: 'Search verified tokens or paste T... contract',
        contract_detected: 'TRC20 Contract Security Scan', btn_add_token: '+ Add', filter_all: 'All', filter_verified: '✓ Verified', filter_enabled: 'Enabled',
        unverified_contract_warn: '⚠️ Warning: Unverified contract. Verify its source to avoid fake scam tokens.',
        toast_scam_blocked: '🛡️ Blocked: Impersonates an official token!',
        btn_manage_tokens: 'Manage Tokens', home_search_ph: 'Search verified tokens or paste contract...', btn_explore_all: 'Safe Search', toast_token_added: 'Token added to wallet!', toast_token_removed: 'Token hidden',
        app_title: 'T-Guard Wallet', status_online: 'Online', status_offline: 'Offline', proxy_active: 'Active & Encrypted',
        welcome_title: 'Welcome to T-Guard Wallet', welcome_desc: 'Create a new 12-word self-custody wallet or import via Seed Phrase / Private Key.',
        btn_create_wallet: '+ Create New Wallet (12-Word)', btn_import_wallet: 'Import (12-Word or Private Key)', label_enter_pk: 'Enter 12-Word Seed Phrase or 64-char Private Key:', btn_confirm_import: 'Confirm Import',
        total_usdt_label: 'Available USDT Balance', btn_refresh: 'Refresh', trx_gas_label: 'TRON Balance (TRX / Gas):', btn_send_short: 'Send', unified_addr_label: 'Unified Address:', btn_copy: 'Copy',
        btn_send_asset: 'Send', btn_receive_qr: 'Receive', btn_swap: 'Swap', tokens_section_title: 'Tokens',
        mw_title: 'Multi-Wallet Manager', mw_sub: 'Switch wallets or add a new account', mw_btn_create: '+ New Wallet (12-Word)', mw_btn_import: 'Import Wallet', mw_name_ph: 'Wallet Name (e.g. Business)', mw_secret_ph: 'Enter 12-word phrase or 64-char Private Key...',
        swap_title: 'Universal Instant Swap', swap_sub: 'Convert any token to USDT in one tap', swap_from: 'Sell (From):', swap_to_est: 'Receive (To):', swap_route_label: 'Smart Liquidity Route:', btn_confirm_swap: 'Confirm Instant Swap',
        chart_live_price: 'Live Market Price', chart_your_balance: 'Your Balance', chart_cloud_loading: 'Syncing live chart from cloud...', chart_contract_label: 'Asset / Contract:', chart_send_prefix: 'Send', chart_history_prefix: 'History:',
        recent_tx_title: 'Recent Activity (USDT & TRX)', btn_view_all: 'View All', loading_tx: 'Loading transactions...', no_tx: 'No verified matching tokens found.', tx_in: 'Received', tx_out: 'Sent',
        trx_price_label: 'TRON (TRX) Live Price', trx_usd_val_label: 'Your TRX Value', full_tx_title: 'Full Transaction History', btn_refresh_log: 'Refresh', btn_export_csv: 'Export CSV',
        sec_lang_title: 'Security & Language', settings_lang_label: 'App Language', settings_notif_label: 'Incoming Deposit Alerts', btn_test_notif: 'Test Alert', settings_pin_label: 'Security PIN & Auto-Lock', pin_enabled: 'Enabled (2m Auto-Lock)', pin_disabled: 'Disabled', btn_change_pin: 'Set / Change', btn_disable_pin: 'Disable',
        backup_title: 'Backup (12-Word & Key)', backup_desc: 'Save your recovery phrase or private key safely', pk_label: 'Private Key:', btn_show: 'Show', btn_hide: 'Hide', btn_copy_pk: 'Copy Private Key',
        info_title: 'Wallet & Network Info', supported_assets: 'Supported Assets', proxy_status: 'Gateway Status', privacy_policy_link: 'Privacy Policy', btn_view_policy: 'View', app_version: 'App Version',
        btn_logout: 'Log Out & Remove All Wallets', nav_wallet: 'Wallet', nav_activity: 'Activity & Market', nav_settings: 'Settings',
        send_modal_title: 'Send Crypto (TRON)', recipient_label: 'Recipient Address (starts with T):', btn_contacts: 'Contacts', btn_scan_qr: 'Scan QR', saved_contacts_title: 'Address Book', btn_new_contact: '+ Save Current', contact_name_ph: 'Contact Name', btn_save: 'Save', no_contacts: 'No saved contacts yet.', toast_contact_saved: 'Contact saved!',
        btn_paste: 'Paste', toast_paste_fail: 'Long-press inside the field and choose Paste', toast_paste_invalid: 'No valid TRON address in clipboard', backup_warn: 'Never share this data and never screenshot it. Whoever has it owns your funds.',
        ct_title: 'Contacts', ct_add: '+ Add', ct_empty: 'No contacts yet. Add one to send faster next time.', ct_name: 'Name', ct_addr: 'TRON address', ct_edit: 'Edit contact', ct_new: 'New contact', ct_send: 'Send', ct_copy: 'Copy', ct_delete: 'Delete', ct_confirm_del: 'Delete this contact?', ct_saved: 'Contact saved', ct_deleted: 'Deleted', ct_dup: 'This address is already saved', ct_name_req: 'Enter a name', ct_save_as: 'Save as contact', ct_cancel: 'Cancel',
        td_title_in: 'Receive', td_title_out: 'Send', td_date: 'Date', td_from: 'Sender', td_to: 'Recipient', td_txid: 'Transaction', td_network: 'Network', td_fee: 'Network fee', td_status: 'Status', td_confirmed: 'Confirmed', td_explorer: 'View on Tronscan', td_copied: 'Copied', td_contact: 'Contact',
        network_gas_label: 'Estimated Gas:', gas_checking: 'Checking...', gas_existing: '~14 TRX (Active USDT)', gas_new_wallet: '~28 TRX (New Wallet)', gas_trx_transfer: '~1.1 TRX',
        scan_modal_title: 'Scan QR Code', scan_modal_hint: 'Point camera at TRON QR code', toast_camera_err: 'Camera access denied', toast_qr_detected: 'Address scanned!',
        receipt_title: 'Transfer Successful', receipt_to: 'Recipient:', receipt_fee: 'Service Fee:', receipt_date: 'Date & Time:', receipt_txid: 'TXID:', btn_share_receipt_img: 'Share Image', btn_copy_receipt: 'Copy Text', toast_receipt_copied: 'Receipt copied!', toast_receipt_saved: 'Receipt saved!',
        btn_max: 'MAX', amount_avail: 'Amount (Avail:', service_fee_label: 'Platform Fee:', total_deduct_label: 'Total Deducted:', note_usdt: 'Fees are paid in TRX.', note_trx: 'Note: TRX transfer deducts service fee + ~1.1 TRX gas.', btn_confirm_send: 'Confirm & Send Now', btn_sending: 'Broadcasting...',
        receive_modal_title: 'Receive USDT & TRX', unified_badge: 'Unified address for USDT (TRC20) & TRX', receive_gas_hint: 'Send TRX to this same address to top up gas:', btn_copy_unified: 'Copy Unified Address',
        pin_enter_title: 'Enter Security PIN', pin_enter_sub: 'Enter your 4-digit PIN', pin_setup_title: 'Create Security PIN', pin_setup_sub: 'Choose a 4-digit PIN', pin_confirm_title: 'Confirm Security PIN', pin_confirm_sub: 'Re-enter your 4-digit PIN', pin_cancel: 'Cancel', pin_skip: 'Skip for now',
        toast_pin_set: 'PIN enabled!', toast_pin_mismatch: 'PINs do not match', toast_pin_wrong: 'Incorrect PIN', toast_pin_off: 'PIN disabled', toast_copied_addr: 'Address copied!', toast_copied_pk: 'Private Key copied!', toast_copied_seed: 'Seed phrase copied!',
        toast_invalid_addr: 'Invalid TRON address', toast_insufficient: 'Insufficient balance', toast_low_gas: 'Low TRX balance for gas', toast_low_gas_fee: 'Not enough TRX for energy and the service fee (about {n} TRX needed)', toast_fee_price: 'Could not get the TRX price to compute the fee. Check your connection and try again', toast_fee_deferred: 'Sent, but the service fee could not be collected. It will be shown on your next send', toast_fee_token_fail: 'Swapped, but the service fee could not be collected', pending_fee_label: 'Earlier uncollected fee:', toast_sent_ok: 'Sent successfully!', toast_sent_fail: 'Failed: check TRX gas & liquidity', toast_csv_ok: 'CSV statement exported!', confirm_logout: 'Are you sure? Back up your keys first!'
      },
      de: { dir: 'ltr', app_title: 'T-Guard Wallet', status_online: 'Verbunden', status_offline: 'Getrennt', proxy_active: 'Aktiv', btn_send_short: 'Senden', btn_receive_qr: 'Empfangen', btn_swap: 'Tauschen', tokens_section_title: 'Token', btn_manage_tokens: 'Verwalten', home_search_ph: 'Token suchen...', btn_export_csv: 'CSV Export', privacy_policy_link: 'Datenschutz', btn_view_policy: 'Ansehen', nav_wallet: 'Wallet', nav_activity: 'Verlauf', nav_settings: 'Einstellungen' },
      ru: { dir: 'ltr', app_title: 'T-Guard Wallet', status_online: 'В сети', status_offline: 'Нет сети', proxy_active: 'Активен', btn_send_short: 'Отправить', btn_receive_qr: 'Получить', btn_swap: 'Обмен', tokens_section_title: 'Токены', btn_manage_tokens: 'Управление', home_search_ph: 'Поиск токена...', btn_export_csv: 'Экспорт CSV', privacy_policy_link: 'Конфиденциальность', btn_view_policy: 'Открыть', nav_wallet: 'Кошелёк', nav_activity: 'История', nav_settings: 'Настройки' }
    };



    // Standard TRON derivation path (same as TronLink / Trust Wallet / Ledger Live).
    const TRON_HD_PATH = "m/44'/195'/0'/0/0";

    function requireCryptoLibs() {
      if (!window.ethers || !window.ethers.Wallet || !window.ethers.utils) throw new Error('CRYPTO_LIB_MISSING');
      if (typeof TronWeb !== 'function') throw new Error('CRYPTO_LIB_MISSING');
    }

    function generateBip39TronAccount() {
      requireCryptoLibs();
      // 128-bit CSPRNG entropy -> real BIP-39 12-word phrase -> BIP-44 path 195 (TRON)
      const entropy = window.crypto.getRandomValues(new Uint8Array(16));
      const phrase = window.ethers.utils.entropyToMnemonic(entropy);
      const node = window.ethers.utils.HDNode.fromMnemonic(phrase).derivePath(TRON_HD_PATH);
      const pk = (node.privateKey || '').replace(/^0x/i, '');
      if (!/^[0-9a-fA-F]{64}$/.test(pk)) throw new Error('KEYGEN_FAILED');
      entropy.fill(0);
      return { privateKey: pk, mnemonic: phrase };
    }


    function parseSecretToTronAccount(rawInput) {
      const cleaned = String(rawInput || '').trim().replace(/^0x/i, '');
      if (!cleaned) return null;
      if (/^[0-9a-fA-F]{64}$/.test(cleaned)) {
        if (/^0+$/.test(cleaned)) return null;
        return { privateKey: cleaned.toLowerCase(), mnemonic: '' };
      }
      const words = cleaned.toLowerCase().split(/\s+/).filter(Boolean);
      if (words.length === 12 || words.length === 24) {
        try {
          requireCryptoLibs();
          const phrase = words.join(' ');
          if (!window.ethers.utils.isValidMnemonic(phrase)) return null;   // checks word list + checksum
          const node = window.ethers.utils.HDNode.fromMnemonic(phrase).derivePath(TRON_HD_PATH);
          const pk = (node.privateKey || '').replace(/^0x/i, '');
          if (/^[0-9a-fA-F]{64}$/.test(pk)) return { privateKey: pk, mnemonic: phrase };
        } catch (e) {}
      }
      return null;
    }

    function t(key) {
      return (TRANSLATIONS[currentLang] && TRANSLATIONS[currentLang][key]) || TRANSLATIONS.en[key] || TRANSLATIONS.ar[key] || key;
    }

    function getCapacitorPlugin(name) {
      const cap = window.Capacitor;
      if (!cap) return null;
      if (cap.Plugins && cap.Plugins[name]) return cap.Plugins[name];
      if (typeof cap.registerPlugin === 'function') {
        try { return cap.registerPlugin(name); } catch (_) {}
      }
      return null;
    }



    // Storage wrapper. On Android the data is additionally wrapped by a hardware-backed
    // AndroidKeyStore key through our own tiny native plugin (TGKeystore, see android-plugin/).
    const SecureVault = {
      _plugin() { return getCapacitorPlugin('TGKeystore'); },
      async get(key) {
        let raw = null;
        try { raw = localStorage.getItem(key); } catch (e) { return null; }
        if (!raw) return null;
        if (raw.startsWith('k1:')) {
          const p = this._plugin();
          if (!p) return null;
          try { const r = await p.unwrap({ value: raw.slice(3) }); return (r && r.value != null) ? String(r.value) : null; } catch (e) { return null; }
        }
        return raw.startsWith('p0:') ? raw.slice(3) : null;
      },
      async set(key, value) {
        const p = this._plugin();
        let out = 'p0:' + String(value);
        if (p) { try { const r = await p.wrap({ value: String(value) }); if (r && r.value) out = 'k1:' + r.value; } catch (e) {} }
        localStorage.setItem(key, out);
      },
      async remove(key) { try { localStorage.removeItem(key); } catch (e) {} }
    };

    function getPinState() { try { return JSON.parse(localStorage.getItem(PIN_STATE_KEY) || '{}') || {}; } catch (_) { return {}; } }
    function setPinState(s) { try { localStorage.setItem(PIN_STATE_KEY, JSON.stringify(s)); } catch (_) {} }
    function setPinBusyUI(on) { const c = document.getElementById('pinDotsContainer'); if (c) c.classList.toggle('opacity-50', !!on); }

    async function createVaultWithPin(pin) {
      const payload = { v: 2, wallets: walletsList, active: activeWalletObj ? activeWalletObj.id : null };
      const s = await TGVault.create(payload, pin);
      await SecureVault.set(VAULT_KEY, s.blob);
      vaultSession = { key: s.key, salt: s.salt, it: s.it };
    }
    async function unlockWithPin(pin) {
      const blob = await SecureVault.get(VAULT_KEY);
      if (!blob) throw new Error('NO_VAULT');
      const o = await TGVault.open(blob, pin);
      vaultSession = { key: o.key, salt: o.salt, it: o.it };
      walletsList = Array.isArray(o.data.wallets) ? o.data.wallets : [];
      vaultActiveId = o.data.active || null;
    }
    async function verifyPin(pin) {
      const blob = await SecureVault.get(VAULT_KEY);
      if (!blob) throw new Error('NO_VAULT');
      await TGVault.open(blob, pin);
    }

    // ---- QR code (local library, no network) ----
    function renderQr(container, text) {
      if (!container) return;
      container.textContent = '';
      if (!text || typeof qrcode !== 'function') return;
      try {
        const qr = qrcode(0, 'M'); qr.addData(String(text)); qr.make();
        container.innerHTML = qr.createSvgTag({ cellSize: 4, margin: 2, scalable: true });   // library-generated SVG, no user markup
      } catch (_) {}
    }

    // ---- transaction integrity: the node builds the tx, we verify it BEFORE signing ----
    function hexToBytes(h) { const o = new Uint8Array(h.length / 2); for (let i = 0; i < o.length; i++) o[i] = parseInt(h.substr(i * 2, 2), 16); return o; }
    async function assertTxIntegrity(tx) {
      if (!tx || !tx.raw_data_hex || !tx.txID) throw new Error('TX_MISMATCH');
      const d = await crypto.subtle.digest('SHA-256', hexToBytes(tx.raw_data_hex));
      const id = Array.from(new Uint8Array(d)).map(b => b.toString(16).padStart(2, '0')).join('');
      if (id !== String(tx.txID).toLowerCase()) throw new Error('TX_MISMATCH');
      try {   // raw_data JSON must serialise to exactly the bytes that will be signed
        const U = TronWeb.utils && TronWeb.utils.transaction;
        if (U && U.txJsonToPb && U.txPbToRawDataHex) {
          if (U.txPbToRawDataHex(U.txJsonToPb(tx)).toLowerCase() !== String(tx.raw_data_hex).toLowerCase()) throw new Error('TX_MISMATCH');
        }
      } catch (e) { if (e && e.message === 'TX_MISMATCH') throw e; }
    }
    const _hex41 = a => tronWebInstance.address.toHex(a).toLowerCase();
    async function buildVerifiedTrxTransfer(to, sun) {
      const tx = await tronWebInstance.transactionBuilder.sendTrx(to, sun, currentAddress);
      const c = tx && tx.raw_data && tx.raw_data.contract && tx.raw_data.contract[0];
      const v = c && c.parameter && c.parameter.value;
      if (!c || c.type !== 'TransferContract' || !v) throw new Error('TX_MISMATCH');
      if (String(v.to_address).toLowerCase() !== _hex41(to) || String(v.owner_address).toLowerCase() !== _hex41(currentAddress) || Number(v.amount) !== sun) throw new Error('TX_MISMATCH');
      await assertTxIntegrity(tx);
      TX_INTENTS.set(tx, { kind: 'trx', to, amount: String(sun) });
      return tx;
    }
    async function buildVerifiedTrc20Transfer(contract, to, sun) {
      const params = [{ type: 'address', value: to }, { type: 'uint256', value: sun }];
      const r = await tronWebInstance.transactionBuilder.triggerSmartContract(contract, 'transfer(address,uint256)', { feeLimit: 40000000, callValue: 0 }, params, currentAddress);
      const tx = r && r.transaction;
      const c = tx && tx.raw_data && tx.raw_data.contract && tx.raw_data.contract[0];
      const v = c && c.parameter && c.parameter.value;
      if (!r || !r.result || !r.result.result || !c || c.type !== 'TriggerSmartContract' || !v) throw new Error('TX_MISMATCH');
      const expected = 'a9059cbb' + _hex41(to).replace(/^41/, '').padStart(64, '0') + BigInt(sun).toString(16).padStart(64, '0');
      if (String(v.contract_address).toLowerCase() !== _hex41(contract) || String(v.owner_address).toLowerCase() !== _hex41(currentAddress)
          || String(v.data || '').toLowerCase() !== expected || Number(v.call_value || 0) !== 0) throw new Error('TX_MISMATCH');
      await assertTxIntegrity(tx);
      TX_INTENTS.set(tx, { kind: 'trc20', to, contract, amount: String(sun) });
      return tx;
    }
    // what the user approved for each built tx (never serialised into the tx itself)
    const TX_INTENTS = new WeakMap();
    const NATIVE_SIGN_KEY = 'tg_native_sign_v1';
    function recordNativeSign(kind, detail) {
      try {
        const st = JSON.parse(localStorage.getItem(NATIVE_SIGN_KEY) || '{}');
        st[kind] = (Number(st[kind]) || 0) + 1; st.last = kind; st.detail = String(detail || '').slice(0, 40); st.ts = Date.now();
        localStorage.setItem(NATIVE_SIGN_KEY, JSON.stringify(st));
      } catch (_) {}
    }
    // Wallet Core phase 2: the native engine re-reads the raw bytes and signs only what the user approved.
    // Returns the native signature, or '' when the engine is unavailable. Throws TX_MISMATCH when the engine
    // finds that the transaction does not say what the user approved.
    async function nativeSignTron(tx) {
      const intent = TX_INTENTS.get(tx), plug = getCapacitorPlugin('TGWalletCore');
      if (!intent || !plug || !currentPrivateKey) return '';
      try {
        const r = await plug.signTron({ kind: intent.kind, rawDataHex: tx.raw_data_hex, txID: tx.txID, to: intent.to,
          contract: intent.contract || '', amount: intent.amount, privateKey: currentPrivateKey });
        return /^[0-9a-f]{130}$/i.test(String(r && r.signature)) ? String(r.signature).toLowerCase() : '';
      } catch (e) {
        const m = String((e && e.message) || e);
        if (/^rejected:(txid_mismatch|owner_mismatch|to_mismatch|amount_mismatch|contract_mismatch|kind_mismatch|not_transfer|call_value|fee_limit|contract_count|data_len|data_pad)$/.test(m)) {
          recordNativeSign('blocked', m); throw new Error('TX_MISMATCH');
        }
        recordNativeSign('fallback', m); return '';   // engine missing or an unknown tx layout: keep the proven path
      }
    }
    const _rsv = h => { h = String(h || '').toLowerCase().replace(/^0x/, ''); let v = parseInt(h.slice(128, 130), 16); if (v >= 27) v -= 27; return h.slice(0, 128) + v; };
    async function signAndBroadcast(tx) {
      const nativeSig = await nativeSignTron(tx);
      let signed;
      try { signed = await tronWebInstance.trx.sign(tx); }
      catch (e) {
        if (!/Buffer/.test(String(e && e.message))) throw e;
        // fallback signer (secp256k1 over txID) when the TronWeb build lacks Buffer
        const u = window.ethers.utils;
        const sg = new u.SigningKey('0x' + currentPrivateKey).signDigest('0x' + tx.txID);
        signed = Object.assign({}, tx, { signature: [u.hexlify(u.concat([sg.r, sg.s, [sg.recoveryParam]])).slice(2)] });
      }
      if (nativeSig) {
        const jsSig = signed && signed.signature && signed.signature[0];
        if (jsSig && _rsv(jsSig) === _rsv(nativeSig)) { signed = Object.assign({}, signed, { signature: [nativeSig] }); recordNativeSign('match'); }
        else recordNativeSign('diff', _rsv(jsSig).slice(-6) + '/' + _rsv(nativeSig).slice(-6));   // keep the proven JS signature
      }
      const res = await tronWebInstance.trx.sendRawTransaction(signed);
      if (!res || !res.result) throw new Error('BROADCAST_FAIL');
      return { txid: res.txid || signed.txID };
    }

    function hasAlreadyNotifiedTx(txId) {
      if (!txId || txId === 'TGUARD_DEMO_TX_99887766') return false;
      try {
        const list = JSON.parse(localStorage.getItem(NOTIFIED_TX_LIST_KEY) || '[]');
        return list.includes(txId);
      } catch (e) { return false; }
    }

    function rememberNotifiedTx(txId) {
      if (!txId || txId === 'TGUARD_DEMO_TX_99887766') return;
      try {
        const list = JSON.parse(localStorage.getItem(NOTIFIED_TX_LIST_KEY) || '[]');
        if (!list.includes(txId)) {
          list.unshift(txId);
          localStorage.setItem(NOTIFIED_TX_LIST_KEY, JSON.stringify(list.slice(0, 120)));
        }
      } catch (e) {}
    }


    // TRON message signing (TIP-191 v2) done with ethers, so it never depends on Node's Buffer
    function signTronMessage(message) {
      const u = window.ethers.utils;
      const bytes = u.toUtf8Bytes(String(message));
      const digest = u.keccak256(u.concat([u.toUtf8Bytes('\x19TRON Signed Message:\n' + bytes.length), bytes]));
      const sig = new u.SigningKey('0x' + currentPrivateKey).signDigest(digest);
      return u.hexlify(u.concat([sig.r, sig.s, [27 + sig.recoveryParam]]));
    }

    async function signedWorkerPost(path, build) {
      if (!tronWebInstance || !currentAddress) throw new Error('NO_WALLET');
      const ts = Date.now();
      const { message, extra } = await build(ts);
      const sig = signTronMessage(message);
      return fetch(`${WORKER_URL}${path}`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ address: currentAddress, ts, sig, ...extra })
      });
    }
    async function sha256Text(s) {
      const d = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(s));
      return Array.from(new Uint8Array(d)).map(b => b.toString(16).padStart(2, '0')).join('');
    }
    async function unregisterFromWorker() {
      const res = await signedWorkerPost('/api/unregister-fcm', async ts => ({ message: `TGUARD-UNREGISTER|${currentAddress}|${ts}`, extra: {} }));
      return res.ok;
    }
    async function registerFcmTokenWithWorker(token) {
      const statusEl = document.getElementById('notifStatusBadge');
      if (!token || !currentAddress || !appSettings.pushEnabled) {
        if (statusEl) statusEl.textContent = appSettings.pushEnabled ? t('notif_waiting') : t('notif_off');
        return;
      }
      try {
        const res = await signedWorkerPost('/api/register-fcm', async ts => ({
          message: `TGUARD-REGISTER|${currentAddress}|${await sha256Text(token)}|${ts}`, extra: { fcmToken: token }
        }));
        const data = await res.json().catch(() => ({}));
        if (statusEl) {
          if (res.ok && data.ok) { statusEl.textContent = t('notif_on'); statusEl.className = 'text-[11px] text-emerald-400 font-bold'; }
          else { statusEl.textContent = t('notif_error') + ' (' + res.status + (data && data.error ? ' ' + data.error : '') + ')'; statusEl.className = 'text-[11px] text-red-400 font-bold'; }
        }
      } catch (e) {
        if (statusEl) { statusEl.textContent = t('notif_error') + ' (' + String((e && e.message) || e).slice(0, 40) + ')'; statusEl.className = 'text-[11px] text-red-400 font-bold'; }
      }
    }

    async function initCloudPushNotifications() {
      const statusEl = document.getElementById('notifStatusBadge');
      const pushPlugin = getCapacitorPlugin('PushNotifications');

      if (!pushPlugin) {
        if (statusEl) {
          statusEl.textContent = 'تنبيه: إضافة PushNotifications غير محقونة في APK';
          statusEl.className = 'text-[11px] text-amber-400 font-bold';
        }
        return;
      }

      try {
        if (typeof pushPlugin.createChannel === 'function') {
          await pushPlugin.createChannel({
            id: 'tguard_transactions',
            name: 'حوالات T-Guard Wallet',
            description: 'إشعارات فورية عند استلام حوالات USDT و TRX',
            importance: 5,
            visibility: 1,
            sound: 'default',
            vibration: true
          });
        }

        if (!pushListenersBound && typeof pushPlugin.addListener === 'function') {
          pushListenersBound = true;

          pushPlugin.addListener('registration', async (tokenObj) => {
            const token = tokenObj && tokenObj.value ? tokenObj.value : '';
            if (!token) return;
            localStorage.setItem(FCM_TOKEN_KEY, token);
            await registerFcmTokenWithWorker(token);
          });

          pushPlugin.addListener('registrationError', (err) => {
            const msg = (err && (err.error || err.message)) ? (err.error || err.message) : JSON.stringify(err);
            if (statusEl) {
              statusEl.textContent = `فشل Firebase: ${msg}`;
              statusEl.className = 'text-[11px] text-red-400 font-bold';
            }
          });

          pushPlugin.addListener('pushNotificationReceived', async (notif) => {
            const title = notif.title || (currentLang === 'ar' ? '💰 استلام حوالة • T-Guard' : '💰 Deposit Received • T-Guard');
            const body = notif.body || (currentLang === 'ar' ? 'وصلت دفعة جديدة إلى محفظتك.' : 'A new deposit arrived in your wallet.');
            const txId = notif.data && (notif.data.txHash || notif.data.txId) ? (notif.data.txHash || notif.data.txId) : null;
            if (txId && hasAlreadyNotifiedTx(txId)) return;
            if (txId) rememberNotifiedTx(txId);
            showInAppDepositBanner(title, body);
            refreshBalances();
          });

          pushPlugin.addListener('pushNotificationActionPerformed', () => {
            switchTab('activity');
            refreshBalances();
          });
        }

        if (typeof pushPlugin.checkPermissions === 'function') {
          const perm = await pushPlugin.checkPermissions();
          if (perm.receive !== 'granted' && typeof pushPlugin.requestPermissions === 'function') {
            const req = await pushPlugin.requestPermissions();
            if (req.receive !== 'granted') {
              if (statusEl) {
                statusEl.textContent = 'صلاحية الإشعارات مرفوضة من النظام';
                statusEl.className = 'text-[11px] text-red-400 font-bold';
              }
              return;
            }
          }
        }

        if (typeof pushPlugin.register === 'function') {
          await pushPlugin.register();
        }
      } catch (e) {
        if (statusEl) {
          statusEl.textContent = `خطأ تهيئة: ${e.message}`;
          statusEl.className = 'text-[11px] text-red-400 font-bold';
        }
      }
    }

    async function initTGuardNotifications() {
      try {
        const localNotif = getCapacitorPlugin('LocalNotifications');
        if (localNotif) {
          if (typeof localNotif.checkPermissions === 'function') {
            const perm = await localNotif.checkPermissions();
            if (perm.display !== 'granted' && typeof localNotif.requestPermissions === 'function') {
              await localNotif.requestPermissions();
            }
          }
          if (typeof localNotif.createChannel === 'function') {
            await localNotif.createChannel({
              id: 'tguard_transactions',
              name: 'T-Guard Incoming Transfers',
              description: 'Instant alerts when USDT or TRX arrives in your wallet',
              importance: 5,
              visibility: 1,
              lights: true,
              lightColor: '#10b981',
              vibration: true
            });
          }
        } else if ('Notification' in window && Notification.permission === 'default') {
          await Notification.requestPermission();
        }
      } catch (e) {}

      await initCloudPushNotifications();

      const cachedToken = localStorage.getItem(FCM_TOKEN_KEY);
      if (cachedToken && currentAddress) {
        await registerFcmTokenWithWorker(cachedToken);
      }
      setTimeout(async () => {
        const tkn = localStorage.getItem(FCM_TOKEN_KEY);
        if (tkn && currentAddress) {
          await registerFcmTokenWithWorker(tkn);
        }
      }, 3000);

      startIncomingDepositWatcher();
    }

    function showInAppDepositBanner(title, body) {
      const banner = document.getElementById('luxuryDepositBanner');
      if (!banner) return;
      const tEl = document.getElementById('bannerDepositTitle');
      const bEl = document.getElementById('bannerDepositBody');
      if (tEl) tEl.textContent = title;
      if (bEl) bEl.textContent = body;
      banner.classList.remove('hidden');
      clearTimeout(bannerHideTimer);
      bannerHideTimer = setTimeout(() => banner.classList.add('hidden'), 6500);
    }

    function dismissDepositBanner() {
      const banner = document.getElementById('luxuryDepositBanner');
      if (banner) banner.classList.add('hidden');
    }

    async function triggerLuxuryDepositNotification(tx) {
      try {
        if (tx.txId && hasAlreadyNotifiedTx(tx.txId)) return;
        if (tx.txId) rememberNotifiedTx(tx.txId);

        const amountNum = Number(tx.amount || 0);
        const symbolStr = tx.symbol || tx.asset || 'USDT';
        const shortFrom = tx.from && tx.from.startsWith('T')
          ? `${tx.from.slice(0, 6)}...${tx.from.slice(-5)}`
          : 'TRON Network';

        const title = currentLang === 'ar'
          ? `💰 استلام +${amountNum.toFixed(2)} ${symbolStr} • T-Guard`
          : `💰 Received +${amountNum.toFixed(2)} ${symbolStr} • T-Guard`;

        const body = currentLang === 'ar'
          ? `وصلت دفعة جديدة بقيمة ${amountNum.toFixed(2)} ${symbolStr} إلى محفظتك من (${shortFrom}).`
          : `New deposit of ${amountNum.toFixed(2)} ${symbolStr} arrived from (${shortFrom}).`;

        showInAppDepositBanner(title, body);

        const localNotif = getCapacitorPlugin('LocalNotifications');
        if (localNotif && typeof localNotif.schedule === 'function') {
          if (typeof localNotif.checkPermissions === 'function') {
            const p = await localNotif.checkPermissions();
            if (p.display !== 'granted' && typeof localNotif.requestPermissions === 'function') {
              await localNotif.requestPermissions();
            }
          }
          const notifId = Math.floor(100000 + Math.random() * 899999);
          try {
            await localNotif.schedule({
              notifications: [{
                id: notifId,
                title,
                body,
                largeBody: `${body}\nTXID: ${tx.txId ? tx.txId.slice(0, 14) + '...' : 'Confirmed'}`,
                summaryText: 'T-Guard Secure Wallet',
                channelId: 'tguard_transactions',
                iconColor: '#10b981',
                sound: 'default'
              }]
            });
          } catch (innerErr) {
            await localNotif.schedule({
              notifications: [{
                id: notifId,
                title,
                body,
                channelId: 'tguard_transactions'
              }]
            });
          }
        } else if ('Notification' in window && Notification.permission === 'granted') {
          new Notification(title, { body });
        }

        if (tx.txId !== 'TGUARD_DEMO_TX_99887766') {
          refreshBalances();
        }
      } catch (_) {}
    }

    function testLuxuryNotification() {
      triggerLuxuryDepositNotification({
        txId: 'TGUARD_DEMO_TX_99887766',
        symbol: 'USDT',
        amount: 25.00,
        from: 'T9yD14Nj9j7xAB4dbGeiX9h8unkKHxuWwb'
      });
    }

    function startIncomingDepositWatcher() {
      if (depositWatcherInterval) clearInterval(depositWatcherInterval);
      const checkNow = async () => {
        if (!currentAddress) return;
        try {
          const res = await fetch(`${WORKER_URL}/v1/accounts/${currentAddress}/transactions/trc20?only_to=true&contract_address=${USDT_CONTRACT}&limit=1`, { cache: 'no-store' });
          if (!res.ok) return;
          const data = await res.json();
          const item = data.data && data.data[0];
          if (!item || !item.transaction_id) return;

          const txId = item.transaction_id;
          const storageKey = `${LAST_NOTIFIED_TX_KEY}_${currentAddress}`;
          const lastSeenTxId = localStorage.getItem(storageKey);

          if (!lastSeenTxId) {
            localStorage.setItem(storageKey, txId);
            rememberNotifiedTx(txId);
            return;
          }

          if (lastSeenTxId !== txId) {
            localStorage.setItem(storageKey, txId);
            await triggerLuxuryDepositNotification({
              txId,
              symbol: 'USDT',
              amount: Number(item.value) / 1e6,
              from: item.from
            });
          }
        } catch (e) {}
      };

      checkNow();
      depositWatcherInterval = setInterval(checkNow, 45000);
    }

    function getAllSwappableAssets() {
      const list = [
        { symbol: 'TRX', name: 'TRON', contract: 'TRX', decimals: 6, balance: currentTrxBalance, color: 'tron-ruby-gradient' },
        { symbol: 'USDT', name: 'Tether USD', contract: USDT_CONTRACT, decimals: 6, balance: currentUsdtBalance, color: 'emerald-gradient' }
      ];
      const addedContracts = new Set(['TRX', USDT_CONTRACT]);
      [...enabledCustomTokens, ...tokenDirectory].forEach(tok => {
        if (!addedContracts.has(tok.contract)) {
          addedContracts.add(tok.contract);
          list.push({
            symbol: tok.symbol,
            name: tok.name,
            contract: tok.contract,
            decimals: tok.decimals || 6,
            balance: customBalancesMap[tok.contract] || 0,
            color: tok.color || 'indigo-token-gradient'
          });
        }
      });
      return list;
    }

    function openSwapModal(preselectFromSymbol = null) {
      if (preselectFromSymbol) {
        const all = getAllSwappableAssets();
        const found = all.find(a => a.symbol === preselectFromSymbol);
        if (found) {
          swapFromAssetObj = { symbol: found.symbol, contract: found.contract, decimals: found.decimals };
          swapToAssetObj = found.symbol === 'USDT'
            ? { symbol: 'TRX', contract: 'TRX', decimals: 6 }
            : { symbol: 'USDT', contract: USDT_CONTRACT, decimals: 6 };
        }
      }
      document.getElementById('swapAmountInput').value = '';
      document.getElementById('swapAssetPickerDrawer').classList.add('hidden');
      updateUniversalSwapUI();
      document.getElementById('swapModal').classList.remove('hidden');
    }

    function openSwapFromTokenDetail() {
      const sym = activeDetailAsset;
      closeTokenDetailView();
      openSwapModal(sym);
    }

    function openSwapAssetPicker(target) {
      swapPickerTarget = target;
      const drawer = document.getElementById('swapAssetPickerDrawer');
      const listEl = document.getElementById('swapAssetPickerList');
      const assets = getAllSwappableAssets();

      listEl.innerHTML = assets.map(a => {
        const isCurrent = (target === 'from' ? swapFromAssetObj.contract : swapToAssetObj.contract) === a.contract;
        const safeSym = escapeHtml(a.symbol);
        const safeName = escapeHtml(a.name);
        const safeContract = escapeHtml(a.contract);
        const safeColor = escapeHtml(a.color);
        return `
          <button type="button" data-click="selectSwapAsset('${safeContract}')" class="w-full flex items-center justify-between p-2.5 rounded-xl border ${isCurrent ? 'border-amber-400/70 bg-amber-500/10' : 'border-white/5 bg-slate-900/90 hover:bg-slate-800'} text-xs">
            <div class="flex items-center gap-2.5">
              <span class="w-7 h-7 rounded-full ${safeColor} flex items-center justify-center font-extrabold text-[10px] text-white">${safeSym.slice(0, 4)}</span>
              <div class="text-start">
                <div class="font-extrabold text-white">${safeSym}</div>
                <div class="text-[10px] text-slate-400">${safeName}</div>
              </div>
            </div>
            <span class="font-mono font-bold text-slate-300 ltr">${a.balance.toLocaleString('en-US', { maximumFractionDigits: 4 })}</span>
          </button>
        `;
      }).join('');

      drawer.classList.remove('hidden');
    }

    function selectSwapAsset(contractAddr) {
      const assets = getAllSwappableAssets();
      const chosen = assets.find(a => a.contract === contractAddr);
      if (!chosen) return;

      if (swapPickerTarget === 'from') {
        if (chosen.contract === swapToAssetObj.contract) swapToAssetObj = { ...swapFromAssetObj };
        swapFromAssetObj = { symbol: chosen.symbol, contract: chosen.contract, decimals: chosen.decimals };
      } else {
        if (chosen.contract === swapFromAssetObj.contract) swapFromAssetObj = { ...swapToAssetObj };
        swapToAssetObj = { symbol: chosen.symbol, contract: chosen.contract, decimals: chosen.decimals };
      }

      document.getElementById('swapAssetPickerDrawer').classList.add('hidden');
      document.getElementById('swapAmountInput').value = '';
      updateUniversalSwapUI();
    }

    function flipSwapDirection() {
      const temp = { ...swapFromAssetObj };
      swapFromAssetObj = { ...swapToAssetObj };
      swapToAssetObj = temp;
      document.getElementById('swapAmountInput').value = '';
      updateUniversalSwapUI();
    }

    function getSwapAvailableBalance(assetObj) {
      if (assetObj.contract === 'TRX') return currentTrxBalance;
      if (assetObj.contract === USDT_CONTRACT) return currentUsdtBalance;
      return customBalancesMap[assetObj.contract] || 0;
    }

    function setSwapPercent(pct) {
      let avail = getSwapAvailableBalance(swapFromAssetObj);
      if (swapFromAssetObj.contract === 'TRX') avail = Math.max(0, avail - 15);
      const val = Number((avail * pct).toFixed(4));
      document.getElementById('swapAmountInput').value = val > 0 ? val : '';
      scheduleLiveSwapQuote();
    }

    function buildSunSwapPath(fromObj, toObj) {
      const fromAddr = fromObj.contract === 'TRX' ? WTRX_CONTRACT : fromObj.contract;
      const toAddr = toObj.contract === 'TRX' ? WTRX_CONTRACT : toObj.contract;
      if (fromAddr === WTRX_CONTRACT || toAddr === WTRX_CONTRACT) return [fromAddr, toAddr];
      return [fromAddr, WTRX_CONTRACT, toAddr];
    }

    function updateUniversalSwapUI() {
      const avail = getSwapAvailableBalance(swapFromAssetObj);
      document.getElementById('swapFromBadge').textContent = swapFromAssetObj.symbol;
      document.getElementById('swapToBadge').textContent = swapToAssetObj.symbol;
      document.getElementById('swapFromAvail').textContent = `${avail.toLocaleString('en-US', { maximumFractionDigits: 4 })} ${swapFromAssetObj.symbol}`;

      const routeLabels = swapFromAssetObj.contract === 'TRX' || swapToAssetObj.contract === 'TRX'
        ? `${swapFromAssetObj.symbol} → ${swapToAssetObj.symbol}`
        : `${swapFromAssetObj.symbol} → TRX → ${swapToAssetObj.symbol}`;
      document.getElementById('swapRouteDisplay').textContent = routeLabels;
      document.getElementById('swapEstimatedOutput').textContent = '0.00';
      document.getElementById('swapRateLabel').textContent = `1 ${swapFromAssetObj.symbol} ≈ ...`;
      scheduleLiveSwapQuote(true);
    }

    function scheduleLiveSwapQuote() {
      clearTimeout(swapQuoteTimer);
      swapQuoteTimer = setTimeout(async () => {
        const inputAmt = parseFloat(document.getElementById('swapAmountInput').value) || 0;
        const queryAmt = inputAmt > 0 ? inputAmt : 1;
        const path = buildSunSwapPath(swapFromAssetObj, swapToAssetObj);
        const amountInUnits = BigInt(Math.max(1, Math.round(queryAmt * Math.pow(10, swapFromAssetObj.decimals)))).toString();

        try {
          const router = await tronWebInstance.contract().at(SUNSWAP_V2_ROUTER);
          const amounts = await router.getAmountsOut(amountInUnits, path).call();
          const rawOut = amounts[amounts.length - 1];
          const outHuman = Number(rawOut.toString()) / Math.pow(10, swapToAssetObj.decimals);
          const netOutAfterFee = outHuman * (1 - SWAP_PLATFORM_FEE_PCT);
          const unitRate = netOutAfterFee / queryAmt;

          document.getElementById('swapRateLabel').textContent = `1 ${swapFromAssetObj.symbol} ≈ ${unitRate.toFixed(unitRate < 0.01 ? 6 : 4)} ${swapToAssetObj.symbol}`;
          if (inputAmt > 0) {
            latestLiveSwapOut = netOutAfterFee;
            document.getElementById('swapEstimatedOutput').textContent = netOutAfterFee.toFixed(netOutAfterFee < 1 ? 6 : 2);
          } else {
            latestLiveSwapOut = 0;
            document.getElementById('swapEstimatedOutput').textContent = '0.00';
          }
        } catch (err) {
          const p = currentTrxMarketPrice || 0.29;
          if (swapFromAssetObj.contract === 'TRX' && swapToAssetObj.contract === USDT_CONTRACT) {
            document.getElementById('swapRateLabel').textContent = `1 TRX ≈ $${p.toFixed(4)}`;
            latestLiveSwapOut = inputAmt * p * (1 - SWAP_PLATFORM_FEE_PCT);
            document.getElementById('swapEstimatedOutput').textContent = inputAmt > 0 ? latestLiveSwapOut.toFixed(2) : '0.00';
          } else if (swapFromAssetObj.contract === USDT_CONTRACT && swapToAssetObj.contract === 'TRX') {
            document.getElementById('swapRateLabel').textContent = `1 USDT ≈ ${(1 / p).toFixed(2)} TRX`;
            latestLiveSwapOut = (inputAmt / p) * (1 - SWAP_PLATFORM_FEE_PCT);
            document.getElementById('swapEstimatedOutput').textContent = inputAmt > 0 ? latestLiveSwapOut.toFixed(2) : '0.00';
          } else {
            document.getElementById('swapRateLabel').textContent = 'No Direct Pool';
            document.getElementById('swapEstimatedOutput').textContent = '0.00';
            latestLiveSwapOut = 0;
          }
        }
      }, 280);
    }

    async function executeUniversalSwap() {
      const amt = parseFloat(document.getElementById('swapAmountInput').value);
      const avail = getSwapAvailableBalance(swapFromAssetObj);
      if (isNaN(amt) || amt <= 0 || amt > avail) return showToast(t('toast_insufficient'));
      const swapFromUsdt = swapFromAssetObj.contract === USDT_CONTRACT;
      const swapFeeTrx = swapFromUsdt && currentAddress !== DEVELOPER_FEE_WALLET ? usdFeeToTrx(amt * SWAP_PLATFORM_FEE_PCT) : 0;
      if (swapFromUsdt && currentAddress !== DEVELOPER_FEE_WALLET && !swapFeeTrx) return showToast(t('toast_fee_price'));
      if (currentTrxBalance < 15 + swapFeeTrx) return showToast(t('toast_low_gas_fee').replace('{n}', String(Math.ceil(15 + swapFeeTrx))));

      const runUniversalSwap = async () => {
        const btn = document.getElementById('confirmSwapBtn');
        btn.disabled = true;
        btn.textContent = t('btn_sending');
        try {
          const router = await tronWebInstance.contract().at(SUNSWAP_V2_ROUTER);
          const deadline = Math.floor(Date.now() / 1000) + 600;
          const path = buildSunSwapPath(swapFromAssetObj, swapToAssetObj);

          const devFeeAmt = amt * SWAP_PLATFORM_FEE_PCT;
          const netSwapAmt = swapFromUsdt ? amt : amt - devFeeAmt;   // USDT swaps pay the fee separately in TRX
          const amountInRaw = BigInt(Math.round(netSwapAmt * Math.pow(10, swapFromAssetObj.decimals))).toString();
          const feeInRaw = BigInt(Math.round(devFeeAmt * Math.pow(10, swapFromAssetObj.decimals))).toString();
          const minOutRaw = latestLiveSwapOut > 0
            ? BigInt(Math.max(1, Math.round(latestLiveSwapOut * 0.985 * Math.pow(10, swapToAssetObj.decimals)))).toString()
            : '1';

          if (swapFromAssetObj.contract === 'TRX') {
            await router.swapExactETHForTokens(minOutRaw, path, currentAddress, deadline).send({
              callValue: Number(amountInRaw),
              feeLimit: 100000000
            });
          } else {
            const tokenContract = await tronWebInstance.contract().at(swapFromAssetObj.contract);
            await tokenContract.approve(SUNSWAP_V2_ROUTER, amountInRaw).send({ feeLimit: 40000000 });
            if (swapToAssetObj.contract === 'TRX') {
              await router.swapExactTokensForETH(amountInRaw, minOutRaw, path, currentAddress, deadline).send({ feeLimit: 100000000 });
            } else {
              await router.swapExactTokensForTokens(amountInRaw, minOutRaw, path, currentAddress, deadline).send({ feeLimit: 100000000 });
            }
          }

          // fee after a successful swap: a failure here is reported as such, never as a failed swap
          let feeOk = true, feeMsg = 'toast_fee_deferred';
          if (swapFromAssetObj.contract === 'TRX') feeOk = await collectServiceFee(devFeeAmt, false);
          else if (swapFromUsdt) feeOk = await collectServiceFee(swapFeeTrx, false);
          else if (currentAddress !== DEVELOPER_FEE_WALLET && Number(feeInRaw) > 0) {
            try {
              const feeToken = await tronWebInstance.contract().at(swapFromAssetObj.contract);
              await feeToken.transfer(DEVELOPER_FEE_WALLET, feeInRaw).send({ feeLimit: 40000000 });
            } catch (_) { feeOk = false; feeMsg = 'toast_fee_token_fail'; }
          }

          closeModal('swapModal');
          showToast(t('toast_sent_ok'));
          if (!feeOk) setTimeout(() => showToast(t(feeMsg)), 1200);
          setTimeout(refreshBalances, 4000);
        } catch (err) {
          showToast(t('toast_sent_fail'));
        } finally {
          btn.disabled = false;
          btn.textContent = t('btn_confirm_swap');
        }
      };

      if (cachedPinHash) openPinOverlay('verify_action', runUniversalSwap, true, false);
      else runUniversalSwap();
    }

    function loadCustomTokensFromStorage() {
      try {
        const raw = JSON.parse(localStorage.getItem(CUSTOM_TOKENS_KEY) || '[]');
        enabledCustomTokens = raw.filter(tok => !isImpersonatorToken(tok.symbol, tok.name, tok.contract));
      } catch (e) { enabledCustomTokens = []; }
      enabledCustomTokens.forEach(tok => {
        if (!tokenDirectory.some(d => d.contract === tok.contract)) {
          tokenDirectory.unshift({ ...tok, featured: false, verified: !!tok.verified, price: tok.price || 0, color: 'indigo-token-gradient' });
        }
      });
    }

    function saveCustomTokensToStorage() {
      localStorage.setItem(CUSTOM_TOKENS_KEY, JSON.stringify(enabledCustomTokens));
    }

    async function fetchSunSwapGlobalTokenList() {
      try {
        const res = await fetch(`${WORKER_URL}/api/sunswap-tokens`);
        if (!res.ok) return;
        const json = await res.json();
        const tokens = Array.isArray(json.tokens) ? json.tokens : (Array.isArray(json) ? json : []);
        tokens.forEach(item => {
          const addr = item.address || item.contract;
          const sym = item.symbol || 'TRC20';
          const nm = item.name || sym;
          if (!addr || addr === USDT_CONTRACT || !addr.startsWith('T')) return;
          if (isImpersonatorToken(sym, nm, addr)) return;

          if (!tokenDirectory.some(d => d.contract === addr)) {
            tokenDirectory.push({
              symbol: sym,
              name: nm,
              contract: addr,
              decimals: Number(item.decimals || 6),
              featured: false,
              verified: true,
              price: 0,
              logo: item.logoURI || '',
              color: 'indigo-token-gradient'
            });
          } else if (item.logoURI) {
            const existing = tokenDirectory.find(d => d.contract === addr);
            if (existing && !existing.logo) existing.logo = item.logoURI;
          }
        });
        if (!document.getElementById('tokenSearchModal').classList.contains('hidden')) {
          renderTokenDirectoryList();
        }
      } catch (e) {}
    }

    async function fetchCloudFeaturedTokens() {
      try {
        const res = await fetch(`${WORKER_URL}/api/featured-tokens`);
        if (!res.ok) return;
        const list = await res.json();
        if (Array.isArray(list)) {
          list.forEach(item => {
            if (item.contract && item.symbol && !isImpersonatorToken(item.symbol, item.name, item.contract)) {
              const existingIdx = tokenDirectory.findIndex(d => d.contract === item.contract);
              const normalized = {
                symbol: item.symbol,
                name: item.name || item.symbol,
                contract: item.contract,
                decimals: item.decimals || 6,
                featured: item.featured !== false,
                verified: true,
                price: item.price || 0,
                logo: item.logo || '',
                color: 'gold-gradient'
              };
              if (existingIdx >= 0) tokenDirectory[existingIdx] = { ...tokenDirectory[existingIdx], ...normalized };
              else tokenDirectory.unshift(normalized);
            }
          });
          renderTokenDirectoryList();
        }
      } catch (e) {}
    }

    function openTokenSearchModal(initialQuery = '') {
      const inp = document.getElementById('modalTokenSearchInput');
      inp.value = initialQuery;
      liveSearchResults = [];
      document.getElementById('customContractCard').classList.add('hidden');
      detectedContractCandidate = null;
      filterTokenDirectory();
      document.getElementById('tokenSearchModal').classList.remove('hidden');
      setTimeout(() => inp.focus(), 120);
    }

    function clearTokenSearchInput() {
      document.getElementById('modalTokenSearchInput').value = '';
      liveSearchResults = [];
      document.getElementById('customContractCard').classList.add('hidden');
      detectedContractCandidate = null;
      filterTokenDirectory();
    }

    function setDirectoryFilter(mode) {
      directoryFilterMode = mode;
      ['all', 'verified', 'enabled'].forEach(m => {
        const btn = document.getElementById('dirFilter-' + m);
        if (!btn) return;
        btn.className = m === mode
          ? 'px-3 py-1 rounded-full gold-gradient text-slate-950 shrink-0'
          : 'px-3 py-1 rounded-full bg-white/5 text-slate-300 border border-white/10 shrink-0';
      });
      renderTokenDirectoryList();
    }

    function filterTokenDirectory() {
      const q = document.getElementById('modalTokenSearchInput').value.trim();
      document.getElementById('clearSearchBtn').classList.toggle('hidden', !q);

      if (/^T[1-9A-HJ-NP-Za-km-z]{33}$/.test(q) && q !== USDT_CONTRACT) {
        const alreadyKnown = tokenDirectory.find(d => d.contract === q) || liveSearchResults.find(d => d.contract === q);
        if (!alreadyKnown) lookupSmartContractOnChain(q);
        else document.getElementById('customContractCard').classList.add('hidden');
      } else {
        document.getElementById('customContractCard').classList.add('hidden');
      }

      renderTokenDirectoryList();

      clearTimeout(liveApiSearchTimer);
      if (q.length >= 2 && !/^T[1-9A-HJ-NP-Za-km-z]{33}$/.test(q)) {
        liveApiSearchTimer = setTimeout(() => searchTokensViaTronScanAPI(q), 320);
      } else if (q.length < 2) {
        liveSearchResults = [];
        renderTokenDirectoryList();
      }
    }

    async function searchTokensViaTronScanAPI(query) {
      const spinner = document.getElementById('searchLiveSpinner');
      if (spinner) spinner.classList.remove('hidden');
      try {
        const res = await fetch(`${WORKER_URL}/api/tronscan-search?query=${encodeURIComponent(query)}`);
        if (!res.ok) return;
        const data = await res.json();
        const items = Array.isArray(data.tokens) ? data.tokens : [];

        liveSearchResults = items
          .filter(it => {
            const addr = it.contractAddress;
            const sym = it.abbr || '';
            const nm = it.name || sym;
            if (!addr || addr === USDT_CONTRACT || !addr.startsWith('T')) return false;
            if (isImpersonatorToken(sym, nm, addr)) return false;
            const rep = String(it.reputation || it.level || '').toLowerCase();
            if (rep === '3' || rep === '4' || rep === 'unsafe' || rep === 'suspicious') return false;
            const isVerified = Boolean(it.vip || it.blueTag || it.isTop);
            const hasRealActivity = Number(it.nrOfTokenHolders || 0) >= 50;
            return isVerified || hasRealActivity;
          })
          .map(it => ({
            symbol: it.abbr || 'TRC20',
            name: it.name || it.abbr || 'TRON Token',
            contract: it.contractAddress,
            decimals: Number(it.decimal || 6),
            featured: false,
            verified: Boolean(it.vip || it.blueTag || it.isTop),
            price: Number(it.priceInUsd || 0),
            logo: it.imgUrl || '',
            color: 'indigo-token-gradient'
          }));

        liveSearchResults.forEach(tok => {
          if (!tokenDirectory.some(d => d.contract === tok.contract)) tokenDirectory.push(tok);
        });
        renderTokenDirectoryList();
      } catch (e) {
      } finally {
        if (spinner) spinner.classList.add('hidden');
      }
    }

    async function lookupSmartContractOnChain(contractAddr) {
      const card = document.getElementById('customContractCard');
      const titleEl = document.getElementById('detectedTokenTitle');
      const metaEl = document.getElementById('detectedTokenMeta');
      const addBtn = document.getElementById('importDetectedTokenBtn');
      const warnEl = document.getElementById('unverifiedContractWarning');

      card.classList.remove('hidden');
      warnEl.classList.add('hidden');
      titleEl.textContent = t('gas_checking');
      metaEl.textContent = contractAddr.slice(0, 10) + '...' + contractAddr.slice(-8);
      addBtn.disabled = true;

      clearTimeout(contractLookupTimer);
      contractLookupTimer = setTimeout(async () => {
        try {
          if (!tronWebInstance) return;
          const c = await tronWebInstance.contract().at(contractAddr);
          const [nameRaw, symRaw, decRaw] = await Promise.all([
            c.name().call(),
            c.symbol().call(),
            c.decimals().call()
          ]);
          const name = String(nameRaw || 'Custom TRC20');
          const symbol = String(symRaw || 'TRC20');
          const decimals = Number(decRaw || 6);

          if (isImpersonatorToken(symbol, name, contractAddr)) {
            titleEl.textContent = t('toast_scam_blocked');
            titleEl.className = 'text-xs font-extrabold text-red-400 mt-0.5';
            addBtn.disabled = true;
            showToast(t('toast_scam_blocked'));
            return;
          }

          titleEl.className = 'text-sm font-extrabold text-white mt-0.5 truncate';
          detectedContractCandidate = { symbol, name, contract: contractAddr, decimals, featured: false, verified: false, price: 0, color: 'indigo-token-gradient' };
          titleEl.textContent = `${name} (${symbol})`;
          metaEl.textContent = `Decimals: ${decimals} • ${contractAddr.slice(0, 8)}...${contractAddr.slice(-6)}`;
          warnEl.classList.remove('hidden');
          addBtn.disabled = false;
        } catch (err) {
          titleEl.textContent = t('toast_invalid_addr');
          addBtn.disabled = true;
        }
      }, 300);
    }

    function confirmImportDetectedToken() {
      if (!detectedContractCandidate) return;
      const tok = detectedContractCandidate;
      if (isImpersonatorToken(tok.symbol, tok.name, tok.contract)) return showToast(t('toast_scam_blocked'));
      if (!tokenDirectory.some(d => d.contract === tok.contract)) tokenDirectory.unshift(tok);
      if (!enabledCustomTokens.some(e => e.contract === tok.contract)) {
        enabledCustomTokens.push(tok);
        saveCustomTokensToStorage();
      }
      document.getElementById('customContractCard').classList.add('hidden');
      detectedContractCandidate = null;
      renderTokenDirectoryList();
      renderCustomTokensHomeList();
      refreshCustomTokenBalances();
      showToast(t('toast_token_added'));
    }

    function toggleCustomToken(contractAddr) {
      const tok = tokenDirectory.find(d => d.contract === contractAddr);
      if (!tok) return;
      if (isImpersonatorToken(tok.symbol, tok.name, tok.contract)) return showToast(t('toast_scam_blocked'));
      const idx = enabledCustomTokens.findIndex(e => e.contract === contractAddr);
      if (idx >= 0) {
        enabledCustomTokens.splice(idx, 1);
        showToast(t('toast_token_removed'));
      } else {
        enabledCustomTokens.push(tok);
        showToast(t('toast_token_added'));
        refreshCustomTokenBalances();
      }
      saveCustomTokensToStorage();
      renderTokenDirectoryList();
      renderCustomTokensHomeList();
    }

    function renderTokenDirectoryList() {
      const container = document.getElementById('tokenDirectoryList');
      const countBadge = document.getElementById('directoryCountBadge');
      const q = (document.getElementById('modalTokenSearchInput').value || '').trim().toLowerCase();

      let list = tokenDirectory.filter(item => {
        if (isImpersonatorToken(item.symbol, item.name, item.contract)) return false;
        if (directoryFilterMode === 'verified' && !item.verified) return false;
        if (directoryFilterMode === 'enabled' && !enabledCustomTokens.some(e => e.contract === item.contract)) return false;
        if (!q) return true;
        return item.symbol.toLowerCase().includes(q) || item.name.toLowerCase().includes(q) || item.contract.toLowerCase().includes(q);
      });

      list.sort((a, b) => (b.verified ? 1 : 0) - (a.verified ? 1 : 0));
      if (countBadge) countBadge.textContent = list.length ? `${list.length}` : '';

      if (!list.length) {
        container.innerHTML = `<div class="text-center text-xs text-slate-400 py-6">${escapeHtml(t('no_tx'))}</div>`;
        return;
      }

      container.innerHTML = list.slice(0, 80).map(tok => {
        const isEnabled = enabledCustomTokens.some(e => e.contract === tok.contract);
        const safeName = escapeHtml(tok.name);
        const safeSymbol = escapeHtml(tok.symbol);
        const safeContract = escapeHtml(tok.contract);
        const safeColor = escapeHtml(tok.color || 'indigo-token-gradient');
        const shortC = escapeHtml(tok.contract.slice(0, 6) + '...' + tok.contract.slice(-5));
        const avatarHtml = tokenAvatarHtml(tok, 40);

        const verifiedBadge = tok.verified
          ? `<span class="text-[9px] font-extrabold px-1.5 py-0.5 rounded bg-emerald-500/20 text-emerald-400" title="Verified Official Contract">✓</span>`
          : `<span class="text-[9px] font-extrabold px-1.5 py-0.5 rounded bg-amber-500/15 text-amber-300" title="Unverified Custom Token">!</span>`;

        return `
          <div class="glass-card rounded-2xl p-3 flex items-center justify-between">
            <div class="flex items-center gap-3 overflow-hidden">
              ${avatarHtml}
              <div class="overflow-hidden">
                <div class="flex items-center gap-1.5">
                  <span class="text-xs font-extrabold text-white truncate">${safeName}</span>
                  <span class="text-[9px] font-extrabold px-1.5 py-0.5 rounded bg-white/10 text-slate-300">${safeSymbol}</span>
                  ${verifiedBadge}
                </div>
                <div class="text-[10px] font-mono text-slate-400 ltr truncate">${shortC}</div>
              </div>
            </div>
            <button data-click="toggleCustomToken('${safeContract}')" class="w-11 h-6 rounded-full p-0.5 transition-colors shrink-0 ${isEnabled ? 'emerald-gradient' : 'bg-slate-800 border border-white/10'}">
              <div class="w-5 h-5 rounded-full bg-white shadow transition-transform ${isEnabled ? 'rtl:-translate-x-5 ltr:translate-x-5' : 'translate-x-0'}"></div>
            </button>
          </div>
        `;
      }).join('');
    }

    function renderCustomTokensHomeList() {
      const container = document.getElementById('customTokensHomeList');
      if (!container) return;
      if (!enabledCustomTokens.length) {
        container.innerHTML = '';
        return;
      }
      container.innerHTML = enabledCustomTokens.map(tok => {
        const bal = customBalancesMap[tok.contract] || 0;
        const balStr = isPrivacyHidden ? '••••' : bal.toLocaleString('en-US', { maximumFractionDigits: 4 });
        const usdStr = isPrivacyHidden ? '••••' : '$' + (bal * (tok.price || 0)).toFixed(2);
        const safeName = escapeHtml(tok.name);
        const safeSymbol = escapeHtml(tok.symbol);
        const safeContract = escapeHtml(tok.contract);
        const safeColor = escapeHtml(tok.color || 'indigo-token-gradient');
        const avatarHtml = tokenAvatarHtml(tok, 44);

        return `
          <div data-click="openCustomTokenDetail('${safeContract}')" class="asset-row-card rounded-2xl p-3.5 flex items-center justify-between cursor-pointer">
            <div class="flex items-center gap-3">
              ${avatarHtml}
              <div>
                <div class="flex items-center gap-1.5">
                  <span class="text-sm font-extrabold text-white">${safeName}</span>
                  <span class="text-[9px] font-extrabold px-1.5 py-0.5 rounded ${tok.verified ? 'bg-emerald-500/15 text-emerald-400' : 'bg-amber-500/15 text-amber-300'}">TRC20 ${tok.verified ? '✓' : ''}</span>
                </div>
                <div class="text-xs text-slate-400 font-semibold ltr mt-0.5">
                  <span>${escapeHtml(balStr)}</span> ${safeSymbol}
                </div>
              </div>
            </div>
            <div class="text-right ltr">
              <div class="text-sm font-extrabold text-white">${escapeHtml(usdStr)}</div>
              <div class="text-[10px] font-bold text-slate-400">${safeSymbol}</div>
            </div>
          </div>
        `;
      }).join('');
    }

    function refreshCustomTokenBalances(trc20Array = null) {
      if (!enabledCustomTokens.length) return;
      if (Array.isArray(trc20Array)) {
        enabledCustomTokens.forEach(tok => {
          const found = trc20Array.find(item => item[tok.contract] !== undefined);
          customBalancesMap[tok.contract] = found ? Number(found[tok.contract]) / Math.pow(10, tok.decimals || 6) : 0;
        });
        renderCustomTokensHomeList();
      } else {
        refreshBalances();
      }
    }

    function openCustomTokenDetail(contractAddr) {
      const tok = enabledCustomTokens.find(e => e.contract === contractAddr);
      if (!tok) return;
      activeDetailAsset = tok.symbol;
      const iconEl = document.getElementById('detailTokenIcon');
      iconEl.className = `w-8 h-8 rounded-full ${tok.color || 'indigo-token-gradient'} flex items-center justify-center font-extrabold text-[10px] text-white shadow-md`;
      iconEl.textContent = tok.symbol.slice(0, 4);
      document.getElementById('detailTokenName').textContent = `${tok.name} (${tok.symbol})`;
      document.getElementById('detailTokenNetwork').textContent = tok.verified ? 'TRC20 Verified ✓' : 'TRC20 Custom Token';
      const bal = customBalancesMap[tok.contract] || 0;
      document.getElementById('detailOwnedCrypto').textContent = isPrivacyHidden ? `•••• ${tok.symbol}` : `${bal.toFixed(4)} ${tok.symbol}`;
      document.getElementById('detailOwnedUsd').textContent = isPrivacyHidden ? '••••' : `$${(bal * (tok.price || 0)).toFixed(2)}`;
      document.getElementById('detailLivePrice').textContent = '$' + (tok.price || 0).toFixed(4);
      document.getElementById('detailContractBadge').textContent = `TRC20 • ${tok.contract.slice(0, 6)}...${tok.contract.slice(-5)}`;
      document.getElementById('detailSendBtnText').textContent = `${t('chart_send_prefix')} ${tok.symbol}`;
      document.getElementById('detailHistoryTitle').textContent = `${t('chart_history_prefix')} ${tok.symbol}`;
      document.getElementById('detailTxList').innerHTML = `<div class="glass-card rounded-2xl p-5 text-center text-xs text-slate-400">${escapeHtml(t('no_tx'))}</div>`;
      document.getElementById('tokenDetailModal').classList.remove('hidden');
    }

    function openTokenDetailView(asset) {
      try {
        activeDetailAsset = asset === 'TRX' ? 'TRX' : 'USDT';
        const isTrx = activeDetailAsset === 'TRX';
        const iconEl = document.getElementById('detailTokenIcon');
        if (iconEl) {
          iconEl.className = isTrx
            ? 'w-8 h-8 rounded-full tron-ruby-gradient flex items-center justify-center font-extrabold text-xs text-white shadow-md'
            : 'w-8 h-8 rounded-full emerald-gradient flex items-center justify-center font-extrabold text-lg text-white shadow-md';
          iconEl.textContent = isTrx ? '⚡' : '₮';
        }
        const nameEl = document.getElementById('detailTokenName');
        const netEl = document.getElementById('detailTokenNetwork');
        const badgeEl = document.getElementById('detailContractBadge');
        const sendTxtEl = document.getElementById('detailSendBtnText');
        const histTitleEl = document.getElementById('detailHistoryTitle');

        if (nameEl) nameEl.textContent = isTrx ? 'TRON (TRX)' : 'Tether (USDT)';
        if (netEl) netEl.textContent = isTrx ? 'TRON Mainnet' : 'TRC20 Network';
        if (badgeEl) badgeEl.textContent = isTrx ? 'Native Coin • TRX' : 'TRC20 • TR7NHq...jLj6t';
        if (sendTxtEl) sendTxtEl.textContent = `${t('chart_send_prefix')} ${activeDetailAsset}`;
        if (histTitleEl) histTitleEl.textContent = `${t('chart_history_prefix')} ${activeDetailAsset}`;

        const ownedAmt = isTrx ? currentTrxBalance : currentUsdtBalance;
        const unitPrice = isTrx ? (currentTrxMarketPrice || 0) : 1.0;
        const ownedCryptoEl = document.getElementById('detailOwnedCrypto');
        const ownedUsdEl = document.getElementById('detailOwnedUsd');
        if (ownedCryptoEl) {
          ownedCryptoEl.textContent = isPrivacyHidden
            ? `•••• ${activeDetailAsset}`
            : `${ownedAmt.toFixed(2)} ${activeDetailAsset}`;
        }
        if (ownedUsdEl) {
          ownedUsdEl.textContent = isPrivacyHidden ? '••••' : `$${(ownedAmt * unitPrice).toFixed(2)}`;
        }

        const modalEl = document.getElementById('tokenDetailModal');
        if (modalEl) modalEl.classList.remove('hidden');

        renderFilteredDetailTransactions(activeDetailAsset);
        fetchCloudChartData(activeDetailAsset, activeChartInterval);
      } catch (_) {}
    }

    function closeTokenDetailView() { document.getElementById('tokenDetailModal').classList.add('hidden'); }
    function openSendFromTokenDetail() { const a = (activeDetailAsset === 'USDT' || activeDetailAsset === 'TRX') ? activeDetailAsset : 'USDT'; closeTokenDetailView(); openSendModal(a); }
    function reloadActiveTokenChart() {
      const icon = document.getElementById('detailChartSpinIcon');
      icon.classList.add('animate-spin');
      fetchCloudChartData(activeDetailAsset, activeChartInterval).finally(() => setTimeout(() => icon.classList.remove('animate-spin'), 350));
    }

    function selectChartInterval(tf) {
      activeChartInterval = tf;
      ['1h', '24h', '7d', '1m'].forEach(item => {
        const btn = document.getElementById('tfBtn-' + item);
        if (!btn) return;
        btn.className = item === tf
          ? 'tf-btn py-1.5 rounded-xl text-xs font-extrabold gold-gradient text-slate-950 shadow-md transition'
          : 'tf-btn py-1.5 rounded-xl text-xs font-extrabold text-slate-400 hover:text-white transition';
      });
      fetchCloudChartData(activeDetailAsset, tf);
    }

    async function fetchCloudChartData(asset, tf) {
      const loader = document.getElementById('chartCloudLoader');
      document.getElementById('chartCrosshairLine').classList.add('hidden');
      document.getElementById('chartCrosshairDot').classList.add('hidden');
      document.getElementById('detailTouchTime').textContent = '';
      loader.classList.remove('hidden');

      const tfMap = { '1h': { interval: '1m', limit: 60 }, '24h': { interval: '30m', limit: 48 }, '7d': { interval: '4h', limit: 42 }, '1m': { interval: '12h', limit: 60 } };
      const cfg = tfMap[tf] || tfMap['24h'];

      try {
        const sym = asset === 'TRX' ? 'TRXUSDT' : 'USDCUSDT';
        const res = await fetch(`${WORKER_URL}/api/klines?symbol=${sym}&interval=${cfg.interval}&limit=${cfg.limit}`);
        const klines = await res.json();
        if (Array.isArray(klines) && klines.length > 1) {
          activeChartPoints = klines.map(k => ({
            time: k[0],
            price: asset === 'TRX' ? parseFloat(k[4]) : Number((1 / parseFloat(k[4])).toFixed(4))
          }));
        }
      } catch (e) {
        const now = Date.now();
        const base = asset === 'TRX' ? (currentTrxMarketPrice || 0.29) : 1.0000;
        activeChartPoints = Array.from({ length: 30 }, (_, i) => ({
          time: now - (29 - i) * 3600000,
          price: Number((base * (1 + Math.sin(i * 0.4) * (asset === 'TRX' ? 0.015 : 0.0002))).toFixed(4))
        }));
      }

      if (activeChartPoints.length > 1) {
        const firstPrice = activeChartPoints[0].price;
        const lastPrice = activeChartPoints[activeChartPoints.length - 1].price;
        const pct = firstPrice > 0 ? ((lastPrice - firstPrice) / firstPrice) * 100 : 0;
        document.getElementById('detailLivePrice').textContent = '$' + lastPrice.toFixed(4);
        const chgEl = document.getElementById('detailPriceChange');
        chgEl.textContent = `${pct >= 0 ? '+' : ''}${pct.toFixed(2)}%`;
        chgEl.className = pct >= 0
          ? 'px-2 py-0.5 rounded-lg bg-emerald-500/15 text-emerald-400 text-xs font-extrabold'
          : 'px-2 py-0.5 rounded-lg bg-red-500/15 text-red-400 text-xs font-extrabold';
        renderInteractiveSvgChart(activeChartPoints);
      }
      setTimeout(() => loader.classList.add('hidden'), 200);
    }

    function renderInteractiveSvgChart(points) {
      const W = 360, H = 170, padY = 18;
      const prices = points.map(p => p.price);
      let minP = Math.min(...prices), maxP = Math.max(...prices);
      if (maxP === minP) { maxP += 0.001; minP -= 0.001; }

      const coords = points.map((p, idx) => ({
        x: (idx / (points.length - 1)) * W,
        y: H - padY - ((p.price - minP) / (maxP - minP)) * (H - padY * 2),
        price: p.price,
        time: p.time
      }));

      const lineD = coords.map((c, i) => `${i === 0 ? 'M' : 'L'} ${c.x.toFixed(1)} ${c.y.toFixed(1)}`).join(' ');
      document.getElementById('chartLinePath').setAttribute('d', lineD);
      document.getElementById('chartAreaPath').setAttribute('d', `${lineD} L ${W} ${H} L 0 ${H} Z`);

      const container = document.getElementById('chartContainer');
      const handleScrub = (clientX) => {
        const rect = container.getBoundingClientRect();
        const ratio = Math.max(0, Math.min(1, (clientX - rect.left) / rect.width));
        const pt = coords[Math.min(coords.length - 1, Math.max(0, Math.round(ratio * (coords.length - 1))))];
        const chLine = document.getElementById('chartCrosshairLine');
        const chDot = document.getElementById('chartCrosshairDot');
        chLine.setAttribute('x1', pt.x); chLine.setAttribute('x2', pt.x);
        chDot.setAttribute('cx', pt.x); chDot.setAttribute('cy', pt.y);
        chLine.classList.remove('hidden'); chDot.classList.remove('hidden');
        document.getElementById('detailLivePrice').textContent = '$' + pt.price.toFixed(4);
        document.getElementById('detailTouchTime').textContent = new Date(pt.time).toLocaleString('en-GB', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' });
      };
      const resetScrub = () => {
        document.getElementById('chartCrosshairLine').classList.add('hidden');
        document.getElementById('chartCrosshairDot').classList.add('hidden');
        document.getElementById('detailTouchTime').textContent = '';
        if (coords.length) document.getElementById('detailLivePrice').textContent = '$' + coords[coords.length - 1].price.toFixed(4);
      };
      container.onpointermove = (e) => handleScrub(e.clientX);
      container.onpointerdown = (e) => handleScrub(e.clientX);
      container.onpointerup = resetScrub;
      container.onpointerleave = resetScrub;
    }

    function renderFilteredDetailTransactions(asset) {
      const listEl = document.getElementById('detailTxList');
      const filtered = allCachedTransactions.filter(tx => tx.symbol === asset);
      if (!filtered.length) {
        listEl.innerHTML = `<div class="glass-card rounded-2xl p-5 text-center text-xs text-slate-400">${escapeHtml(t('no_tx'))}</div>`;
        return;
      }
      const localeMap = { ar: 'ar-EG', en: 'en-US', de: 'de-DE', ru: 'ru-RU' };
      listEl.innerHTML = filtered.slice(0, 15).map(tx => {
        const shortPeer = escapeHtml(tx.peer.slice(0, 6) + '...' + tx.peer.slice(-5));
        const dateStr = escapeHtml(new Date(tx.timestamp).toLocaleDateString(localeMap[currentLang] || 'en-US', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' }));
        const safeSym = escapeHtml(tx.symbol);
        const dirLabel = escapeHtml(tx.isIncoming ? t('tx_in') : t('tx_out'));
        const isUsdt = tx.symbol === 'USDT';
        return `
          <div class="glass-card rounded-2xl p-3.5 flex items-center justify-between">
            <div class="flex items-center gap-3">
              <div class="w-9 h-9 rounded-xl flex items-center justify-center font-bold text-sm ${tx.isIncoming ? 'bg-emerald-500/15 text-emerald-400' : 'bg-amber-500/15 text-amber-400'}">${tx.isIncoming ? '↓' : '↑'}</div>
              <div>
                <div class="text-xs font-bold flex items-center gap-1.5">
                  <span>${dirLabel} ${safeSym}</span>
                  <span class="text-[9px] px-1.5 py-0.2 rounded ${isUsdt ? 'bg-emerald-500/15 text-emerald-400' : 'bg-amber-500/15 text-amber-400'}">${safeSym}</span>
                </div>
                <div class="text-[11px] text-slate-400 font-mono ltr">${shortPeer} • ${dateStr}</div>
              </div>
            </div>
            <div class="ltr">
              <div class="text-xs font-extrabold ${tx.isIncoming ? 'text-emerald-400' : 'text-slate-200'}">${tx.isIncoming ? '+' : '-'}${tx.amount.toFixed(2)}</div>
              <div class="text-[10px] text-slate-500">${safeSym}</div>
            </div>
          </div>`;
      }).join('');
    }

    function getSavedContacts() { try { return JSON.parse(localStorage.getItem(CONTACTS_STORAGE_KEY) || '[]'); } catch (e) { return []; } }
    function renderAddressBook() {
      const listEl = document.getElementById('addressBookList');
      const contacts = getSavedContacts();
      if (!contacts.length) { listEl.innerHTML = `<div class="text-[11px] text-slate-500 text-center py-2">${escapeHtml(t('no_contacts'))}</div>`; return; }
      listEl.innerHTML = contacts.map((c, idx) => `
        <div class="flex items-center justify-between bg-slate-900/90 border border-white/5 rounded-xl px-2.5 py-2 text-xs">
          <button type="button" data-click="selectSavedContact('${escapeHtml(c.address)}')" class="flex-1 text-start overflow-hidden">
            <div class="font-extrabold text-slate-200 truncate">${escapeHtml(c.name)}</div>
            <div class="text-[10px] font-mono text-slate-400 truncate ltr">${escapeHtml(c.address)}</div>
          </button>
          <button type="button" data-click="deleteSavedContact(${idx})" class="text-red-400/80 hover:text-red-400 px-2 text-xs">✕</button>
        </div>`).join('');
    }
    function toggleAddressBookDrawer() { const d = document.getElementById('addressBookDrawer'); d.classList.toggle('hidden'); if (!d.classList.contains('hidden')) renderAddressBook(); }
    function toggleAddContactForm() { document.getElementById('addContactForm').classList.toggle('hidden'); }
    function saveCurrentRecipientContact() {
      const addr = document.getElementById('sendToInput').value.trim();
      const name = document.getElementById('newContactName').value.trim();
      if (!tronWebInstance || !tronWebInstance.isAddress(addr)) return showToast(t('toast_invalid_addr'));
      if (!name) return;
      const contacts = getSavedContacts().filter(c => c.address !== addr);
      contacts.unshift({ name, address: addr });
      localStorage.setItem(CONTACTS_STORAGE_KEY, JSON.stringify(contacts));
      document.getElementById('newContactName').value = '';
      document.getElementById('addContactForm').classList.add('hidden');
      renderAddressBook();
      showToast(t('toast_contact_saved'));
    }
    function selectSavedContact(address) { document.getElementById('sendToInput').value = address; document.getElementById('addressBookDrawer').classList.add('hidden'); handleRecipientAddressChange(); }
    function deleteSavedContact(idx) { const c = getSavedContacts(); c.splice(idx, 1); localStorage.setItem(CONTACTS_STORAGE_KEY, JSON.stringify(c)); renderAddressBook(); }

    async function openQrScannerModal() {
      const modal = document.getElementById('qrScannerModal'), video = document.getElementById('qrVideo'), canvas = document.getElementById('qrCanvas'), ctx = canvas.getContext('2d');
      try {
        qrStream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } });
        video.srcObject = qrStream; await video.play(); modal.classList.remove('hidden');
        const detector = ('BarcodeDetector' in window) ? new BarcodeDetector({ formats: ['qr_code'] }) : null;
        qrScanTimer = setInterval(async () => {
          if (video.readyState !== video.HAVE_ENOUGH_DATA) return;
          try {
            let rawValue = '';
            if (detector) { const b = await detector.detect(video); if (b.length) rawValue = b[0].rawValue; }
            else if (window.jsQR) { canvas.width = video.videoWidth; canvas.height = video.videoHeight; ctx.drawImage(video, 0, 0, canvas.width, canvas.height); const code = jsQR(ctx.getImageData(0, 0, canvas.width, canvas.height).data, canvas.width, canvas.height); if (code) rawValue = code.data; }
            if (rawValue) {
              const match = rawValue.match(/T[1-9A-HJ-NP-Za-km-z]{33}/);
              if (match) { document.getElementById('sendToInput').value = match[0]; closeQrScannerModal(); showToast(t('toast_qr_detected')); handleRecipientAddressChange(); }
            }
          } catch (err) {}
        }, 300);
      } catch (err) { showToast(t('toast_camera_err')); }
    }
    function closeQrScannerModal() { if (qrScanTimer) { clearInterval(qrScanTimer); qrScanTimer = null; } if (qrStream) { qrStream.getTracks().forEach(tr => tr.stop()); qrStream = null; } document.getElementById('qrScannerModal').classList.add('hidden'); }

    function handleRecipientAddressChange() {
      const gasDisplay = document.getElementById('smartGasDisplay');
      if (selectedSendAsset === 'TRX') { gasDisplay.textContent = t('gas_trx_transfer'); gasDisplay.className = 'font-bold text-emerald-400 ltr'; return; }
      const to = document.getElementById('sendToInput').value.trim();
      if (!tronWebInstance || !tronWebInstance.isAddress(to)) { gasDisplay.textContent = '~14 - 28 TRX'; gasDisplay.className = 'font-bold text-emerald-400 ltr'; return; }
      gasDisplay.textContent = t('gas_checking');
      clearTimeout(gasCheckDebounce);
      gasCheckDebounce = setTimeout(async () => {
        try {
          const res = await fetch(`${WORKER_URL}/v1/accounts/${to}`);
          const json = await res.json();
          let hasUsdt = false;
          if (json.data && json.data.length > 0 && Array.isArray(json.data[0].trc20)) {
            const usdtObj = json.data[0].trc20.find(item => item[USDT_CONTRACT] !== undefined);
            if (usdtObj && Number(usdtObj[USDT_CONTRACT]) > 0) hasUsdt = true;
          }
          gasDisplay.textContent = hasUsdt ? t('gas_existing') : t('gas_new_wallet');
          gasDisplay.className = hasUsdt ? 'font-bold text-emerald-400 ltr' : 'font-bold text-amber-400 ltr';
        } catch (e) { gasDisplay.textContent = '~14 - 28 TRX'; }
      }, 450);
    }

    function showTransactionReceipt(asset, amount, to, fee, txHash, feeAsset = asset) {
      const txId = (typeof txHash === 'string') ? txHash : (txHash?.txid || txHash?.transaction?.txID || 'Confirmed');
      const shortTo = to.slice(0, 8) + '...' + to.slice(-6);
      const shortTx = txId.length > 16 ? (txId.slice(0, 8) + '...' + txId.slice(-8)) : txId;
      const nowStr = new Date().toLocaleString('en-GB', { dateStyle: 'short', timeStyle: 'short' });
      lastReceiptData = { asset, amount, to, shortTo, fee, feeAsset, nowStr, txId, shortTx };
      document.getElementById('receiptAmountDisplay').textContent = `${amount.toFixed(2)} ${asset}`;
      document.getElementById('receiptToDisplay').textContent = shortTo;
      document.getElementById('receiptFeeDisplay').textContent = `${fee.toFixed(2)} ${feeAsset}`;
      document.getElementById('receiptDateDisplay').textContent = nowStr;
      document.getElementById('receiptTxIdDisplay').textContent = shortTx;
      lastReceiptText = `✅ T-Guard Wallet Receipt\nAmount: ${amount.toFixed(2)} ${asset}\nTo: ${to}\nFee: ${fee.toFixed(2)} ${feeAsset}\nDate: ${nowStr}\nTXID: https://tronscan.org/#/transaction/${txId}`;
      document.getElementById('receiptModal').classList.remove('hidden');
    }

    function drawRoundRect(ctx, x, y, w, h, r) {
      ctx.beginPath(); ctx.moveTo(x + r, y); ctx.lineTo(x + w - r, y); ctx.quadraticCurveTo(x + w, y, x + w, y + r);
      ctx.lineTo(x + w, y + h - r); ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h); ctx.lineTo(x + r, y + h);
      ctx.quadraticCurveTo(x, y + h, x, y + h - r); ctx.lineTo(x, y + r); ctx.quadraticCurveTo(x, y, x + r, y); ctx.closePath();
    }

    function generateReceiptImageBlob() {
      return new Promise((resolve) => {
        if (!lastReceiptData) return resolve(null);
        const { asset, amount, to, fee, nowStr, txId } = lastReceiptData; const feeAsset = lastReceiptData.feeAsset || asset;
        const canvas = document.createElement('canvas'); canvas.width = 900; canvas.height = 1120;
        const ctx = canvas.getContext('2d');
        const bgGrad = ctx.createLinearGradient(0, 0, 900, 1120);
        bgGrad.addColorStop(0, '#070a12'); bgGrad.addColorStop(0.5, '#0f172a'); bgGrad.addColorStop(1, '#070a12');
        ctx.fillStyle = bgGrad; ctx.fillRect(0, 0, 900, 1120);
        drawRoundRect(ctx, 48, 48, 804, 1024, 44);
        ctx.fillStyle = 'rgba(17, 24, 39, 0.88)'; ctx.fill(); ctx.lineWidth = 3; ctx.strokeStyle = 'rgba(245, 158, 11, 0.45)'; ctx.stroke();
        ctx.fillStyle = '#f59e0b'; ctx.font = 'bold 26px Inter, sans-serif'; ctx.textAlign = 'center'; ctx.fillText('T-GUARD WALLET • OFFICIAL RECEIPT', 450, 130);
        const badgeGrad = ctx.createLinearGradient(386, 180, 514, 308); badgeGrad.addColorStop(0, '#10b981'); badgeGrad.addColorStop(1, '#059669');
        drawRoundRect(ctx, 386, 180, 128, 128, 36); ctx.fillStyle = badgeGrad; ctx.fill();
        ctx.strokeStyle = '#fff'; ctx.lineWidth = 10; ctx.lineCap = 'round'; ctx.lineJoin = 'round';
        ctx.beginPath(); ctx.moveTo(422, 246); ctx.lineTo(444, 268); ctx.lineTo(482, 224); ctx.stroke();
        ctx.fillStyle = '#fff'; ctx.font = 'bold 38px Inter, sans-serif'; ctx.fillText('Transfer Confirmed', 450, 375);
        ctx.fillStyle = '#34d399'; ctx.font = '800 68px Inter, sans-serif'; ctx.fillText(`${amount.toFixed(2)} ${asset}`, 450, 465);
        drawRoundRect(ctx, 92, 520, 716, 430, 30); ctx.fillStyle = 'rgba(7, 10, 18, 0.72)'; ctx.fill();
        const rows = [
          { label: 'RECIPIENT ADDRESS', value: to, color: '#f8fafc', mono: true },
          { label: 'SERVICE FEE', value: `${fee.toFixed(2)} ${feeAsset}`, color: '#fbbf24', mono: false },
          { label: 'DATE & TIME', value: nowStr, color: '#e2e8f0', mono: false },
          { label: 'TRANSACTION HASH (TXID)', value: txId, color: '#34d399', mono: true }
        ];
        let curY = 585;
        rows.forEach((row) => {
          ctx.textAlign = 'left'; ctx.fillStyle = '#94a3b8'; ctx.font = 'bold 20px Inter, sans-serif'; ctx.fillText(row.label, 130, curY);
          ctx.fillStyle = row.color; ctx.font = row.mono ? '600 21px monospace' : 'bold 24px Inter, sans-serif';
          const v = row.value.length > 42 ? (row.value.slice(0, 22) + '...' + row.value.slice(-16)) : row.value;
          ctx.fillText(v, 130, curY + 34); curY += 96;
        });
        ctx.textAlign = 'center'; ctx.fillStyle = '#64748b'; ctx.font = '600 20px Inter, sans-serif'; ctx.fillText('Verified on TRON Mainnet (TRC20) • T-Guard Wallet', 450, 1015);
        canvas.toBlob((blob) => resolve(blob), 'image/png');
      });
    }

    async function shareTransactionReceiptImage() {
      try {
        const blob = await generateReceiptImageBlob();
        if (!blob) return;
        const file = new File([blob], 'TGuard-Receipt.png', { type: 'image/png' });
        if (navigator.canShare && navigator.canShare({ files: [file] })) {
          await navigator.share({ files: [file], title: 'T-Guard Transfer Receipt', text: lastReceiptText });
          return;
        }
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a'); a.href = url; a.download = 'TGuard-Receipt.png'; document.body.appendChild(a); a.click(); document.body.removeChild(a); URL.revokeObjectURL(url);
        showToast(t('toast_receipt_saved'));
      } catch (e) { copyTransactionReceipt(); }
    }
    function copyTransactionReceipt() { navigator.clipboard.writeText(lastReceiptText); showToast(t('toast_receipt_copied')); }

    function openLanguageModal() { updateLanguageCardsUI(); document.getElementById('languageModal').classList.remove('hidden'); }
    function closeLanguageModal() { document.getElementById('languageModal').classList.add('hidden'); }
    function selectLuxuryLanguage(lang) { changeLanguage(lang); updateLanguageCardsUI(); setTimeout(closeLanguageModal, 180); }
    function updateLanguageCardsUI() {
      ['ar', 'en', 'de', 'ru'].forEach(code => {
        const card = document.getElementById('langCard-' + code), badge = document.getElementById('langCheck-' + code);
        if (!card || !badge) return;
        if (code === currentLang) { card.classList.add('selected'); badge.textContent = t('lang_active_badge'); badge.className = 'px-2.5 py-1 rounded-xl text-[10px] font-extrabold gold-gradient text-slate-950'; }
        else { card.classList.remove('selected'); badge.textContent = t('lang_select_badge'); badge.className = 'px-2.5 py-1 rounded-xl text-[10px] font-bold bg-white/5 text-slate-400 border border-white/10'; }
      });
    }

    function changeLanguage(lang) {
      if (!TRANSLATIONS[lang]) return;
      currentLang = lang;
      try { localStorage.setItem(LANG_STORAGE_KEY, lang); } catch (_) {}
      document.documentElement.lang = lang; document.documentElement.dir = TRANSLATIONS[lang].dir;
      const meta = LANG_META[lang], flagSvg = MINI_FLAGS[lang];
      ['headerFlagIcon', 'pinFlagIcon', 'settingsFlagIcon'].forEach(id => { const el = document.getElementById(id); if (el) el.innerHTML = flagSvg; });
      ['headerLangCode', 'pinLangCode'].forEach(id => { const el = document.getElementById(id); if (el) el.textContent = meta.code; });
      const sName = document.getElementById('settingsLangName'); if (sName) sName.textContent = meta.native;
      document.querySelectorAll('[data-i18n]').forEach(el => { el.textContent = t(el.getAttribute('data-i18n')); });
      document.querySelectorAll('[data-i18n-placeholder]').forEach(el => { el.setAttribute('placeholder', t(el.getAttribute('data-i18n-placeholder'))); });
      if (activeWalletObj) {
        const hdrName = document.getElementById('activeWalletHeaderName');
        if (hdrName) hdrName.textContent = activeWalletObj.name;
      }
      updateLanguageCardsUI(); updatePinStatusUI(); setConnectionStatus(isOnlineState); selectSendAsset(selectedSendAsset, false);
      if (currentAddress) fetchTransactions();
    }

    function showToast(msg) { const el = document.getElementById('toast'); el.textContent = msg; el.classList.remove('opacity-0'); setTimeout(() => el.classList.add('opacity-0'), 2800); }


    function resetAutoLockTimer() {
      clearTimeout(autoLockTimer);
      if (!vaultSession) return;
      const idle = appSettings.autoLockMs > 0 ? appSettings.autoLockMs : 120000;
      autoLockTimer = setTimeout(lockApp, idle);
    }
    ['click', 'touchstart', 'keydown'].forEach(ev => window.addEventListener(ev, resetAutoLockTimer, { passive: true }));

    document.addEventListener('visibilitychange', () => {
      if (document.hidden) {
        hiddenAt = Date.now();
        if (vaultSession && appSettings.autoLockMs === 0) lockApp();       // "lock as soon as I leave the app"
      } else if (vaultSession) {
        if (appSettings.autoLockMs > 0 && hiddenAt && Date.now() - hiddenAt >= appSettings.autoLockMs) lockApp();
        else startIncomingDepositWatcher();
      }
    });


    function updatePinStatusUI() {
      const badge = document.getElementById('pinStatusBadge');
      if (badge) {
        badge.textContent = t('pin_enabled');
        badge.className = 'text-[11px] text-emerald-400 font-bold';
      }
      try { renderSecurityCheckup(); } catch (_) {}
    }


    function openPinOverlay(mode, onSuccess = null, allowCancel = false, allowSkip = false) {
      pinMode = mode; pinBuffer = ''; pendingPinCallback = onSuccess; renderPinDots();
      document.getElementById('pinTitle').textContent = mode === 'setup_1' ? t('pin_setup_title') : (mode === 'setup_2' ? t('pin_confirm_title') : t('pin_enter_title'));
      document.getElementById('pinSubtitle').textContent = mode === 'setup_1' ? t('pin_setup_sub') : (mode === 'setup_2' ? t('pin_confirm_sub') : t('pin_enter_sub'));
      document.getElementById('pinCancelBtn').textContent = t('pin_cancel');
      document.getElementById('pinCancelBtn').classList.toggle('invisible', !allowCancel);
      document.getElementById('pinOverlay').classList.remove('hidden');
    }
    function cancelPinOverlay() { pinBuffer = ''; document.getElementById('pinOverlay').classList.add('hidden'); }


    function renderPinDots() {
      for (let i = 0; i < PIN_LEN; i++) {
        const el = document.getElementById('dot-' + i);
        if (el) el.className = i < pinBuffer.length ? 'w-3.5 h-3.5 rounded-full bg-emerald-400 border-2 border-emerald-400 scale-110 transition-all' : 'w-3.5 h-3.5 rounded-full border-2 border-slate-600 transition-all';
      }
    }

    function pressPinKey(d) {
      if (pinBusy || pinBuffer.length >= PIN_LEN || !/^\d$/.test(String(d))) return;
      pinBuffer += d; renderPinDots();
      if (pinBuffer.length === PIN_LEN) setTimeout(evaluatePinInput, 120);
    }
    function deletePinDigit() { pinBuffer = pinBuffer.slice(0, -1); renderPinDots(); }
    function shakePinDots() { const c = document.getElementById('pinDotsContainer'); c.classList.remove('animate-shake'); void c.offsetWidth; c.classList.add('animate-shake'); pinBuffer = ''; renderPinDots(); }


    async function evaluatePinInput() {
      if (pinBusy) return;
      const pin = pinBuffer;
      if (pin.length !== PIN_LEN) return;
      if (pinMode === 'unlock' || pinMode === 'verify_action') {
        const st = getPinState(), now = Date.now();
        if (st.lockUntil && st.lockUntil > now) {
          showToast(t('toast_pin_locked').replace('{s}', Math.ceil((st.lockUntil - now) / 1000)));
          return shakePinDots();
        }
        pinBusy = true; setPinBusyUI(true);
        try {
          if (pinMode === 'unlock' && !vaultSession) await unlockWithPin(pin); else await verifyPin(pin);
          setPinState({ fails: 0, lockUntil: 0 });
          document.getElementById('pinOverlay').classList.add('hidden');
          const wasUnlock = pinMode === 'unlock';
          pinBusy = false; setPinBusyUI(false);
          if (wasUnlock) await onUnlocked();
          resetAutoLockTimer();
          if (typeof pendingPinCallback === 'function') pendingPinCallback();
        } catch (e) {
          pinBusy = false; setPinBusyUI(false);
          if (e && e.message === 'BAD_PIN') {
            const fails = (st.fails || 0) + 1;
            const wait = TGVault.lockSeconds(fails);
            setPinState({ fails, lockUntil: wait ? now + wait * 1000 : 0 });
            showToast(wait ? t('toast_pin_locked').replace('{s}', wait) : t('toast_pin_wrong'));
          } else {
            showToast(t('toast_vault_error'));
          }
          shakePinDots();
        }
      } else if (pinMode === 'setup_1') {
        if (TGVault.isWeakPin(pin)) { showToast(t('toast_pin_weak')); return shakePinDots(); }
        tempSetupPin = pin;
        openPinOverlay('setup_2', pendingPinCallback, !document.getElementById('pinCancelBtn').classList.contains('invisible'), false);
      } else if (pinMode === 'setup_2') {
        if (pin !== tempSetupPin) {
          showToast(t('toast_pin_mismatch'));
          return openPinOverlay('setup_1', pendingPinCallback, !document.getElementById('pinCancelBtn').classList.contains('invisible'), false);
        }
        pinBusy = true; setPinBusyUI(true);
        try {
          await createVaultWithPin(pin);                 // (re)encrypts every wallet under the new PIN
          tempSetupPin = ''; cachedPinHash = 'vault';
          setPinState({ fails: 0, lockUntil: 0 });
          document.getElementById('pinOverlay').classList.add('hidden');
          pinBusy = false; setPinBusyUI(false);
          showToast(t('toast_pin_set'));
          if (!document.getElementById('appShell') || document.getElementById('appShell').classList.contains('hidden')) {
            initTronWeb(activeWalletObj.privateKey, activeWalletObj.mnemonic || '', activeWalletObj.name);
            showDashboard();
          }
          updatePinStatusUI();
          resetAutoLockTimer();
          if (typeof pendingPinCallback === 'function') pendingPinCallback();
        } catch (e) {
          pinBusy = false; setPinBusyUI(false);
          showToast(t('toast_vault_error'));
          openPinOverlay('setup_1', pendingPinCallback, false, false);
        }
      }
    }


    function startSetPinFlow() {
      openPinOverlay('verify_action', () => openPinOverlay('setup_1', null, true, false), true, false);
    }

    function setConnectionStatus(isOnline, reason = '') {
      isOnlineState = isOnline;
      const badge = document.getElementById('networkBadge'), proxyText = document.getElementById('proxyStatusText');
      if (isOnline) {
        if (badge) { badge.textContent = t('status_online'); badge.className = 'px-2.5 py-1 rounded-full bg-emerald-500/10 border border-emerald-500/20 text-[10px] font-bold text-emerald-400'; }
        if (proxyText) { proxyText.textContent = t('proxy_active'); proxyText.className = 'font-bold text-emerald-400'; }
      } else {
        if (badge) { badge.textContent = t('status_offline'); badge.className = 'px-2.5 py-1 rounded-full bg-red-500/10 border border-red-500/20 text-[10px] font-bold text-red-400'; }
        if (proxyText) { proxyText.textContent = reason || t('status_offline'); proxyText.className = 'font-bold text-red-400'; }
      }
    }

    function switchTab(tabName) {
      try {
        const validTabs = ['wallet', 'activity', 'settings'];
        const targetTab = validTabs.includes(tabName) ? tabName : 'wallet';
        activeMainTab = targetTab;

        const appShell = document.getElementById('appShell');
        if (appShell) appShell.classList.remove('hidden');

        validTabs.forEach(tName => {
          const tabEl = document.getElementById('tab-' + tName);
          if (tabEl) tabEl.classList.toggle('hidden', tName !== targetTab);
          const btn = document.getElementById('nav-' + tName);
          if (btn) {
            btn.classList.remove('bg-emerald-500/15', 'text-emerald-400');
            btn.classList.add('text-slate-400');
          }
        });

        const activeBtn = document.getElementById('nav-' + targetTab);
        if (activeBtn) {
          activeBtn.classList.remove('text-slate-400');
          activeBtn.classList.add('bg-emerald-500/15', 'text-emerald-400');
        }

        if (targetTab === 'settings') {
          pkVisible = false;
          const pkDisp = document.getElementById('privateKeyDisplay');
          if (pkDisp) {
            pkDisp.textContent = '••••••••••••••••••••••••••••••••••••••••••••••••••••••••••••••••';
            pkDisp.className = 'text-xs font-mono break-all text-slate-500 ltr select-all';
          }
          const togBtn = document.getElementById('togglePkBtn');
          if (togBtn) togBtn.textContent = t('btn_show');
          const mBox = document.getElementById('mnemonicBackupBox');
          const mDisp = document.getElementById('mnemonicDisplay');
          if (mBox) {
            if (currentMnemonic) {
              mBox.classList.remove('hidden');
              if (mDisp) mDisp.textContent = '•••• •••• •••• •••• •••• ••••';
            } else {
              mBox.classList.add('hidden');
            }
          }
          updatePinStatusUI();
        }
      } catch (_) {}
    }

    function initTronWeb(privateKey, mnemonic = '', name = 'T-Guard Wallet') {
      try {
        if (typeof TronWeb === 'function') {
          tronWebInstance = new TronWeb({ fullHost: WORKER_URL, privateKey });
          currentAddress = tronWebInstance.address.fromPrivateKey(privateKey);
        }
      } catch (e) { tronWebInstance = null; currentAddress = ''; }
      currentPrivateKey = privateKey;
      currentMnemonic = mnemonic || '';
      const hdr = document.getElementById('activeWalletHeaderName');
      if (hdr) hdr.textContent = name;
    }


    async function loadWalletsFromStorage() { /* wallets now live inside the PIN-encrypted vault; see unlockWithPin() */ }


    async function saveWalletsToStorage() {
      if (!vaultSession) return;                       // before PIN setup nothing is written to disk
      const blob = await TGVault.save({ v: 2, wallets: walletsList, active: activeWalletObj ? activeWalletObj.id : null }, vaultSession);
      await SecureVault.set(VAULT_KEY, blob);
    }

    function showOnboardingScreen() {
      document.getElementById('onboardingView').classList.remove('hidden');
      document.getElementById('appShell').classList.add('hidden');
      document.getElementById('bottomNav').classList.add('hidden');
    }


    async function loadApp() {
      try { loadSettings(); } catch (_) {}
      try { changeLanguage(currentLang); } catch (_) {}
      try { setConnectionStatus(false); } catch (_) {}
      try { loadCustomTokensFromStorage(); } catch (_) {}
      try { if (appSettings.hideOnStart) isPrivacyHidden = true; applyPrivacyUI(); } catch (_) {}
      try { applySettingsUI(); } catch (_) {}
      try {
        fetchRemoteFeeConfig();
        fetchCloudFeaturedTokens();
        fetchSunSwapGlobalTokenList();
      } catch (_) {}

      let blob = null;
      try { blob = await SecureVault.get(VAULT_KEY); } catch (_) {}
      if (blob) {
        cachedPinHash = 'vault';
        document.getElementById('onboardingView').classList.add('hidden');
        openPinOverlay('unlock', null, false, false);
      } else {
        try { if (localStorage.getItem(VAULT_KEY)) showToast(t('toast_vault_unreadable')); } catch (_) {}
        showOnboardingScreen();
      }
    }

    // Called after the vault has been decrypted with the right PIN.
    async function onUnlocked() {
      if (!walletsList.length) { showOnboardingScreen(); return; }
      activeWalletObj = walletsList.find(w => w.id === vaultActiveId) || walletsList[0];
      initTronWeb(activeWalletObj.privateKey, activeWalletObj.mnemonic || '', activeWalletObj.name);
      showDashboard();
      resetAutoLockTimer();
    }

    function lockApp() {
      if (!vaultSession) return;
      clearTimeout(autoLockTimer);
      if (depositWatcherInterval) { clearInterval(depositWatcherInterval); depositWatcherInterval = null; }
      closeQrScannerModal();
      try { closeBackup(); } catch (_) {}
      hideSecretsNow();
      // wipe every secret from memory
      walletsList = []; activeWalletObj = null; currentPrivateKey = ''; currentMnemonic = '';
      tronWebInstance = null; vaultSession = null; currentAddress = ''; pendingPinCallback = null;
      ['sendToInput', 'sendAmountInput', 'importKeyInput', 'mwSecretInput'].forEach(id => { const el = document.getElementById(id); if (el) el.value = ''; });
      ['sendModal', 'receiptModal', 'swapModal', 'multiWalletModal', 'tokenDetailModal'].forEach(id => { const el = document.getElementById(id); if (el) el.classList.add('hidden'); });
      openPinOverlay('unlock', null, false, false);
    }


    async function createNewWallet() {
      try {
        const bip = generateBip39TronAccount();
        const w = { id: 'w_' + Date.now(), name: 'T-Guard Wallet', privateKey: bip.privateKey, mnemonic: bip.mnemonic };
        walletsList = [w];
        activeWalletObj = w;
        cachedPinHash = '';
        openPinOverlay('setup_1', null, false, false);     // nothing is stored until a PIN exists
      } catch (err) {
        showToast(err && err.message === 'CRYPTO_LIB_MISSING' ? t('toast_crypto_missing') : t('toast_wallet_error'));
      }
    }

    function showImportBox() {
      document.getElementById('importBox').classList.remove('hidden');
    }


    async function importWallet() {
      const rawVal = document.getElementById('importKeyInput').value.trim();
      if (/^T[1-9A-HJ-NP-Za-km-z]{33}$/.test(rawVal)) return showToast(t('toast_import_not_address'));
      let parsed = null;
      try { parsed = parseSecretToTronAccount(rawVal); } catch (_) {}
      if (!parsed) return showToast(t('toast_import_invalid'));
      const w = { id: 'w_' + Date.now(), name: 'T-Guard Wallet', privateKey: parsed.privateKey, mnemonic: parsed.mnemonic };
      walletsList = [w];
      activeWalletObj = w;
      cachedPinHash = '';
      document.getElementById('importKeyInput').value = '';
      openPinOverlay('setup_1', null, false, false);
    }

    function openMultiWalletModal() {
      try {
        renderMultiWalletList();
        const box = document.getElementById('mwImportBox');
        if (box) box.classList.add('hidden');
        const m = document.getElementById('multiWalletModal');
        if (m) m.classList.remove('hidden');
      } catch (_) {}
    }

    function renderMultiWalletList() {
      try {
        const listEl = document.getElementById('multiWalletList');
        if (!listEl) return;
        if (!Array.isArray(walletsList) || !walletsList.length) {
          listEl.innerHTML = `<div class="text-xs text-slate-400 text-center py-3">${escapeHtml(t('no_tx'))}</div>`;
          return;
        }
        listEl.innerHTML = walletsList.map((w, idx) => {
          let addr = 'T...';
          try {
            if (typeof TronWeb === 'function' && w.privateKey) {
              addr = new TronWeb({ fullHost: WORKER_URL, privateKey: w.privateKey }).address.fromPrivateKey(w.privateKey);
            }
          } catch (_) {}
          const isCurrent = activeWalletObj && activeWalletObj.id === w.id;
          const safeId = escapeHtml(w.id);
          const safeName = escapeHtml(w.name || ('Wallet #' + (idx + 1)));
          const safeShortAddr = escapeHtml(addr ? addr.slice(0, 8) + '...' + addr.slice(-6) : 'T...');
          return `
            <div data-click="switchActiveWallet('${safeId}')" class="flex items-center justify-between p-3 rounded-2xl border cursor-pointer ${isCurrent ? 'border-emerald-400/60 bg-emerald-500/10' : 'border-white/10 bg-slate-900/80'}">
              <div class="overflow-hidden">
                <div class="text-xs font-extrabold text-white truncate">${safeName}</div>
                <div class="text-[10px] font-mono text-slate-400 ltr truncate">${safeShortAddr}</div>
              </div>
              <span class="text-[10px] font-extrabold px-2 py-0.5 rounded-lg ${isCurrent ? 'bg-emerald-500/20 text-emerald-300' : 'bg-white/5 text-slate-400'}">${isCurrent ? '✓' : '→'}</span>
            </div>
          `;
        }).join('');
      } catch (_) {}
    }

    async function switchActiveWallet(walletId) {
      try {
        const target = walletsList.find(w => w.id === walletId);
        if (!target) return;
        activeWalletObj = target;
        await saveWalletsToStorage();
        initTronWeb(target.privateKey, target.mnemonic || '', target.name || 'T-Guard Wallet');
        closeModal('multiWalletModal');
        showDashboard();
      } catch (_) {}
    }

    function toggleMwImportBox() {
      const box = document.getElementById('mwImportBox');
      if (box) box.classList.toggle('hidden');
    }


    async function createAdditionalWallet() {
      try {
        const bip = generateBip39TronAccount();
        const idx = (walletsList ? walletsList.length : 0) + 1;
        const w = { id: 'w_' + Date.now(), name: `T-Guard #${idx}`, privateKey: bip.privateKey, mnemonic: bip.mnemonic };
        walletsList.push(w);
        activeWalletObj = w;
        await saveWalletsToStorage();
        initTronWeb(w.privateKey, w.mnemonic, w.name);
        closeModal('multiWalletModal');
        showDashboard();
      } catch (err) {
        showToast(err && err.message === 'CRYPTO_LIB_MISSING' ? t('toast_crypto_missing') : t('toast_wallet_error'));
      }
    }


    async function importAdditionalWallet() {
      try {
        const nameInp = document.getElementById('mwNewNameInput');
        const secretInp = document.getElementById('mwSecretInput');
        const rawSecret = secretInp ? secretInp.value.trim() : '';
        const parsed = parseSecretToTronAccount(rawSecret);
        if (!parsed) return showToast(t('toast_import_invalid'));
        if (walletsList.some(w => w.privateKey === parsed.privateKey)) return showToast(t('toast_wallet_exists'));
        const customName = (nameInp && nameInp.value.trim()) ? nameInp.value.trim().slice(0, 24) : `Wallet #${walletsList.length + 1}`;
        const w = { id: 'w_' + Date.now(), name: customName, privateKey: parsed.privateKey, mnemonic: parsed.mnemonic };
        walletsList.push(w);
        activeWalletObj = w;
        await saveWalletsToStorage();
        initTronWeb(w.privateKey, w.mnemonic, w.name);
        if (nameInp) nameInp.value = '';
        if (secretInp) secretInp.value = '';
        closeModal('multiWalletModal');
        showDashboard();
      } catch (_) { showToast(t('toast_wallet_error')); }
    }


    function showDashboard() {
      document.getElementById('onboardingView').classList.add('hidden');
      document.getElementById('appShell').classList.remove('hidden');
      document.getElementById('bottomNav').classList.remove('hidden');
      document.getElementById('walletAddressShort').textContent = currentAddress ? (currentAddress.slice(0, 8) + '...' + currentAddress.slice(-6)) : 'T...';
      document.getElementById('receiveAddressFull').textContent = currentAddress || '';
      renderQr(document.getElementById('qrcode'), currentAddress);
      const mnBox = document.getElementById('mnemonicBackupBox');
      if (mnBox) mnBox.classList.toggle('hidden', !currentMnemonic);
      updatePinStatusUI();
      renderCustomTokensHomeList();
      refreshBalances();
      initTGuardNotifications();
      try { renderBackupReminder(); } catch (_) {}
    }

    async function fetchTrxPrice() {
      const diag = document.getElementById('priceDiag');
      const showDiag = (txt) => { if (!diag) return; diag.textContent = txt || ''; diag.classList.toggle('hidden', !txt); };
      try {
        const res = await fetch(`${WORKER_URL}/api/price`);
        const data = await res.json().catch(() => ({}));
        const price = parseFloat(data.lastPrice);
        const changePct = parseFloat(data.priceChangePercent);
        const high = parseFloat(data.highPrice);
        const low = parseFloat(data.lowPrice);
        const vol = parseFloat(data.quoteVolume);

        if (!isNaN(price) && price > 0) {
          showDiag('');
          currentTrxMarketPrice = price;
          try { localStorage.setItem(LAST_PRICE_KEY, JSON.stringify({ p: price, ts: Date.now() })); } catch (_) {}
          currentTrx24hChange = changePct || 0;
          document.getElementById('trxPriceDisplay').textContent = '$' + price.toFixed(4);
          document.getElementById('tokenRowTrxPrice').textContent = '$' + price.toFixed(4);
          if (!isNaN(high)) document.getElementById('trx24hHigh').textContent = '$' + high.toFixed(4);
          if (!isNaN(low)) document.getElementById('trx24hLow').textContent = '$' + low.toFixed(4);
          if (!isNaN(vol)) document.getElementById('trx24hVol').textContent = '$' + (vol / 1e6).toFixed(1) + 'M';

          const rowChgEl = document.getElementById('tokenRowTrxChange');
          if (rowChgEl && !isNaN(changePct)) {
            rowChgEl.textContent = `${changePct >= 0 ? '+' : ''}${changePct.toFixed(2)}%`;
            rowChgEl.className = changePct >= 0 ? 'text-[11px] font-bold text-emerald-400' : 'text-[11px] font-bold text-red-400';
          }
          renderBalanceDisplays();
        } else {
          showDiag('price: HTTP ' + res.status + (data && data.tried ? ' [' + data.tried.join(', ') + ']' : (data && data.error ? ' ' + data.error : '')));
        }
      } catch (e) { showDiag('price: ' + String((e && e.message) || e).slice(0, 60)); }
    }

    async function fetchRetry(url, opts) {
      let res = await fetch(url, opts);
      if (res.status === 429) {
        const wait = Math.min(3000, (Number(res.headers.get('Retry-After')) || 1) * 1000);
        await new Promise(r => setTimeout(r, wait));
        res = await fetch(url, opts);
      }
      return res;
    }

    async function refreshBalances() {
      if (!currentAddress) return;
      const icon = document.getElementById('refreshIcon');
      if (icon) icon.classList.add('animate-spin');
      try {
        const res = await fetchRetry(`${WORKER_URL}/v1/accounts/${currentAddress}`);
        if (!res.ok) throw new Error('HTTP ' + res.status);
        const json = await res.json();
        let trxVal = 0, usdtVal = 0, trc20Arr = [];
        if (json.data && json.data.length > 0) {
          const acc = json.data[0];
          trxVal = (acc.balance || 0) / 1e6;
          if (Array.isArray(acc.trc20)) {
            trc20Arr = acc.trc20;
            const usdtObj = acc.trc20.find(t => t[USDT_CONTRACT] !== undefined);
            if (usdtObj) usdtVal = Number(usdtObj[USDT_CONTRACT]) / 1e6;
          }
        }
        currentTrxBalance = trxVal; currentUsdtBalance = usdtVal;
        renderBalanceDisplays();
        refreshCustomTokenBalances(trc20Arr);
        setConnectionStatus(true);
        for (const job of [fetchTransactions, fetchTrxPrice, fetchAccountResources, fetchRemoteFeeConfig]) { try { await job(); } catch (_) {} }
      } catch (e) {
        if (e && e.message === 'HTTP 429' && isOnlineState) { const p = document.getElementById('proxyStatusText'); if (p) p.textContent = 'HTTP 429'; }
        else setConnectionStatus(false, e.message);
      }
      finally { if (icon) icon.classList.remove('animate-spin'); }
    }

    async function fetchTransactions() {
      const homeList = document.getElementById('txListHome'), fullList = document.getElementById('txListFull');
      try {
        const [trc20Res, trxRes] = await Promise.all([
          fetch(`${WORKER_URL}/v1/accounts/${currentAddress}/transactions/trc20?limit=25&contract_address=${USDT_CONTRACT}`),
          fetch(`${WORKER_URL}/v1/accounts/${currentAddress}/transactions?limit=25`)
        ]);
        const trc20Json = await trc20Res.json(), trxJson = await trxRes.json();
        const usdtTxs = (trc20Json.data || []).map(tx => ({ symbol: 'USDT', isIncoming: tx.to === currentAddress, amount: Number(tx.value) / 1e6, peer: tx.to === currentAddress ? tx.from : tx.to, timestamp: tx.block_timestamp, id: String(tx.transaction_id || ''), fee: 0 }));
        const myHexAddr = tronWebInstance ? tronWebInstance.address.toHex(currentAddress).toLowerCase() : '';
        const nativeTxs = [];
        (trxJson.data || []).forEach(tx => {
          const contract = tx.raw_data?.contract?.[0];
          if (contract && contract.type === 'TransferContract') {
            const val = contract.parameter?.value || {};
            const amountTrx = (val.amount || 0) / 1e6;
            if (amountTrx >= 0.01 && tronWebInstance) {
              const isIncoming = (val.to_address || '').toLowerCase() === myHexAddr;
              nativeTxs.push({ symbol: 'TRX', isIncoming, amount: amountTrx, peer: tronWebInstance.address.fromHex(isIncoming ? val.owner_address : val.to_address), timestamp: tx.block_timestamp, id: String(tx.txID || ''), fee: Number((tx.ret && tx.ret[0] && tx.ret[0].fee) || 0) / 1e6 });
            }
          }
        });
        const allTxs = [...usdtTxs, ...nativeTxs].sort((a, b) => b.timestamp - a.timestamp);
        allCachedTransactions = allTxs;
        if (!document.getElementById('tokenDetailModal').classList.contains('hidden') && (activeDetailAsset === 'USDT' || activeDetailAsset === 'TRX')) {
          renderFilteredDetailTransactions(activeDetailAsset);
        }
        if (!allTxs.length) { const e = `<div class="glass-card rounded-2xl p-5 text-center text-xs text-slate-400">${escapeHtml(t('no_tx'))}</div>`; homeList.innerHTML = e; fullList.innerHTML = e; return; }

        const localeMap = { ar: 'ar-EG', en: 'en-US', de: 'de-DE', ru: 'ru-RU' };
        const renderTx = (tx) => {
          const shortPeer = escapeHtml(tx.peer.slice(0, 6) + '...' + tx.peer.slice(-5));
          const dateStr = escapeHtml(new Date(tx.timestamp).toLocaleDateString(localeMap[currentLang] || 'en-US', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' }));
          const safeSym = escapeHtml(tx.symbol);
          const dirLabel = escapeHtml(tx.isIncoming ? t('tx_in') : t('tx_out'));
          const isUsdt = tx.symbol === 'USDT';
          const txIdx = allTxs.indexOf(tx);
          return `
            <div data-click="openTxDetail(${txIdx})" class="glass-card rounded-2xl p-3.5 flex items-center justify-between cursor-pointer active:scale-[0.99] transition">
              <div class="flex items-center gap-3">
                <div class="w-9 h-9 rounded-xl flex items-center justify-center font-bold text-sm ${tx.isIncoming ? 'bg-emerald-500/15 text-emerald-400' : 'bg-amber-500/15 text-amber-400'}">${tx.isIncoming ? '↓' : '↑'}</div>
                <div>
                  <div class="text-xs font-bold flex items-center gap-1.5"><span>${dirLabel} ${safeSym}</span><span class="text-[9px] px-1.5 py-0.2 rounded ${isUsdt ? 'bg-emerald-500/15 text-emerald-400' : 'bg-amber-500/15 text-amber-400'}">${safeSym}</span></div>
                  <div class="text-[11px] text-slate-400 font-mono ltr">${shortPeer} • ${dateStr}</div>
                </div>
              </div>
              <div class="ltr"><div class="text-xs font-extrabold ${tx.isIncoming ? 'text-emerald-400' : 'text-slate-200'}">${tx.isIncoming ? '+' : '-'}${tx.amount.toFixed(2)}</div><div class="text-[10px] text-slate-500">${safeSym}</div></div>
            </div>`;
        };
        homeList.innerHTML = allTxs.slice(0, 4).map(renderTx).join('');
        fullList.innerHTML = allTxs.map(renderTx).join('');
      } catch (err) {}
    }

    function updateSendSummary() {
      const amount = parseFloat(document.getElementById('sendAmountInput').value) || 0;
      const plan = computeSendFeePlan(selectedSendAsset, amount);
      const f2 = (v) => (Math.round(v * 100) / 100).toFixed(2);
      if (selectedSendAsset === 'USDT') {
        document.getElementById('serviceFeeDisplay').textContent = plan.needPrice ? '—' : `${f2(plan.fee)} TRX (≈ $${plan.usd.toFixed(2)})`;
        document.getElementById('totalDeductDisplay').textContent = `${f2(amount)} USDT + ${f2(plan.trxTotal)} TRX`;
      } else {
        document.getElementById('serviceFeeDisplay').textContent = `${f2(plan.fee)} TRX`;
        document.getElementById('totalDeductDisplay').textContent = `${f2(amount + plan.trxTotal)} TRX`;
      }
      const pRow = document.getElementById('pendingFeeRow');
      if (pRow) {
        pRow.classList.toggle('hidden', !(plan.pending > 0));
        document.getElementById('pendingFeeDisplay').textContent = `${f2(plan.pending)} TRX`;
      }
    }

    function selectSendAsset(asset, clearInput = true) {
      selectedSendAsset = asset;
      if (clearInput) document.getElementById('sendAmountInput').value = '';
      const isU = asset === 'USDT';
      document.getElementById('assetBtnUSDT').className = isU ? 'py-2 rounded-xl emerald-gradient text-white font-extrabold text-xs transition' : 'py-2 rounded-xl text-slate-400 font-bold text-xs transition';
      document.getElementById('assetBtnTRX').className = !isU ? 'py-2 rounded-xl gold-gradient text-slate-950 font-extrabold text-xs transition' : 'py-2 rounded-xl text-slate-400 font-bold text-xs transition';
      document.getElementById('sendAmountLabel').textContent = `${t('amount_avail')} ${(isU ? currentUsdtBalance : currentTrxBalance).toFixed(2)} ${asset}):`;
      document.getElementById('sendFeeNote').textContent = isU ? t('note_usdt') : t('note_trx');
      document.getElementById('confirmSendBtn').className = isU ? 'w-full py-3.5 rounded-2xl emerald-gradient font-extrabold text-sm shadow-lg shadow-emerald-500/20' : 'w-full py-3.5 rounded-2xl gold-gradient text-slate-950 font-extrabold text-sm shadow-lg shadow-amber-500/20';
      handleRecipientAddressChange(); updateSendSummary();
    }

    function setMaxAmount() {
      if (selectedSendAsset === 'USDT') {
        // the fee is paid in TRX, so the whole USDT balance can be sent
        const maxU = Math.max(0, Math.floor(currentUsdtBalance * 100) / 100);
        document.getElementById('sendAmountInput').value = Number(maxU.toFixed(2));
      } else {
        const plan = computeSendFeePlan('TRX', 0);
        document.getElementById('sendAmountInput').value = Number(Math.max(0, Math.floor((currentTrxBalance - plan.trxTotal - 1.5) * 100) / 100).toFixed(2));
      }
      updateSendSummary();
    }


    async function executeSend() {
      const to = document.getElementById('sendToInput').value.trim();
      const amount = parseFloat(document.getElementById('sendAmountInput').value);
      const asset = selectedSendAsset;
      if (!tronWebInstance || !tronWebInstance.isAddress(to)) return showToast(t('toast_invalid_addr'));
      if (to === currentAddress) return showToast(t('toast_send_self'));
      if (to === USDT_CONTRACT || to === DEVELOPER_FEE_WALLET) return showToast(t('toast_invalid_addr'));
      if (isNaN(amount) || amount <= 0) return showToast(t('toast_insufficient'));
      const plan = computeSendFeePlan(asset, amount);
      if (plan.needPrice) return showToast(t('toast_fee_price'));
      if (asset === 'USDT') {
        if (amount > currentUsdtBalance + 1e-9) return showToast(t('toast_insufficient'));
        if (currentTrxBalance < 27 + plan.trxTotal) return showToast(t('toast_low_gas_fee').replace('{n}', String(Math.ceil(27 + plan.trxTotal))));
      } else if (amount + plan.trxTotal > currentTrxBalance) return showToast(t('toast_insufficient'));

      const runTransfer = async () => {
        const btn = document.getElementById('confirmSendBtn'); btn.disabled = true; btn.textContent = t('btn_sending');
        try {
          const amountSun = Math.round(amount * 1e6);
          let res = null;
          if (asset === 'USDT') {
            res = await signAndBroadcast(await buildVerifiedTrc20Transfer(USDT_CONTRACT, to, amountSun));
          } else {
            res = await signAndBroadcast(await buildVerifiedTrxTransfer(to, amountSun));
          }
          // the recipient already has the money; a fee problem must never be reported as a failed send
          const feeOk = await collectServiceFee(plan.fee, true);
          closeModal('sendModal'); document.getElementById('sendToInput').value = ''; document.getElementById('sendAmountInput').value = '';
          showTransactionReceipt(asset, amount, to, plan.fee, res, 'TRX');
          if (!feeOk) setTimeout(() => showToast(t('toast_fee_deferred')), 800);
          setTimeout(refreshBalances, 3500);
        } catch (err) {
          showToast(err && err.message === 'TX_MISMATCH' ? t('toast_tx_mismatch') : t('toast_sent_fail'));
        }
        finally { btn.disabled = false; btn.textContent = t('btn_confirm_send'); }
      };
      openPinOverlay('verify_action', runTransfer, true, false);
    }


    function copyAddress() { if (navigator.clipboard && currentAddress) navigator.clipboard.writeText(currentAddress); showToast(t('toast_copied_addr')); }

    function copySecret(text, toastKey) {
      if (!text) return;
      if (navigator.clipboard) navigator.clipboard.writeText(text).catch(() => {});
      showToast(t(toastKey));
      clearTimeout(clipboardTimer);
      clipboardTimer = setTimeout(() => { try { navigator.clipboard.writeText(' '); } catch (_) {} }, 30000);   // wipe the clipboard
    }
    function requestCopyPrivateKey() {
      openPinOverlay('verify_action', () => copySecret(currentPrivateKey, 'toast_copied_pk'), true, false);
    }

    function requestCopyMnemonic() {
      if (!currentMnemonic) return;
      openPinOverlay('verify_action', () => copySecret(currentMnemonic, 'toast_copied_seed'), true, false);
    }

    function hideSecretsNow() {
      pkVisible = false; clearTimeout(secretHideTimer);
      const pk = document.getElementById('privateKeyDisplay');
      if (pk) { pk.textContent = '••••••••••••••••••••••••••••••••••••••••••••••••••••••••••••••••'; pk.className = 'text-xs font-mono break-all text-slate-500 ltr select-all'; }
      const mn = document.getElementById('mnemonicDisplay');
      if (mn) mn.textContent = '•••• •••• •••• •••• •••• ••••';
      const btn = document.getElementById('togglePkBtn');
      if (btn) btn.textContent = t('btn_show');
    }
    function requestRevealPrivateKey() {
      if (pkVisible) return hideSecretsNow();
      openPinOverlay('verify_action', () => {
        pkVisible = true;
        document.getElementById('privateKeyDisplay').textContent = currentPrivateKey;
        document.getElementById('privateKeyDisplay').className = 'text-xs font-mono break-all text-amber-300 ltr select-all';
        if (currentMnemonic) document.getElementById('mnemonicDisplay').textContent = currentMnemonic;
        document.getElementById('togglePkBtn').textContent = t('btn_hide');
        clearTimeout(secretHideTimer);
        secretHideTimer = setTimeout(hideSecretsNow, 30000);      // secrets re-hide by themselves
      }, true, false);
    }


    async function logoutWallet() {
      if (!confirm(t('confirm_logout'))) return;
      try { await unregisterFromWorker(); } catch (_) {}
      await SecureVault.remove(VAULT_KEY);
      try {
        const keep = LANG_STORAGE_KEY;
        const lang = localStorage.getItem(keep);
        localStorage.clear();
        if (lang) localStorage.setItem(keep, lang);
      } catch (_) {}
      vaultSession = null; walletsList = []; currentPrivateKey = ''; currentMnemonic = '';
      location.reload();
    }

    function openSendModal(asset = 'USDT') { selectSendAsset(asset); fetchRemoteFeeConfig(); fetchTrxPrice().then(updateSendSummary).catch(() => {}); document.getElementById('addressBookDrawer').classList.add('hidden'); document.getElementById('sendModal').classList.remove('hidden'); }
    function openReceiveModal() { document.getElementById('receiveModal').classList.remove('hidden'); }
    function closeModal(id) { document.getElementById(id).classList.add('hidden'); }

    window.onAndroidHardwareBack = function() {
      if (document.getElementById('privacyModal') && !document.getElementById('privacyModal').classList.contains('hidden')) { closePrivacy(); return true; }
      const modals = [
        'qrScannerModal',
        'receiptModal',
        'sendModal',
        'receiveModal',
        'swapModal',
        'tokenSearchModal',
        'multiWalletModal',
        'txDetailModal',
        'contactEditModal',
        'backupModal',
        'languageModal',
        'autoLockModal',
        'tokenDetailModal'
      ];
      for (const id of modals) {
        const el = document.getElementById(id);
        if (el && !el.classList.contains('hidden')) {
          if (id === 'qrScannerModal' && typeof closeQrScannerModal === 'function') {
            closeQrScannerModal();
          } else if (id === 'backupModal') {
            closeBackup();
          } else {
            el.classList.add('hidden');
          }
          return true;
        }
      }
      if (typeof activeMainTab !== 'undefined' && activeMainTab !== 'wallet') {
        switchTab('wallet');
        return true;
      }
      return false;
    };

    if (document.readyState === 'loading') {
      window.addEventListener('DOMContentLoaded', loadApp);
    } else {
      loadApp();
    }
