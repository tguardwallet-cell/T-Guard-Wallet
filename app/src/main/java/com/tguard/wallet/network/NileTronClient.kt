package com.tguard.wallet.network

import com.tguard.wallet.model.NetworkEnv
import com.tguard.wallet.model.TxDirection
import com.tguard.wallet.model.TxStatus
import com.tguard.wallet.model.WalletBalances
import com.tguard.wallet.model.WalletTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL

class NileTronClient(
    private val env: NetworkEnv = NetworkEnv.NILE_TESTNET
) {
    private val sunScale = BigDecimal("1000000")

    suspend fun fetchBalances(tronAddress: String): Result<WalletBalances> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanAddr = tronAddress.trim()
            val accountJson = postJson(
                urlStr = "${env.fullNodeUrl}/wallet/getaccount",
                body = JSONObject().apply {
                    put("address", cleanAddr)
                    put("visible", true)
                }
            )
            val balanceSun = accountJson.optLong("balance", 0L)
            val trxAmount = BigDecimal.valueOf(balanceSun).divide(sunScale, 6, RoundingMode.DOWN)

            val usdtAmount = fetchTrc20Balance(
                ownerBase58 = cleanAddr,
                contractBase58 = env.usdtContractBase58
            )

            WalletBalances(
                trxAmount = trxAmount,
                usdtAmount = usdtAmount
            )
        }
    }

    private fun fetchTrc20Balance(ownerBase58: String, contractBase58: String): BigDecimal {
        val ownerHex20 = base58AddressToHex20(ownerBase58)
        val paddedParam = ownerHex20.padStart(64, '0')
        val parameterHex = "70a08231$paddedParam"

        val resp = postJson(
            urlStr = "${env.fullNodeUrl}/wallet/triggerconstantcontract",
            body = JSONObject().apply {
                put("owner_address", ownerBase58)
                put("contract_address", contractBase58)
                put("function_selector", "balanceOf(address)")
                put("parameter", parameterHex)
                put("visible", true)
            }
        )

        val constantResult: JSONArray = resp.optJSONArray("constant_result") ?: return BigDecimal.ZERO
        if (constantResult.length() == 0) return BigDecimal.ZERO
        val rawHex = constantResult.optString(0, "").trim()
        if (rawHex.isEmpty()) return BigDecimal.ZERO

        val rawUnits = BigInteger(rawHex, 16)
        return BigDecimal(rawUnits).divide(sunScale, 6, RoundingMode.DOWN)
    }

    suspend fun fetchRecentTransactions(tronAddress: String): Result<List<WalletTransaction>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanAddr = tronAddress.trim()
                val url = URL("${env.fullNodeUrl}/v1/accounts/$cleanAddr/transactions?limit=20")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("Accept", "application/json")
                }
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val root = JSONObject(responseText)
                val dataArr = root.optJSONArray("data") ?: JSONArray()
                val result = mutableListOf<WalletTransaction>()

                for (i in 0 until dataArr.length()) {
                    val item = dataArr.optJSONObject(i) ?: continue
                    val txId = item.optString("txID", "")
                    val blockTs = item.optLong("block_timestamp", 0L)
                    val retArr = item.optJSONArray("ret")
                    val contractRet = retArr?.optJSONObject(0)?.optString("contractRet", "") ?: ""
                    val status = when (contractRet) {
                        "SUCCESS" -> TxStatus.CONFIRMED
                        "" -> TxStatus.PENDING
                        else -> TxStatus.FAILED
                    }

                    val rawData = item.optJSONObject("raw_data")
                    val contractArr = rawData?.optJSONArray("contract")
                    val firstContract = contractArr?.optJSONObject(0)
                    val type = firstContract?.optString("type", "") ?: ""
                    val valueObj = firstContract?.optJSONObject("parameter")?.optJSONObject("value")

                    if (type == "TransferContract" && valueObj != null) {
                        val ownerHex = valueObj.optString("owner_address", "")
                        val toHex = valueObj.optString("to_address", "")
                        val amountSun = valueObj.optLong("amount", 0L)
                        val amountTrx = BigDecimal.valueOf(amountSun).divide(sunScale, 6, RoundingMode.DOWN)
                        val isOutgoing = hex41ToBase58(ownerHex).equals(cleanAddr, ignoreCase = true)

                        result.add(
                            WalletTransaction(
                                txId = txId,
                                assetSymbol = "TRX",
                                amount = amountTrx,
                                direction = if (isOutgoing) TxDirection.OUTGOING else TxDirection.INCOMING,
                                status = status,
                                counterPartyAddress = if (isOutgoing) hex41ToBase58(toHex) else hex41ToBase58(ownerHex),
                                timestampMillis = blockTs
                            )
                        )
                    }
                }
                result
            }
        }

    private fun postJson(urlStr: String, body: JSONObject): JSONObject {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        BufferedOutputStream(conn.outputStream).use { out ->
            out.write(body.toString().toByteArray(Charsets.UTF_8))
            out.flush()
        }
        val responseText = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        return JSONObject(responseText)
    }

    private fun base58AddressToHex20(base58: String): String {
        val alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
        var num = BigInteger.ZERO
        val base = BigInteger.valueOf(58)
        for (ch in base58) {
            val idx = alphabet.indexOf(ch)
            require(idx >= 0) { "عنوان Base58 غير صالح." }
            num = num.multiply(base).add(BigInteger.valueOf(idx.toLong()))
        }
        val bytes = num.toByteArray()
        val stripped = if (bytes.size > 1 && bytes[0].toInt() == 0) bytes.copyOfRange(1, bytes.size) else bytes
        var leadingZeros = 0
        for (ch in base58) {
            if (ch == alphabet[0]) leadingZeros++ else break
        }
        val decoded = ByteArray(leadingZeros) + stripped
        require(decoded.size >= 21) { "طول العنوان غير صالح." }
        val addr20 = decoded.copyOfRange(1, 21)
        return addr20.joinToString("") { "%02x".format(it) }
    }

    private fun hex41ToBase58(hex41: String): String {
        val clean = hex41.removePrefix("0x").removePrefix("0X").lowercase()
        if (clean.length != 42 || !clean.startsWith("41")) return hex41
        val payload = hexStringToByteArray(clean)
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val checksum = md.digest(md.digest(payload)).copyOfRange(0, 4)
        val full = payload + checksum

        val alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
        var num = BigInteger(1, full)
        val base = BigInteger.valueOf(58)
        val sb = StringBuilder()
        while (num > BigInteger.ZERO) {
            val qr = num.divideAndRemainder(base)
            num = qr[0]
            sb.append(alphabet[qr[1].toInt()])
        }
        for (b in full) {
            if (b.toInt() == 0) sb.append(alphabet[0]) else break
        }
        return sb.reverse().toString()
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
}
