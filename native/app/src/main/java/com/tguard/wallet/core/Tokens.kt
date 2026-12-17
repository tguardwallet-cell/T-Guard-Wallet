package com.tguard.wallet.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.net.URLEncoder

data class Token(
    val contract: String, val symbol: String, val name: String, val decimals: Int,
    val verified: Boolean, val featured: Boolean = false, val logo: String = "", val holders: Long = 0
) {
    fun human(raw: BigInteger): BigDecimal = BigDecimal(raw).movePointLeft(decimals)
    fun toRaw(v: BigDecimal): BigInteger = v.movePointRight(decimals).setScale(0, java.math.RoundingMode.DOWN).toBigIntegerExact()
}

/**
 * Token directory with scam protection:
 *  - a token that uses the name/symbol of a well-known coin but a different contract is blocked (impersonator),
 *  - live search results are kept only when verified by Tronscan or held by real users, and never when flagged,
 *  - a pasted contract is read from the chain and shown with an "unverified" warning.
 */
object Tokens {
    const val WTRX = "TNUC9Qb1rRpS5CbWLmNMxXBjyFoydXjWFR"

    private val PROTECTED = mapOf(
        "USDT" to Tron.USDT, "TETHER" to Tron.USDT, "TETHER USD" to Tron.USDT,
        "USDD" to "TPYmHEhy5n8TCEfYGqW2rPxsghSfzghPDn", "USDC" to "TEkxiTehnzSmSe2XqrBj4w32RUN966rdz8",
        "TUSD" to "TUpMhErZL2fhh4sVNULAbNKLokS4GjC1F4", "BTT" to "TAFjULxiVgT4qWk6UZwjqwZXTSaGaqnVp4",
        "SUN" to "TSSMHYeV2uE9qYH95DqyoCuNCzEL1NvU3S", "JST" to "TCFLL5dx5ZJdKnWuesXxi1VPwjLVmWZZy9",
        "WIN" to "TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7", "NFT" to "TFczxzPhnThNSqr5by8tvxsdCFRRz6cPNq",
        "WBTC" to "TXpw8XeWYeTUd4quDskoUqeQPowRh4jY65", "BTC" to "TXpw8XeWYeTUd4quDskoUqeQPowRh4jY65",
        "ETH" to "THb4CqiFdwNHsWsQCs4JhzwjMWys4aqCbF", "WTRX" to WTRX,
    )

    fun impersonator(symbol: String, name: String, contract: String): Boolean {
        val s = symbol.trim().uppercase(); val n = name.trim().uppercase()
        if (s == "TRX" || n == "TRON") return true
        PROTECTED[s]?.let { if (it != contract) return true }
        PROTECTED[n]?.let { if (it != contract) return true }
        return false
    }

    val BUILT_IN = listOf(
        Token("TPYmHEhy5n8TCEfYGqW2rPxsghSfzghPDn", "USDD", "Decentralized USD", 18, true, true),
        Token("TEkxiTehnzSmSe2XqrBj4w32RUN966rdz8", "USDC", "USD Coin", 6, true, true),
        Token("TXpw8XeWYeTUd4quDskoUqeQPowRh4jY65", "WBTC", "Wrapped Bitcoin", 8, true, true),
        Token("THb4CqiFdwNHsWsQCs4JhzwjMWys4aqCbF", "ETH", "Ethereum (TRON)", 18, true, true),
        Token("TSSMHYeV2uE9qYH95DqyoCuNCzEL1NvU3S", "SUN", "SUN Token", 18, true, true),
        Token("TCFLL5dx5ZJdKnWuesXxi1VPwjLVmWZZy9", "JST", "JUST", 18, true, true),
        Token("TAFjULxiVgT4qWk6UZwjqwZXTSaGaqnVp4", "BTT", "BitTorrent", 18, true, true),
        Token("TLa2f6VPqDgRE67v1736s7bJ8Ray5wYjU7", "WIN", "WINkLink", 6, true),
        Token("TFczxzPhnThNSqr5by8tvxsdCFRRz6cPNq", "NFT", "APENFT", 6, true),
        Token("TUpMhErZL2fhh4sVNULAbNKLokS4GjC1F4", "TUSD", "TrueUSD", 18, true),
    )

    private val CONTRACT_RE = Regex("^T[1-9A-HJ-NP-Za-km-z]{33}$")
    fun looksLikeContract(q: String) = CONTRACT_RE.matches(q.trim())

    // ---------------- directory (built-in + server featured + SunSwap list), logos
    @Volatile var directory: List<Token> = BUILT_IN
        private set

    suspend fun loadDirectory() {
        val map = LinkedHashMap<String, Token>(); BUILT_IN.forEach { map[it.contract] = it }
        try {   // featured list curated on our server (can only ADD tokens, never override the protected ones)
            val a = Api.getArray("/api/featured-tokens")
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                val c = o.optString("contract"); val s = o.optString("symbol"); val n = o.optString("name", s)
                if (!Tron.isValid(c) || c == Tron.USDT || s.isEmpty() || impersonator(s, n, c)) continue
                map[c] = (map[c] ?: Token(c, s, n, o.optInt("decimals", 6), true)).copy(featured = o.optBoolean("featured", true), logo = o.optString("logo").safeLogo())
            }
        } catch (_: Exception) {}
        // token directory from our server (SunSwap list + Tronscan top tokens); older endpoint as fallback
        for (path in listOf("/api/token-list", "/api/sunswap-tokens")) {
            val before = map.size
            try {
                val a = Api.getArray(path)
                for (i in 0 until a.length()) {
                    val o = a.optJSONObject(i) ?: continue
                    val c = listOf("address", "contract", "tokenAddress").map { o.optString(it) }.firstOrNull { it.isNotEmpty() } ?: continue
                    val s = o.optString("symbol"); val n = o.optString("name", s)
                    if (!Tron.isValid(c) || c == Tron.USDT || s.isEmpty() || impersonator(s, n, c)) continue
                    val logo = listOf("logoURI", "logoUrl", "logo").map { o.optString(it) }.firstOrNull { it.isNotEmpty() }.orEmpty().safeLogo()
                    val old = map[c]
                    map[c] = if (old != null) (if (old.logo.isEmpty()) old.copy(logo = logo) else old)
                             else Token(c, s.take(16), n.take(40), o.optInt("decimals", 6), o.optBoolean("verified", true), logo = logo)
                }
            } catch (_: Exception) {}
            if (map.size > before) break
        }
        directory = map.values.toList()
    }

    private fun String.safeLogo() = if (startsWith("https://") && length < 400) this else ""

    fun find(contract: String): Token? = directory.firstOrNull { it.contract == contract } ?: custom.firstOrNull { it.contract == contract }

    // ---------------- live search through our server (Tronscan), filtered for safety
    suspend fun search(q: String): List<Token> {
        val query = q.trim()
        if (query.length < 2 || !Regex("^[\\w .\\-]{2,64}$").matches(query)) return emptyList()
        val o = Api.get("/api/tronscan-search?query=" + URLEncoder.encode(query, "UTF-8"))
        val a = o.optJSONArray("tokens") ?: return emptyList()
        val out = ArrayList<Token>()
        for (i in 0 until a.length()) {
            val it = a.optJSONObject(i) ?: continue
            val c = it.optString("contractAddress"); val s = it.optString("abbr"); val n = it.optString("name", s)
            if (!Tron.isValid(c) || c == Tron.USDT || s.isEmpty() || impersonator(s, n, c)) continue
            val rep = it.optString("reputation", it.optString("level", "")).lowercase()
            if (rep in setOf("3", "4", "unsafe", "suspicious", "scam")) continue
            val verified = it.optBoolean("vip") || it.optBoolean("blueTag") || it.optBoolean("isTop")
            val holders = it.optLong("nrOfTokenHolders", 0)
            if (!verified && holders < 50) continue
            out += Token(c, s, n, it.optInt("decimal", 6), verified, logo = it.optString("imgUrl").safeLogo(), holders = holders)
        }
        return out
    }

    /** Tronscan's view of one contract (logo, verification, unsafe flag); null when unknown or unreachable */
    data class Info(val logo: String, val verified: Boolean, val unsafe: Boolean)
    suspend fun info(contract: String): Info? = try {
        val o = Api.get("/api/token-info?contract=" + contract)
        if (o.has("error")) null else Info(o.optString("logoURI").safeLogo(), o.optBoolean("verified"), o.optBoolean("unsafe"))
    } catch (_: Exception) { null }

    /** reads name/symbol/decimals straight from the contract */
    suspend fun lookup(contract: String, owner: String): Token? {
        if (!Tron.isValid(contract)) return null
        val e = ByteArray(0)
        val name = Tron.constant(owner, contract, "name()", e).hex?.let { Abi.string(it) } ?: return null
        val sym = Tron.constant(owner, contract, "symbol()", e).hex?.let { Abi.string(it) } ?: return null
        val dec = Tron.constant(owner, contract, "decimals()", e).hex?.let { Abi.uint(it) }?.toInt() ?: return null
        if (dec !in 0..36) return null
        return Token(contract, sym.take(16), name.take(40), dec, false)
    }

    // ---------------- tokens the user added to the wallet screen (stored on the phone only)
    private var prefs: android.content.SharedPreferences? = null
    @Volatile var custom: List<Token> = emptyList()
        private set

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences("tg_tokens_v1", Context.MODE_PRIVATE)
        custom = try {
            val a = JSONArray(prefs?.getString("enabled", "[]"))
            (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map {
                Token(it.getString("c"), it.getString("s"), it.getString("n"), it.getInt("d"), it.optBoolean("v"), logo = it.optString("l"))
            }.filter { Tron.isValid(it.contract) && !impersonator(it.symbol, it.name, it.contract) }
        } catch (_: Exception) { emptyList() }
    }

    private fun persist() {
        val a = JSONArray(); custom.forEach { a.put(JSONObject().put("c", it.contract).put("s", it.symbol).put("n", it.name).put("d", it.decimals).put("v", it.verified).put("l", it.logo)) }
        prefs?.edit()?.putString("enabled", a.toString())?.apply()
    }

    fun isEnabled(c: String) = custom.any { it.contract == c }
    fun enable(t: Token): Boolean {
        if (impersonator(t.symbol, t.name, t.contract) || t.contract == Tron.USDT) return false
        if (!isEnabled(t.contract)) { custom = custom + t; persist() }
        return true
    }
    fun disable(c: String) { custom = custom.filter { it.contract != c }; persist() }
}
