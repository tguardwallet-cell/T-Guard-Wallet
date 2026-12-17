package com.tguard.wallet.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** All network traffic goes through our Cloudflare Worker (no API keys on the phone). */
object Api {
    const val BASE = "https://sweet-haze-9d25t-guardwallet.tguardwallet.workers.dev"

    suspend fun get(path: String): JSONObject = call("GET", path, null)
    suspend fun post(path: String, body: String): JSONObject = call("POST", path, body)
    /** for endpoints that answer with a JSON array */
    suspend fun getArray(path: String): org.json.JSONArray = withContext(Dispatchers.IO) {
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000; c.readTimeout = 25_000
            if (c.responseCode !in 200..299) throw IOException("http_${c.responseCode}")
            val text = c.inputStream.bufferedReader().use { it.readText() }.trim()
            if (text.startsWith("[")) org.json.JSONArray(text)
            else JSONObject(text).let { it.optJSONArray("tokens") ?: it.optJSONArray("data") ?: org.json.JSONArray() }
        } finally { c.disconnect() }
    }

    private suspend fun call(method: String, path: String, body: String?): JSONObject = withContext(Dispatchers.IO) {
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 15_000; c.readTimeout = 25_000
            c.setRequestProperty("Accept", "application/json")
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IOException("http_$code")
            if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally { c.disconnect() }
    }
}
