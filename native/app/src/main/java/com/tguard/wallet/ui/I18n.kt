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
        "phase_note" to "نسخة المعاينة (Kotlin) - المرحلة 2: الأرصدة والاستلام والإرسال. السجل والمبادلة في المراحل القادمة.",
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
        "phase_note" to "Preview build (Kotlin) - phase 2: balances, receive and send. History and swap come next.",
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
