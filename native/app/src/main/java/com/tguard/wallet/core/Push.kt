package com.tguard.wallet.core

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.tguard.wallet.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import wallet.core.jni.Curve
import wallet.core.jni.Hash
import wallet.core.jni.PrivateKey
import java.security.MessageDigest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Deposit notifications. The server only learns (address, push token), and only after the wallet proves it owns the
 * address with a signed message, the same format the Worker already verifies for the first app.
 */
object Push {
    fun available() = BuildConfig.FB_APP_ID.isNotEmpty()

    private fun init(ctx: Context): Boolean {
        if (!available()) return false
        if (FirebaseApp.getApps(ctx).isEmpty())
            FirebaseApp.initializeApp(ctx, FirebaseOptions.Builder().setApplicationId(BuildConfig.FB_APP_ID).setApiKey(BuildConfig.FB_API_KEY)
                .setProjectId(BuildConfig.FB_PROJECT_ID).setGcmSenderId(BuildConfig.FB_SENDER_ID).build())
        return true
    }

    fun prefs(ctx: Context) = ctx.getSharedPreferences("tg_push_v1", Context.MODE_PRIVATE)
    fun enabled(ctx: Context) = prefs(ctx).getBoolean("on", false)

    private suspend fun token(ctx: Context): String {
        if (!init(ctx)) throw IllegalStateException("not_configured")
        val fm = FirebaseMessaging.getInstance()
        fm.isAutoInitEnabled = true
        return suspendCancellableCoroutine { c ->
            fm.token.addOnSuccessListener { c.resume(it) }.addOnFailureListener { c.resumeWithException(it) }
        }
    }

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    private fun sha256Hex(s: String) = hex(MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)))

    /** TRON message signature: keccak256("\\x19TRON Signed Message:\n" + len + msg), secp256k1, r|s|v */
    private fun sign(w: StoredWallet, msg: String): String {
        val m = msg.toByteArray(Charsets.UTF_8)
        val digest = Hash.keccak256(("\u0019TRON Signed Message:\n" + m.size).toByteArray(Charsets.UTF_8) + m)
        val key = Tron.privateKey(w)
        try { return hex(PrivateKey(key).sign(digest, Curve.SECP256K1)) } finally { key.fill(0) }
    }

    /** Registers every wallet of the vault. Returns null on success, else a short reason. */
    suspend fun registerAll(ctx: Context, wallets: List<StoredWallet>): String? {
        val tok = try { token(ctx) } catch (e: Exception) { return "token: " + (e.message ?: "error").take(60) }
        for (w in wallets) {
            val ts = System.currentTimeMillis()
            val sig = sign(w, "TGUARD-REGISTER|${w.address}|${sha256Hex(tok)}|$ts")
            try {
                val r = Api.post("/api/register-fcm", JSONObject().put("address", w.address).put("fcmToken", tok).put("ts", ts).put("sig", sig).toString())
                if (!r.optBoolean("ok")) return "server"
            } catch (e: Exception) { return e.message ?: "network" }
        }
        prefs(ctx).edit().putBoolean("on", true).putBoolean("token_changed", false).apply()
        return null
    }

    /** Deletes this device's data from the server for every wallet, then turns notifications off. */
    suspend fun unregisterAll(ctx: Context, wallets: List<StoredWallet>): String? {
        var err: String? = null
        for (w in wallets) {
            val ts = System.currentTimeMillis()
            try {
                val r = Api.post("/api/unregister-fcm", JSONObject().put("address", w.address).put("ts", ts).put("sig", sign(w, "TGUARD-UNREGISTER|${w.address}|$ts")).toString())
                if (!r.optBoolean("ok")) err = "server"
            } catch (e: Exception) { err = e.message ?: "network" }
        }
        prefs(ctx).edit().putBoolean("on", false).apply()
        try { if (init(ctx)) FirebaseMessaging.getInstance().deleteToken() } catch (_: Exception) {}
        return err
    }

    fun tokenChanged(ctx: Context) = prefs(ctx).getBoolean("token_changed", false)
}
