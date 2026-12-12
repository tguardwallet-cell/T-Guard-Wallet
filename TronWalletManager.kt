package com.tguard.wallet.crypto

import org.bouncycastle.crypto.digests.KeccakDigest
import org.bouncycastle.crypto.params.ECDomainParameters
import org.bouncycastle.crypto.params.ECPrivateKeyParameters
import org.bouncycastle.jce.ECNamedCurveTable
import org.bouncycastle.jce.spec.ECNamedCurveParameterSpec
import java.math.BigInteger
import java.security.MessageDigest
import java.security.SecureRandom

data class DerivedTronWallet(
    val mnemonicWords: List<String>?,
    val privateKeyHex: String,
    val publicKeyHex: String,
    val tronAddress: String
)

object TronWalletManager {

    const val TRON_DERIVATION_PATH = "m/44'/195'/0'/0/0"
    private const val TRON_MAIN_PREFIX: Byte = 0x41.toByte()
    private const val BASE58_ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

    private val secureRandom = SecureRandom()

    private val curveSpec: ECNamedCurveParameterSpec = ECNamedCurveTable.getParameterSpec("secp256k1")
    private val domainParams = ECDomainParameters(
        curveSpec.curve,
        curveSpec.g,
        curveSpec.n,
        curveSpec.h
    )

    // قائمة BIP39 الإنجليزية المعتمدة (2048 كلمة) - تُحمّل من ملف موارد assets/bip39_english.txt لضمان الدقة الكاملة
    fun generateEntropy128Bits(): ByteArray {
        val entropy = ByteArray(16) // 128 بت = عبارة من 12 كلمة
        secureRandom.nextBytes(entropy)
        return entropy
    }

    fun pickRandomConfirmationIndices(wordCount: Int = 12, pickCount: Int = 3): List<Int> {
        require(wordCount >= pickCount && pickCount > 0)
        val indices = (0 until wordCount).shuffled(secureRandom).take(pickCount).sorted()
        return indices
    }

    fun validatePrivateKeyHex(privateKeyHex: String): String {
        val clean = privateKeyHex.trim().removePrefix("0x").removePrefix("0X")
        require(clean.length == 64 && clean.matches(Regex("^[0-9a-fA-F]{64}$"))) {
            "المفتاح الخاص يجب أن يتكون من 64 حرفاً ست عشرياً (Hex)."
        }
        val keyInt = BigInteger(clean, 16)
        require(keyInt > BigInteger.ZERO && keyInt < domainParams.n) {
            "قيمة المفتاح الخاص خارج النطاق المسموح لمنحنى secp256k1."
        }
        return clean.lowercase()
    }

    fun fromPrivateKeyHex(privateKeyHex: String, mnemonicWords: List<String>? = null): DerivedTronWallet {
        val cleanPriv = validatePrivateKeyHex(privateKeyHex)
        val privBigInt = BigInteger(cleanPriv, 16)

        val privParams = ECPrivateKeyParameters(privBigInt, domainParams)
        val qPoint = domainParams.g.multiply(privParams.d).normalize()

        // المفتاح العام غير المضغوط (65 بايت: 0x04 + X(32) + Y(32))
        val uncompressedPub = qPoint.getEncoded(false)
        // في TRON نأخذ آخر 64 بايت (بدون بايت البادئة 0x04) ثم نحسب Keccak-256
        val pubWithoutPrefix = uncompressedPub.copyOfRange(1, uncompressedPub.size)
        val keccakHash = keccak256(pubWithoutPrefix)

        // آخر 20 بايت من Keccak-256 مسبوقة ببايت 0x41 لشبكة TRON
        val addressPayload = ByteArray(21)
        addressPayload[0] = TRON_MAIN_PREFIX
        System.arraycopy(keccakHash, keccakHash.size - 20, addressPayload, 1, 20)

        val base58Address = encodeBase58Check(addressPayload)
        require(isValidTronAddress(base58Address)) { "فشل التحقق من صحة عنوان TRON المشتق." }

        return DerivedTronWallet(
            mnemonicWords = mnemonicWords,
            privateKeyHex = cleanPriv,
            publicKeyHex = uncompressedPub.toHexString(),
            tronAddress = base58Address
        )
    }

    fun isValidTronAddress(address: String): Boolean {
        val trimmed = address.trim()
        if (!trimmed.startsWith("T") || trimmed.length != 34) return false
        return try {
            val decoded = decodeBase58Check(trimmed)
            decoded.size == 21 && decoded[0] == TRON_MAIN_PREFIX
        } catch (_: Exception) {
            false
        }
    }

    private fun keccak256(input: ByteArray): ByteArray {
        val digest = KeccakDigest(256)
        digest.update(input, 0, input.size)
        val out = ByteArray(digest.digestSize)
        digest.doFinal(out, 0)
        return out
    }

    private fun sha256Twice(input: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        val first = md.digest(input)
        return md.digest(first)
    }

    private fun encodeBase58Check(payload: ByteArray): String {
        val checksum = sha256Twice(payload).copyOfRange(0, 4)
        val full = payload + checksum
        return encodeBase58(full)
    }

    private fun decodeBase58Check(input: String): ByteArray {
        val full = decodeBase58(input)
        require(full.size >= 5) { "عنوان غير صالح." }
        val payload = full.copyOfRange(0, full.size - 4)
        val expectedChecksum = sha256Twice(payload).copyOfRange(0, 4)
        val actualChecksum = full.copyOfRange(full.size - 4, full.size)
        require(MessageDigest.isEqual(expectedChecksum, actualChecksum)) { "فشل تحقق Checksum للعنوان." }
        return payload
    }

    private fun encodeBase58(input: ByteArray): String {
        var num = BigInteger(1, input)
        val sb = StringBuilder()
        val base = BigInteger.valueOf(58)
        while (num > BigInteger.ZERO) {
            val divRem = num.divideAndRemainder(base)
            num = divRem[0]
            sb.append(BASE58_ALPHABET[divRem[1].toInt()])
        }
        for (b in input) {
            if (b.toInt() == 0) sb.append(BASE58_ALPHABET[0]) else break
        }
        return sb.reverse().toString()
    }

    private fun decodeBase58(input: String): ByteArray {
        var num = BigInteger.ZERO
        val base = BigInteger.valueOf(58)
        for (ch in input) {
            val idx = BASE58_ALPHABET.indexOf(ch)
            require(idx >= 0) { "حرف غير مسموح في Base58: $ch" }
            num = num.multiply(base).add(BigInteger.valueOf(idx.toLong()))
        }
        val rawBytes = num.toByteArray()
        val stripped = if (rawBytes.size > 1 && rawBytes[0].toInt() == 0) {
            rawBytes.copyOfRange(1, rawBytes.size)
        } else {
            rawBytes
        }
        var leadingZeros = 0
        for (ch in input) {
            if (ch == BASE58_ALPHABET[0]) leadingZeros++ else break
        }
        return ByteArray(leadingZeros) + stripped
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }
}
