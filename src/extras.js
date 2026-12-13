/* T-Guard Wallet — extras: event dispatcher (no inline handlers / no eval), settings, i18n additions. */
(function () {
  'use strict';

  /* ---------- extra translations (merged over the base ones) ---------- */
  var EXTRA = {
    ar: {
      pin_enter_sub: 'أدخل الرمز المكوّن من 6 أرقام للمتابعة', pin_setup_sub: 'اختر 6 أرقام لحماية محفظتك (يُشفَّر به مخزن المفاتيح)',
      pin_confirm_sub: 'أعد إدخال الرمز للتأكيد', pin_enabled: 'مفعّل (6 أرقام + تشفير AES-256)',
      toast_pin_locked: 'محاولات كثيرة. حاول بعد {s} ثانية', toast_pin_weak: 'رمز ضعيف: تجنّب التكرار والتسلسل (مثل 123456)',
      toast_vault_error: 'تعذّر حفظ المحفظة بأمان', toast_vault_unreadable: 'تعذّر قراءة المخزن المشفّر على هذا الجهاز',
      toast_crypto_missing: 'مكتبات التشفير غير متوفرة — تم الإيقاف حفاظاً على أموالك', toast_wallet_error: 'تعذّر إنشاء المحفظة',
      toast_import_not_address: 'هذا عنوان عام وليس مفتاحاً خاصاً أو عبارة استرداد', toast_import_invalid: 'مفتاح أو عبارة استرداد غير صالحة',
      toast_wallet_exists: 'هذه المحفظة موجودة مسبقاً', toast_send_self: 'لا يمكن الإرسال إلى نفس المحفظة أو عنوان العقد',
      toast_tx_mismatch: 'فشل التحقق من المعاملة — لم يتم الإرسال', notif_waiting: 'بانتظار الإذن...', notif_off: 'متوقفة', notif_on: 'مفعّلة (فورية)', notif_error: 'تعذّر التسجيل',
      set_prefs_title: 'تفضيلات الأمان', set_autolock_label: 'القفل التلقائي', set_autolock_hint: 'يُقفل التطبيق بعد مغادرته',
      set_al_now: 'فوراً', set_al_1: 'دقيقة', set_al_2: 'دقيقتان', set_al_5: '5 دقائق', set_al_10: '10 دقائق',
      set_hide_label: 'إخفاء الأرصدة عند الفتح', set_hide_hint: 'لحمايتك من النظرات الجانبية',
      set_push_label: 'إشعارات الإيداع (سحابية)', set_push_hint: 'يُرسل عنوانك فقط للخادم، لا مفاتيح',
      set_checkup_title: 'فحص الأمان', backup_reminder_text: 'لم تؤكد بعد أنك حفظت نسخة احتياطية لهذه المحفظة. بدونها لن تتمكن من استرداد أموالك.',
      backup_confirm_btn: 'لقد حفظت النسخة الاحتياطية', confirm_backup_done: 'هل كتبت عبارة الاسترداد / المفتاح في مكان آمن خارج الهاتف؟',
      btn_delete_cloud: 'حذف بياناتي من الخادم (الإشعارات)', confirm_delete_cloud: 'سيتم حذف عنوانك ورمز الإشعارات من الخادم وإيقاف الإشعارات. متابعة؟',
      toast_cloud_deleted: 'تم حذف بياناتك من الخادم', toast_cloud_fail: 'تعذّر الاتصال بالخادم',
      chk_pin_ok: 'رمز PIN من 6 أرقام يشفّر مخزن المفاتيح', chk_keystore_ok: 'مفتاح التشفير محمي بـ Android Keystore', chk_keystore_no: 'حماية Keystore غير متاحة على هذا الجهاز',
      chk_autolock_ok: 'القفل التلقائي مضبوط', chk_autolock_warn: 'القفل التلقائي طويل — يُنصح بـ 5 دقائق أو أقل',
      chk_backup_ok: 'تم تأكيد النسخة الاحتياطية', chk_backup_no: 'النسخة الاحتياطية غير مؤكدة', chk_push_on: 'الإشعارات السحابية مفعّلة', chk_push_off: 'الإشعارات السحابية متوقفة'
    },
    en: {
      pin_enter_sub: 'Enter your 6-digit PIN to continue', pin_setup_sub: 'Choose 6 digits — they encrypt your key vault',
      pin_confirm_sub: 'Re-enter your PIN to confirm', pin_enabled: 'Enabled (6-digit + AES-256 encryption)',
      toast_pin_locked: 'Too many attempts. Try again in {s}s', toast_pin_weak: 'Weak PIN: avoid repeats and sequences (e.g. 123456)',
      toast_vault_error: 'Could not store the wallet securely', toast_vault_unreadable: 'The encrypted vault cannot be read on this device',
      toast_crypto_missing: 'Crypto libraries missing — stopped to protect your funds', toast_wallet_error: 'Could not create the wallet',
      toast_import_not_address: 'That is a public address, not a private key or recovery phrase', toast_import_invalid: 'Invalid private key or recovery phrase',
      toast_wallet_exists: 'This wallet already exists', toast_send_self: 'You cannot send to this wallet or a contract address',
      toast_tx_mismatch: 'Transaction verification failed — nothing was sent', notif_waiting: 'Waiting for permission...', notif_off: 'Off', notif_on: 'Enabled (instant)', notif_error: 'Registration failed',
      set_prefs_title: 'Security preferences', set_autolock_label: 'Auto-lock', set_autolock_hint: 'Locks the app after you leave it',
      set_al_now: 'Immediately', set_al_1: '1 minute', set_al_2: '2 minutes', set_al_5: '5 minutes', set_al_10: '10 minutes',
      set_hide_label: 'Hide balances on open', set_hide_hint: 'Protects against shoulder surfing',
      set_push_label: 'Deposit notifications (cloud)', set_push_hint: 'Only your address goes to the server, never keys',
      set_checkup_title: 'Security check-up', backup_reminder_text: 'You have not confirmed a backup of this wallet yet. Without it your funds cannot be recovered.',
      backup_confirm_btn: 'I have saved my backup', confirm_backup_done: 'Did you write the recovery phrase / key down somewhere safe, off this phone?',
      btn_delete_cloud: 'Delete my data from the server (notifications)', confirm_delete_cloud: 'Your address and push token will be removed from the server and notifications turned off. Continue?',
      toast_cloud_deleted: 'Your server data was deleted', toast_cloud_fail: 'Could not reach the server',
      chk_pin_ok: '6-digit PIN encrypts the key vault', chk_keystore_ok: 'Encryption key protected by Android Keystore', chk_keystore_no: 'Keystore protection unavailable on this device',
      chk_autolock_ok: 'Auto-lock configured', chk_autolock_warn: 'Auto-lock is long — 5 minutes or less recommended',
      chk_backup_ok: 'Backup confirmed', chk_backup_no: 'Backup not confirmed', chk_push_on: 'Cloud notifications on', chk_push_off: 'Cloud notifications off'
    },
    de: {
      pin_enter_sub: 'Geben Sie Ihre 6-stellige PIN ein', pin_setup_sub: 'Wählen Sie 6 Ziffern — sie verschlüsseln Ihren Schlüsselspeicher', pin_confirm_sub: 'PIN zur Bestätigung erneut eingeben',
      pin_enabled: 'Aktiv (6-stellig + AES-256)', toast_pin_locked: 'Zu viele Versuche. Erneut in {s}s', toast_pin_weak: 'Schwache PIN: keine Wiederholungen/Folgen',
      toast_vault_error: 'Wallet konnte nicht sicher gespeichert werden', toast_vault_unreadable: 'Der verschlüsselte Speicher ist nicht lesbar',
      toast_crypto_missing: 'Krypto-Bibliotheken fehlen — gestoppt zum Schutz Ihrer Mittel', toast_wallet_error: 'Wallet konnte nicht erstellt werden',
      toast_import_not_address: 'Das ist eine öffentliche Adresse, kein privater Schlüssel', toast_import_invalid: 'Ungültiger Schlüssel oder Wiederherstellungsphrase',
      toast_wallet_exists: 'Wallet existiert bereits', toast_send_self: 'Senden an dieses Wallet/Vertrag nicht möglich', toast_tx_mismatch: 'Transaktionsprüfung fehlgeschlagen — nichts gesendet',
      notif_waiting: 'Warte auf Erlaubnis...', notif_off: 'Aus', notif_on: 'Aktiv (sofort)', notif_error: 'Registrierung fehlgeschlagen',
      set_prefs_title: 'Sicherheitseinstellungen', set_autolock_label: 'Auto-Sperre', set_autolock_hint: 'Sperrt die App nach dem Verlassen',
      set_al_now: 'Sofort', set_al_1: '1 Minute', set_al_2: '2 Minuten', set_al_5: '5 Minuten', set_al_10: '10 Minuten',
      set_hide_label: 'Guthaben beim Start ausblenden', set_hide_hint: 'Schutz vor neugierigen Blicken',
      set_push_label: 'Einzahlungs-Benachrichtigungen', set_push_hint: 'Nur Ihre Adresse geht an den Server, nie Schlüssel',
      set_checkup_title: 'Sicherheits-Check', backup_reminder_text: 'Sie haben noch kein Backup bestätigt. Ohne Backup sind Ihre Mittel nicht wiederherstellbar.',
      backup_confirm_btn: 'Backup gespeichert', confirm_backup_done: 'Haben Sie die Wiederherstellungsphrase/den Schlüssel sicher notiert?',
      btn_delete_cloud: 'Meine Serverdaten löschen', confirm_delete_cloud: 'Adresse und Push-Token werden vom Server gelöscht. Fortfahren?',
      toast_cloud_deleted: 'Serverdaten gelöscht', toast_cloud_fail: 'Server nicht erreichbar',
      chk_pin_ok: '6-stellige PIN verschlüsselt den Speicher', chk_keystore_ok: 'Schlüssel durch Android Keystore geschützt', chk_keystore_no: 'Keystore nicht verfügbar',
      chk_autolock_ok: 'Auto-Sperre eingestellt', chk_autolock_warn: 'Auto-Sperre lang — max. 5 Minuten empfohlen',
      chk_backup_ok: 'Backup bestätigt', chk_backup_no: 'Backup nicht bestätigt', chk_push_on: 'Cloud-Benachrichtigungen an', chk_push_off: 'Cloud-Benachrichtigungen aus'
    },
    ru: {
      pin_enter_sub: 'Введите 6-значный PIN', pin_setup_sub: 'Выберите 6 цифр — ими шифруется хранилище ключей', pin_confirm_sub: 'Повторите PIN для подтверждения',
      pin_enabled: 'Включено (6 цифр + AES-256)', toast_pin_locked: 'Слишком много попыток. Повторите через {s} с', toast_pin_weak: 'Слабый PIN: избегайте повторов и последовательностей',
      toast_vault_error: 'Не удалось безопасно сохранить кошелёк', toast_vault_unreadable: 'Зашифрованное хранилище не читается на этом устройстве',
      toast_crypto_missing: 'Нет криптобиблиотек — остановлено для защиты средств', toast_wallet_error: 'Не удалось создать кошелёк',
      toast_import_not_address: 'Это публичный адрес, а не приватный ключ', toast_import_invalid: 'Неверный ключ или фраза восстановления',
      toast_wallet_exists: 'Кошелёк уже существует', toast_send_self: 'Нельзя отправить на этот кошелёк/контракт', toast_tx_mismatch: 'Проверка транзакции не пройдена — ничего не отправлено',
      notif_waiting: 'Ожидание разрешения...', notif_off: 'Выключено', notif_on: 'Включено (мгновенно)', notif_error: 'Ошибка регистрации',
      set_prefs_title: 'Настройки безопасности', set_autolock_label: 'Автоблокировка', set_autolock_hint: 'Блокирует приложение после выхода',
      set_al_now: 'Сразу', set_al_1: '1 минута', set_al_2: '2 минуты', set_al_5: '5 минут', set_al_10: '10 минут',
      set_hide_label: 'Скрывать баланс при запуске', set_hide_hint: 'Защита от посторонних взглядов',
      set_push_label: 'Уведомления о пополнении', set_push_hint: 'На сервер уходит только адрес, не ключи',
      set_checkup_title: 'Проверка безопасности', backup_reminder_text: 'Резервная копия не подтверждена. Без неё средства не восстановить.',
      backup_confirm_btn: 'Я сохранил(а) копию', confirm_backup_done: 'Вы записали фразу/ключ в безопасном месте вне телефона?',
      btn_delete_cloud: 'Удалить мои данные с сервера', confirm_delete_cloud: 'Адрес и push-токен будут удалены с сервера. Продолжить?',
      toast_cloud_deleted: 'Данные на сервере удалены', toast_cloud_fail: 'Сервер недоступен',
      chk_pin_ok: '6-значный PIN шифрует хранилище', chk_keystore_ok: 'Ключ защищён Android Keystore', chk_keystore_no: 'Keystore недоступен',
      chk_autolock_ok: 'Автоблокировка настроена', chk_autolock_warn: 'Автоблокировка долгая — лучше до 5 минут',
      chk_backup_ok: 'Копия подтверждена', chk_backup_no: 'Копия не подтверждена', chk_push_on: 'Облачные уведомления включены', chk_push_off: 'Облачные уведомления выключены'
    }
  };
  Object.keys(EXTRA).forEach(function (l) { if (TRANSLATIONS[l]) Object.assign(TRANSLATIONS[l], EXTRA[l]); });

  /* ---------- settings ---------- */
  function saveSettings() { try { localStorage.setItem(SETTINGS_KEY, JSON.stringify(appSettings)); } catch (_) {} }

  window.loadSettings = function () {
    try {
      var s = JSON.parse(localStorage.getItem(SETTINGS_KEY) || '{}') || {};
      var ms = Number(s.autoLockMs);
      if ([0, 60000, 120000, 300000, 600000].indexOf(ms) !== -1) appSettings.autoLockMs = ms;
      appSettings.hideOnStart = s.hideOnStart === true;
      appSettings.pushEnabled = s.pushEnabled !== false;
      appSettings.backupDone = (s.backupDone && typeof s.backupDone === 'object') ? s.backupDone : {};
    } catch (_) {}
  };

  function paintToggle(id, on) {
    var b = document.getElementById(id); if (!b) return;
    b.setAttribute('dir', 'ltr');
    b.classList.toggle('emerald-gradient', on);
    b.classList.toggle('bg-slate-800', !on);
    b.classList.toggle('border', !on);
    b.classList.toggle('border-white/10', !on);
    b.setAttribute('aria-pressed', on ? 'true' : 'false');
    var k = b.firstElementChild; if (k) k.classList.toggle('translate-x-5', on);
  }

  window.applySettingsUI = function () {
    var cur = Math.round(appSettings.autoLockMs / 60000);
    [0, 1, 2, 5, 10].forEach(function (m) {
      var c = document.getElementById('alChk-' + m); if (c) c.classList.toggle('hidden', m !== cur);
      var o = document.getElementById('alOpt-' + m);
      if (o && m === cur) { var lb = o.querySelector('[data-i18n]'); var l = document.getElementById('autoLockLabel'); if (l && lb) l.textContent = lb.textContent; }
    });
    paintToggle('hideOnStartToggle', !!appSettings.hideOnStart);
    paintToggle('pushToggle', !!appSettings.pushEnabled);
    var v = document.getElementById('appVersionText'); if (v) v.textContent = 'T-Guard v' + APP_VERSION;
    var nb = document.getElementById('notifStatusBadge');
    if (nb && !appSettings.pushEnabled) { nb.textContent = t('notif_off'); nb.className = 'text-[11px] text-slate-400 font-bold'; }
    try { renderSecurityCheckup(); renderBackupReminder(); } catch (_) {}
  };

  window.openAutoLock = function () { applySettingsUI(); document.getElementById('autoLockModal').classList.remove('hidden'); };
  window.closeAutoLock = function () { document.getElementById('autoLockModal').classList.add('hidden'); };
  window.pickAutoLock = function (m) { window.onAutoLockChange({ value: m }); applySettingsUI(); closeAutoLock(); };
  window.onAutoLockChange = function (el) {
    var m = Number(el.value);
    if ([0, 1, 2, 5, 10].indexOf(m) === -1) return;
    appSettings.autoLockMs = m * 60000; saveSettings(); renderSecurityCheckup();
  };
  window.toggleHideOnStart = function () {
    appSettings.hideOnStart = !appSettings.hideOnStart; saveSettings(); applySettingsUI();
  };
  window.togglePushEnabled = async function () {
    appSettings.pushEnabled = !appSettings.pushEnabled; saveSettings(); applySettingsUI();
    try {
      if (appSettings.pushEnabled) {
        var cached = null; try { cached = localStorage.getItem(FCM_TOKEN_KEY); } catch (_) {}
        if (cached) await registerFcmTokenWithWorker(cached); else await initCloudPushNotifications();
      } else {
        await unregisterFromWorker();
      }
    } catch (_) {}
    applySettingsUI();
  };
  window.deleteCloudData = async function () {
    if (!confirm(t('confirm_delete_cloud'))) return;
    var ok = false;
    try { ok = await unregisterFromWorker(); } catch (_) {}
    if (ok) {
      appSettings.pushEnabled = false; saveSettings();
      try { localStorage.removeItem(FCM_TOKEN_KEY); } catch (_) {}
      applySettingsUI(); showToast(t('toast_cloud_deleted'));
    } else showToast(t('toast_cloud_fail'));
  };

  /* ---------- security check-up & backup reminder ---------- */
  window.renderSecurityCheckup = function () {
    var ul = document.getElementById('securityCheckup'); if (!ul) return;
    var hasKs = false; try { hasKs = !!getCapacitorPlugin('TGKeystore'); } catch (_) {}
    var done = !!(currentAddress && appSettings.backupDone[currentAddress]);
    var rows = [
      [true, t('chk_pin_ok')],
      [hasKs, hasKs ? t('chk_keystore_ok') : t('chk_keystore_no')],
      [appSettings.autoLockMs <= 300000, appSettings.autoLockMs <= 300000 ? t('chk_autolock_ok') : t('chk_autolock_warn')],
      [done, done ? t('chk_backup_ok') : t('chk_backup_no')],
      [!!appSettings.pushEnabled, appSettings.pushEnabled ? t('chk_push_on') : t('chk_push_off')]
    ];
    ul.textContent = '';
    rows.forEach(function (r) {
      var li = document.createElement('li');
      li.className = 'flex items-start gap-2 ' + (r[0] ? 'text-emerald-400' : 'text-amber-400');
      var i = document.createElement('span'); i.className = 'font-extrabold shrink-0'; i.textContent = r[0] ? '✓' : '!';
      var s = document.createElement('span'); s.className = 'text-slate-300'; s.textContent = r[1];
      li.appendChild(i); li.appendChild(s); ul.appendChild(li);
    });
  };
  window.renderBackupReminder = function () {
    var el = document.getElementById('backupReminder'); if (!el) return;
    el.classList.toggle('hidden', !currentAddress || !!appSettings.backupDone[currentAddress]);
    try { renderSecurityCheckup(); } catch (_) {}
  };
  window.confirmBackupDone = function () {
    if (!currentAddress || !confirm(t('confirm_backup_done'))) return;
    appSettings.backupDone[currentAddress] = true; saveSettings(); renderBackupReminder();
  };

  /* ---------- delegated events (replaces inline onclick/oninput; no eval) ---------- */
  window.openPrivacy = function () {
    var f = document.getElementById('privacyFrame'), m = document.getElementById('privacyModal');
    if (!f || !m) return;
    var lang = (typeof currentLang !== 'undefined' && currentLang === 'en') ? 'en' : 'ar';
    f.src = 'privacy.html?embed=1#' + lang;
    m.classList.remove('hidden');
  };
  window.closePrivacy = function () {
    var m = document.getElementById('privacyModal'), f = document.getElementById('privacyFrame');
    if (m) m.classList.add('hidden');
    if (f) f.removeAttribute('src');
  };
  window.hideEl = function (id) { var e = document.getElementById(id); if (e) e.classList.add('hidden'); };

  var CALL = /^\s*([A-Za-z_$][\w$]*)\s*\((.*)\)\s*;?\s*$/s;
  var ARG = /\s*(?:'((?:[^'\\]|\\.)*)'|"((?:[^"\\]|\\.)*)"|(-?\d+(?:\.\d+)?)|(true|false|null))\s*(,|$)/y;
  function parseArgs(src) {
    var out = [], pos = 0; src = src.trim();
    if (!src) return out;
    while (pos < src.length) {
      ARG.lastIndex = pos; var m = ARG.exec(src);
      if (!m) return null;
      if (m[1] !== undefined) out.push(m[1].replace(/\\(.)/g, '$1'));
      else if (m[2] !== undefined) out.push(m[2].replace(/\\(.)/g, '$1'));
      else if (m[3] !== undefined) out.push(Number(m[3]));
      else out.push(m[4] === 'true' ? true : m[4] === 'false' ? false : null);
      pos = ARG.lastIndex; if (m[5] === '') break;
    }
    return out;
  }
  function run(expr, el) {
    var m = CALL.exec(expr || ''); if (!m) return;
    var fn = window[m[1]]; if (typeof fn !== 'function') return;
    var args = parseArgs(m[2]); if (!args) return;
    try { var r = fn.apply(window, args); if (r && r.catch) r.catch(function (e) { console.error(e); }); } catch (e) { console.error(e); }
  }

  document.addEventListener('click', function (ev) {
    var b = ev.target.closest && ev.target.closest('[data-backdrop]');
    if (b && ev.target === b) {
      var v = b.getAttribute('data-backdrop');
      if (v === '@language') closeLanguageModal(); else closeModal(v);
      return;
    }
    var el = ev.target.closest && ev.target.closest('[data-click]');
    if (el) run(el.getAttribute('data-click'), el);
  });
  document.addEventListener('input', function (ev) {
    var el = ev.target.closest && ev.target.closest('[data-input]');
    if (el) run(el.getAttribute('data-input'), el);
  });
  document.addEventListener('change', function (ev) {
    var el = ev.target.closest && ev.target.closest('[data-change]');
    if (el && typeof window[el.getAttribute('data-change')] === 'function') window[el.getAttribute('data-change')](el);
  });
})();
