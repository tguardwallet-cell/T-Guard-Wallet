package com.tguard.wallet;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.Arrays;
import wallet.core.jni.CoinType;
import wallet.core.jni.Curve;
import wallet.core.jni.HDWallet;
import wallet.core.jni.Mnemonic;
import wallet.core.jni.PrivateKey;

/**
 * Native key engine (Trust Wallet Core, C++/Rust). The library loads lazily, so a loading problem can never
 * stop the app from starting.
 *  - tronAddress: read-only address derivation (phase 1 parity check).
 *  - signTron (phase 2): parses the raw TRON transaction bytes ITSELF and signs only if they say exactly what the
 *    user approved (one TRX or USDT transfer, from this key's own address, to the approved address, for the approved
 *    amount, no extras). Nothing is stored.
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

    // ---------------- phase 2: verified native signing ----------------
    private static final String B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final long MAX_FEE_LIMIT = 50_000_000L;          // 50 TRX: the app itself uses 40 TRX for USDT
    private static final long MAX_EXPIRY_MS = 24L * 3600 * 1000;

    private static class Bad extends Exception { Bad(String m) { super(m); } }

    private static byte[] sha256(byte[] b) throws Exception { return MessageDigest.getInstance("SHA-256").digest(b); }
    private static byte[] unhex(String h) throws Bad {
        if (h == null || (h.length() & 1) != 0 || !h.matches("^[0-9a-fA-F]*$")) throw new Bad("bad_hex");
        byte[] o = new byte[h.length() / 2];
        for (int i = 0; i < o.length; i++) o[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
        return o;
    }
    private static String hex(byte[] b) { StringBuilder sb = new StringBuilder(); for (byte x : b) sb.append(String.format("%02x", x & 0xff)); return sb.toString(); }
    private static String base58check(byte[] payload) throws Exception {
        byte[] c = sha256(sha256(payload));
        byte[] full = Arrays.copyOf(payload, payload.length + 4);
        System.arraycopy(c, 0, full, payload.length, 4);
        BigInteger n = new BigInteger(1, full);
        StringBuilder sb = new StringBuilder();
        BigInteger f = BigInteger.valueOf(58);
        while (n.signum() > 0) { BigInteger[] qr = n.divideAndRemainder(f); sb.append(B58.charAt(qr[1].intValue())); n = qr[0]; }
        for (byte x : full) { if (x == 0) sb.append('1'); else break; }
        return sb.reverse().toString();
    }
    private static String tronAddr(byte[] a) throws Exception {
        if (a == null || a.length != 21 || a[0] != 0x41) throw new Bad("bad_address");
        return base58check(a);
    }

    /** Minimal strict protobuf reader. */
    private static class Pb {
        final byte[] b; int p = 0; final int end;
        Pb(byte[] b) { this.b = b; this.end = b.length; }
        boolean more() { return p < end; }
        long varint() throws Bad {
            long r = 0; int s = 0;
            while (true) {
                if (p >= end || s > 63) throw new Bad("pb_varint");
                int x = b[p++] & 0xff; r |= (long) (x & 0x7f) << s;
                if ((x & 0x80) == 0) return r; s += 7;
            }
        }
        byte[] bytes() throws Bad {
            long n = varint(); if (n < 0 || p + n > end) throw new Bad("pb_len");
            byte[] o = Arrays.copyOfRange(b, p, p + (int) n); p += (int) n; return o;
        }
    }

    private static class Parsed { int type = -1; byte[] owner, to, contractAddr, data; long amount = -1, callValue = 0, feeLimit = 0, expiration = 0; }

    private static Parsed parse(byte[] raw) throws Bad {
        Parsed r = new Parsed(); int contracts = 0;
        Pb t = new Pb(raw);
        while (t.more()) {
            long key = t.varint(); int f = (int) (key >>> 3), w = (int) (key & 7);
            if (f == 1 && w == 2) t.bytes();                     // ref_block_bytes
            else if (f == 3 && w == 0) t.varint();               // ref_block_num
            else if (f == 4 && w == 2) t.bytes();                // ref_block_hash
            else if (f == 8 && w == 0) r.expiration = t.varint();
            else if (f == 14 && w == 0) t.varint();              // timestamp
            else if (f == 18 && w == 0) r.feeLimit = t.varint();
            else if (f == 11 && w == 2) { contracts++; parseContract(t.bytes(), r); }
            else throw new Bad("unexpected_field_" + f);          // memo, scripts, auths, anything else: refuse
        }
        if (contracts != 1) throw new Bad("contract_count");
        return r;
    }
    private static void parseContract(byte[] c, Parsed r) throws Bad {
        Pb p = new Pb(c); byte[] value = null; String url = null;
        while (p.more()) {
            long key = p.varint(); int f = (int) (key >>> 3), w = (int) (key & 7);
            if (f == 1 && w == 0) r.type = (int) p.varint();
            else if (f == 2 && w == 2) {
                Pb any = new Pb(p.bytes());
                while (any.more()) {
                    long k = any.varint(); int g = (int) (k >>> 3), v = (int) (k & 7);
                    if (g == 1 && v == 2) url = new String(any.bytes());
                    else if (g == 2 && v == 2) value = any.bytes();
                    else throw new Bad("any_field");
                }
            }
            else if (f == 5 && w == 0) { if (p.varint() != 0) throw new Bad("permission_id"); }
            else throw new Bad("contract_field_" + f);
        }
        if (value == null || url == null) throw new Bad("no_value");
        Pb v = new Pb(value);
        if (r.type == 1) {                                        // TransferContract
            if (!url.endsWith("protocol.TransferContract")) throw new Bad("type_url");
            while (v.more()) {
                long k = v.varint(); int g = (int) (k >>> 3), x = (int) (k & 7);
                if (g == 1 && x == 2) r.owner = v.bytes();
                else if (g == 2 && x == 2) r.to = v.bytes();
                else if (g == 3 && x == 0) r.amount = v.varint();
                else throw new Bad("transfer_field_" + g);
            }
        } else if (r.type == 31) {                                // TriggerSmartContract
            if (!url.endsWith("protocol.TriggerSmartContract")) throw new Bad("type_url");
            while (v.more()) {
                long k = v.varint(); int g = (int) (k >>> 3), x = (int) (k & 7);
                if (g == 1 && x == 2) r.owner = v.bytes();
                else if (g == 2 && x == 2) r.contractAddr = v.bytes();
                else if (g == 3 && x == 0) r.callValue = v.varint();
                else if (g == 4 && x == 2) r.data = v.bytes();
                else throw new Bad("trigger_field_" + g);
            }
        } else throw new Bad("contract_type_" + r.type);
    }

    @PluginMethod
    public void signTron(PluginCall call) {
        if (!loadEngine()) { call.reject("not_loaded"); return; }
        byte[] key = null;
        try {
            String kind = call.getString("kind", "");
            String rawHex = call.getString("rawDataHex"), txId = call.getString("txID");
            String expTo = call.getString("to"), expContract = call.getString("contract"), expAmount = call.getString("amount");
            String pkHex = call.getString("privateKey", "");
            if (pkHex.startsWith("0x")) pkHex = pkHex.substring(2);
            if (!pkHex.matches("^[0-9a-fA-F]{64}$")) throw new Bad("no_key");
            if (expAmount == null || !expAmount.matches("^[1-9][0-9]{0,30}$")) throw new Bad("bad_amount");
            BigInteger amount = new BigInteger(expAmount);

            byte[] raw = unhex(rawHex);
            byte[] digest = sha256(raw);
            if (!hex(digest).equalsIgnoreCase(txId == null ? "" : txId)) throw new Bad("txid_mismatch");
            Parsed p = parse(raw);

            key = unhex(pkHex);
            PrivateKey pk = new PrivateKey(key);
            String self = CoinType.TRON.deriveAddress(pk);
            if (!tronAddr(p.owner).equals(self)) throw new Bad("owner_mismatch");

            long now = System.currentTimeMillis();
            if (p.expiration < now - 60_000 || p.expiration > now + MAX_EXPIRY_MS) throw new Bad("expiration");

            if ("trx".equals(kind)) {
                if (p.type != 1) throw new Bad("kind_mismatch");
                if (!tronAddr(p.to).equals(expTo)) throw new Bad("to_mismatch");
                if (p.amount <= 0 || !BigInteger.valueOf(p.amount).equals(amount)) throw new Bad("amount_mismatch");
                if (p.feeLimit != 0) throw new Bad("fee_limit");
            } else if ("trc20".equals(kind)) {
                if (p.type != 31) throw new Bad("kind_mismatch");
                if (!tronAddr(p.contractAddr).equals(expContract)) throw new Bad("contract_mismatch");
                if (p.callValue != 0) throw new Bad("call_value");
                if (p.feeLimit <= 0 || p.feeLimit > MAX_FEE_LIMIT) throw new Bad("fee_limit");
                byte[] d = p.data;
                if (d == null || d.length != 68) throw new Bad("data_len");
                if ((d[0] & 0xff) != 0xa9 || (d[1] & 0xff) != 0x05 || (d[2] & 0xff) != 0x9c || (d[3] & 0xff) != 0xbb) throw new Bad("not_transfer");
                for (int i = 4; i < 16; i++) if (d[i] != 0) throw new Bad("data_pad");
                byte[] to = new byte[21]; to[0] = 0x41; System.arraycopy(d, 16, to, 1, 20);
                if (!tronAddr(to).equals(expTo)) throw new Bad("to_mismatch");
                BigInteger v = new BigInteger(1, Arrays.copyOfRange(d, 36, 68));
                if (v.signum() <= 0 || !v.equals(amount)) throw new Bad("amount_mismatch");
            } else throw new Bad("bad_kind");

            byte[] sig = pk.sign(digest, Curve.SECP256K1);
            if (sig == null || sig.length != 65) throw new Bad("sign_failed");
            JSObject o = new JSObject();
            o.put("signature", hex(sig));
            call.resolve(o);
        } catch (Bad b) {
            call.reject("rejected:" + b.getMessage());
        } catch (Throwable t) {
            call.reject("sign_error");
        } finally {
            if (key != null) Arrays.fill(key, (byte) 0);
        }
    }
}
