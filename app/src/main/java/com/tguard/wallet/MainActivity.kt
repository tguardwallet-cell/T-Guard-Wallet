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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import com.tguard.wallet.ui.theme.DeepCrimson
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
import java.security.SecureRandom

private enum class AppLanguage(val code: String, val label: String) {
    AR("AR", "العربية"),
    EN("EN", "English"),
    DE("DE", "Deutsch"),
    RU("RU", "Русский")
}

private enum class ActiveOverlay {
    NONE,
    ASSET_TRANSFER_SHEET,
    CONFIRM_SEND,
    QR_RECEIVE,
    HISTORY_LIST,
    SETTINGS_LIST
}

private data class WalletEntry(
    val title: String,
    val wallet: DerivedTronWallet
)

private data class UiStrings(
    val appTitle: String,
    val networkLabel: String,
    val keySectionTitle: String,
    val privKeyLabel: String,
    val generateBtn: String,
    val importBtn: String,
    val balanceCardTitle: String,
    val trxBalanceLabel: String,
    val usdtBalanceLabel: String,
    val copyAddressBtn: String,
    val refreshBtn: String,
    val transferCardTitle: String,
    val chooseAssetAndMode: String,
    val recipientLabel: String,
    val amountLabel: String,
    val sendNowBtn: String,
    val feePreviewTitle: String,
    val feeUsdLabel: String,
    val fixedFeeAddrLabel: String,
    val recentTxTitle: String,
    val noTxText: String,
    val readyStatus: String,
    val historyTitle: String,
    val settingsTitle: String,
    val qrTitle: String,
    val confirmSendTitle: String,
    val confirmBtn: String,
    val cancelBtn: String,
    val closeBtn: String,
    val swapTooltip: String
)

private fun stringsFor(lang: AppLanguage): UiStrings = when (lang) {
    AppLanguage.AR -> UiStrings(
        appTitle = "T-GUARD WALLET",
        networkLabel = "الشبكة النشطة: ${NetworkEnv.NILE_TESTNET.displayName}",
        keySectionTitle = "إدارة المفتاح الخاص (secp256k1)",
        privKeyLabel = "المفتاح الخاص (64 Hex)",
        generateBtn = "توليد عشوائي",
        importBtn = "استيراد",
        balanceCardTitle = "رصيد المحفظة الفعلي",
        trxBalanceLabel = "رصيد TRX",
        usdtBalanceLabel = "رصيد USDT (Nile)",
        copyAddressBtn = "نسخ العنوان",
        refreshBtn = "تحديث الرصيد",
        transferCardTitle = "إرسال وتحويل على Nile Testnet",
        chooseAssetAndMode = "اختيار العملة ونمط التحويل",
        recipientLabel = "عنوان المستلم (T...)",
        amountLabel = "المبلغ",
        sendNowBtn = "مراجعة وتأكيد الإرسال",
        feePreviewTitle = "معاينة رسوم تحويل USDT",
        feeUsdLabel = "الرسوم المحسوبة",
        fixedFeeAddrLabel = "عنوان الرسوم الثابت",
        recentTxTitle = "آخر المعاملات",
        noTxText = "لا توجد معاملات معروضة حالياً.",
        readyStatus = "جاهز لاختبار المحفظة على ${NetworkEnv.NILE_TESTNET.displayName}.",
        historyTitle = "سجل المعاملات الكامل",
        settingsTitle = "إعدادات المحفظة والشبكة",
        qrTitle = "استلام عبر عنوان TRON / QR",
        confirmSendTitle = "تأكيد تفاصيل المعاملة قبل البث",
        confirmBtn = "تأكيد وبث الآن",
        cancelBtn = "إلغاء",
        closeBtn = "إغلاق",
        swapTooltip = "تبديل العملة"
    )

    AppLanguage.EN -> UiStrings(
        appTitle = "T-GUARD WALLET",
        networkLabel = "Active Network: ${NetworkEnv.NILE_TESTNET.displayName}",
        keySectionTitle = "Private Key Vault (secp256k1)",
        privKeyLabel = "Private Key (64 Hex)",
        generateBtn = "Generate",
        importBtn = "Import",
        balanceCardTitle = "Wallet Balance",
        trxBalanceLabel = "TRX Balance",
        usdtBalanceLabel = "USDT Balance (Nile)",
        copyAddressBtn = "Copy Address",
        refreshBtn = "Refresh",
        transferCardTitle = "Send & Transfer on Nile Testnet",
        chooseAssetAndMode = "Asset & Transfer Sheet",
        recipientLabel = "Recipient Address (T...)",
        amountLabel = "Amount",
        sendNowBtn = "Review & Confirm Send",
        feePreviewTitle = "USDT Transfer Fee Preview",
        feeUsdLabel = "Calculated Fee",
        fixedFeeAddrLabel = "Fixed Fee Address",
        recentTxTitle = "Recent Transactions",
        noTxText = "No transactions displayed yet.",
        readyStatus = "Ready to test on ${NetworkEnv.NILE_TESTNET.displayName}.",
        historyTitle = "Transaction History",
        settingsTitle = "Wallet & Network Settings",
        qrTitle = "Receive TRON / QR",
        confirmSendTitle = "Confirm Transaction Before Broadcast",
        confirmBtn = "Confirm & Broadcast",
        cancelBtn = "Cancel",
        closeBtn = "Close",
        swapTooltip = "Swap Asset"
    )

    AppLanguage.DE -> UiStrings(
        appTitle = "T-GUARD WALLET",
        networkLabel = "Aktives Netzwerk: ${NetworkEnv.NILE_TESTNET.displayName}",
        keySectionTitle = "Privater Schlüssel (secp256k1)",
        privKeyLabel = "Privater Schlüssel (64 Hex)",
        generateBtn = "Generieren",
        importBtn = "Importieren",
        balanceCardTitle = "Guthabenübersicht",
        trxBalanceLabel = "TRX-Guthaben",
        usdtBalanceLabel = "USDT-Guthaben (Nile)",
        copyAddressBtn = "Adresse kopieren",
        refreshBtn = "Aktualisieren",
        transferCardTitle = "Senden & Übertragen (Nile Testnet)",
        chooseAssetAndMode = "Asset & Transfer-Menü",
        recipientLabel = "Empfängeradresse (T...)",
        amountLabel = "Betrag",
        sendNowBtn = "Senden prüfen & bestätigen",
        feePreviewTitle = "USDT-Gebührenvorschau",
        feeUsdLabel = "Berechnete Gebühr",
        fixedFeeAddrLabel = "Feste Gebührenadresse",
        recentTxTitle = "Letzte Transaktionen",
        noTxText = "Noch keine Transaktionen vorhanden.",
        readyStatus = "Bereit für ${NetworkEnv.NILE_TESTNET.displayName}.",
        historyTitle = "Transaktionsverlauf",
        settingsTitle = "Wallet- & Netzwerkeinstellungen",
        qrTitle = "TRON empfangen / QR",
        confirmSendTitle = "Transaktion vor dem Senden bestätigen",
        confirmBtn = "Bestätigen & Senden",
        cancelBtn = "Abbrechen",
        closeBtn = "Schließen",
        swapTooltip = "Asset wechseln"
    )

    AppLanguage.RU -> UiStrings(
        appTitle = "T-GUARD WALLET",
        networkLabel = "Активная сеть: ${NetworkEnv.NILE_TESTNET.displayName}",
        keySectionTitle = "Приватный ключ (secp256k1)",
        privKeyLabel = "Приватный ключ (64 Hex)",
        generateBtn = "Создать",
        importBtn = "Импорт",
        balanceCardTitle = "Баланс кошелька",
        trxBalanceLabel = "Баланс TRX",
        usdtBalanceLabel = "Баланс USDT (Nile)",
        copyAddressBtn = "Копировать адрес",
        refreshBtn = "Обновить",
        transferCardTitle = "Отправка и перевод в Nile Testnet",
        chooseAssetAndMode = "Выбор актива и режима",
        recipientLabel = "Адрес получателя (T...)",
        amountLabel = "Сумма",
        sendNowBtn = "Проверить и подтвердить",
        feePreviewTitle = "Расчёт комиссии USDT",
        feeUsdLabel = "Расчётная комиссия",
        fixedFeeAddrLabel = "Фиксированный адрес комиссии",
        recentTxTitle = "Последние транзакции",
        noTxText = "Транзакций пока нет.",
        readyStatus = "Готово к работе в ${NetworkEnv.NILE_TESTNET.displayName}.",
        historyTitle = "История транзакций",
        settingsTitle = "Настройки кошелька и сети",
        qrTitle = "Получение TRON / QR",
        confirmSendTitle = "Подтверждение перед отправкой",
        confirmBtn = "Подтвердить и отправить",
        cancelBtn = "Отмена",
        closeBtn = "Закрыть",
        swapTooltip = "Переключить актив"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TGuardTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianVoid
                ) {
                    NileWalletScreen()
                }
            }
        }
    }
}

@Composable
private fun NileWalletScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tronClient = remember { NileTronClient(NetworkEnv.NILE_TESTNET) }
    val rng = remember { SecureRandom() }

    var language by remember { mutableStateOf(AppLanguage.AR) }
    val strings = remember(language) { stringsFor(language) }
    val layoutDir = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    val wallets = remember { mutableStateListOf<WalletEntry>() }
    var activeWalletIndex by remember { mutableStateOf(-1) }
    val activeWallet: DerivedTronWallet? = wallets.getOrNull(activeWalletIndex)?.wallet

    var privateKeyInput by remember { mutableStateOf("") }
    var revealPrivateKey by remember { mutableStateOf(false) }
    var hideBalances by remember { mutableStateOf(false) }

    var balances by remember { mutableStateOf(WalletBalances()) }
    var transactions by remember { mutableStateOf<List<WalletTransaction>>(emptyList()) }
    var statusMessage by remember { mutableStateOf(strings.readyStatus) }
    var isBusy by remember { mutableStateOf(false) }

    var transferAmountInput by remember { mutableStateOf("100") }
    val previewFeeUsd = remember(transferAmountInput) {
        val parsed = transferAmountInput.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
        FeeConfig.calculateUsdtFeeUsd(parsed)
    }

    var selectedAsset by remember { mutableStateOf("TRX") } // "TRX" or "USDT"
    var transferModeLabel by remember { mutableStateOf("Standard Transfer") }
    var recipientAddressInput by remember { mutableStateOf("") }
    var sendAmountInput by remember { mutableStateOf("") }
    var lastBroadcastTxId by remember { mutableStateOf<String?>(null) }

    var activeOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }
    var pendingSendAmount by remember { mutableStateOf<BigDecimal?>(null) }

    // حماية زر الرجوع في الجوال: يغلق القائمة/النافذة المفتوحة أولاً دون إخراج المستخدم من المحفظة
    BackHandler(enabled = activeOverlay != ActiveOverlay.NONE) {
        if (activeOverlay == ActiveOverlay.CONFIRM_SEND) {
            pendingSendAmount = null
        }
        activeOverlay = ActiveOverlay.NONE
    }

    val cardShape = RoundedCornerShape(18.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimaryIvory,
        unfocusedTextColor = TextPrimaryIvory,
        focusedContainerColor = ObsidianCardElevated,
        unfocusedContainerColor = ObsidianCardElevated,
        focusedBorderColor = RoyalGold,
        unfocusedBorderColor = ObsidianBorder,
        focusedLabelColor = RoyalGoldBright,
        unfocusedLabelColor = TextSecondaryChampagne,
        cursorColor = RoyalGold
    )

    fun copyToClipboard(label: String, text: String, doneMsg: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        statusMessage = doneMsg
    }

    fun refreshNetworkData(address: String, customPrefixMessage: String? = null) {
        scope.launch {
            isBusy = true
            statusMessage = if (customPrefixMessage != null) {
                "$customPrefixMessage • ..."
            } else {
                "Nile Testnet..."
            }
            val balRes = tronClient.fetchBalances(address)
            val txRes = tronClient.fetchRecentTransactions(address)
            balRes.onSuccess { balances = it }
            txRes.onSuccess { transactions = it }
            val tail = when {
                balRes.isFailure -> balRes.exceptionOrNull()?.localizedMessage ?: "Error"
                txRes.isFailure -> txRes.exceptionOrNull()?.localizedMessage ?: "Error"
                else -> strings.readyStatus
            }
            statusMessage = if (customPrefixMessage != null) "$customPrefixMessage | $tail" else tail
            isBusy = false
        }
    }

    fun activateWallet(derived: DerivedTronWallet) {
        val existingIdx = wallets.indexOfFirst {
            it.wallet.tronAddress.equals(derived.tronAddress, ignoreCase = true)
        }
        if (existingIdx >= 0) {
            activeWalletIndex = existingIdx
        } else {
            val idx = wallets.size + 1
            wallets.add(WalletEntry(title = "Vault #$idx", wallet = derived))
            activeWalletIndex = wallets.lastIndex
        }
        privateKeyInput = derived.privateKeyHex
        revealPrivateKey = false
        lastBroadcastTxId = null
        refreshNetworkData(derived.tronAddress)
    }

    fun executeBroadcast(wallet: DerivedTronWallet, amount: BigDecimal) {
        scope.launch {
            isBusy = true
            activeOverlay = ActiveOverlay.NONE
            pendingSendAmount = null
            statusMessage = "$selectedAsset..."
            val res = if (selectedAsset == "TRX") {
                tronClient.sendTrx(
                    privateKeyHex = wallet.privateKeyHex,
                    toAddressBase58 = recipientAddressInput,
                    amountTrx = amount
                )
            } else {
                tronClient.sendUsdt(
                    privateKeyHex = wallet.privateKeyHex,
                    toAddressBase58 = recipientAddressInput,
                    amountUsdt = amount
                )
            }
            isBusy = false
            res.onSuccess { broadcast ->
                lastBroadcastTxId = broadcast.txId
                sendAmountInput = ""
                refreshNetworkData(
                    address = wallet.tronAddress,
                    customPrefixMessage = "${broadcast.message} • ${broadcast.txId}"
                )
            }.onFailure { err ->
                statusMessage = err.localizedMessage ?: "Broadcast failed."
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A0C12),
                            ObsidianVoid,
                            ObsidianVoid
                        )
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // شريط اللغات العلوي (العربية / الإنجليزية / الألمانية / الروسية)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLanguage.entries.forEach { langItem ->
                    val selected = language == langItem
                    FilterChip(
                        selected = selected,
                        onClick = {
                            language = langItem
                            statusMessage = stringsFor(langItem).readyStatus
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold,
                            selectedLabelColor = ObsidianVoid,
                            containerColor = ObsidianSurface,
                            labelColor = TextSecondaryChampagne
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (selected) RoyalGold else ObsidianBorder
                        ),
                        label = {
                            Text(
                                text = "${langItem.code} • ${langItem.label}",
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            // الترويسة مع أزرار QR الفخمة، السجلات، والإعدادات
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = RoyalGold,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.networkLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryChampagne,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // أيقونة QR الفخمة
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepCrimsonRich)
                            .border(1.dp, RoyalGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .clickable(enabled = activeWallet != null) {
                                activeOverlay = ActiveOverlay.QR_RECEIVE
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = strings.qrTitle,
                            tint = RoyalGoldBright
                        )
                    }

                    IconButton(
                        onClick = { activeOverlay = ActiveOverlay.HISTORY_LIST },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = strings.historyTitle,
                            tint = RoyalGold
                        )
                    }

                    IconButton(
                        onClick = { activeOverlay = ActiveOverlay.SETTINGS_LIST },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = strings.settingsTitle,
                            tint = CrimsonSoft
                        )
                    }
                }
            }

            // شريط المحافظ المتعددة
            if (wallets.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Multi-Wallet (${wallets.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = RoyalGoldBright,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            wallets.forEachIndexed { index, entry ->
                                val isSelected = index == activeWalletIndex
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        activeWalletIndex = index
                                        privateKeyInput = entry.wallet.privateKeyHex
                                        revealPrivateKey = false
                                        refreshNetworkData(entry.wallet.tronAddress)
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeepCrimsonRich,
                                        selectedLabelColor = RoyalGoldBright,
                                        containerColor = ObsidianCardElevated,
                                        labelColor = TextSecondaryChampagne
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) RoyalGold else ObsidianBorder
                                    ),
                                    label = {
                                        Text(
                                            text = "${entry.title} • ${entry.wallet.tronAddress.take(6)}...",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // بطاقة الرصيد الرئيسية + زر إخفاء/إظهار الرصيد
            activeWallet?.let { wallet ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    DeepCrimsonRich,
                                    ObsidianSurface,
                                    Color(0xFF231910)
                                )
                            )
                        )
                        .border(BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)), cardShape)
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.balanceCardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalGoldBright,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "BW: ${balances.bandwidthAvailable} | EN: ${balances.energyAvailable}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryChampagne
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(ObsidianVoid.copy(alpha = 0.65f))
                                        .clickable { hideBalances = !hideBalances },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (hideBalances) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                        contentDescription = "Hide/Show Balance",
                                        tint = RoyalGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (hideBalances) "•••••• USDT" else "${balances.usdtAmount.toPlainString()} USDT",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimaryIvory,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (hideBalances) "${strings.trxBalanceLabel}: ••••••" else "${strings.trxBalanceLabel}: ${balances.trxAmount.toPlainString()} TRX",
                            style = MaterialTheme.typography.bodyLarge,
                            color = RoyalGold,
                            fontWeight = FontWeight.SemiBold
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianVoid.copy(alpha = 0.65f))
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = wallet.tronAddress,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace,
                                color = TextPrimaryIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    copyToClipboard("TRON Address", wallet.tronAddress, wallet.tronAddress)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.75f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldBright)
                            ) {
                                Text(strings.copyAddressBtn, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { refreshNetworkData(wallet.tronAddress) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalGold,
                                    contentColor = ObsidianVoid
                                )
                            ) {
                                Text(strings.refreshBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // بطاقة إدارة المفتاح الخاص + إخفاء/إظهار المفتاح الخاص
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                border = BorderStroke(1.dp, ObsidianBorder),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.keySectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = privateKeyInput,
                        onValueChange = { privateKeyInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        visualTransformation = if (revealPrivateKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { revealPrivateKey = !revealPrivateKey }) {
                                Icon(
                                    imageVector = if (revealPrivateKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Toggle Private Key",
                                    tint = RoyalGold
                                )
                            }
                        },
                        label = { Text(strings.privKeyLabel) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    val randomBytes = ByteArray(32).also { rng.nextBytes(it) }
                                    val hexKey = randomBytes.joinToString("") { "%02x".format(it) }
                                    val derived = TronWalletManager.fromPrivateKeyHex(hexKey)
                                    activateWallet(derived)
                                }.onFailure { err ->
                                    statusMessage = err.localizedMessage ?: "Key generation failed."
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Text(strings.generateBtn, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val derived = TronWalletManager.fromPrivateKeyHex(privateKeyInput)
                                    activateWallet(derived)
                                }.onFailure { err ->
                                    statusMessage = err.localizedMessage ?: "Invalid private key."
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CrimsonSoft.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimaryIvory)
                        ) {
                            Text(strings.importBtn, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // بطاقة الإرسال والتحويل + نافذة اختيار العملة والتحويل + زر المبادلة + تأكيد قبل الإرسال
            activeWallet?.let { wallet ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = cardShape,
                    border = BorderStroke(1.dp, DeepCrimson.copy(alpha = 0.9f)),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.transferCardTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$selectedAsset • $transferModeLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondaryChampagne
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // زر المبادلة السريعة بين TRX و USDT
                                IconButton(
                                    onClick = {
                                        selectedAsset = if (selectedAsset == "TRX") "USDT" else "TRX"
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianCardElevated)
                                        .border(1.dp, RoyalGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SwapVert,
                                        contentDescription = strings.swapTooltip,
                                        tint = RoyalGoldBright
                                    )
                                }

                                // فتح نافذة/قائمة اختيار العملة والتحويل
                                OutlinedButton(
                                    onClick = { activeOverlay = ActiveOverlay.ASSET_TRANSFER_SHEET },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CrimsonSoft.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldBright)
                                ) {
                                    Text(strings.chooseAssetAndMode, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = recipientAddressInput,
                            onValueChange = { recipientAddressInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            label = { Text(strings.recipientLabel) }
                        )

                        OutlinedTextField(
                            value = sendAmountInput,
                            onValueChange = { sendAmountInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            label = { Text("${strings.amountLabel} ($selectedAsset)") }
                        )

                        if (selectedAsset == "USDT") {
                            val parsedSendUsdt = sendAmountInput.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
                            val calcSendFee = FeeConfig.calculateUsdtFeeUsd(parsedSendUsdt)
                            Text(
                                text = "${strings.feeUsdLabel}: ${calcSendFee.toPlainString()} USDT → ${FeeConfig.FIXED_FEE_RECIPIENT_TRON}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryChampagne
                            )
                        }

                        Button(
                            onClick = {
                                val cleanTo = recipientAddressInput.trim()
                                val amt = sendAmountInput.trim().toBigDecimalOrNull()
                                if (!TronWalletManager.isValidTronAddress(cleanTo)) {
                                    statusMessage = "Invalid TRON recipient address."
                                    return@Button
                                }
                                if (wallet.tronAddress.equals(cleanTo, ignoreCase = true)) {
                                    statusMessage = "Recipient equals sender address."
                                    return@Button
                                }
                                if (amt == null || amt <= BigDecimal.ZERO) {
                                    statusMessage = "Amount must be greater than zero."
                                    return@Button
                                }
                                pendingSendAmount = amt
                                activeOverlay = ActiveOverlay.CONFIRM_SEND
                            },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepCrimsonRich,
                                contentColor = RoyalGoldBright
                            )
                        ) {
                            Text(strings.sendNowBtn, fontWeight = FontWeight.Bold)
                        }

                        lastBroadcastTxId?.let { txId ->
                            Text(
                                text = "txID: $txId",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = EmeraldConfirm
                            )
                        }
                    }
                }
            }

            // بطاقة معاينة الرسوم
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                border = BorderStroke(1.dp, ObsidianBorder),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.feePreviewTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = transferAmountInput,
                        onValueChange = { transferAmountInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        label = { Text("${strings.amountLabel} (USDT)") }
                    )
                    Text(
                        text = "${strings.feeUsdLabel}: ${previewFeeUsd.toPlainString()} USDT",
                        color = RoyalGoldBright,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${strings.fixedFeeAddrLabel}: ${FeeConfig.FIXED_FEE_RECIPIENT_TRON}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = TextSecondaryChampagne
                    )
                }
            }

            // بطاقة ملخص المعاملات
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = cardShape,
                border = BorderStroke(1.dp, ObsidianBorder),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.recentTxTitle} (${transactions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGold,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { activeOverlay = ActiveOverlay.HISTORY_LIST }) {
                            Text(strings.historyTitle, color = RoyalGoldBright)
                        }
                    }
                    if (transactions.isEmpty()) {
                        Text(
                            text = strings.noTxText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMutedAsh
                        )
                    } else {
                        transactions.take(3).forEach { tx ->
                            val statusColor = when (tx.status.name) {
                                "CONFIRMED" -> EmeraldConfirm
                                "PENDING" -> AmberPending
                                else -> DangerRuby
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianCardElevated)
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${tx.assetSymbol} • ${tx.amount.toPlainString()}",
                                        color = TextPrimaryIvory,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = tx.status.name,
                                        color = statusColor,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = tx.counterPartyAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextSecondaryChampagne,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondaryChampagne
            )
        }

        // نوافذ القوائم الفرعية (كلها تستجيب لزر الرجوع دون الخروج من المحفظة)
        when (activeOverlay) {
            ActiveOverlay.ASSET_TRANSFER_SHEET -> {
                AlertDialog(
                    onDismissRequest = { activeOverlay = ActiveOverlay.NONE },
                    containerColor = ObsidianSurface,
                    titleContentColor = RoyalGold,
                    textContentColor = TextPrimaryIvory,
                    title = { Text(strings.chooseAssetAndMode, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Asset", color = RoyalGoldBright, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("TRX", "USDT").forEach { asset ->
                                    FilterChip(
                                        selected = selectedAsset == asset,
                                        onClick = { selectedAsset = asset },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoyalGold,
                                            selectedLabelColor = ObsidianVoid,
                                            containerColor = ObsidianCardElevated,
                                            labelColor = TextSecondaryChampagne
                                        ),
                                        label = { Text(asset, fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                            HorizontalDivider(color = ObsidianBorder)
                            Text("Transfer Mode", color = RoyalGoldBright, fontWeight = FontWeight.SemiBold)
                            listOf("Standard Transfer", "Direct Wallet-to-Wallet", "Fee-Checked Transfer").forEach { mode ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (transferModeLabel == mode) DeepCrimsonRich else ObsidianCardElevated
                                        )
                                        .clickable { transferModeLabel = mode }
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(mode, color = TextPrimaryIvory)
                                    if (transferModeLabel == mode) {
                                        Text("✓", color = RoyalGoldBright, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { activeOverlay = ActiveOverlay.NONE },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Text(strings.closeBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            ActiveOverlay.CONFIRM_SEND -> {
                val walletSnapshot = activeWallet
                val amtSnapshot = pendingSendAmount
                AlertDialog(
                    onDismissRequest = {
                        pendingSendAmount = null
                        activeOverlay = ActiveOverlay.NONE
                    },
                    containerColor = ObsidianSurface,
                    titleContentColor = RoyalGold,
                    textContentColor = TextPrimaryIvory,
                    title = { Text(strings.confirmSendTitle, fontWeight = FontWeight.Bold) },
                    text = {
                        if (walletSnapshot != null && amtSnapshot != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Asset: $selectedAsset ($transferModeLabel)")
                                Text("Amount: ${amtSnapshot.toPlainString()} $selectedAsset", color = RoyalGoldBright, fontWeight = FontWeight.Bold)
                                Text("To: ${recipientAddressInput.trim()}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                                Text("From: ${walletSnapshot.tronAddress}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = TextSecondaryChampagne)
                                if (selectedAsset == "USDT") {
                                    val fee = FeeConfig.calculateUsdtFeeUsd(amtSnapshot)
                                    Text("${strings.feeUsdLabel}: ${fee.toPlainString()} USDT", color = CrimsonSoft)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (walletSnapshot != null && amtSnapshot != null) {
                                    executeBroadcast(walletSnapshot, amtSnapshot)
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeepCrimsonRich,
                                contentColor = RoyalGoldBright
                            )
                        ) {
                            Text(strings.confirmBtn, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                pendingSendAmount = null
                                activeOverlay = ActiveOverlay.NONE
                            }
                        ) {
                            Text(strings.cancelBtn, color = TextSecondaryChampagne)
                        }
                    }
                )
            }

            ActiveOverlay.QR_RECEIVE -> {
                val walletSnapshot = activeWallet
                AlertDialog(
                    onDismissRequest = { activeOverlay = ActiveOverlay.NONE },
                    containerColor = ObsidianSurface,
                    titleContentColor = RoyalGold,
                    textContentColor = TextPrimaryIvory,
                    title = { Text(strings.qrTitle, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(148.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ObsidianCardElevated)
                                    .border(1.5.dp, RoyalGold, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = strings.qrTitle,
                                    tint = RoyalGoldBright,
                                    modifier = Modifier.size(104.dp)
                                )
                            }
                            walletSnapshot?.let {
                                Text(
                                    text = it.tronAddress,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoyalGoldBright
                                )
                            }
                        }
                    },
                    confirmButton = {
                        walletSnapshot?.let { w ->
                            Button(
                                onClick = {
                                    copyToClipboard("TRON Address", w.tronAddress, w.tronAddress)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, w.tronAddress)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, strings.qrTitle))
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalGold,
                                    contentColor = ObsidianVoid
                                )
                            ) {
                                Text(strings.copyAddressBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { activeOverlay = ActiveOverlay.NONE }) {
                            Text(strings.closeBtn, color = TextSecondaryChampagne)
                        }
                    }
                )
            }

            ActiveOverlay.HISTORY_LIST -> {
                AlertDialog(
                    onDismissRequest = { activeOverlay = ActiveOverlay.NONE },
                    containerColor = ObsidianSurface,
                    titleContentColor = RoyalGold,
                    textContentColor = TextPrimaryIvory,
                    title = { Text(strings.historyTitle, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (transactions.isEmpty()) {
                                Text(strings.noTxText, color = TextMutedAsh)
                            } else {
                                transactions.forEach { tx ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ObsidianCardElevated)
                                            .padding(8.dp)
                                    ) {
                                        Text("${tx.assetSymbol} • ${tx.amount.toPlainString()} • ${tx.status.name}")
                                        Text(
                                            text = tx.counterPartyAddress,
                                            fontFamily = FontFamily.Monospace,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryChampagne
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { activeOverlay = ActiveOverlay.NONE },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Text(strings.closeBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            ActiveOverlay.SETTINGS_LIST -> {
                AlertDialog(
                    onDismissRequest = { activeOverlay = ActiveOverlay.NONE },
                    containerColor = ObsidianSurface,
                    titleContentColor = RoyalGold,
                    textContentColor = TextPrimaryIvory,
                    title = { Text(strings.settingsTitle, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.networkLabel, color = RoyalGoldBright)
                            Text("FullNode: ${NetworkEnv.NILE_TESTNET.fullNodeUrl}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                            Text("Signature Standard: secp256k1 Low-S (TIP-935)", style = MaterialTheme.typography.bodySmall, color = TextSecondaryChampagne)
                            Text("${strings.fixedFeeAddrLabel}: ${FeeConfig.FIXED_FEE_RECIPIENT_TRON}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { activeOverlay = ActiveOverlay.NONE },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Text(strings.closeBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            ActiveOverlay.NONE -> Unit
        }
    }
}
