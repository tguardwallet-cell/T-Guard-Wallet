package com.tguard.wallet.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Fingerprint unlock: the PIN is kept only as ciphertext from a Keystore key that works solely right after a strong
 * biometric match, and that the system destroys when a new fingerprint is enrolled.
 */
class BioLock(private val ctx: Context) {
    private val prefs = ctx.getSharedPreferences("tg_bio_v1", Context.MODE_PRIVATE)
    private val auth = BiometricManager.Authenticators.BIOMETRIC_STRONG

    fun available() = BiometricManager.from(ctx).canAuthenticate(auth) == BiometricManager.BIOMETRIC_SUCCESS
    fun enabled() = prefs.contains("pin")

    fun disable() {
        prefs.edit().clear().apply()
        try { ks().deleteEntry(ALIAS) } catch (_: Exception) {}
    }

    sealed class Out { data class Ok(val pin: String) : Out(); object Cancelled : Out(); object Invalidated : Out(); data class Failed(val why: String) : Out() }

    fun enable(act: FragmentActivity, pin: String, title: String, subtitle: String, cancel: String, done: (Boolean) -> Unit) {
        try {
            val c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, newKey())
            prompt(act, c, title, subtitle, cancel, onCancel = { done(false) }) { r ->
                if (r == null) { done(false); return@prompt }
                try {
                    val ct = r.doFinal(pin.toByteArray(Charsets.UTF_8))
                    prefs.edit().putString("pin", Base64.encodeToString(r.iv + ct, Base64.NO_WRAP)).apply()
                    done(true)
                } catch (_: Exception) { done(false) }
            }
        } catch (_: Exception) { done(false) }
    }

    fun unlock(act: FragmentActivity, title: String, subtitle: String, cancel: String, done: (Out) -> Unit) {
        val all = try { Base64.decode(prefs.getString("pin", "") ?: "", Base64.NO_WRAP) } catch (_: Exception) { ByteArray(0) }
        if (all.size < 28) { done(Out.Failed("no_data")); return }
        val key = try { ks().getKey(ALIAS, null) as? SecretKey } catch (_: Exception) { null }
        if (key == null) { disable(); done(Out.Invalidated); return }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        try { c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, all, 0, 12)) }
        catch (_: KeyPermanentlyInvalidatedException) { disable(); done(Out.Invalidated); return }
        catch (e: Exception) { done(Out.Failed("init")); return }
        prompt(act, c, title, subtitle, cancel, onCancel = { done(Out.Cancelled) }) { r ->
            if (r == null) { done(Out.Failed("auth")); return@prompt }
            try { done(Out.Ok(String(r.doFinal(all, 12, all.size - 12), Charsets.UTF_8))) }
            catch (_: Exception) { done(Out.Failed("decrypt")) }
        }
    }

    private fun ks() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun newKey(): SecretKey {
        val ks = ks(); if (ks.containsAlias(ALIAS)) ks.deleteEntry(ALIAS)
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        kg.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
            .build())
        return kg.generateKey()
    }

    private fun prompt(act: FragmentActivity, c: Cipher, title: String, subtitle: String, cancel: String,
                       onCancel: () -> Unit = {}, done: (Cipher?) -> Unit) {
        val bp = BiometricPrompt(act, ContextCompat.getMainExecutor(act), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { done(result.cryptoObject?.cipher) }
            override fun onAuthenticationError(code: Int, msg: CharSequence) {
                if (code == BiometricPrompt.ERROR_USER_CANCELED || code == BiometricPrompt.ERROR_NEGATIVE_BUTTON || code == BiometricPrompt.ERROR_CANCELED) onCancel()
                else done(null)
            }
        })
        bp.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle(title).setSubtitle(subtitle)
            .setNegativeButtonText(cancel).setAllowedAuthenticators(auth).setConfirmationRequired(false).build(),
            BiometricPrompt.CryptoObject(c))
    }

    companion object { private const val ALIAS = "tg_bio_v2" }
}
