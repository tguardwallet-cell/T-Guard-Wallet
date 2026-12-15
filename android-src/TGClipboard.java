package com.tguard.wallet;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Read-only clipboard access, only when the user taps "Paste" (the WebView blocks navigator.clipboard.readText). */
@CapacitorPlugin(name = "TGClipboard")
public class TGClipboard extends Plugin {
    @PluginMethod
    public void read(PluginCall call) {
        try {
            ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            String text = "";
            if (cm != null && cm.hasPrimaryClip()) {
                ClipData clip = cm.getPrimaryClip();
                if (clip != null && clip.getItemCount() > 0) {
                    CharSequence cs = clip.getItemAt(0).coerceToText(getContext());
                    if (cs != null) text = cs.toString();
                }
            }
            if (text.length() > 2000) text = text.substring(0, 2000);
            JSObject ret = new JSObject();
            ret.put("value", text);
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("clipboard_unavailable");
        }
    }
}
