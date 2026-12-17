package com.tguard.wallet.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class StoredWallet(val id: String, val name: String, val kind: String, val secret: String, val address: String)
data class VaultData(val wallets: List<StoredWallet>, val activeId: String, val backupConfirmed: Set<String> = emptySet())

/**
 * Two locks on every secret:
 *  1. AES-256-GCM with a key derived from the 6-digit PIN (PBKDF2-HMAC-SHA256, 600k rounds, random salt);
 *  2. that ciphertext wrapped again with an AES-256-GCM key that lives inside Android Keystore and cannot be exported.
 * Copying the app's files off the phone is useless without this device's Keystore, and the Keystore alone is useless
 * without the PIN. Wrong PINs are rate-limited with growing delays.
 */
class Vault(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("tg_vault_v1", Context.MODE_PRIVATE)
    private var sessionKey: SecretKey? = null
    private var salt: ByteArray? = null

    fun exists() = prefs.contains("blob")
    val isOpen get() = sessionKey != null

    sealed class Result {
        data class Ok(val data: VaultData) : Result()
        object WrongPin : Result()
        data class Locked(val seconds: Long) : Result()
        object Broken : Result()
    }

    fun lockedSeconds(): Long {
        val until = prefs.getLong("lock_until", 0)
        val now = System.currentTimeMillis()
        return if (until > now) (until - now + 999) / 1000 else 0
    }

    suspend fun create(pin: String, data: VaultData) = withContext(Dispatchers.Default) {
        val s = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val k = derive(pin, s, ITER)
        write(k, s, ITER, data)
        sessionKey = k; salt = s
        prefs.edit().putInt("fails", 0).putLong("lock_until", 0).apply()
    }

    suspend fun open(pin: String): Result = withContext(Dispatchers.Default) {
        val wait = lockedSeconds()
        if (wait > 0) return@withContext Result.Locked(wait)
        val s = b64d(prefs.getString("salt", null) ?: return@withContext Result.Broken)
        val iter = prefs.getInt("iter", ITER)
        val k = derive(pin, s, iter)
        val data = try {
            val inner = gcmDecrypt(wrapKey(), b64d(prefs.getString("blob", "")!!))
            parse(String(gcmDecrypt(k, inner), Charsets.UTF_8))
        } catch (_: javax.crypto.AEADBadTagException) { null }
          catch (_: Exception) { return@withContext Result.Broken }
        if (data == null) {
            val fails = prefs.getInt("fails", 0) + 1
            val delay = if (fails < 5) 0L else minOf(3600L, 30L shl (fails - 5))      // 30s, 60s, 120s ... max 1h
            prefs.edit().putInt("fails", fails).putLong("lock_until", if (delay > 0) System.currentTimeMillis() + delay * 1000 else 0).apply()
            return@withContext if (delay > 0) Result.Locked(delay) else Result.WrongPin
        }
        prefs.edit().putInt("fails", 0).putLong("lock_until", 0).apply()
        sessionKey = k; salt = s
        Result.Ok(data)
    }

    /** Save changes while unlocked (new wallet, rename, backup confirmed...). */
    suspend fun save(data: VaultData) = withContext(Dispatchers.Default) {
        val k = sessionKey ?: error("locked"); val s = salt ?: error("locked")
        write(k, s, prefs.getInt("iter", ITER), data)
    }

    fun lock() { sessionKey = null; salt = null }

    fun wipe() {
        lock()
        prefs.edit().clear().apply()
        try { KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(WRAP_ALIAS) } catch (_: Exception) {}
    }

    // ---------------------------------------------------------------------------------------------
    private fun write(k: SecretKey, s: ByteArray, iter: Int, data: VaultData) {
        val inner = gcmEncrypt(k, toJson(data).toByteArray(Charsets.UTF_8))
        val outer = gcmEncrypt(wrapKey(), inner)
        prefs.edit().putString("salt", b64e(s)).putInt("iter", iter).putString("blob", b64e(outer)).commit()
    }

    private fun wrapKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(WRAP_ALIAS, null) as? SecretKey)?.let { return it }
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        kg.init(KeyGenParameterSpec.Builder(WRAP_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build())
        return kg.generateKey()
    }

    companion object {
        const val ITER = 600_000
        private const val WRAP_ALIAS = "tg_vault_wrap_v1"

        fun derive(pin: String, salt: ByteArray, iter: Int): SecretKey {
            val spec = PBEKeySpec(pin.toCharArray(), salt, iter, 256)
            try {
                val raw = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
                return SecretKeySpec(raw, "AES").also { raw.fill(0) }
            } finally { spec.clearPassword() }
        }
        fun gcmEncrypt(k: SecretKey, plain: ByteArray): ByteArray {
            val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, k)
            return c.iv + c.doFinal(plain)
        }
        fun gcmDecrypt(k: SecretKey, data: ByteArray): ByteArray {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, data, 0, 12))
            return c.doFinal(data, 12, data.size - 12)
        }
        fun b64e(b: ByteArray): String = Base64.encodeToString(b, Base64.NO_WRAP)
        fun b64d(s: String): ByteArray = Base64.decode(s, Base64.NO_WRAP)

        fun toJson(d: VaultData): String = JSONObject().apply {
            put("v", 1); put("active", d.activeId)
            put("backup", JSONArray(d.backupConfirmed.toList()))
            put("wallets", JSONArray().apply {
                d.wallets.forEach { w -> put(JSONObject().put("id", w.id).put("name", w.name).put("kind", w.kind).put("secret", w.secret).put("address", w.address)) }
            })
        }.toString()

        fun parse(s: String): VaultData {
            val o = JSONObject(s)
            val arr = o.getJSONArray("wallets")
            val list = (0 until arr.length()).map { i ->
                val w = arr.getJSONObject(i)
                StoredWallet(w.getString("id"), w.getString("name"), w.getString("kind"), w.getString("secret"), w.getString("address"))
            }
            val b = o.optJSONArray("backup")
            val backup = if (b == null) emptySet() else (0 until b.length()).map { b.getString(it) }.toSet()
            return VaultData(list, o.getString("active"), backup)
        }

        private val SEQ = "0123456789012345678909876543210"
        /** Rejects 111111, 123456, 654321, 121212 and similar. */
        fun isWeakPin(p: String): Boolean =
            p.toSet().size <= 2 || SEQ.contains(p) || p.substring(0, 3) == p.substring(3)
    }
}
