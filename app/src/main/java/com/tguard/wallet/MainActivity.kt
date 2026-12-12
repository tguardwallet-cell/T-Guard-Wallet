package com.tguard.wallet

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tguard.wallet.crypto.DerivedTronWallet
import com.tguard.wallet.crypto.TronWalletManager
import com.tguard.wallet.model.FeeConfig
import com.tguard.wallet.model.NetworkEnv
import com.tguard.wallet.model.WalletBalances
import com.tguard.wallet.model.WalletTransaction
import com.tguard.wallet.network.NileTronClient
import com.tguard.wallet.ui.theme.TGuardTheme
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.security.SecureRandom

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TGuardTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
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

    var privateKeyInput by remember { mutableStateOf("") }
    var activeWallet by remember { mutableStateOf<DerivedTronWallet?>(null) }
    var balances by remember { mutableStateOf(WalletBalances()) }
    var transactions by remember { mutableStateOf<List<WalletTransaction>>(emptyList()) }
    var statusMessage by remember {
        mutableStateOf("جاهز لاختبار المحفظة على ${NetworkEnv.NILE_TESTNET.displayName}.")
    }
    var isBusy by remember { mutableStateOf(false) }

    var transferAmountInput by remember { mutableStateOf("100") }
    val previewFeeUsd = remember(transferAmountInput) {
        val parsed = transferAmountInput.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
        FeeConfig.calculateUsdtFeeUsd(parsed)
    }

    var selectedAsset by remember { mutableStateOf("TRX") } // "TRX" or "USDT"
    var recipientAddressInput by remember { mutableStateOf("") }
    var sendAmountInput by remember { mutableStateOf("") }
    var lastBroadcastTxId by remember { mutableStateOf<String?>(null) }

    fun refreshNetworkData(address: String, customPrefixMessage: String? = null) {
        scope.launch {
            isBusy = true
            statusMessage = if (customPrefixMessage != null) {
                "$customPrefixMessage — جاري تحديث الأرصدة والمعاملات..."
            } else {
                "جاري تحديث الأرصدة والمعاملات من Nile Testnet..."
            }
            val balRes = tronClient.fetchBalances(address)
            val txRes = tronClient.fetchRecentTransactions(address)
            balRes.onSuccess { balances = it }
            txRes.onSuccess { transactions = it }
            val finalTail = when {
                balRes.isFailure -> "تعذر جلب الرصيد: ${balRes.exceptionOrNull()?.localizedMessage ?: "خطأ"}"
                txRes.isFailure -> "تم تحديث الرصيد، وتعذر جلب المعاملات: ${txRes.exceptionOrNull()?.localizedMessage ?: "خطأ"}"
                else -> "تم التحديث بنجاح من ${NetworkEnv.NILE_TESTNET.displayName}."
            }
            statusMessage = if (customPrefixMessage != null) "$customPrefixMessage | $finalTail" else finalTail
            isBusy = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "T-Guard Wallet",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "الشبكة النشطة: ${NetworkEnv.NILE_TESTNET.displayName}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "إدارة المفتاح الخاص (secp256k1)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = privateKeyInput,
                    onValueChange = { privateKeyInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("المفتاح الخاص (64 Hex)") }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            runCatching {
                                val randomBytes = ByteArray(32).also { rng.nextBytes(it) }
                                val hexKey = randomBytes.joinToString("") { "%02x".format(it) }
                                val derived = TronWalletManager.fromPrivateKeyHex(hexKey)
                                privateKeyInput = derived.privateKeyHex
                                activeWallet = derived
                                lastBroadcastTxId = null
                                refreshNetworkData(derived.tronAddress)
                            }.onFailure { err ->
                                statusMessage = err.localizedMessage ?: "فشل توليد المفتاح."
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("توليد عشوائي")
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val derived = TronWalletManager.fromPrivateKeyHex(privateKeyInput)
                                activeWallet = derived
                                lastBroadcastTxId = null
                                refreshNetworkData(derived.tronAddress)
                            }.onFailure { err ->
                                statusMessage = err.localizedMessage ?: "المفتاح الخاص غير صالح."
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("استيراد")
                    }
                }
            }
        }

        activeWallet?.let { wallet ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "عنوان TRON المشتق",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = wallet.tronAddress,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("TRON Address", wallet.tronAddress))
                                statusMessage = "تم نسخ العنوان إلى الحافظة."
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("نسخ العنوان")
                        }
                        Button(
                            onClick = { refreshNetworkData(wallet.tronAddress) },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("تحديث الرصيد")
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("رصيد TRX: ${balances.trxAmount.toPlainString()}")
                    Text("رصيد USDT (Nile): ${balances.usdtAmount.toPlainString()}")
                    Text("Bandwidth: ${balances.bandwidthAvailable} | Energy: ${balances.energyAvailable}")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "إرسال وتحويل على Nile Testnet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedAsset == "TRX",
                            onClick = { selectedAsset = "TRX" },
                            enabled = !isBusy,
                            label = { Text("TRX") }
                        )
                        FilterChip(
                            selected = selectedAsset == "USDT",
                            onClick = { selectedAsset = "USDT" },
                            enabled = !isBusy,
                            label = { Text("USDT (TRC20)") }
                        )
                    }

                    OutlinedTextField(
                        value = recipientAddressInput,
                        onValueChange = { recipientAddressInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("عنوان المستلم (T...)") }
                    )

                    OutlinedTextField(
                        value = sendAmountInput,
                        onValueChange = { sendAmountInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("المبلغ ($selectedAsset)") }
                    )

                    if (selectedAsset == "USDT") {
                        val parsedSendUsdt = sendAmountInput.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
                        val calcSendFee = FeeConfig.calculateUsdtFeeUsd(parsedSendUsdt)
                        Text(
                            text = "رسوم المنصة المحسوبة: ${calcSendFee.toPlainString()} USDT → ${FeeConfig.FIXED_FEE_RECIPIENT_TRON}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "ملاحظة: يتطلب إرسال TRX رصيد TRX كافياً لتغطية المعاملة والموارد على Nile Testnet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                val amt = sendAmountInput.trim().toBigDecimalOrNull()
                                if (amt == null || amt <= BigDecimal.ZERO) {
                                    statusMessage = "أدخل مبلغاً صحيحاً أكبر من صفر."
                                    return@launch
                                }
                                isBusy = true
                                statusMessage = "جاري إنشاء وتوقيع ($selectedAsset) وبث المعاملة..."
                                val res = if (selectedAsset == "TRX") {
                                    tronClient.sendTrx(
                                        privateKeyHex = wallet.privateKeyHex,
                                        toAddressBase58 = recipientAddressInput,
                                        amountTrx = amt
                                    )
                                } else {
                                    tronClient.sendUsdt(
                                        privateKeyHex = wallet.privateKeyHex,
                                        toAddressBase58 = recipientAddressInput,
                                        amountUsdt = amt
                                    )
                                }
                                isBusy = false
                                res.onSuccess { broadcast ->
                                    lastBroadcastTxId = broadcast.txId
                                    sendAmountInput = ""
                                    refreshNetworkData(
                                        address = wallet.tronAddress,
                                        customPrefixMessage = "${broadcast.message} • txID: ${broadcast.txId}"
                                    )
                                }.onFailure { err ->
                                    statusMessage = err.localizedMessage ?: "فشل إرسال المعاملة."
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("إرسال $selectedAsset الآن")
                    }

                    lastBroadcastTxId?.let { txId ->
                        Text(
                            text = "آخر txID مبثوث: $txId",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "معاينة رسوم تحويل USDT",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = transferAmountInput,
                    onValueChange = { transferAmountInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("المبلغ بالدولار (USDT)") }
                )
                Text("الرسوم المحسوبة: ${previewFeeUsd.toPlainString()} USDT")
                Text(
                    text = "عنوان الرسوم الثابت: ${FeeConfig.FIXED_FEE_RECIPIENT_TRON}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "آخر المعاملات (${transactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (transactions.isEmpty()) {
                    Text(
                        text = "لا توجد معاملات معروضة حالياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    transactions.take(5).forEach { tx ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(8.dp)
                        ) {
                            Text("${tx.assetSymbol} • ${tx.amount.toPlainString()} • ${tx.status}")
                            Text(
                                text = tx.counterPartyAddress,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = statusMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
