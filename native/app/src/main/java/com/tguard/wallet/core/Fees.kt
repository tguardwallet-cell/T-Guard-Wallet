package com.tguard.wallet.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil

/** Service fee: 0.5% of USDT sends up to 5,000 USDT, a flat 25 USDT above; 1 TRX on TRX sends. Always paid in TRX. */
object Fees {
    var feePercent = 0.005; var tierLimit = 5000.0; var flatFee = 25.0
    const val TRX_SEND_FEE = 1.0

    suspend fun loadConfig() {
        try {
            val o = Api.get("/api/fee-config")
            fun clamp(v: Double, lo: Double, hi: Double, d: Double) = if (v.isFinite()) v.coerceIn(lo, hi) else d
            feePercent = clamp(o.optDouble("feePercent", Double.NaN), 0.0, 0.01, feePercent)       // the server can tune the fee,
            tierLimit = clamp(o.optDouble("tierLimit", Double.NaN), 100.0, 100_000.0, tierLimit)  // never beyond these caps,
            flatFee = clamp(o.optDouble("flatFee", Double.NaN), 0.0, 50.0, flatFee)               // and never who receives it
        } catch (_: Exception) {}
    }

    fun usdtFeeUsd(amount: Double): Double {
        if (amount <= 0) return 0.0
        val raw = if (amount <= tierLimit) amount * feePercent else flatFee
        return Math.round(raw * 100) / 100.0
    }

    /** USD -> TRX rounded UP to 0.01 TRX; 0 when the price is unknown or absurd (the send is then blocked). */
    fun usdToTrx(usd: Double, trxPrice: Double?): Double {
        if (usd <= 0) return 0.0
        if (trxPrice == null || trxPrice !in 0.02..5.0) return 0.0
        return ceil(usd / trxPrice * 100) / 100.0
    }

    // -------- fees that could not be collected after a successful send: remembered and shown on the next send
    data class Pending(val trx: Double, val txid: String, val ts: Long)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("tg_fees_v1", Context.MODE_PRIVATE)

    fun pending(ctx: Context, addr: String): List<Pending> = try {
        val a = JSONArray(prefs(ctx).getString(addr, "[]"))
        (0 until a.length()).map { a.getJSONObject(it) }.map { Pending(it.getDouble("trx"), it.optString("txid"), it.optLong("ts")) }.filter { it.trx > 0 && it.trx < 100_000 }
    } catch (_: Exception) { emptyList() }

    fun savePending(ctx: Context, addr: String, list: List<Pending>) {
        val a = JSONArray(); list.forEach { a.put(JSONObject().put("trx", it.trx).put("txid", it.txid).put("ts", it.ts)) }
        prefs(ctx).edit().apply { if (list.isEmpty()) remove(addr) else putString(addr, a.toString()) }.apply()
    }

    fun pendingTotal(ctx: Context, addr: String) = Math.round(pending(ctx, addr).sumOf { it.trx } * 1e6) / 1e6
}
