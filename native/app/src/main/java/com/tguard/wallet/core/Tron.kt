package com.tguard.wallet.core

import com.google.protobuf.ByteString
import org.json.JSONObject
import wallet.core.java.AnySigner
import wallet.core.jni.CoinType
import wallet.core.jni.HDWallet
import wallet.core.jni.proto.Tron as TronProto
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.security.MessageDigest

object Tron {
    const val USDT = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t"
    const val FEE_WALLET = "TDdBpp4B9LFNAgPqPpBab18fBgMGX4eRgJ"
    const val USDT_FEE_LIMIT_SUN = 50_000_000L        // max TRX the network may burn for one USDT transfer
    private const val B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

    // ------------------------------------------------------------ addresses
    private fun sha256(b: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(b)

    /** 21 bytes (0x41 + 20) or null when the address is not a valid TRON address (checksum included). */
    fun decode(addr: String): ByteArray? {
        val s = addr.trim()
        if (s.length != 34 || s[0] != 'T') return null
        var n = BigInteger.ZERO
        for (ch in s) { val i = B58.indexOf(ch); if (i < 0) return null; n = n.multiply(BigInteger.valueOf(58)).add(BigInteger.valueOf(i.toLong())) }
        var raw = n.toByteArray()
        if (raw.size > 25) raw = raw.copyOfRange(raw.size - 25, raw.size)
        if (raw.size < 25) raw = ByteArray(25 - raw.size) + raw
        val payload = raw.copyOfRange(0, 21)
        if (payload[0] != 0x41.toByte()) return null
        val chk = sha256(sha256(payload)).copyOfRange(0, 4)
        return if (chk.contentEquals(raw.copyOfRange(21, 25))) payload else null
    }
    fun isValid(addr: String) = decode(addr) != null

    /** 21-byte (0x41...) address -> base58check "T..." */
    fun encode(payload: ByteArray): String {
        val full = payload + sha256(sha256(payload)).copyOfRange(0, 4)
        var n = BigInteger(1, full); val sb = StringBuilder(); val f = BigInteger.valueOf(58)
        while (n.signum() > 0) { val qr = n.divideAndRemainder(f); sb.append(B58[qr[1].toInt()]); n = qr[0] }
        for (b in full) { if (b.toInt() == 0) sb.append('1') else break }
        return sb.reverse().toString()
    }
    fun fromHex(h: String): String = try { if (h.length == 42 && h.startsWith("41")) encode(unhex(h)) else h } catch (_: Exception) { h }

    fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    fun unhex(h: String): ByteArray = Engine.hexToBytes(h)

    // ------------------------------------------------------------ units
    fun sunToTrx(sun: Long): BigDecimal = BigDecimal.valueOf(sun).movePointLeft(6)
    fun trxToSun(trx: BigDecimal): Long = trx.movePointRight(6).setScale(0, RoundingMode.DOWN).longValueExact()
    fun usdtToRaw(v: BigDecimal): BigInteger = v.movePointRight(6).setScale(0, RoundingMode.DOWN).toBigIntegerExact()
    fun rawToUsdt(v: BigInteger): BigDecimal = BigDecimal(v).movePointLeft(6)

    // ------------------------------------------------------------ reads
    data class Account(val exists: Boolean, val trxSun: Long, val usdtRaw: BigInteger, val tokens: Map<String, BigInteger> = emptyMap())

    suspend fun account(addr: String): Account {
        val arr = Api.get("/v1/accounts/$addr").optJSONArray("data")
        if (arr == null || arr.length() == 0) return Account(false, 0, BigInteger.ZERO)
        val a = arr.getJSONObject(0)
        val tokens = HashMap<String, BigInteger>()
        a.optJSONArray("trc20")?.let { list -> for (i in 0 until list.length()) { val o = list.getJSONObject(i); o.keys().forEach { k -> o.optString(k).toBigIntegerOrNull()?.let { tokens[k] = it } } } }
        return Account(true, a.optLong("balance", 0), tokens[USDT] ?: BigInteger.ZERO, tokens)
    }

    data class Price(val usd: Double, val change24h: Double, val high: Double, val low: Double, val volume: Double)
    suspend fun price(): Price? = try {
        val o = Api.get("/api/price")
        val p = o.optDouble("lastPrice", Double.NaN)
        if (p.isFinite() && p in 0.02..5.0) Price(p, o.optDouble("priceChangePercent", 0.0), o.optDouble("highPrice", 0.0),
            o.optDouble("lowPrice", 0.0), o.optDouble("quoteVolume", 0.0)) else null
    } catch (_: Exception) { null }

    data class Resources(val bwFree: Long, val bwLimit: Long, val energyFree: Long, val energyLimit: Long)
    suspend fun resources(addr: String): Resources? = try {
        val r = Api.post("/wallet/getaccountresource", JSONObject().put("address", addr).put("visible", true).toString())
        val bwLimit = r.optLong("freeNetLimit") + r.optLong("NetLimit")
        val bwUsed = r.optLong("freeNetUsed") + r.optLong("NetUsed")
        Resources(maxOf(0, bwLimit - bwUsed), bwLimit, maxOf(0, r.optLong("EnergyLimit") - r.optLong("EnergyUsed")), r.optLong("EnergyLimit"))
    } catch (_: Exception) { null }

    // ------------------------------------------------------------ history
    data class Tx(val id: String, val ts: Long, val token: String, val incoming: Boolean, val amount: BigDecimal,
                  val from: String, val to: String, val feeTrx: BigDecimal?, val ok: Boolean) {
        val peer get() = if (incoming) from else to
        /** tiny unsolicited deposits are a common address-poisoning trick */
        val dust get() = incoming && amount < BigDecimal("0.01")
    }

    suspend fun history(addr: String): List<Tx> {
        val out = ArrayList<Tx>()
        try {
            val a = Api.get("/v1/accounts/$addr/transactions/trc20?limit=50&contract_address=$USDT").optJSONArray("data")
            if (a != null) for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val dec = o.optJSONObject("token_info")?.optInt("decimals", 6) ?: 6
                val from = o.optString("from"); val to = o.optString("to")
                out += Tx(o.optString("transaction_id"), o.optLong("block_timestamp"), "USDT", to == addr,
                    BigDecimal(BigInteger(o.optString("value", "0").ifEmpty { "0" })).movePointLeft(dec), from, to, null, true)
            }
        } catch (_: Exception) {}
        try {
            val a = Api.get("/v1/accounts/$addr/transactions?limit=50").optJSONArray("data")
            if (a != null) for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val c = o.optJSONObject("raw_data")?.optJSONArray("contract")?.optJSONObject(0) ?: continue
                if (c.optString("type") != "TransferContract") continue
                val v = c.optJSONObject("parameter")?.optJSONObject("value") ?: continue
                val from = fromHex(v.optString("owner_address")); val to = fromHex(v.optString("to_address"))
                val ret = o.optJSONArray("ret")?.optJSONObject(0)
                out += Tx(o.optString("txID"), o.optLong("block_timestamp"), "TRX", to == addr, sunToTrx(v.optLong("amount")),
                    from, to, ret?.optLong("fee", 0)?.let { sunToTrx(it) }, (ret?.optString("contractRet", "SUCCESS") ?: "SUCCESS") == "SUCCESS")
            }
        } catch (_: Exception) {}
        return out.distinctBy { it.id + it.token + it.to }.sortedByDescending { it.ts }
    }

    private var params: Map<String, Long>? = null
    suspend fun energyFeeSun(): Long = chainParams()["getEnergyFee"] ?: 100L
    private suspend fun chainParams(): Map<String, Long> {
        params?.let { return it }
        val m = HashMap<String, Long>()
        try {
            val arr = Api.post("/wallet/getchainparameters", "{}").optJSONArray("chainParameter")
            if (arr != null) for (i in 0 until arr.length()) arr.getJSONObject(i).let { if (it.has("value")) m[it.getString("key")] = it.getLong("value") }
        } catch (_: Exception) {}
        return m.also { if (it.isNotEmpty()) params = it }
    }

    // ------------------------------------------------------------ network fee estimate
    data class Estimate(val energy: Long, val energyBurnSun: Long, val bandwidthBurnSun: Long, val activationSun: Long, val exact: Boolean) {
        val totalSun get() = energyBurnSun + bandwidthBurnSun + activationSun
    }

    /** Real cost for THIS account right now: its free/staked energy and bandwidth are taken into account. */
    suspend fun estimate(usdt: Boolean, from: String, to: String, rawAmount: BigInteger, extraTrxTransfers: Int): Estimate {
        val p = chainParams()
        val energyFee = p["getEnergyFee"] ?: 100L
        val byteFee = p["getTransactionFee"] ?: 1000L
        val r = try { Api.post("/wallet/getaccountresource", JSONObject().put("address", from).put("visible", true).toString()) } catch (_: Exception) { JSONObject() }
        var freeBw = (r.optLong("freeNetLimit") - r.optLong("freeNetUsed")) + (r.optLong("NetLimit") - r.optLong("NetUsed"))
        val energyAvail = maxOf(0L, r.optLong("EnergyLimit") - r.optLong("EnergyUsed"))

        var energy = 0L; var exact = true; var activation = 0L
        val mainBytes: Long
        if (usdt) {
            mainBytes = 350
            energy = try {
                val param = hex(ByteArray(12) + decode(to)!!.copyOfRange(1, 21)) + rawAmount.toString(16).padStart(64, '0')
                val o = Api.post("/wallet/estimateenergy", JSONObject().put("owner_address", from).put("contract_address", USDT)
                    .put("function_selector", "transfer(address,uint256)").put("parameter", param).put("visible", true).toString())
                o.optLong("energy_required", 0)
            } catch (_: Exception) { 0L }
            if (energy <= 0) {   // simulation not possible (e.g. empty balance): use the usual USDT costs
                exact = false
                energy = if ((try { account(to).usdtRaw } catch (_: Exception) { BigInteger.ZERO }).signum() > 0) 65_000 else 131_000
            }
        } else {
            mainBytes = 270
            if (!(try { account(to).exists } catch (_: Exception) { true }))
                activation = (p["getCreateNewAccountFeeInSystemContract"] ?: 1_000_000L) + (p["getCreateAccountFee"] ?: 100_000L)
        }
        val energyBurn = maxOf(0L, energy - energyAvail) * energyFee
        var bwBurn = 0L
        for (bytes in listOf(mainBytes) + List(extraTrxTransfers) { 270L }) {
            if (freeBw >= bytes) freeBw -= bytes else bwBurn += bytes * byteFee
        }
        return Estimate(energy, energyBurn, bwBurn, activation, exact)
    }

    // ------------------------------------------------------------ build + sign + broadcast (all on the phone, Wallet Core)
    /** txid is set once the transaction was signed, so a later check can tell whether it reached the chain anyway. */
    class SendException(msg: String, val txid: String = "") : Exception(msg)

    fun privateKey(w: StoredWallet): ByteArray =
        if (w.kind == WalletKind.MNEMONIC) HDWallet(w.secret, "").getKeyForCoin(CoinType.TRON).data()
        else Engine.hexToBytes(w.secret.removePrefix("0x"))

    suspend fun sendTrx(w: StoredWallet, to: String, sun: Long): String {
        require(isValid(to) && sun > 0)
        return signAndBroadcast(w) { tx ->
            tx.setTransfer(TronProto.TransferContract.newBuilder().setOwnerAddress(w.address).setToAddress(to).setAmount(sun))
        }
    }

    suspend fun sendUsdt(w: StoredWallet, to: String, raw: BigInteger): String {
        require(isValid(to) && raw.signum() > 0)
        return signAndBroadcast(w) { tx ->
            tx.setFeeLimit(USDT_FEE_LIMIT_SUN)
            tx.setTransferTrc20Contract(TronProto.TransferTRC20Contract.newBuilder()
                .setContractAddress(USDT).setOwnerAddress(w.address).setToAddress(to)
                .setAmount(ByteString.copyFrom(raw.toByteArray())))
        }
    }

    private suspend fun signAndBroadcast(w: StoredWallet, fill: (TronProto.Transaction.Builder) -> Unit): String {
        val raw = Api.get("/wallet/getnowblock").getJSONObject("block_header").getJSONObject("raw_data")
        val header = TronProto.BlockHeader.newBuilder()
            .setTimestamp(raw.getLong("timestamp"))
            .setTxTrieRoot(ByteString.copyFrom(unhex(raw.optString("txTrieRoot"))))
            .setParentHash(ByteString.copyFrom(unhex(raw.optString("parentHash"))))
            .setNumber(raw.getLong("number"))
            .setWitnessAddress(ByteString.copyFrom(unhex(raw.optString("witness_address"))))
            .setVersion(raw.optInt("version", 0))
            .build()
        val tx = TronProto.Transaction.newBuilder()
            .setTimestamp(System.currentTimeMillis())
            .setExpiration(raw.getLong("timestamp") + 10 * 60 * 1000)
            .setBlockHeader(header)
        fill(tx)
        val key = privateKey(w)
        val out = try {
            AnySigner.sign(TronProto.SigningInput.newBuilder().setTransaction(tx).setPrivateKey(ByteString.copyFrom(key)).build(),
                CoinType.TRON, TronProto.SigningOutput.parser())
        } finally { key.fill(0) }
        if (out.json.isNullOrEmpty() || out.errorMessage.isNotEmpty()) throw SendException("sign: " + out.errorMessage)
        val id = hex(out.id.toByteArray())
        val res = try { Api.post("/wallet/broadcasttransaction", out.json) } catch (e: Exception) { throw SendException("network: " + (e.message ?: ""), id) }
        if (!res.optBoolean("result", false)) {
            val m = res.optString("message", "")
            val text = if (m.matches(Regex("^[0-9a-fA-F]+$")) && m.length % 2 == 0) String(unhex(m), Charsets.UTF_8) else m
            throw SendException(listOf(res.optString("code", ""), text).filter { it.isNotEmpty() }.joinToString(": ").ifEmpty { "broadcast_failed" }, id)
        }
        return id
    }

    /** Calls a smart contract on any app-built transaction (approve / swap). Signed on the phone. */
    suspend fun trigger(w: StoredWallet, contract: String, data: ByteArray, callValueSun: Long, feeLimitSun: Long): String {
        require(isValid(contract) && feeLimitSun > 0 && callValueSun >= 0)
        return signAndBroadcast(w) { tx ->
            tx.setFeeLimit(feeLimitSun)
            tx.setTriggerSmartContract(TronProto.TriggerSmartContract.newBuilder()
                .setOwnerAddress(w.address).setContractAddress(contract).setCallValue(callValueSun)
                .setData(ByteString.copyFrom(data)))
        }
    }

    /** Read-only contract call. Returns (result hex or null when reverted, energy used). */
    data class Const(val hex: String?, val energy: Long)
    suspend fun constant(owner: String, contract: String, sig: String, params: ByteArray, callValueSun: Long = 0): Const {
        val o = Api.post("/wallet/triggerconstantcontract", JSONObject().put("owner_address", owner).put("contract_address", contract)
            .put("function_selector", sig).put("parameter", hex(params)).put("call_value", callValueSun).put("visible", true).toString())
        val ok = o.optJSONObject("result")?.optBoolean("result", false) == true && o.optJSONObject("transaction")?.optJSONArray("ret")?.optJSONObject(0)?.optString("ret", "") != "FAILED"
        val res = o.optJSONArray("constant_result")?.optString(0)
        return Const(if (ok && !res.isNullOrEmpty()) res else null, o.optLong("energy_used", 0))
    }

    /** null = not on chain yet (or unknown), otherwise the contract result: SUCCESS, REVERT, OUT_OF_ENERGY... */
    suspend fun txStatus(txid: String): String? = try {
        val o = Api.post("/wallet/gettransactionbyid", JSONObject().put("value", txid).toString())
        if (!o.has("txID")) null else o.optJSONArray("ret")?.optJSONObject(0)?.optString("contractRet")?.ifEmpty { null }
    } catch (_: Exception) { null }

    /** waits until the transaction is in a block; null on timeout */
    suspend fun waitTx(txid: String, timeoutMs: Long = 90_000): String? {
        val end = System.currentTimeMillis() + timeoutMs
        kotlinx.coroutines.delay(3_000)
        while (System.currentTimeMillis() < end) {
            txStatus(txid)?.let { return it }
            kotlinx.coroutines.delay(3_000)
        }
        return null
    }

    suspend fun txLanded(txid: String): Boolean? = try {
        val o = Api.post("/wallet/gettransactionbyid", JSONObject().put("value", txid).toString())
        if (!o.has("txID")) false else o.optJSONArray("ret")?.optJSONObject(0)?.optString("contractRet") == "SUCCESS"
    } catch (_: Exception) { null }
}
