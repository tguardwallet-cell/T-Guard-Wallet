package com.tguard.wallet.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object I18n {
    var lang by mutableStateOf("ar")
        private set
    private var prefs: android.content.SharedPreferences? = null

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences("tg_ui", Context.MODE_PRIVATE)
        lang = prefs?.getString("lang", "ar") ?: "ar"
    }
    fun set(l: String) { lang = l; prefs?.edit()?.putString("lang", l)?.apply() }
    val rtl get() = lang == "ar"

    fun t(k: String): String = (if (lang == "ar") AR else EN)[k] ?: EN[k] ?: k

    private val AR = mapOf(
        "tagline" to "محفظتك لـ USDT و TRX على شبكة TRON. مفاتيحك على جهازك فقط.",
        "create" to "إنشاء محفظة جديدة", "import" to "استيراد محفظة",
        "words_title" to "عبارة الاسترداد", "words_warn" to "اكتب هذه الكلمات الـ 12 بالترتيب على ورقة واحفظها في مكان آمن. من يملكها يملك أموالك. لا تصوّرها ولا ترسلها لأحد، فلا أحد من الدعم سيطلبها منك أبداً.",
        "words_done" to "كتبتها، تابع", "verify_title" to "تأكيد عبارة الاسترداد", "verify_sub" to "اختر الكلمة الصحيحة لكل رقم",
        "word_n" to "الكلمة رقم {n}", "verify_wrong" to "إجابة خاطئة. راجع الكلمات المكتوبة لديك ثم حاول مجدداً.", "back_to_words" to "عرض الكلمات مجدداً",
        "import_title" to "استيراد محفظة", "import_hint" to "أدخل 12 أو 24 كلمة، أو المفتاح الخاص (64 حرفاً)", "import_bad" to "العبارة أو المفتاح غير صحيح",
        "wallet_name" to "اسم المحفظة", "default_name" to "المحفظة الرئيسية", "continue" to "متابعة", "back" to "رجوع",
        "pin_new" to "أنشئ رمز PIN من 6 أرقام", "pin_confirm" to "أعد إدخال الرمز للتأكيد", "pin_enter" to "أدخل رمز PIN",
        "pin_mismatch" to "الرمزان غير متطابقين، أعد المحاولة", "pin_weak" to "رمز ضعيف: تجنّب التكرار والتسلسل مثل 123456", "pin_wrong" to "رمز غير صحيح",
        "pin_locked" to "محاولات كثيرة. حاول بعد {s} ثانية", "working" to "جارٍ التشفير…", "vault_broken" to "تعذّر فتح الخزنة على هذا الجهاز",
        "bio_offer_title" to "الفتح بالبصمة", "bio_offer" to "هل تريد فتح المحفظة ببصمتك بدل إدخال الرمز في كل مرة؟", "bio_yes" to "تفعيل البصمة", "bio_no" to "لاحقاً",
        "bio_title" to "تأكيد الهوية", "bio_sub" to "المس مستشعر البصمة", "bio_use_pin" to "استخدم الرمز", "bio_btn" to "استخدم البصمة",
        "bio_invalid" to "تغيّرت البصمات المسجلة في الجهاز، فأوقفنا الفتح بالبصمة. أدخل الرمز ثم أعد تفعيلها.",
        "home_address" to "عنوان محفظتك (TRON)", "copy" to "نسخ", "copied" to "تم النسخ", "lock" to "قفل",
        "engine_ok" to "المفاتيح والتوقيع بمحرك Trust Wallet Core الأصلي", "engine_missing" to "تعذّر تحميل المحرك الأصلي",
        "phase_note" to "نسخة المعاينة (Kotlin) - المرحلة 3. الإعدادات الكاملة والإشعارات في المرحلة 4، والعملات والمبادلة وP2P في المرحلة 5.",
        "offline" to "غير متصل", "online" to "متصل", "tab_wallet" to "المحفظة", "tab_activity" to "السجل والأسعار", "tab_settings" to "الإعدادات",
        "usdt_total" to "إجمالي رصيد USDT المتاح", "hide" to "إخفاء الأرصدة", "trx_gas" to "رصيد ترون (TRX / الرسوم)", "your_address" to "عنوانك", "swap" to "مبادلة",
        "coming_soon" to "المبادلة قادمة في المرحلة 5 من نسخة Kotlin. استخدم التطبيق الحالي لها مؤقتاً.",
        "wallets" to "محافظك", "delete" to "حذف", "add_create" to "+ محفظة جديدة (12 كلمة)", "add_import" to "استيراد محفظة أخرى",
        "delete_wallet" to "حذف المحفظة من الجهاز", "delete_wallet_msg" to "ستُحذف هذه المحفظة من هذا الجهاز فقط. لن تستعيد أموالها إلا بعبارتها أو مفتاحها. هل حفظتهما؟", "wallet_n" to "محفظة {n}",
        "trx_price" to "سعر عملة TRON (TRX)", "trx_value" to "قيمة رصيدك من TRX", "contacts" to "جهات الاتصال", "add" to "إضافة", "no_contacts" to "لا توجد جهات اتصال بعد. أضف جهة لتسهيل الإرسال لاحقاً.",
        "history" to "سجل المعاملات", "export_csv" to "تصدير CSV", "no_history" to "لا توجد معاملات بعد", "hide_dust" to "إخفاء {n} إيداعات ضئيلة مشبوهة", "show_dust" to "{n} إيداعات ضئيلة مخفية (غالباً احتيال) - إظهار",
        "received" to "استلام", "sent" to "إرسال", "failed" to "فشلت", "suspicious" to "مشبوهة",
        "dust_warn" to "إيداع ضئيل جداً من عنوان مجهول. هذا أسلوب احتيال معروف (تسميم العناوين): لا تنسخ هذا العنوان ولا ترسل إليه أبداً.",
        "date" to "التاريخ", "status" to "الحالة", "success" to "ناجحة", "network" to "الشبكة", "network_fee" to "رسوم الشبكة", "from" to "من", "to" to "إلى",
        "save_contact" to "حفظ كجهة اتصال", "edit_contact" to "تعديل جهة الاتصال", "add_contact" to "إضافة جهة اتصال", "contact_name" to "الاسم", "save" to "حفظ",
        "security_prefs" to "تفضيلات الأمان", "bio_hint" to "استخدم بصمتك بدل إدخال الرمز", "hide_on_open" to "إخفاء الأرصدة عند الفتح", "hide_on_open_hint" to "لحمايتك من النظرات الجانبية",
        "security_check" to "فحص الأمان", "chk_pin" to "رمز PIN من 6 أرقام يشفّر الخزنة", "chk_keystore" to "مفتاح التشفير محمي بـ Android Keystore", "chk_bio_on" to "الفتح بالبصمة مفعّل", "chk_bio_off" to "الفتح بالبصمة غير مفعّل",
        "scan" to "مسح QR", "scan_prompt" to "وجّه الكاميرا نحو رمز QR للعنوان", "pick_contact" to "جهات الاتصال",
        "total" to "إجمالي الرصيد", "send" to "إرسال", "receive" to "استلام", "refresh" to "تحديث", "net_err" to "تعذّر الاتصال بالشبكة، اسحب للتحديث",
        "receive_title" to "استلام USDT أو TRX", "receive_warn" to "أرسل إلى هذا العنوان USDT أو TRX على شبكة TRON (TRC20) فقط. الإرسال من شبكة أخرى قد يضيع الأموال.", "share" to "مشاركة",
        "send_title" to "إرسال", "to_label" to "عنوان المستلم", "paste" to "لصق", "amount_label" to "المبلغ", "available" to "المتاح: {v}", "max" to "الحد الأقصى", "review" to "مراجعة",
        "err_addr" to "عنوان المستلم غير صحيح", "err_self" to "لا يمكن الإرسال إلى عنوانك نفسه", "err_amount" to "المبلغ غير صحيح", "err_balance" to "الرصيد غير كافٍ",
        "err_price" to "تعذّر جلب سعر TRX لحساب الرسوم، حاول مجدداً", "err_network" to "تعذّر الاتصال بالشبكة، حاول مجدداً",
        "review_title" to "مراجعة قبل الإرسال", "r_amount" to "المبلغ", "r_to" to "إلى", "r_service" to "رسوم الخدمة", "r_pending" to "رسوم سابقة لم تُحصّل",
        "r_network" to "رسوم الشبكة التقديرية", "r_energy" to "طاقة: {n} وحدة", "r_approx" to "تقدير تقريبي (تعذّرت المحاكاة)", "r_activation" to "يشمل تفعيل حساب المستلم الجديد",
        "r_trx_needed" to "مجموع TRX المطلوب", "r_trx_have" to "رصيدك من TRX", "r_not_enough" to "رصيد TRX لا يكفي لرسوم الشبكة والخدمة. أضف TRX إلى محفظتك أولاً.",
        "r_new_addr" to "عنوان جديد لم ترسل إليه من قبل. طابق أول 5 وآخر 5 أحرف مع العنوان الأصلي، ولا تنسخ العناوين من سجل المعاملات.",
        "r_first" to "تنبيه أمان: لا أحد من الدعم يطلب عبارتك أو يطلب منك إرسال أموال للتحقق. المعاملات على البلوكتشين لا يمكن استرجاعها.",
        "confirm_send" to "تأكيد الإرسال", "sending" to "جارٍ الإرسال…", "auth_send" to "أدخل الرمز لتأكيد الإرسال",
        "res_ok" to "تم الإرسال", "res_fail" to "لم يتم الإرسال", "res_fee_deferred" to "تعذّر تحصيل رسوم الخدمة الآن، وستظهر في عمليتك القادمة.",
        "view_tronscan" to "عرض على Tronscan", "back_wallet" to "العودة للمحفظة", "res_txid" to "رقم العملية",
        "settings" to "الإعدادات", "bio_setting" to "الفتح بالبصمة", "language" to "اللغة", "wipe" to "حذف المحافظ من هذا الجهاز",
        "wipe_confirm" to "سيُحذف كل شيء من هذا الجهاز. لن تستعيد أموالك إلا بعبارة الاسترداد. هل حفظتها؟", "wipe_yes" to "نعم، احذف", "cancel" to "إلغاء",
        "backup_ok" to "النسخة الاحتياطية مؤكدة", "backup_warn" to "النسخة الاحتياطية غير مؤكدة",
        "screens_note" to "نسخة معاينة: التقاط الشاشة مسموح لمراجعة التصميم فقط. لا تصوّر عبارة الاسترداد."
    )
    private val EN = mapOf(
        "tagline" to "Your USDT & TRX wallet on TRON. Your keys stay on your device.",
        "create" to "Create a new wallet", "import" to "Import a wallet",
        "words_title" to "Recovery phrase", "words_warn" to "Write these 12 words in order on paper and keep it somewhere safe. Whoever has them owns your funds. Never photograph or send them; no support agent will ever ask for them.",
        "words_done" to "I wrote them down", "verify_title" to "Confirm your phrase", "verify_sub" to "Pick the right word for each number",
        "word_n" to "Word #{n}", "verify_wrong" to "Wrong answer. Check your written words and try again.", "back_to_words" to "Show the words again",
        "import_title" to "Import a wallet", "import_hint" to "Enter 12 or 24 words, or a private key (64 characters)", "import_bad" to "Invalid phrase or key",
        "wallet_name" to "Wallet name", "default_name" to "Main wallet", "continue" to "Continue", "back" to "Back",
        "pin_new" to "Create a 6-digit PIN", "pin_confirm" to "Enter the PIN again", "pin_enter" to "Enter your PIN",
        "pin_mismatch" to "PINs don't match, try again", "pin_weak" to "Weak PIN: avoid repeats and sequences like 123456", "pin_wrong" to "Wrong PIN",
        "pin_locked" to "Too many attempts. Try again in {s}s", "working" to "Encrypting…", "vault_broken" to "The vault can't be opened on this device",
        "bio_offer_title" to "Fingerprint unlock", "bio_offer" to "Unlock with your fingerprint instead of typing the PIN each time?", "bio_yes" to "Turn on", "bio_no" to "Later",
        "bio_title" to "Confirm it's you", "bio_sub" to "Touch the fingerprint sensor", "bio_use_pin" to "Use PIN", "bio_btn" to "Use fingerprint",
        "bio_invalid" to "Your device fingerprints changed, so fingerprint unlock was turned off. Enter your PIN, then turn it on again.",
        "home_address" to "Your wallet address (TRON)", "copy" to "Copy", "copied" to "Copied", "lock" to "Lock",
        "engine_ok" to "Keys and signing run on the native Trust Wallet Core engine", "engine_missing" to "The native engine could not be loaded",
        "phase_note" to "Preview build (Kotlin) - phase 3. Full settings and notifications in phase 4; tokens, swap and P2P in phase 5.",
        "offline" to "Offline", "online" to "Online", "tab_wallet" to "Wallet", "tab_activity" to "Activity", "tab_settings" to "Settings",
        "usdt_total" to "Available USDT balance", "hide" to "Hide balances", "trx_gas" to "TRX balance (fees)", "your_address" to "Address", "swap" to "Swap",
        "coming_soon" to "Swap arrives in phase 5 of the Kotlin app. Use the current app for it meanwhile.",
        "wallets" to "Your wallets", "delete" to "Delete", "add_create" to "+ New wallet (12 words)", "add_import" to "Import another wallet",
        "delete_wallet" to "Remove wallet from device", "delete_wallet_msg" to "This wallet is removed from this device only. Only its phrase or key can restore its funds. Did you save them?", "wallet_n" to "Wallet {n}",
        "trx_price" to "TRON (TRX) price", "trx_value" to "Your TRX value", "contacts" to "Contacts", "add" to "Add", "no_contacts" to "No contacts yet. Add one to send faster later.",
        "history" to "Transaction history", "export_csv" to "Export CSV", "no_history" to "No transactions yet", "hide_dust" to "Hide {n} suspicious tiny deposits", "show_dust" to "{n} tiny deposits hidden (usually scams) - show",
        "received" to "Received", "sent" to "Sent", "failed" to "Failed", "suspicious" to "Suspicious",
        "dust_warn" to "A tiny deposit from an unknown address. This is a known scam (address poisoning): never copy this address or send to it.",
        "date" to "Date", "status" to "Status", "success" to "Success", "network" to "Network", "network_fee" to "Network fee", "from" to "From", "to" to "To",
        "save_contact" to "Save as contact", "edit_contact" to "Edit contact", "add_contact" to "Add contact", "contact_name" to "Name", "save" to "Save",
        "security_prefs" to "Security preferences", "bio_hint" to "Use your fingerprint instead of the PIN", "hide_on_open" to "Hide balances on open", "hide_on_open_hint" to "Protects you from onlookers",
        "security_check" to "Security check", "chk_pin" to "6-digit PIN encrypts the vault", "chk_keystore" to "Encryption key protected by Android Keystore", "chk_bio_on" to "Fingerprint unlock is on", "chk_bio_off" to "Fingerprint unlock is off",
        "scan" to "Scan QR", "scan_prompt" to "Point the camera at the address QR code", "pick_contact" to "Contacts",
        "total" to "Total balance", "send" to "Send", "receive" to "Receive", "refresh" to "Refresh", "net_err" to "Network unavailable, tap refresh",
        "receive_title" to "Receive USDT or TRX", "receive_warn" to "Send only USDT or TRX on the TRON network (TRC20) to this address. Funds sent from another network can be lost.", "share" to "Share",
        "send_title" to "Send", "to_label" to "Recipient address", "paste" to "Paste", "amount_label" to "Amount", "available" to "Available: {v}", "max" to "Max", "review" to "Review",
        "err_addr" to "Invalid recipient address", "err_self" to "You can't send to your own address", "err_amount" to "Invalid amount", "err_balance" to "Insufficient balance",
        "err_price" to "Couldn't get the TRX price to compute the fee, try again", "err_network" to "Network unavailable, try again",
        "review_title" to "Review before sending", "r_amount" to "Amount", "r_to" to "To", "r_service" to "Service fee", "r_pending" to "Earlier uncollected fee",
        "r_network" to "Estimated network fee", "r_energy" to "Energy: {n}", "r_approx" to "Approximate (simulation unavailable)", "r_activation" to "Includes activating the new recipient account",
        "r_trx_needed" to "Total TRX needed", "r_trx_have" to "Your TRX balance", "r_not_enough" to "Not enough TRX for the network and service fees. Add TRX to your wallet first.",
        "r_new_addr" to "New address you never sent to. Check the first 5 and last 5 characters against the original, and never copy addresses from your history.",
        "r_first" to "Safety tip: no support agent will ever ask for your phrase or ask you to send funds to verify anything. Blockchain transfers can't be reversed.",
        "confirm_send" to "Confirm and send", "sending" to "Sending…", "auth_send" to "Enter your PIN to confirm",
        "res_ok" to "Sent", "res_fail" to "Not sent", "res_fee_deferred" to "The service fee couldn't be collected now; it will show on your next send.",
        "view_tronscan" to "View on Tronscan", "back_wallet" to "Back to wallet", "res_txid" to "Transaction ID",
        "settings" to "Settings", "bio_setting" to "Fingerprint unlock", "language" to "Language", "wipe" to "Remove wallets from this device",
        "wipe_confirm" to "Everything will be deleted from this device. Only your recovery phrase can restore your funds. Did you save it?", "wipe_yes" to "Yes, delete", "cancel" to "Cancel",
        "backup_ok" to "Backup confirmed", "backup_warn" to "Backup not confirmed",
        "screens_note" to "Preview build: screenshots are allowed for design review only. Never photograph your recovery phrase."
    )
}

fun t(k: String) = I18n.t(k)
