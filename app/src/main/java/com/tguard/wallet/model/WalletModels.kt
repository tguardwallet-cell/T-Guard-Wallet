package com.tguard.wallet.model

import java.math.BigDecimal
import java.math.RoundingMode

object FeeConfig {
    // عنوان استلام الرسوم ثابت داخل التطبيق ولا يُجلب أو يُعدَّل من الخادم
    const val FIXED_FEE_RECIPIENT_TRON = "TDdBpp4B9LFNAgPqPpBab18fBgMGX4eRgJ"

    // قاعدة رسوم USDT: 0.5% من 1 إلى 5,000 دولار، ورسوم ثابتة 25 دولاراً لما يتجاوز 5,000 دولار
    private val TIER_MAX_USD = BigDecimal("5000")
    private val RATE_0_5_PERCENT = BigDecimal("0.005")
    private val FLAT_FEE_OVER_5000_USD = BigDecimal("25")

    fun calculateUsdtFeeUsd(amountUsd: BigDecimal): BigDecimal {
        if (amountUsd <= BigDecimal.ZERO) return BigDecimal.ZERO
        return if (amountUsd <= TIER_MAX_USD) {
            amountUsd.multiply(RATE_0_5_PERCENT).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().let {
                if (it.scale() < 0) it.setScale(0) else it
            }
        } else {
            FLAT_FEE_OVER_5000_USD
        }
    }
}

enum class NetworkEnv(val displayName: String, val fullNodeUrl: String, val usdtContractBase58: String) {
    // شبكة Nile الاختبارية للمرحلة الأولى
    NILE_TESTNET(
        displayName = "Nile Testnet",
        fullNodeUrl = "https://nile.trongrid.io",
        usdtContractBase58 = "TXYZopYR67P9qdmbU86W6suxJ49xfpag5S"
    )
}

data class WalletAccount(
    val id: String,
    val label: String,
    val tronAddress: String,
    val publicKeyHex: String,
    val isBackupVerified: Boolean = false,
    val notificationsEnabled: Boolean = true
)

data class WalletBalances(
    val trxAmount: BigDecimal = BigDecimal.ZERO,
    val usdtAmount: BigDecimal = BigDecimal.ZERO,
    val trxPriceUsd: BigDecimal = BigDecimal.ZERO,
    val usdtPriceUsd: BigDecimal = BigDecimal.ONE,
    val bandwidthAvailable: Long = 0L,
    val energyAvailable: Long = 0L
)

enum class TxDirection { INCOMING, OUTGOING }

enum class TxStatus { PENDING, CONFIRMED, FAILED }

data class WalletTransaction(
    val txId: String,
    val assetSymbol: String,
    val amount: BigDecimal,
    val direction: TxDirection,
    val status: TxStatus,
    val counterPartyAddress: String,
    val timestampMillis: Long
)
