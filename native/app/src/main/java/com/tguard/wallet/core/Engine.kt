package com.tguard.wallet.core

import wallet.core.jni.CoinType
import wallet.core.jni.HDWallet
import wallet.core.jni.Mnemonic
import wallet.core.jni.PrivateKey

/** Trust Wallet Core (C++/Rust): every key operation of the app goes through here. */
object Engine {
    @Volatile private var loaded: Boolean? = null

    fun load(): Boolean {
        loaded?.let { return it }
        val ok = try { System.loadLibrary("TrustWalletCore"); true } catch (_: Throwable) { false }
        loaded = ok
        return ok
    }

    fun normalizeMnemonic(s: String): String =
        s.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

    private val HEX_KEY = Regex("^(0x)?[0-9a-fA-F]{64}$")

    fun isPrivateKey(s: String) = HEX_KEY.matches(s.trim())
    fun isMnemonic(s: String): Boolean {
        val m = normalizeMnemonic(s)
        val n = m.split(" ").size
        return (n == 12 || n == 24) && Mnemonic.isValid(m)
    }

    /** A new 12-word phrase (128 bits of entropy). */
    fun newMnemonic(): String = HDWallet(128, "").mnemonic()

    /** TRON address, path m/44'/195'/0'/0/0 for phrases (same as the current app). */
    fun tronAddress(kind: String, secret: String): String =
        if (kind == WalletKind.MNEMONIC) HDWallet(secret, "").getAddressForCoin(CoinType.TRON)
        else {
            val b = hexToBytes(secret.trim().removePrefix("0x"))
            try { CoinType.TRON.deriveAddress(PrivateKey(b)) } finally { b.fill(0) }
        }

    fun hexToBytes(h: String): ByteArray = ByteArray(h.length / 2) { i -> h.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}

object WalletKind { const val MNEMONIC = "mnemonic"; const val KEY = "key" }
