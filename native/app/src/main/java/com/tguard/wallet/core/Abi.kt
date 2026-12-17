package com.tguard.wallet.core

import wallet.core.jni.Hash
import java.math.BigInteger

/** Minimal Solidity ABI encoder/decoder for the few calls the wallet makes (TRC20 + SunSwap V2 router). */
object Abi {
    /** Known selectors: the app refuses to build a call if Wallet Core's keccak ever disagrees with these. */
    private val KNOWN = mapOf(
        "approve(address,uint256)" to "095ea7b3",
        "allowance(address,address)" to "dd62ed3e",
        "name()" to "06fdde03", "symbol()" to "95d89b41", "decimals()" to "313ce567",
        "getAmountsOut(uint256,address[])" to "d06ca61f",
        "swapExactETHForTokens(uint256,address[],address,uint256)" to "7ff36ab5",
        "swapExactTokensForETH(uint256,uint256,address[],address,uint256)" to "18cbafe5",
        "swapExactTokensForTokens(uint256,uint256,address[],address,uint256)" to "38ed1739",
    )

    fun selector(sig: String): ByteArray {
        val s = Hash.keccak256(sig.toByteArray(Charsets.US_ASCII)).copyOfRange(0, 4)
        val k = KNOWN[sig]
        check(k == null || Tron.hex(s) == k) { "selector mismatch" }
        return s
    }

    sealed class Arg {
        class U(val v: BigInteger) : Arg()
        class A(val addr: String) : Arg()
        class AList(val addrs: List<String>) : Arg()
    }

    private fun word(v: BigInteger): ByteArray {
        require(v.signum() >= 0)
        val b = v.toByteArray().let { if (it.size > 32) it.copyOfRange(it.size - 32, it.size) else it }
        require(v.bitLength() <= 256)
        return ByteArray(32 - b.size) + b
    }
    private fun addrWord(a: String): ByteArray = ByteArray(12) + (Tron.decode(a) ?: throw IllegalArgumentException("bad address")).copyOfRange(1, 21)

    /** ABI-encodes the arguments (no selector). Dynamic arrays go to the tail. */
    fun encode(args: List<Arg>): ByteArray {
        val head = ArrayList<ByteArray>(); val tail = ArrayList<ByteArray>()
        var tailLen = 0
        val headLen = args.size * 32
        for (a in args) when (a) {
            is Arg.U -> head += word(a.v)
            is Arg.A -> head += addrWord(a.addr)
            is Arg.AList -> {
                head += word(BigInteger.valueOf((headLen + tailLen).toLong()))
                val t = word(BigInteger.valueOf(a.addrs.size.toLong())) + a.addrs.map { addrWord(it) }.fold(ByteArray(0)) { x, y -> x + y }
                tail += t; tailLen += t.size
            }
        }
        return (head + tail).fold(ByteArray(0)) { x, y -> x + y }
    }

    fun call(sig: String, vararg args: Arg): ByteArray = selector(sig) + encode(args.toList())

    // ---------------- decoding
    fun words(hex: String): List<BigInteger> {
        val h = hex.removePrefix("0x")
        return (0 until h.length / 64).map { BigInteger(h.substring(it * 64, it * 64 + 64), 16) }
    }
    fun uint(hex: String): BigInteger? = words(hex).firstOrNull()

    /** uint256[] return value -> list */
    fun uintArray(hex: String): List<BigInteger> {
        val w = words(hex); if (w.size < 2) return emptyList()
        val off = (w[0].toInt() / 32); val n = w.getOrNull(off)?.toInt() ?: return emptyList()
        if (n < 0 || off + 1 + n > w.size) return emptyList()
        return w.subList(off + 1, off + 1 + n)
    }

    /** string return value; also accepts old tokens that return bytes32 */
    fun string(hex: String): String? {
        val h = hex.removePrefix("0x")
        if (h.length == 64) return String(Tron.unhex(h).takeWhile { it.toInt() != 0 }.toByteArray(), Charsets.UTF_8).trim().ifEmpty { null }
        val w = words(h); if (w.size < 2) return null
        val off = w[0].toInt(); val len = w.getOrNull(off / 32)?.toInt() ?: return null
        val start = (off + 32) * 2
        if (len < 0 || len > 256 || start + len * 2 > h.length) return null
        return String(Tron.unhex(h.substring(start, start + len * 2)), Charsets.UTF_8).trim().ifEmpty { null }
    }
}
