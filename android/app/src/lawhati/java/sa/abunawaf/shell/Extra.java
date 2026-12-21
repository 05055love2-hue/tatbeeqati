package sa.abunawaf.shell;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

/** جسر لوحتي: الواجهة تعطي التطبيق كلمة السر عشان يشيك بالخلفية وينبهك (window.LW) • برمجة أبو نواف */
public class Extra {
    public static void attach(Activity a, WebView w) {
        w.addJavascriptInterface(new Js(a, w), "LW");
        Lw.schedule(a.getApplicationContext());
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(a, "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(a, new String[]{"android.permission.POST_NOTIFICATIONS"}, 77);
    }

    static class Js {
        final Activity a; final WebView w;
        Js(Activity a, WebView w) { this.a = a; this.w = w; }

        /** طلب للموقع من التطبيق نفسه (مو من الواجهة): احتياط لو طلب الواجهة علّق أو ما وصل.
         *  يرد على window.__lwNet(id, status, text) • status = 0 يعني ما وصل */
        @JavascriptInterface
        public void http(final String id, final String method, final String url, final String pass, final String body) {
            new Thread(() -> {
                int code = 0; String text = "";
                java.net.HttpURLConnection c = null;
                try {
                    if (url == null || !url.startsWith("https://tatbeeqati-app.pages.dev/")) throw new Exception("bad url");
                    c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                    c.setConnectTimeout(15000); c.setReadTimeout(20000);
                    c.setRequestMethod("POST".equals(method) ? "POST" : "GET");
                    c.setRequestProperty("Cache-Control", "no-store");
                    if (pass != null && pass.length() > 0) c.setRequestProperty("X-Pass", pass);
                    if ("POST".equals(method)) {
                        c.setDoOutput(true);
                        c.setRequestProperty("Content-Type", "application/json");
                        byte[] b = (body == null ? "" : body).getBytes("UTF-8");
                        c.getOutputStream().write(b);
                    }
                    code = c.getResponseCode();
                    java.io.InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                    if (in != null) {
                        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
                        byte[] bb = new byte[8192]; int r;
                        while ((r = in.read(bb)) > 0) o.write(bb, 0, r);
                        text = o.toString("UTF-8");
                    }
                } catch (Throwable e) {
                    code = 0; text = String.valueOf(e.getClass().getSimpleName() + ": " + e.getMessage());
                } finally { if (c != null) try { c.disconnect(); } catch (Throwable ignored) {} }
                final String js = "window.__lwNet&&window.__lwNet(" + org.json.JSONObject.quote(id == null ? "" : id) + "," + code + "," + org.json.JSONObject.quote(text) + ")";
                w.post(() -> { try { w.evaluateJavascript(js, null); } catch (Throwable ignored) {} });
            }).start();
        }

        @JavascriptInterface
        public void setPass(String p) {
            Lw.sp(a).edit().putString("pass", p == null ? "" : p.trim()).apply();
            Lw.checkSoon(a.getApplicationContext());
        }

        @JavascriptInterface
        public String getPass() { return Lw.sp(a).getString("pass", ""); }

        // الواجهة شافت كل شي: ما نرجع ننبه على القديم
        @JavascriptInterface
        public void seen() { Lw.checkSoon(a.getApplicationContext()); }

        @JavascriptInterface
        public void test() { Lw.notify(a.getApplicationContext(), 9, "🔔 التنبيهات شغالة", "أول ما أحد يشترك أو يرسل لك، يجيك إشعار هنا"); }
    }
}
