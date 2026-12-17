package com.tguard.wallet.core

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/** On-chain swaps through the SunSwap V2 router. Everything is built and signed on the phone. */
object Swap {
    const val ROUTER = "TKzxdSv2FZKQrEqkKVgp5DcwEXBEKMg2Ax"
    const val TRX = "TRX"
    const val FEE_PCT = 0.003                     // T-Guard service fee: 0.3% of the swapped value, paid in TRX
    const val APPROVE_FEE_LIMIT = 50_000_000L     // max TRX the network may burn: approve
    const val SWAP_FEE_LIMIT = 150_000_000L       //                                swap

    val TRX_TOKEN = Token(TRX, "TRX", "TRON", 6, true)
    val USDT_TOKEN = Token(Tron.USDT, "USDT", "Tether USD", 6, true)

    fun path(from: Token, to: Token): List<String> {
        val a = if (from.contract == TRX) Tokens.WTRX else from.contract
        val b = if (to.contract == TRX) Tokens.WTRX else to.contract
        return if (a == Tokens.WTRX || b == Tokens.WTRX) listOf(a, b) else listOf(a, Tokens.WTRX, b)
    }

    /** raw output for raw input, or null when there is no pool / route */
    suspend fun amountOut(owner: String, amountIn: BigInteger, p: List<String>): BigInteger? {
        if (amountIn.signum() <= 0) return null
        val r = Tron.constant(owner, ROUTER, "getAmountsOut(uint256,address[])", Abi.encode(listOf(Abi.Arg.U(amountIn), Abi.Arg.AList(p))))
        return r.hex?.let { Abi.uintArray(it).lastOrNull() }?.takeIf { it.signum() > 0 }
    }

    suspend fun allowance(owner: String, token: String): BigInteger =
        Tron.constant(owner, token, "allowance(address,address)", Abi.encode(listOf(Abi.Arg.A(owner), Abi.Arg.A(ROUTER)))).hex?.let { Abi.uint(it) } ?: BigInteger.ZERO

    data class Quote(
        val from: Token, val to: Token, val amountIn: BigInteger, val out: BigInteger, val minOut: BigInteger,
        val slippage: Double, val feeTrx: Double, val needApprove: Boolean, val approveReset: Boolean,
        val networkSun: Long, val trxNeededSun: Long, val trxHaveSun: Long, val route: List<String>
    ) {
        val enoughTrx get() = trxHaveSun >= trxNeededSun
        fun outHuman(): BigDecimal = to.human(out)
        fun minHuman(): BigDecimal = to.human(minOut)
        fun inHuman(): BigDecimal = from.human(amountIn)
        fun rate(): BigDecimal = if (amountIn.signum() == 0) BigDecimal.ZERO else outHuman().divide(inHuman(), 8, RoundingMode.HALF_UP)
    }

    class NoRoute : Exception("no_route")

    /** Full quote: price, minimum received, service fee and the real network cost for this account. */
    suspend fun quote(owner: String, from: Token, to: Token, amountIn: BigInteger, slippage: Double, trxHaveSun: Long, exempt: Boolean): Quote {
        val p = path(from, to)
        val out = amountOut(owner, amountIn, p) ?: throw NoRoute()
        val minOut = BigDecimal(out).multiply(BigDecimal.valueOf(1 - slippage)).setScale(0, RoundingMode.DOWN).toBigInteger().max(BigInteger.ONE)

        // service fee = 0.3% of the TRX value of what is sold
        val trxValueSun: BigInteger = when {
            from.contract == TRX -> amountIn
            to.contract == TRX -> out
            else -> amountOut(owner, amountIn, listOf(from.contract, Tokens.WTRX)) ?: BigInteger.ZERO
        }
        val feeTrx = if (exempt) 0.0 else Math.ceil(trxValueSun.toDouble() / 1e6 * FEE_PCT * 100) / 100.0

        // allowance (tokens only)
        var needApprove = false; var reset = false
        if (from.contract != TRX) {
            val al = allowance(owner, from.contract)
            if (al < amountIn) { needApprove = true; reset = al.signum() > 0 }
        }

        // network cost: simulate when possible, otherwise use the usual figures
        val res = try { Tron.resources(owner) } catch (_: Exception) { null }
        var energyLeft = res?.energyFree ?: 0L
        var bwLeft = res?.bwFree ?: 0L
        val energyFee = Tron.energyFeeSun()
        fun burn(energy: Long, bytes: Long): Long {
            val e = maxOf(0L, energy - energyLeft); energyLeft = maxOf(0L, energyLeft - energy)
            val b = if (bwLeft >= bytes) { bwLeft -= bytes; 0L } else bytes * 1000L
            return e * energyFee + b
        }
        var net = 0L
        if (needApprove) {
            val e = Tron.constant(owner, from.contract, "approve(address,uint256)", Abi.encode(listOf(Abi.Arg.A(ROUTER), Abi.Arg.U(amountIn)))).let { if (it.hex != null) it.energy else 0L }.takeIf { it > 0 } ?: 35_000L
            net += burn(e, 320) * (if (reset) 2 else 1)
        }
        val deadline = BigInteger.valueOf(System.currentTimeMillis() / 1000 + 600)
        val (sig, args, cv) = swapCall(from, to, amountIn, minOut, p, owner, deadline)
        val swapEnergy = (if (!needApprove) Tron.constant(owner, ROUTER, sig, Abi.encode(args), cv).let { if (it.hex != null) it.energy else 0L } else 0L).takeIf { it > 0 }
            ?: if (p.size == 2) 130_000L else 210_000L
        net += burn(swapEnergy * 11 / 10, 420)
        if (feeTrx > 0) net += burn(0, 270)

        val feeSun = Tron.trxToSun(BigDecimal.valueOf(feeTrx))
        val needed = net + feeSun + (if (from.contract == TRX) amountIn.toLong() else 0L)
        return Quote(from, to, amountIn, out, minOut, slippage, feeTrx, needApprove, reset, net, needed, trxHaveSun, p)
    }

    private fun swapCall(from: Token, to: Token, amountIn: BigInteger, minOut: BigInteger, p: List<String>, owner: String, deadline: BigInteger): Triple<String, List<Abi.Arg>, Long> =
        when {
            from.contract == TRX -> Triple("swapExactETHForTokens(uint256,address[],address,uint256)",
                listOf(Abi.Arg.U(minOut), Abi.Arg.AList(p), Abi.Arg.A(owner), Abi.Arg.U(deadline)), amountIn.toLong())
            to.contract == TRX -> Triple("swapExactTokensForETH(uint256,uint256,address[],address,uint256)",
                listOf(Abi.Arg.U(amountIn), Abi.Arg.U(minOut), Abi.Arg.AList(p), Abi.Arg.A(owner), Abi.Arg.U(deadline)), 0L)
            else -> Triple("swapExactTokensForTokens(uint256,uint256,address[],address,uint256)",
                listOf(Abi.Arg.U(amountIn), Abi.Arg.U(minOut), Abi.Arg.AList(p), Abi.Arg.A(owner), Abi.Arg.U(deadline)), 0L)
        }

    class Failed(val step: String, msg: String, val txid: String = "") : Exception(msg)

    /**
     * approve (exactly the amount, never "unlimited") -> wait -> swap -> wait.
     * Returns the swap txid and whether the chain confirmed it (false = still pending after the wait).
     */
    suspend fun execute(w: StoredWallet, q: Quote, progress: (String) -> Unit): Pair<String, Boolean> {
        if (q.from.contract != TRX && q.needApprove) {
            if (q.approveReset) {
                progress("approve")
                val id0 = Tron.trigger(w, q.from.contract, Abi.call("approve(address,uint256)", Abi.Arg.A(ROUTER), Abi.Arg.U(BigInteger.ZERO)), 0, APPROVE_FEE_LIMIT)
                val st0 = Tron.waitTx(id0)
                if (st0 != "SUCCESS") throw Failed("approve", st0 ?: "timeout", id0)
            }
            progress("approve")
            val id = Tron.trigger(w, q.from.contract, Abi.call("approve(address,uint256)", Abi.Arg.A(ROUTER), Abi.Arg.U(q.amountIn)), 0, APPROVE_FEE_LIMIT)
            val st = Tron.waitTx(id)
            if (st != "SUCCESS") throw Failed("approve", st ?: "timeout", id)
        }
        progress("swap")
        val deadline = BigInteger.valueOf(System.currentTimeMillis() / 1000 + 600)
        val (sig, args, cv) = swapCall(q.from, q.to, q.amountIn, q.minOut, q.route, w.address, deadline)
        val data = Abi.selector(sig) + Abi.encode(args)
        val id = Tron.trigger(w, ROUTER, data, cv, SWAP_FEE_LIMIT)
        progress("confirm")
        return when (val st = Tron.waitTx(id)) {
            "SUCCESS" -> id to true
            null -> id to false
            else -> throw Failed("swap", st, id)
        }
    }
}
