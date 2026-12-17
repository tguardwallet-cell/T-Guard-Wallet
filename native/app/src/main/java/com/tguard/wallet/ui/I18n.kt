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
        "phase_note" to "هذه نسخة المعاينة (Kotlin) - المرحلة 1: الإنشاء والاستيراد والحماية. الأرصدة والإرسال في المرحلة القادمة.",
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
        "phase_note" to "Preview build (Kotlin) - phase 1: create, import and protection. Balances and sending come next.",
        "settings" to "Settings", "bio_setting" to "Fingerprint unlock", "language" to "Language", "wipe" to "Remove wallets from this device",
        "wipe_confirm" to "Everything will be deleted from this device. Only your recovery phrase can restore your funds. Did you save it?", "wipe_yes" to "Yes, delete", "cancel" to "Cancel",
        "backup_ok" to "Backup confirmed", "backup_warn" to "Backup not confirmed",
        "screens_note" to "Preview build: screenshots are allowed for design review only. Never photograph your recovery phrase."
    )
}

fun t(k: String) = I18n.t(k)
