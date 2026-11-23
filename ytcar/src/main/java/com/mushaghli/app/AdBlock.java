package com.mushaghli.app;

import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import java.io.ByteArrayInputStream;
import java.io.InputStream;

/** يوتيوب بدون إعلانات: نمنع روابط الإعلانات وننظّف الصفحة — برمجة أبو نواف */
final class AdBlock {
    static final String[] HOSTS = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "google-analytics.com",
        "googletagservices.com", "imasdk.googleapis.com", "adservice.google.", "youtube.com/pagead",
        "youtube.com/api/stats/ads", "youtube.com/ptracking", "youtube.com/get_midroll", "/pagead/",
        "youtube.com/api/stats/atr"
    };
    private static String js = null;

    static WebResourceResponse block(String u) {
        if (u == null) return null;
        for (String b : HOSTS) {
            if (u.contains(b)) return new WebResourceResponse("text/plain", "utf-8", 204, "No Content", null, new ByteArrayInputStream(new byte[0]));
        }
        return null;
    }

    static void clean(WebView v, String url) {
        if (url == null || !url.contains("youtube.com")) return;
        if (js == null) {
            try (InputStream in = v.getContext().getAssets().open("adblock.js")) {
                byte[] b = new byte[in.available()];
                int n = 0, r;
                while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
                js = new String(b, 0, n, "UTF-8");
            } catch (Exception e) { js = ""; }
        }
        if (!js.isEmpty()) v.evaluateJavascript(js, null);
    }
}
