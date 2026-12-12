package com.tguard.wallet

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tguard.wallet.crypto.DerivedTronWallet
import com.tguard.wallet.crypto.TronWalletManager
import com.tguard.wallet.model.FeeConfig
import com.tguard.wallet.model.NetworkEnv
import com.tguard.wallet.model.WalletBalances
import com.tguard.wallet.model.WalletTransaction
import com.tguard.wallet.network.NileTronClient
import com.tguard.wallet.ui.theme.AmberPending
import com.tguard.wallet.ui.theme.CrimsonSoft
import com.tguard.wallet.ui.theme.DangerRuby
import com.tguard.wallet.ui.theme.DeepCrimsonRich
import com.tguard.wallet.ui.theme.EmeraldConfirm
import com.tguard.wallet.ui.theme.ObsidianBorder
import com.tguard.wallet.ui.theme.ObsidianCardElevated
import com.tguard.wallet.ui.theme.ObsidianSurface
import com.tguard.wallet.ui.theme.ObsidianVoid
import com.tguard.wallet.ui.theme.RoyalGold
import com.tguard.wallet.ui.theme.RoyalGoldBright
import com.tguard.wallet.ui.theme.TGuardTheme
import com.tguard.wallet.ui.theme.TextMutedAsh
import com.tguard.wallet.ui.theme.TextPrimaryIvory
import com.tguard.wallet.ui.theme.TextSecondaryChampagne
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.SecureRandom

private val TGuardBg = Color(0xFF070D14)
private val TGuardCard = Color(0xFF0E1722)
private val TGuardCardInner = Color(0xFF0A111A)
private val TGuardCardBorder = Color(0xFF1D2C3D)
private val TGuardEmerald = Color(0xFF12B981)
private val TGuardEmeraldDark = Color(0xFF0C352B)
private val TGuardGold = Color(0xFFF5A623)
private val TGuardGoldPill = Color(0xFF2B2112)

private enum class AppLanguage(val code: String, val nativeName: String) {
    AR("AR", "العربية"),
    EN("EN", "English"),
    DE("DE", "Deutsch"),
    RU("RU", "Русский")
}

private enum class MainTab {
    WALLET,
    HISTORY,
    SETTINGS
}

private enum class OverlayModal {
    NONE,
    LANGUAGE_MENU,
    WALLET_SWITCHER,
    IMPORT_KEY,
    SEND_DIALOG,
    CONFIRM_SEND,
    RECEIVE_QR,
    SWAP_DIALOG,
    PIN_SETUP
}

private data class ManagedWallet(
    val name: String,
    val wallet: DerivedTronWallet
)

private data class AppTexts(
    val connected: String,
    val offline: String,
    val welcomeTitle: String,
    val welcomeSubtitle: String,
    val createWalletBtn: String,
    val importWalletBtn: String,
    val totalUsdtTitle: String,
    val refresh: String,
    val trxFeeLabel: String,
    val send: String,
    val receive: String,
    val swap: String,
    val unifiedAddress: String,
    val copy: String,
    val tokensTitle: String,
    val manageTokens: String,
    val searchPlaceholder: String,
    val safeSearch: String,
    val recentOpsTitle: String,
    val viewAll: String,
    val noMatches: String,
    val tabWallet: String,
    val tabHistory: String,
    val tabSettings: String,
    val trxPriceLabel: String,
    val trxHoldingsValueLabel: String,
    val fullTxHistory: String,
    val exportCsv: String,
    val securityAndLang: String,
    val appLanguageLabel: String,
    val notificationsTitle: String,
    val notificationsSub: String,
    val testNotif: String,
    val pinLockTitle: String,
    val pinEnabledSub: String,
    val pinDisabledSub: String,
    val setChangePin: String,
    val disablePin: String,
    val backupSectionTitle: String,
    val backupSectionSub: String,
    val show: String,
    val hide: String,
    val copyPrivKeySave: String,
    val walletNetworkInfo: String,
    val supportedAssets: String,
    val relayServerState: String,
    val activeEncrypted: String,
    val privacyPolicy: String,
    val viewBtn: String,
    val appVersionLabel: String,
    val recipientHint: String,
    val amountHint: String,
    val reviewSendBtn: String,
    val confirmBroadcastTitle: String,
    val confirmBtn: String,
    val cancelBtn: String,
    val closeBtn: String,
    val setPinTitle: String,
    val setPinSub: String,
    val skipForNow: String,
    val chooseLanguageTitle: String,
    val walletsTitle: String,
    val addNewWallet: String,
    val importKeyTitle: String
)

private fun getTexts(lang: AppLanguage): AppTexts = when (lang) {
    AppLanguage.AR -> AppTexts(
        connected = "متصل",
        offline = "غير متصل",
        welcomeTitle = "مرحباً بك في T-Guard Wallet",
        welcomeSubtitle = "أنشئ محفظة جديدة بمفتاح آمن أو استورد محفظتك الحالية.",
        createWalletBtn = "+ إنشاء محفظة جديدة (secp256k1)",
        importWalletBtn = "استيراد (المفتاح الخاص 64 Hex)",
        totalUsdtTitle = "إجمالي رصيد USDT المتاح",
        refresh = "تحديث",
        trxFeeLabel = "رصيد ترون (TRX / الرسوم):",
        send = "إرسال",
        receive = "استلام",
        swap = "مبادلة",
        unifiedAddress = "عنوانك الموحد:",
        copy = "نسخ",
        tokensTitle = "الرموز المميزة",
        manageTokens = "+ إدارة العملات",
        searchPlaceholder = "ابحث في العملات الموثّقة أو الصق عقداً...",
        safeSearch = "بحث آمن",
        recentOpsTitle = "آخر العمليات (USDT و TRX)",
        viewAll = "عرض الكل",
        noMatches = "لا توجد نتائج موثّقة مطابقة.",
        tabWallet = "المحفظة",
        tabHistory = "السجل والأسعار",
        tabSettings = "الإعدادات",
        trxPriceLabel = "سعر عملة TRON (TRX)",
        trxHoldingsValueLabel = "قيمة رصيدك من TRX",
        fullTxHistory = "سجل المعاملات الكامل",
        exportCsv = "تصدير CSV",
        securityAndLang = "الأمان واللغة",
        appLanguageLabel = "لغة التطبيق",
        notificationsTitle = "إشعارات استلام الأموال",
        notificationsSub = "متصل بالشبكة ✓ (Nile Testnet)",
        testNotif = "تجربة الإشعار",
        pinLockTitle = "قفل الحماية (PIN & Auto-Lock)",
        pinEnabledSub = "مفعل (قفل تلقائي دقيقتين)",
        pinDisabledSub = "غير مفعل حالياً",
        setChangePin = "تعيين / تغيير",
        disablePin = "إيقاف",
        backupSectionTitle = "النسخ الاحتياطي والمفتاح",
        backupSectionSub = "احفظ المفتاح الخاص بأمان ولا تشاركه مع أي أحد",
        show = "إظهار",
        hide = "إخفاء",
        copyPrivKeySave = "نسخ المفتاح الخاص للحفظ",
        walletNetworkInfo = "معلومات المحفظة والشبكة",
        supportedAssets = "العملات المدعومة",
        relayServerState = "حالة الخادم الوسيط",
        activeEncrypted = "نشط ومشفر",
        privacyPolicy = "سياسة الخصوصية",
        viewBtn = "عرض",
        appVersionLabel = "إصدار التطبيق",
        recipientHint = "عنوان المستلم (T...)",
        amountHint = "المبلغ",
        reviewSendBtn = "مراجعة وتأكيد الإرسال",
        confirmBroadcastTitle = "تأكيد المعاملة قبل البث",
        confirmBtn = "تأكيد وبث الآن",
        cancelBtn = "إلغاء",
        closeBtn = "إغلاق",
        setPinTitle = "تعيين رمز حماية جديد (PIN)",
        setPinSub = "اختر 4 أرقام لحماية محفظتك",
        skipForNow = "تخطي حالياً",
        chooseLanguageTitle = "اختر لغة التطبيق",
        walletsTitle = "إدارة المحافظ المتعددة",
        addNewWallet = "+ توليد محفظة جديدة",
        importKeyTitle = "استيراد المفتاح الخاص"
    )

    AppLanguage.EN -> AppTexts(
        connected = "Connected",
        offline = "Offline",
        welcomeTitle = "Welcome to T-Guard Wallet",
        welcomeSubtitle = "Create a new secure wallet or import your existing private key.",
        createWalletBtn = "+ Create New Wallet (secp256k1)",
        importWalletBtn = "Import (64-Hex Private Key)",
        totalUsdtTitle = "Total Available USDT Balance",
        refresh = "Refresh",
        trxFeeLabel = "TRON Balance (TRX / Fees):",
        send = "Send",
        receive = "Receive",
        swap = "Swap",
        unifiedAddress = "Unified Address:",
        copy = "Copy",
        tokensTitle = "Featured Tokens",
        manageTokens = "+ Manage Tokens",
        searchPlaceholder = "Search verified assets or paste contract...",
        safeSearch = "Safe Search",
        recentOpsTitle = "Recent Activity (USDT & TRX)",
        viewAll = "View All",
        noMatches = "No verified matching transactions.",
        tabWallet = "Wallet",
        tabHistory = "History & Prices",
        tabSettings = "Settings",
        trxPriceLabel = "TRON (TRX) Price",
        trxHoldingsValueLabel = "Your TRX Holdings Value",
        fullTxHistory = "Full Transaction History",
        exportCsv = "Export CSV",
        securityAndLang = "Security & Language",
        appLanguageLabel = "App Language",
        notificationsTitle = "Incoming Transfer Alerts",
        notificationsSub = "Connected ✓ (Nile Testnet)",
        testNotif = "Test Alert",
        pinLockTitle = "Security Lock (PIN & Auto-Lock)",
        pinEnabledSub = "Enabled (2-min auto lock)",
        pinDisabledSub = "Currently disabled",
        setChangePin = "Set / Change",
        disablePin = "Disable",
        backupSectionTitle = "Backup & Private Key",
        backupSectionSub = "Store your private key safely and never share it",
        show = "Show",
        hide = "Hide",
        copyPrivKeySave = "Copy Private Key to Save",
        walletNetworkInfo = "Wallet & Network Info",
        supportedAssets = "Supported Assets",
        relayServerState = "Node Connection",
        activeEncrypted = "Active & Encrypted",
        privacyPolicy = "Privacy Policy",
        viewBtn = "View",
        appVersionLabel = "App Version",
        recipientHint = "Recipient Address (T...)",
        amountHint = "Amount",
        reviewSendBtn = "Review & Confirm Send",
        confirmBroadcastTitle = "Confirm Transaction Before Broadcast",
        confirmBtn = "Confirm & Broadcast",
        cancelBtn = "Cancel",
        closeBtn = "Close",
        setPinTitle = "Set New Security PIN",
        setPinSub = "Choose 4 digits to protect your wallet",
        skipForNow = "Skip for now",
        chooseLanguageTitle = "Select App Language",
        walletsTitle = "Multi-Wallet Manager",
        addNewWallet = "+ Generate New Wallet",
        importKeyTitle = "Import Private Key"
    )

    AppLanguage.DE -> AppTexts(
        connected = "Verbunden",
        offline = "Getrennt",
        welcomeTitle = "Willkommen bei T-Guard Wallet",
        welcomeSubtitle = "Erstellen Sie eine neue Wallet oder importieren Sie Ihren Schlüssel.",
        createWalletBtn = "+ Neue Wallet erstellen (secp256k1)",
        importWalletBtn = "Importieren (64-Hex Schlüssel)",
        totalUsdtTitle = "Verfügbares USDT-Guthaben",
        refresh = "Aktualisieren",
        trxFeeLabel = "TRON-Guthaben (TRX / Gebühren):",
        send = "Senden",
        receive = "Empfangen",
        swap = "Tauschen",
        unifiedAddress = "Ihre Adresse:",
        copy = "Kopieren",
        tokensTitle = "Token-Übersicht",
        manageTokens = "+ Token verwalten",
        searchPlaceholder = "Verifizierte Token suchen...",
        safeSearch = "Sichere Suche",
        recentOpsTitle = "Letzte Aktivitäten (USDT & TRX)",
        viewAll = "Alle anzeigen",
        noMatches = "Keine passenden Transaktionen gefunden.",
        tabWallet = "Wallet",
        tabHistory = "Verlauf & Kurse",
        tabSettings = "Einstellungen",
        trxPriceLabel = "TRON (TRX) Kurs",
        trxHoldingsValueLabel = "Wert Ihres TRX-Guthabens",
        fullTxHistory = "Vollständiger Verlauf",
        exportCsv = "CSV exportieren",
        securityAndLang = "Sicherheit & Sprache",
        appLanguageLabel = "App-Sprache",
        notificationsTitle = "Empfangsbenachrichtigungen",
        notificationsSub = "Verbunden ✓ (Nile Testnet)",
        testNotif = "Test-Hinweis",
        pinLockTitle = "Sicherheitssperre (PIN & Auto-Lock)",
        pinEnabledSub = "Aktiviert (2 Min. Auto-Sperre)",
        pinDisabledSub = "Deaktiviert",
        setChangePin = "Festlegen / Ändern",
        disablePin = "Deaktivieren",
        backupSectionTitle = "Backup & Privater Schlüssel",
        backupSectionSub = "Bewahren Sie Ihren Schlüssel sicher auf",
        show = "Zeigen",
        hide = "Verbergen",
        copyPrivKeySave = "Privaten Schlüssel kopieren",
        walletNetworkInfo = "Wallet- & Netzwerkinfos",
        supportedAssets = "Unterstützte Assets",
        relayServerState = "Serverstatus",
        activeEncrypted = "Aktiv & verschlüsselt",
        privacyPolicy = "Datenschutz",
        viewBtn = "Anzeigen",
        appVersionLabel = "App-Version",
        recipientHint = "Empfängeradresse (T...)",
        amountHint = "Betrag",
        reviewSendBtn = "Prüfen & Senden",
        confirmBroadcastTitle = "Transaktion bestätigen",
        confirmBtn = "Bestätigen & Senden",
        cancelBtn = "Abbrechen",
        closeBtn = "Schließen",
        setPinTitle = "Neue Sicherheits-PIN festlegen",
        setPinSub = "Wählen Sie 4 Ziffern für Ihre Wallet",
        skipForNow = "Vorerst überspringen",
        chooseLanguageTitle = "Sprache auswählen",
        walletsTitle = "Multi-Wallet-Verwaltung",
        addNewWallet = "+ Neue Wallet generieren",
        importKeyTitle = "Privaten Schlüssel importieren"
    )

    AppLanguage.RU -> AppTexts(
        connected = "Подключено",
        offline = "Не в сети",
        welcomeTitle = "Добро пожаловать в T-Guard Wallet",
        welcomeSubtitle = "Создайте новый кошелёк или импортируйте приватный ключ.",
        createWalletBtn = "+ Создать кошелёк (secp256k1)",
        importWalletBtn = "Импорт (приватный ключ 64 Hex)",
        totalUsdtTitle = "Доступный баланс USDT",
        refresh = "Обновить",
        trxFeeLabel = "Баланс TRON (TRX / Комиссии):",
        send = "Отправить",
        receive = "Получить",
        swap = "Обмен",
        unifiedAddress = "Ваш адрес:",
        copy = "Копировать",
        tokensTitle = "Токены",
        manageTokens = "+ Управление",
        searchPlaceholder = "Поиск токенов или контракта...",
        safeSearch = "Безопасный поиск",
        recentOpsTitle = "Последние операции (USDT и TRX)",
        viewAll = "Показать все",
        noMatches = "Подтверждённых транзакций пока нет.",
        tabWallet = "Кошелёк",
        tabHistory = "История и курсы",
        tabSettings = "Настройки",
        trxPriceLabel = "Курс TRON (TRX)",
        trxHoldingsValueLabel = "Стоимость вашего TRX",
        fullTxHistory = "Полная история транзакций",
        exportCsv = "Экспорт CSV",
        securityAndLang = "Безопасность и язык",
        appLanguageLabel = "Язык приложения",
        notificationsTitle = "Уведомления о переводах",
        notificationsSub = "Подключено ✓ (Nile Testnet)",
        testNotif = "Тест уведомления",
        pinLockTitle = "Защита (PIN и автоблокировка)",
        pinEnabledSub = "Включено (автоблокировка 2 мин.)",
        pinDisabledSub = "Отключено",
        setChangePin = "Задать / Изменить",
        disablePin = "Отключить",
        backupSectionTitle = "Резервная копия и ключ",
        backupSectionSub = "Храните приватный ключ в безопасном месте",
        show = "Показать",
        hide = "Скрыть",
        copyPrivKeySave = "Скопировать приватный ключ",
        walletNetworkInfo = "Информация о сети",
        supportedAssets = "Поддерживаемые активы",
        relayServerState = "Статус узла",
        activeEncrypted = "Активен и зашифрован",
        privacyPolicy = "Политика конфиденциальности",
        viewBtn = "Открыть",
        appVersionLabel = "Версия приложения",
        recipientHint = "Адрес получателя (T...)",
        amountHint = "Сумма",
        reviewSendBtn = "Проверить и отправить",
        confirmBroadcastTitle = "Подтверждение транзакции",
        confirmBtn = "Подтвердить и отправить",
        cancelBtn = "Отмена",
        closeBtn = "Закрыть",
        setPinTitle = "Новый PIN-код защиты",
        setPinSub = "Выберите 4 цифры для защиты кошелька",
        skipForNow = "Пропустить",
        chooseLanguageTitle = "Выберите язык",
        walletsTitle = "Управление кошельками",
        addNewWallet = "+ Создать новый кошелёк",
        importKeyTitle = "Импорт приватного ключа"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TGuardTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = TGuardBg
                ) {
                    TGuardExactApp()
                }
            }
        }
    }
}

@Composable
private fun TGuardLogoBadge(sizeDp: Int = 42) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF19C38B), Color(0xFF0E8F64))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Ŧ",
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (sizeDp / 2).sp
        )
    }
}

@Composable
private fun TGuardExactApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tronClient = remember { NileTronClient(NetworkEnv.NILE_TESTNET) }
    val rng = remember { SecureRandom() }

    var language by remember { mutableStateOf(AppLanguage.AR) }
    val texts = remember(language) { getTexts(language) }
    val layoutDirection = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    val wallets = remember { mutableStateListOf<ManagedWallet>() }
    var activeWalletIndex by remember { mutableIntStateOf(-1) }
    val activeWallet: DerivedTronWallet? = wallets.getOrNull(activeWalletIndex)?.wallet

    var currentTab by remember { mutableStateOf(MainTab.WALLET) }
    var overlay by remember { mutableStateOf(OverlayModal.NONE) }

    var balances by remember { mutableStateOf(WalletBalances()) }
    var transactions by remember { mutableStateOf<List<WalletTransaction>>(emptyList()) }
    var isConnected by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var bannerMessage by remember { mutableStateOf<String?>(null) }

    var hideBalances by remember { mutableStateOf(false) }
    var revealPrivateKey by remember { mutableStateOf(false) }
    var savedPin by remember { mutableStateOf<String?>(null) }
    var pinInputBuffer by remember { mutableStateOf("") }

    var searchContractQuery by remember { mutableStateOf("") }
    var importKeyField by remember { mutableStateOf("") }

    var selectedAsset by remember { mutableStateOf("USDT") } // "USDT" or "TRX"
    var recipientAddress by remember { mutableStateOf("") }
    var sendAmountText by remember { mutableStateOf("") }
    var pendingAmount by remember { mutableStateOf<BigDecimal?>(null) }

    val trxUsdPrice = remember { BigDecimal("0.2728") }

    // حماية زر الرجوع: يغلق أي قائمة أو نافذة منبثقة أولاً دون إخراجك من المحفظة
    BackHandler(enabled = overlay != OverlayModal.NONE || currentTab != MainTab.WALLET) {
        if (overlay != OverlayModal.NONE) {
            if (overlay == OverlayModal.CONFIRM_SEND) pendingAmount = null
            if (overlay == OverlayModal.PIN_SETUP) pinInputBuffer = ""
            overlay = OverlayModal.NONE
        } else if (currentTab != MainTab.WALLET) {
            currentTab = MainTab.WALLET
        }
    }

    fun copyText(label: String, value: String, toastMsg: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, value))
        bannerMessage = toastMsg
    }

    fun refreshWallet(address: String, prefixNotice: String? = null) {
        scope.launch {
            isBusy = true
            val balRes = tronClient.fetchBalances(address)
            val txRes = tronClient.fetchRecentTransactions(address)
            balRes.onSuccess {
                balances = it
                isConnected = true
            }.onFailure {
                isConnected = false
            }
            txRes.onSuccess {
                transactions = it
            }
            if (prefixNotice != null) {
                bannerMessage = prefixNotice
            }
            isBusy = false
        }
    }

    fun registerAndActivateWallet(derived: DerivedTronWallet, promptPin: Boolean = false) {
        val existingIdx = wallets.indexOfFirst {
            it.wallet.tronAddress.equals(derived.tronAddress, ignoreCase = true)
        }
        if (existingIdx >= 0) {
            activeWalletIndex = existingIdx
        } else {
            val number = wallets.size + 1
            wallets.add(ManagedWallet(name = "T-Guard Wallet #$number", wallet = derived))
            activeWalletIndex = wallets.lastIndex
        }
        revealPrivateKey = false
        refreshWallet(derived.tronAddress)
        if (promptPin && savedPin == null) {
            pinInputBuffer = ""
            overlay = OverlayModal.PIN_SETUP
        }
    }

    fun broadcastTransfer(wallet: DerivedTronWallet, amount: BigDecimal) {
        scope.launch {
            isBusy = true
            overlay = OverlayModal.NONE
            pendingAmount = null
            val result = if (selectedAsset == "TRX") {
                tronClient.sendTrx(
                    privateKeyHex = wallet.privateKeyHex,
                    toAddressBase58 = recipientAddress,
                    amountTrx = amount
                )
            } else {
                tronClient.sendUsdt(
                    privateKeyHex = wallet.privateKeyHex,
                    toAddressBase58 = recipientAddress,
                    amountUsdt = amount
                )
            }
            isBusy = false
            result.onSuccess { br ->
                sendAmountText = ""
                refreshWallet(
                    address = wallet.tronAddress,
                    prefixNotice = "${br.message} • ${br.txId.take(12)}..."
                )
            }.onFailure { err ->
                bannerMessage = err.localizedMessage ?: "Transfer failed"
            }
        }
    }

    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimaryIvory,
        unfocusedTextColor = TextPrimaryIvory,
        focusedContainerColor = TGuardCardInner,
        unfocusedContainerColor = TGuardCardInner,
        focusedBorderColor = TGuardEmerald,
        unfocusedBorderColor = TGuardCardBorder,
        focusedLabelColor = TGuardEmerald,
        unfocusedLabelColor = TextSecondaryChampagne,
        cursorColor = TGuardEmerald
    )

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            containerColor = TGuardBg,
            topBar = {
                // الترويسة العلوية المطابقة تماماً لصور مشروعك السابق
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TGuardBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // جهة الهوية واختيار المحفظة
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (wallets.isNotEmpty()) {
                                    overlay = OverlayModal.WALLET_SWITCHER
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TGuardLogoBadge(sizeDp = 42)
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "T-Guard Wallet",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "▼",
                                    color = TGuardGold,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isConnected) TGuardEmerald else TextMutedAsh)
                                )
                                Text(
                                    text = "USDT & TRX • Nile",
                                    color = TGuardEmerald,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // جهة زر اللغة وحالة الاتصال
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // زر اللغة (AR ≡)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(TGuardCard)
                                .border(1.dp, TGuardGold.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .clickable { overlay = OverlayModal.LANGUAGE_MENU }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(TGuardEmeraldDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "≡",
                                    color = TGuardEmerald,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = language.code,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        // شارة متصل / غير متصل
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isConnected) TGuardEmeraldDark else Color(0xFF281218)
                                )
                                .border(
                                    1.dp,
                                    if (isConnected) TGuardEmerald.copy(alpha = 0.45f) else CrimsonSoft.copy(alpha = 0.45f),
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isConnected) texts.connected else texts.offline,
                                color = if (isConnected) TGuardEmerald else CrimsonSoft,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            bottomBar = {
                // شريط التنقل السفلي الثابت المطابق لصور مشروعك السابق
                if (activeWallet != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(TGuardCard)
                            .border(1.dp, TGuardCardBorder, RoundedCornerShape(24.dp))
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val navItems = listOf(
                            Triple(MainTab.WALLET, "▣", texts.tabWallet),
                            Triple(MainTab.HISTORY, "☰", texts.tabHistory),
                            Triple(MainTab.SETTINGS, "⚙", texts.tabSettings)
                        )
                        navItems.forEach { (tab, glyph, label) ->
                            val selected = currentTab == tab
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (selected) TGuardEmeraldDark else Color.Transparent)
                                    .clickable { currentTab = tab }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = glyph,
                                    color = if (selected) TGuardEmerald else TextSecondaryChampagne,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = label,
                                    color = if (selected) TGuardEmerald else TextSecondaryChampagne,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                bannerMessage?.let { msg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(TGuardCard)
                            .border(1.dp, TGuardGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            color = RoyalGoldBright,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(onClick = { bannerMessage = null }) {
                            Text("✕", color = TextSecondaryChampagne)
                        }
                    }
                }

                // 1. شاشة الترحيب قبل إنشاء أو استيراد أي محفظة (مطابقة للصورة 106973)
                if (activeWallet == null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(TGuardCard)
                            .border(1.dp, TGuardCardBorder, RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        TGuardLogoBadge(sizeDp = 64)
                        Text(
                            text = texts.welcomeTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = texts.welcomeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondaryChampagne,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                runCatching {
                                    val randomBytes = ByteArray(32).also { rng.nextBytes(it) }
                                    val hexKey = randomBytes.joinToString("") { "%02x".format(it) }
                                    val derived = TronWalletManager.fromPrivateKeyHex(hexKey)
                                    registerAndActivateWallet(derived, promptPin = true)
                                }.onFailure { err ->
                                    bannerMessage = err.localizedMessage ?: "Error"
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TGuardEmerald,
                                contentColor = Color.White
                            )
                        ) {
                            Text(texts.createWalletBtn, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                importKeyField = ""
                                overlay = OverlayModal.IMPORT_KEY
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, TGuardCardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF15202E),
                                contentColor = Color.White
                            )
                        ) {
                            Text(texts.importWalletBtn, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    when (currentTab) {
                        // 2. تبويب المحفظة الرئيسي (مطابق للصور 106975 و 106976)
                        MainTab.WALLET -> {
                            // بطاقة الرصيد الرئيسية المتدرجة
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                Color(0xFF102A24),
                                                TGuardCard,
                                                Color(0xFF1B1914)
                                            )
                                        )
                                    )
                                    .border(1.dp, TGuardEmerald.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = texts.totalUsdtTitle,
                                            color = TextSecondaryChampagne,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(TGuardGoldPill)
                                                .border(1.dp, TGuardGold.copy(alpha = 0.6f), CircleShape)
                                                .clickable { hideBalances = !hideBalances },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (hideBalances) "◉" else "◎",
                                                color = TGuardGold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(TGuardEmeraldDark)
                                            .clickable(enabled = !isBusy) {
                                                refreshWallet(activeWallet.tronAddress)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "↻ ${texts.refresh}",
                                            color = TGuardEmerald,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // رقم الرصيد الكبير
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (hideBalances) "••••" else balances.usdtAmount.setScale(2, RoundingMode.HALF_UP).toPlainString(),
                                        color = Color.White,
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "USDT",
                                        color = TGuardEmerald,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                }

                                // سطر رصيد TRX + زر إرسال السريع
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(TGuardGold)
                                        )
                                        Text(
                                            text = texts.trxFeeLabel,
                                            color = TextSecondaryChampagne,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (hideBalances) "•••• TRX" else "${balances.trxAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()} TRX",
                                            color = TGuardGold,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(TGuardGoldPill)
                                                .border(1.dp, TGuardGold.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                                .clickable {
                                                    selectedAsset = "TRX"
                                                    overlay = OverlayModal.SEND_DIALOG
                                                }
                                                .padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = texts.send,
                                                color = TGuardGold,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // بطاقتا Bandwidth و Energy
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(TGuardCardInner)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Bandwidth", color = TextSecondaryChampagne, style = MaterialTheme.typography.labelSmall)
                                            Text("${balances.bandwidthAvailable} / 600", color = TGuardEmerald, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (balances.bandwidthAvailable.coerceIn(0L, 600L) / 600f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape),
                                            color = TGuardEmerald,
                                            trackColor = TGuardCardBorder
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(TGuardCardInner)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Energy", color = TextSecondaryChampagne, style = MaterialTheme.typography.labelSmall)
                                            Text("${balances.energyAvailable} / 0", color = TGuardGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        LinearProgressIndicator(
                                            progress = { if (balances.energyAvailable > 0) 1f else 0f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(CircleShape),
                                            color = TGuardGold,
                                            trackColor = TGuardCardBorder
                                        )
                                    }
                                }

                                // شريط العنوان الموحد + زر نسخ
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(TGuardCardInner)
                                        .border(1.dp, TGuardCardBorder, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = texts.unifiedAddress,
                                        color = TextSecondaryChampagne,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = "${activeWallet.tronAddress.take(8)}...${activeWallet.tronAddress.takeLast(6)}",
                                        color = Color.White,
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(TGuardEmeraldDark)
                                            .clickable {
                                                copyText("TRON Address", activeWallet.tronAddress, activeWallet.tronAddress)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = texts.copy,
                                            color = TGuardEmerald,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // صف الأزرار الثلاثة: إرسال / استلام / مبادلة
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(TGuardEmerald)
                                        .clickable {
                                            selectedAsset = "USDT"
                                            overlay = OverlayModal.SEND_DIALOG
                                        }
                                        .padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("➤", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(texts.send, color = Color.White, fontWeight = FontWeight.Bold)
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(TGuardCard)
                                        .border(1.dp, TGuardCardBorder, RoundedCornerShape(16.dp))
                                        .clickable { overlay = OverlayModal.RECEIVE_QR }
                                        .padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("↓", color = TGuardGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(texts.receive, color = Color.White, fontWeight = FontWeight.Bold)
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(TGuardCard)
                                        .border(1.dp, TGuardCardBorder, RoundedCornerShape(16.dp))
                                        .clickable { overlay = OverlayModal.SWAP_DIALOG }
                                        .padding(vertical = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("⇄", color = TGuardGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(texts.swap, color = TGuardGold, fontWeight = FontWeight.Bold)
                                }
                            }

                            // قسم الرموز المميزة
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = texts.tokensTitle,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(TGuardGoldPill)
                                        .border(1.dp, TGuardGold.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                        .clickable { overlay = OverlayModal.SWAP_DIALOG }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = texts.manageTokens,
                                        color = TGuardGold,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // شريط البحث في العملات
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(TGuardCard)
                                    .border(1.dp, TGuardCardBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("⌕", color = TGuardGold, fontSize = 18.sp)
                                OutlinedTextField(
                                    value = searchContractQuery,
                                    onValueChange = { searchContractQuery = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    colors = inputColors,
                                    placeholder = {
                                        Text(
                                            text = texts.searchPlaceholder,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(TGuardEmeraldDark)
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = texts.safeSearch,
                                        color = TGuardEmerald,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // بطاقة عملة Tether (USDT)
                            val showUsdt = searchContractQuery.isBlank() ||
                                "usdt".contains(searchContractQuery.trim(), ignoreCase = true) ||
                                "tether".contains(searchContractQuery.trim(), ignoreCase = true)
                            if (showUsdt) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(TGuardCard)
                                        .border(1.dp, TGuardCardBorder, RoundedCornerShape(16.dp))
                                        .clickable {
                                            selectedAsset = "USDT"
                                            overlay = OverlayModal.SEND_DIALOG
                                        }
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        TGuardLogoBadge(sizeDp = 40)
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text("Tether", color = Color.White, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = "✓ TRC20",
                                                    color = TGuardEmerald,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(TGuardEmeraldDark)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = if (hideBalances) "•••• USDT • $1.00" else "${balances.usdtAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()} USDT • $1.00",
                                                color = TextSecondaryChampagne,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (hideBalances) "••••" else "$${balances.usdtAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text("0.00%", color = TGuardEmerald, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            // بطاقة عملة TRON (TRX)
                            val showTrx = searchContractQuery.isBlank() ||
                                "trx".contains(searchContractQuery.trim(), ignoreCase = true) ||
                                "tron".contains(searchContractQuery.trim(), ignoreCase = true)
                            if (showTrx) {
                                val trxDollarVal = balances.trxAmount.multiply(trxUsdPrice).setScale(2, RoundingMode.HALF_UP)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(TGuardCard)
                                        .border(1.dp, TGuardCardBorder, RoundedCornerShape(16.dp))
                                        .clickable {
                                            selectedAsset = "TRX"
                                            overlay = OverlayModal.SEND_DIALOG
                                        }
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFD9383A)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("▽", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                        }
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text("TRON", color = Color.White, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = "✓ TRX",
                                                    color = TGuardGold,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(TGuardGoldPill)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = if (hideBalances) "•••• TRX • $0.2728" else "${balances.trxAmount.setScale(2, RoundingMode.HALF_UP).toPlainString()} TRX • $0.2728",
                                                color = TextSecondaryChampagne,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (hideBalances) "••••" else "$$trxDollarVal",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text("+1.56%", color = TGuardEmerald, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            // قسم آخر العمليات
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = texts.recentOpsTitle,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { currentTab = MainTab.HISTORY }) {
                                    Text(texts.viewAll, color = TGuardGold, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (transactions.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(TGuardCard)
                                        .border(1.dp, TGuardCardBorder, RoundedCornerShape(16.dp))
                                        .padding(22.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(texts.noMatches, color = TextMutedAsh)
                                }
                            } else {
                                transactions.take(3).forEach { tx ->
                                    TransactionRowCard(tx = tx, hideBalances = hideBalances)
                                }
                            }
                        }

                        // 3. تبويب السجل والأسعار (مطابق للصورة 106977)
                        MainTab.HISTORY -> {
                            val trxDollarVal = balances.trxAmount.multiply(trxUsdPrice).setScale(2, RoundingMode.HALF_UP)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(TGuardCard)
                                    .border(1.dp, TGuardCardBorder, RoundedCornerShape(20.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(texts.trxPriceLabel, color = TextSecondaryChampagne, style = MaterialTheme.typography.bodySmall)
                                        Text("$0.2728", color = TGuardGold, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(texts.trxHoldingsValueLabel, color = TextSecondaryChampagne, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = if (hideBalances) "••••" else "$$trxDollarVal",
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        Triple("24h High", "$0.2728", TGuardEmerald),
                                        Triple("24h Low", "$0.2675", DangerRuby),
                                        Triple("24h Vol", "$23.7M", TGuardGold)
                                    ).forEach { (title, value, accent) ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(TGuardCardInner)
                                                .padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(title, color = TextMutedAsh, style = MaterialTheme.typography.labelSmall)
                                            Text(value, color = accent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = texts.fullTxHistory,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(TGuardGoldPill)
                                            .clickable {
                                                val csv = buildString {
                                                    appendLine("asset,amount,status,counterparty")
                                                    transactions.forEach {
                                                        appendLine("${it.assetSymbol},${it.amount.toPlainString()},${it.status.name},${it.counterPartyAddress}")
                                                    }
                                                }
                                                copyText("TGuard CSV", csv, "CSV copied")
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(texts.exportCsv, color = TGuardGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(onClick = { refreshWallet(activeWallet.tronAddress) }) {
                                        Text(texts.refresh, color = TGuardEmerald, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (transactions.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(TGuardCard)
                                        .border(1.dp, TGuardCardBorder, RoundedCornerShape(16.dp))
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(texts.noMatches, color = TextMutedAsh)
                                }
                            } else {
                                transactions.forEach { tx ->
                                    TransactionRowCard(tx = tx, hideBalances = hideBalances)
                                }
                            }
                        }

                        // 4. تبويب الإعدادات (مطابق للصور 106978، 106979، 106980)
                        MainTab.SETTINGS -> {
                            // بطاقة الأمان واللغة
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(TGuardCard)
                                    .border(1.dp, TGuardCardBorder, RoundedCornerShape(20.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = texts.securityAndLang,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(texts.appLanguageLabel, color = Color.White)
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(TGuardCardInner)
                                            .border(1.dp, TGuardGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                            .clickable { overlay = OverlayModal.LANGUAGE_MENU }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(language.nativeName, color = TGuardGold, fontWeight = FontWeight.Bold)
                                        Text("▼", color = TGuardGold, fontSize = 11.sp)
                                    }
                                }

                                HorizontalDivider(color = TGuardCardBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(texts.notificationsTitle, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text(texts.notificationsSub, color = TGuardEmerald, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(TGuardEmeraldDark)
                                            .clickable { bannerMessage = texts.notificationsSub }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(texts.testNotif, color = TGuardEmerald, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }

                                HorizontalDivider(color = TGuardCardBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(texts.pinLockTitle, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (savedPin != null) texts.pinEnabledSub else texts.pinDisabledSub,
                                            color = if (savedPin != null) TGuardEmerald else TextMutedAsh,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(TGuardGoldPill)
                                                .clickable {
                                                    pinInputBuffer = ""
                                                    overlay = OverlayModal.PIN_SETUP
                                                }
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Text(texts.setChangePin, color = TGuardGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        if (savedPin != null) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF2B1218))
                                                    .clickable { savedPin = null }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                            ) {
                                                Text(texts.disablePin, color = CrimsonSoft, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            // بطاقة النسخ الاحتياطي والمفتاح الخاص
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(TGuardCard)
                                    .border(1.dp, TGuardCardBorder, RoundedCornerShape(20.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = texts.backupSectionTitle,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = texts.backupSectionSub,
                                    color = TextSecondaryChampagne,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(TGuardCardInner)
                                        .border(1.dp, TGuardCardBorder, RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Private Key (secp256k1):", color = Color.White, style = MaterialTheme.typography.bodySmall)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(TGuardGoldPill)
                                                .clickable { revealPrivateKey = !revealPrivateKey }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (revealPrivateKey) texts.hide else texts.show,
                                                color = TGuardGold,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (revealPrivateKey) {
                                            activeWallet.privateKeyHex
                                        } else {
                                            "•••• •••• •••• •••• •••• •••• •••• ••••"
                                        },
                                        color = if (revealPrivateKey) TGuardGold else TextMutedAsh,
                                        fontFamily = FontFamily.Monospace,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Button(
                                    onClick = {
                                        copyText("Private Key", activeWallet.privateKeyHex, texts.copyPrivKeySave)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = TGuardGold,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Text(texts.copyPrivKeySave, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            // بطاقة معلومات المحفظة والشبكة
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(TGuardCard)
                                    .border(1.dp, TGuardCardBorder, RoundedCornerShape(20.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = texts.walletNetworkInfo,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(texts.supportedAssets, color = TextSecondaryChampagne)
                                    Text("USDT, TRX & Verified TRC20", color = TGuardEmerald, fontWeight = FontWeight.SemiBold)
                                }
                                HorizontalDivider(color = TGuardCardBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(texts.relayServerState, color = TextSecondaryChampagne)
                                    Text(texts.activeEncrypted, color = TGuardEmerald, fontWeight = FontWeight.SemiBold)
                                }
                                HorizontalDivider(color = TGuardCardBorder)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(texts.appVersionLabel, color = TextSecondaryChampagne)
                                    Text("T-Guard v1.2.1 Push", color = TextMutedAsh, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }
        }

        // النوافذ المنبثقة (كلها تُغلق بزر الرجوع دون الخروج من المحفظة)
        when (overlay) {
            OverlayModal.LANGUAGE_MENU -> {
                AlertDialog(
                    onDismissRequest = { overlay = OverlayModal.NONE },
                    containerColor = TGuardCard,
                    titleContentColor = Color.White,
                    title = { Text(texts.chooseLanguageTitle, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { item ->
                                val isSelected = language == item
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) TGuardEmeraldDark else TGuardCardInner)
                                        .border(
                                            1.dp,
                                            if (isSelected) TGuardEmerald else TGuardCardBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            language = item
                                            overlay = OverlayModal.NONE
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${item.code} • ${item.nativeName}", color = Color.White, fontWeight = FontWeight.Bold)
                                    if (isSelected) Text("✓", color = TGuardEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { overlay = OverlayModal.NONE }) {
                            Text(texts.closeBtn, color = TGuardGold)
                        }
                    }
                )
            }

            OverlayModal.WALLET_SWITCHER -> {
                AlertDialog(
                    onDismissRequest = { overlay = OverlayModal.NONE },
                    containerColor = TGuardCard,
                    titleContentColor = Color.White,
                    title = { Text(texts.walletsTitle, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            wallets.forEachIndexed { index, entry ->
                                val selected = index == activeWalletIndex
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) TGuardEmeraldDark else TGuardCardInner)
                                        .border(
                                            1.dp,
                                            if (selected) TGuardEmerald else TGuardCardBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            activeWalletIndex = index
                                            revealPrivateKey = false
                                            refreshWallet(entry.wallet.tronAddress)
                                            overlay = OverlayModal.NONE
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(entry.name, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${entry.wallet.tronAddress.take(10)}...${entry.wallet.tronAddress.takeLast(6)}",
                                            color = TextSecondaryChampagne,
                                            fontFamily = FontFamily.Monospace,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    if (selected) Text("✓", color = TGuardEmerald, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            Button(
                                onClick = {
                                    runCatching {
                                        val randomBytes = ByteArray(32).also { rng.nextBytes(it) }
                                        val hexKey = randomBytes.joinToString("") { "%02x".format(it) }
                                        val derived = TronWalletManager.fromPrivateKeyHex(hexKey)
                                        registerAndActivateWallet(derived)
                                        overlay = OverlayModal.NONE
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = TGuardEmerald)
                            ) {
                                Text(texts.addNewWallet, color = Color.White, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    importKeyField = ""
                                    overlay = OverlayModal.IMPORT_KEY
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(texts.importWalletBtn, color = TGuardGold)
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { overlay = OverlayModal.NONE }) {
                            Text(texts.closeBtn, color = TextSecondaryChampagne)
                        }
                    }
                )
            }

            OverlayModal.IMPORT_KEY -> {
                AlertDialog(
                    onDismissRequest = { overlay = OverlayModal.NONE },
                    containerColor = TGuardCard,
                    titleContentColor = Color.White,
                    title = { Text(texts.importKeyTitle, fontWeight = FontWeight.Bold) },
                    text = {
                        OutlinedTextField(
                            value = importKeyField,
                            onValueChange = { importKeyField = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = inputColors,
                            label = { Text("Private Key (64 Hex)") }
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                runCatching {
                                    val derived = TronWalletManager.fromPrivateKeyHex(importKeyField)
                                    registerAndActivateWallet(derived)
                                    overlay = OverlayModal.NONE
                                }.onFailure { err ->
                                    bannerMessage = err.localizedMessage ?: "Invalid key"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TGuardEmerald)
                        ) {
                            Text(texts.confirmBtn, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { overlay = OverlayModal.NONE }) {
                            Text(texts.cancelBtn, color = TextSecondaryChampagne)
                        }
                    }
                )
            }

            OverlayModal.SEND_DIALOG, OverlayModal.SWAP_DIALOG -> {
                val walletSnapshot = activeWallet
                AlertDialog(
                    onDismissRequest = { overlay = OverlayModal.NONE },
                    containerColor = TGuardCard,
                    titleContentColor = Color.White,
                    title = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (overlay == OverlayModal.SWAP_DIALOG) texts.swap else texts.send,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = { selectedAsset = if (selectedAsset == "USDT") "TRX" else "USDT" }
                            ) {
                                Text("⇄ $selectedAsset", color = TGuardGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("USDT", "TRX").forEach { asset ->
                                    val active = selectedAsset == asset
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) TGuardEmeraldDark else TGuardCardInner)
                                            .border(
                                                1.dp,
                                                if (active) TGuardEmerald else TGuardCardBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedAsset = asset }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = asset,
                                            color = if (active) TGuardEmerald else Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = recipientAddress,
                                onValueChange = { recipientAddress = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                colors = inputColors,
                                label = { Text(texts.recipientHint) }
                            )

                            OutlinedTextField(
                                value = sendAmountText,
                                onValueChange = { sendAmountText = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                colors = inputColors,
                                label = { Text("${texts.amountHint} ($selectedAsset)") }
                            )

                            if (selectedAsset == "USDT") {
                                val parsed = sendAmountText.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
                                val fee = FeeConfig.calculateUsdtFeeUsd(parsed)
                                Text(
                                    text = "Fee: ${fee.toPlainString()} USDT → ${FeeConfig.FIXED_FEE_RECIPIENT_TRON.take(10)}...",
                                    color = TGuardGold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val w = walletSnapshot ?: return@Button
                                val cleanTo = recipientAddress.trim()
                                val amt = sendAmountText.trim().toBigDecimalOrNull()
                                if (!TronWalletManager.isValidTronAddress(cleanTo)) {
                                    bannerMessage = "Invalid TRON address"
                                    return@Button
                                }
                                if (w.tronAddress.equals(cleanTo, ignoreCase = true)) {
                                    bannerMessage = "Recipient equals sender"
                                    return@Button
                                }
                                if (amt == null || amt <= BigDecimal.ZERO) {
                                    bannerMessage = "Amount must be > 0"
                                    return@Button
                                }
                                pendingAmount = amt
                                overlay = OverlayModal.CONFIRM_SEND
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TGuardEmerald)
                        ) {
                            Text(texts.reviewSendBtn, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { overlay = OverlayModal.NONE }) {
                            Text(texts.cancelBtn, color = TextSecondaryChampagne)
                        }
                    }
                )
            }

            OverlayModal.CONFIRM_SEND -> {
                val w = activeWallet
                val amt = pendingAmount
                AlertDialog(
                    onDismissRequest = {
                        pendingAmount = null
                        overlay = OverlayModal.NONE
                    },
                    containerColor = TGuardCard,
                    titleContentColor = TGuardGold,
                    textContentColor = Color.White,
                    title = { Text(texts.confirmBroadcastTitle, fontWeight = FontWeight.Bold) },
                    text = {
                        if (w != null && amt != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Asset: $selectedAsset", fontWeight = FontWeight.Bold)
                                Text("Amount: ${amt.toPlainString()} $selectedAsset", color = TGuardEmerald, fontWeight = FontWeight.ExtraBold)
                                Text("To: ${recipientAddress.trim()}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                if (selectedAsset == "USDT") {
                                    val fee = FeeConfig.calculateUsdtFeeUsd(amt)
                                    Text("Platform Fee: ${fee.toPlainString()} USDT", color = TGuardGold)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (w != null && amt != null) broadcastTransfer(w, amt)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TGuardEmerald)
                        ) {
                            Text(texts.confirmBtn, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                pendingAmount = null
                                overlay = OverlayModal.NONE
                            }
                        ) {
                            Text(texts.cancelBtn, color = TextSecondaryChampagne)
                        }
                    }
                )
            }

            OverlayModal.RECEIVE_QR -> {
                val w = activeWallet
                AlertDialog(
                    onDismissRequest = { overlay = OverlayModal.NONE },
                    containerColor = TGuardCard,
                    titleContentColor = Color.White,
                    title = { Text(texts.receive, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(164.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(TGuardCardInner)
                                    .border(1.5.dp, TGuardGold, RoundedCornerShape(20.dp))
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    val seed = (w?.tronAddress ?: "TGUARD").toByteArray()
                                    for (r in 0..10) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            for (c in 0..10) {
                                                val finder = (r in 0..2 && c in 0..2) || (r in 0..2 && c in 8..10) || (r in 8..10 && c in 0..2)
                                                val on = finder || (((seed[(r * 11 + c) % seed.size].toInt() and 0xFF) + r + c) % 2 == 0)
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .background(if (on) TGuardGold else Color.Transparent)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            w?.let {
                                Text(
                                    text = it.tronAddress,
                                    color = TGuardEmerald,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    },
                    confirmButton = {
                        w?.let { walletObj ->
                            Button(
                                onClick = {
                                    copyText("TRON Address", walletObj.tronAddress, walletObj.tronAddress)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, walletObj.tronAddress)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, texts.receive))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TGuardEmerald)
                            ) {
                                Text(texts.copy, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { overlay = OverlayModal.NONE }) {
                            Text(texts.closeBtn, color = TextSecondaryChampagne)
                        }
                    }
                )
            }

            OverlayModal.PIN_SETUP -> {
                AlertDialog(
                    onDismissRequest = {
                        pinInputBuffer = ""
                        overlay = OverlayModal.NONE
                    },
                    containerColor = TGuardCard,
                    title = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TGuardLogoBadge(sizeDp = 44)
                            Text(texts.setPinTitle, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text(texts.setPinSub, color = TextSecondaryChampagne, style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    text = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                repeat(4) { idx ->
                                    val filled = idx < pinInputBuffer.length
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(if (filled) TGuardEmerald else Color.Transparent)
                                            .border(1.5.dp, if (filled) TGuardEmerald else TextMutedAsh, CircleShape)
                                    )
                                }
                            }
                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("", "0", "⌫")
                            )
                            rows.forEach { rowKeys ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowKeys.forEach { key ->
                                        if (key.isEmpty()) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(TGuardCardInner)
                                                    .border(1.dp, TGuardCardBorder, RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        if (key == "⌫") {
                                                            if (pinInputBuffer.isNotEmpty()) {
                                                                pinInputBuffer = pinInputBuffer.dropLast(1)
                                                            }
                                                        } else if (pinInputBuffer.length < 4) {
                                                            pinInputBuffer += key
                                                            if (pinInputBuffer.length == 4) {
                                                                savedPin = pinInputBuffer
                                                                pinInputBuffer = ""
                                                                overlay = OverlayModal.NONE
                                                            }
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = key,
                                                    color = if (key == "⌫") TGuardGold else Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 18.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                pinInputBuffer = ""
                                overlay = OverlayModal.NONE
                            }
                        ) {
                            Text(texts.skipForNow, color = TextSecondaryChampagne)
                        }
                    }
                )
            }

            OverlayModal.NONE -> Unit
        }
    }
}

@Composable
private fun TransactionRowCard(tx: WalletTransaction, hideBalances: Boolean) {
    val badgeColor = when (tx.status.name) {
        "CONFIRMED" -> EmeraldConfirm
        "PENDING" -> AmberPending
        else -> DangerRuby
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(TGuardCard)
            .border(1.dp, TGuardCardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (hideBalances) "${tx.assetSymbol} • ••••" else "${tx.assetSymbol} • ${tx.amount.toPlainString()}",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tx.counterPartyAddress,
                color = TextSecondaryChampagne,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = tx.status.name,
            color = badgeColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}
