package com.tguard.wallet.crypto

import org.bouncycastle.crypto.digests.KeccakDigest
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.params.ECDomainParameters
import org.bouncycastle.crypto.params.ECPrivateKeyParameters
import org.bouncycastle.crypto.signers.ECDSASigner
import org.bouncycastle.crypto.signers.HMacDSAKCalculator
import org.bouncycastle.jce.ECNamedCurveTable
import org.bouncycastle.jce.spec.ECNamedCurveParameterSpec
import org.bouncycastle.math.ec.ECPoint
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

    fun generateEntropy128Bits(): ByteArray {
        val entropy = ByteArray(16)
        secureRandom.nextBytes(entropy)
        return entropy
    }

    fun pickRandomConfirmationIndices(wordCount: Int = 12, pickCount: Int = 3): List<Int> {
        require(wordCount >= pickCount && pickCount > 0)
        return (0 until wordCount).shuffled(secureRandom).take(pickCount).sorted()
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

        val uncompressedPub = qPoint.getEncoded(false)
        val pubWithoutPrefix = uncompressedPub.copyOfRange(1, uncompressedPub.size)
        val keccakHash = keccak256(pubWithoutPrefix)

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

    fun signTransactionHex(privateKeyHex: String, txIdHex: String): String {
        val cleanPriv = validatePrivateKeyHex(privateKeyHex)
        val cleanTxId = txIdHex.trim().removePrefix("0x").removePrefix("0X").lowercase()
        require(cleanTxId.length == 64 && cleanTxId.matches(Regex("^[0-9a-fA-F]{64}$"))) {
            "معرّف المعاملة (txID) يجب أن يكون 64 حرفاً ست عشرياً."
        }

        val privKey = BigInteger(cleanPriv, 16)
        val digestBytes = hexStringToByteArray(cleanTxId)
        val halfN = domainParams.n.shiftRight(1)

        val signer = ECDSASigner(HMacDSAKCalculator(SHA256Digest()))
        signer.init(true, ECPrivateKeyParameters(privKey, domainParams))

        val signature = signer.generateSignature(digestBytes)
        var r = signature[0]
        var s = signature[1]

        var recId = -1
        val pubKeyPoint = domainParams.g.multiply(privKey).normalize()
        for (i in 0..3) {
            val candidate = recoverPublicKeyPoint(i, r, s, digestBytes)
            if (candidate != null && candidate.normalize() == pubKeyPoint) {
                recId = i
                break
            }
        }
        require(recId >= 0) { "تعذر تحديد معامل الاسترداد (recovery id) للتوقيع." }

        // TIP-935: فرض Low-S وتحديث recovery id عند قلب s
        if (s > halfN) {
            s = domainParams.n.subtract(s)
            recId = recId xor 1
        }

        val out = ByteArray(65)
        val rBytes = r.toUnsigned32Bytes()
        val sBytes = s.toUnsigned32Bytes()
        System.arraycopy(rBytes, 0, out, 0, 32)
        System.arraycopy(sBytes, 0, out, 32, 32)
        out[64] = recId.toByte()

        return out.toHexString()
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

    private fun recoverPublicKeyPoint(
        recId: Int,
        r: BigInteger,
        s: BigInteger,
        messageHash: ByteArray
    ): ECPoint? {
        val n = domainParams.n
        val i = BigInteger.valueOf((recId / 2).toLong())
        val x = r.add(i.multiply(n))
        val curve = domainParams.curve
        val prime = curve.field.characteristic
        if (x >= prime) return null

        val decompressYOdd = (recId and 1) == 1
        val xFieldElem = curve.fromBigInteger(x)
        val rhs = xFieldElem.square().add(curve.a).multiply(xFieldElem).add(curve.b)
        val yFieldElem = rhs.sqrt() ?: return null
        val yEven = yFieldElem.toBigInteger().testBit(0).not()
        val y = if (yEven == decompressYOdd) {
            curve.fromBigInteger(prime.subtract(yFieldElem.toBigInteger()))
        } else {
            yFieldElem
        }

        val rPoint = curve.createPoint(xFieldElem.toBigInteger(), y.toBigInteger()).normalize()
        if (!rPoint.multiply(n).isInfinity) return null

        val e = BigInteger(1, messageHash)
        val rInv = r.modInverse(n)
        val srInv = rInv.multiply(s).mod(n)
        val eNegInv = n.subtract(e).multiply(rInv).mod(n)
        return domainParams.g.multiply(eNegInv).add(rPoint.multiply(srInv))
    }

    private fun BigInteger.toUnsigned32Bytes(): ByteArray {
        val raw = this.toByteArray()
        val out = ByteArray(32)
        if (raw.size >= 32) {
            System.arraycopy(raw, raw.size - 32, out, 0, 32)
        } else {
            System.arraycopy(raw, 0, out, 32 - raw.size, raw.size)
        }
        return out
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

    private fun hexStringToByteArray(s: String): ByteArray {
        val len = s.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(s[i], 16) shl 4) + Character.digit(s[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }
}
