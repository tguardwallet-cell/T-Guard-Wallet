package com.tguard.wallet;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.concurrent.Executor;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Fingerprint / strong-biometric unlock.
 * The app PIN is encrypted with an AES-256-GCM Android Keystore key that can only be used right after a
 * successful STRONG biometric check (CryptoObject, auth-per-use) and is destroyed by the system when a new
 * fingerprint is enrolled. Nothing here can be used without the user's finger, and the key never leaves the device.
 * Output format: base64( iv(12) || ciphertext+tag ).
 */
@CapacitorPlugin(name = "TGBiometric")
public class TGBiometric extends Plugin {
    private static final String ALIAS = "tguard_bio_v1";
    private static final String PROVIDER = "AndroidKeyStore";
    private static final int AUTH = BiometricManager.Authenticators.BIOMETRIC_STRONG;

    private interface Step { String run(Cipher c) throws Exception; }

    @PluginMethod
    public void status(PluginCall call) {
        int r = BiometricManager.from(getContext()).canAuthenticate(AUTH);
        JSObject o = new JSObject();
        o.put("available", r == BiometricManager.BIOMETRIC_SUCCESS);
        o.put("code", r);
        call.resolve(o);
    }

    private KeyStore ks() throws Exception { KeyStore ks = KeyStore.getInstance(PROVIDER); ks.load(null); return ks; }

    private SecretKey newKey() throws Exception {
        KeyStore ks = ks();
        if (ks.containsAlias(ALIAS)) ks.deleteEntry(ALIAS);
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER);
        kg.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)          // every use needs a fresh biometric check
            .setInvalidatedByBiometricEnrollment(true)    // a newly added fingerprint kills the key
            .build());
        return kg.generateKey();
    }

    @PluginMethod
    public void enable(PluginCall call) {
        final String secret = call.getString("secret");
        if (secret == null || secret.isEmpty()) { call.reject("secret_required"); return; }
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, newKey());
            prompt(call, c, cipher -> {
                byte[] ct = cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8));
                byte[] iv = cipher.getIV();
                ByteBuffer bb = ByteBuffer.allocate(iv.length + ct.length);
                bb.put(iv); bb.put(ct);
                return Base64.encodeToString(bb.array(), Base64.NO_WRAP);
            });
        } catch (Exception e) {
            call.reject("enable_failed");
        }
    }

    @PluginMethod
    public void unlock(PluginCall call) {
        String value = call.getString("value");
        if (value == null) { call.reject("value_required"); return; }
        try {
            final byte[] all = Base64.decode(value, Base64.NO_WRAP);
            if (all.length < 12 + 16) { call.reject("bad_data"); return; }
            SecretKey key = (SecretKey) ks().getKey(ALIAS, null);
            if (key == null) { call.reject("no_key"); return; }
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, all, 0, 12));
            prompt(call, c, cipher -> new String(cipher.doFinal(all, 12, all.length - 12), StandardCharsets.UTF_8));
        } catch (KeyPermanentlyInvalidatedException e) {
            try { ks().deleteEntry(ALIAS); } catch (Exception ignored) {}
            call.reject("invalidated");
        } catch (Exception e) {
            call.reject("unlock_failed");
        }
    }

    @PluginMethod
    public void disable(PluginCall call) {
        try { KeyStore ks = ks(); if (ks.containsAlias(ALIAS)) ks.deleteEntry(ALIAS); } catch (Exception ignored) {}
        call.resolve();
    }

    private void prompt(final PluginCall call, final Cipher cipher, final Step step) {
        final String title = call.getString("title", "T-Guard Wallet");
        final String subtitle = call.getString("subtitle", "");
        final String cancel = call.getString("cancel", "Cancel");
        getActivity().runOnUiThread(() -> {
            try {
                Executor ex = ContextCompat.getMainExecutor(getContext());
                BiometricPrompt bp = new BiometricPrompt((FragmentActivity) getActivity(), ex, new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        try {
                            BiometricPrompt.CryptoObject co = result.getCryptoObject();
                            Cipher c = co != null ? co.getCipher() : null;
                            if (c == null) { call.reject("no_cipher"); return; }
                            JSObject o = new JSObject();
                            o.put("value", step.run(c));
                            call.resolve(o);
                        } catch (Exception e) {
                            call.reject("crypto_failed");
                        }
                    }

                    @Override
                    public void onAuthenticationError(int code, CharSequence msg) {
                        boolean cancelled = code == BiometricPrompt.ERROR_USER_CANCELED
                            || code == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                            || code == BiometricPrompt.ERROR_CANCELED;
                        call.reject(cancelled ? "cancelled" : ("error_" + code));
                    }
                    // onAuthenticationFailed (finger not recognised) keeps the prompt open; nothing to do.
                });
                BiometricPrompt.PromptInfo.Builder b = new BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setNegativeButtonText(cancel)
                    .setAllowedAuthenticators(AUTH)
                    .setConfirmationRequired(false);
                if (!subtitle.isEmpty()) b.setSubtitle(subtitle);
                bp.authenticate(b.build(), new BiometricPrompt.CryptoObject(cipher));
            } catch (Exception e) {
                call.reject("prompt_failed");
            }
        });
    }
}
