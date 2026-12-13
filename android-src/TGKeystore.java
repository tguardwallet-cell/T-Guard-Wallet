package com.tguard.wallet;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.nio.ByteBuffer;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Wraps the (already PIN-encrypted) vault blob with a non-exportable AES-256-GCM key that lives in
 * the Android Keystore. Output format: base64( iv(12) || ciphertext+tag ).
 */
@CapacitorPlugin(name = "TGKeystore")
public class TGKeystore extends Plugin {
    private static final String ALIAS = "tguard_vault_wrap_v1";
    private static final String PROVIDER = "AndroidKeyStore";

    private SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance(PROVIDER);
        ks.load(null);
        if (ks.containsAlias(ALIAS)) return (SecretKey) ks.getKey(ALIAS, null);
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER);
        kg.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build());
        return kg.generateKey();
    }

    @PluginMethod
    public void wrap(PluginCall call) {
        try {
            String value = call.getString("value");
            if (value == null) { call.reject("value required"); return; }
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key());
            byte[] iv = c.getIV();
            byte[] ct = c.doFinal(value.getBytes("UTF-8"));
            ByteBuffer bb = ByteBuffer.allocate(iv.length + ct.length);
            bb.put(iv); bb.put(ct);
            JSObject r = new JSObject();
            r.put("value", Base64.encodeToString(bb.array(), Base64.NO_WRAP));
            call.resolve(r);
        } catch (Exception e) {
            call.reject("wrap failed");
        }
    }

    @PluginMethod
    public void unwrap(PluginCall call) {
        try {
            String value = call.getString("value");
            if (value == null) { call.reject("value required"); return; }
            byte[] all = Base64.decode(value, Base64.NO_WRAP);
            if (all.length < 13 + 16) { call.reject("bad data"); return; }
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, all, 0, 12));
            byte[] pt = c.doFinal(all, 12, all.length - 12);
            JSObject r = new JSObject();
            r.put("value", new String(pt, "UTF-8"));
            call.resolve(r);
        } catch (Exception e) {
            call.reject("unwrap failed");
        }
    }
}
