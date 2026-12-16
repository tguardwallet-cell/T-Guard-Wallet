package com.tguard.wallet;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import wallet.core.jni.CoinType;
import wallet.core.jni.HDWallet;
import wallet.core.jni.Mnemonic;
import wallet.core.jni.PrivateKey;

/**
 * Phase 1 of moving keys to native code: Trust Wallet Core (C++/Rust) linked in, used READ-ONLY to derive the
 * TRON address so the app can prove the native engine gives exactly the same address as the current one.
 * Nothing is stored, nothing is signed, nothing leaves this method. The library loads lazily, so a loading
 * problem can never stop the app from starting.
 */
@CapacitorPlugin(name = "TGWalletCore")
public class TGWalletCore extends Plugin {
    private static Boolean loaded = null;

    private static synchronized boolean loadEngine() {
        if (loaded == null) {
            try { System.loadLibrary("TrustWalletCore"); loaded = true; }
            catch (Throwable t) { loaded = false; }
        }
        return loaded;
    }

    @PluginMethod
    public void info(PluginCall call) {
        JSObject o = new JSObject();
        o.put("loaded", loadEngine());
        o.put("engine", "Trust Wallet Core");
        call.resolve(o);
    }

    @PluginMethod
    public void tronAddress(PluginCall call) {
        if (!loadEngine()) { call.reject("not_loaded"); return; }
        String mnemonic = call.getString("mnemonic");
        String key = call.getString("privateKey");
        try {
            String addr;
            if (mnemonic != null && !mnemonic.isEmpty()) {
                if (!Mnemonic.isValid(mnemonic)) { call.reject("bad_mnemonic"); return; }
                HDWallet w = new HDWallet(mnemonic, "");
                addr = w.getAddressForCoin(CoinType.TRON);   // m/44'/195'/0'/0/0, same path as the app
            } else if (key != null && key.matches("^(0x)?[0-9a-fA-F]{64}$")) {
                String h = key.startsWith("0x") ? key.substring(2) : key;
                byte[] b = new byte[32];
                for (int i = 0; i < 32; i++) b[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
                addr = CoinType.TRON.deriveAddress(new PrivateKey(b));
                java.util.Arrays.fill(b, (byte) 0);
            } else { call.reject("no_input"); return; }
            JSObject o = new JSObject();
            o.put("address", addr);
            call.resolve(o);
        } catch (Throwable t) {
            call.reject("derive_failed");
        }
    }
}
