package sa.abunawaf.shell;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;

import java.util.ArrayList;

/** «حمّل»: يوصل الصفحة بمحرك التحميل (يوتيوب وسناب وغيرها) • برمجة أبو نواف */
public class Extra {
    public static void attach(Activity a, WebView w) {
        Jobs.load(a);
        w.addJavascriptInterface(new Dl(a), "Dl");
        // نجهّز المحرك من الحين عشان أول تحميل يكون أسرع
        if (Dl.supported()) new Thread(() -> { try { DlService.init(a.getApplicationContext()); } catch (Throwable ignored) {} }).start();
    }

    public static class Dl {
        private final Activity a;
        Dl(Activity a) { this.a = a; }

        static boolean supported() { return Build.VERSION.SDK_INT >= 24; }

        @JavascriptInterface public boolean ok() { return supported(); }

        /** mode: video أو audio أو file (رابط مباشر، والاسم في title) */
        @JavascriptInterface
        public boolean start(String url, String mode, String quality, String title) {
            if (!supported() || url == null || !url.matches("https?://\\S+")) return false;
            a.runOnUiThread(() -> {
                ask();
                Intent i = new Intent(a, DlService.class).putExtra("url", url).putExtra("mode", mode)
                        .putExtra("quality", quality).putExtra("title", title);
                try {
                    if (Build.VERSION.SDK_INT >= 26) a.startForegroundService(i); else a.startService(i);
                } catch (Exception e) { toast("ما قدرت أبدأ التحميل، افتح التطبيق وجرّب مرة ثانية"); }
            });
            return true;
        }

        /** يفك الرابط المختصر (مثل snapchat.com/t/...) ويرجّع الرابط الأصلي */
        @JavascriptInterface
        public String resolve(String url) {
            java.net.HttpURLConnection c = null;
            try {
                java.net.URL u = new java.net.URL(url);
                for (int i = 0; i < 6; i++) {
                    if (!u.getProtocol().startsWith("http")) break;
                    c = (java.net.HttpURLConnection) u.openConnection();
                    c.setInstanceFollowRedirects(false);
                    c.setConnectTimeout(15000); c.setReadTimeout(15000);
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
                    int code = c.getResponseCode();
                    String to = c.getHeaderField("Location");
                    c.disconnect();
                    if (code < 300 || code >= 400 || to == null) break;
                    u = new java.net.URL(u, to);
                }
                return u.toString();
            } catch (Exception e) { return url; }
        }

        @JavascriptInterface public String jobs() { return Jobs.json(); }
        @JavascriptInterface public void remove(String id) { Jobs.remove(id); }
        @JavascriptInterface public void clear() { Jobs.clearDone(); }
        @JavascriptInterface public void cancel(String id) { DlService.cancel(id); }

        @JavascriptInterface
        public void open(String id) {
            Jobs.Job j = Jobs.get(id);
            if (j == null || j.uri.isEmpty()) return;
            a.runOnUiThread(() -> {
                try {
                    a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(j.uri), j.mime)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                } catch (Exception e) { toast("ما فيه تطبيق يفتح هذا الملف"); }
            });
        }

        @JavascriptInterface
        public void share(String id) {
            Jobs.Job j = Jobs.get(id);
            if (j == null || j.uri.isEmpty()) return;
            a.runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Intent.ACTION_SEND).setType(j.mime)
                            .putExtra(Intent.EXTRA_STREAM, Uri.parse(j.uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    a.startActivity(Intent.createChooser(i, "مشاركة"));
                } catch (Exception ignored) {}
            });
        }

        @JavascriptInterface
        public void updateEngine() {
            toast("أحدّث المحرك...");
            new Thread(() -> toast(DlService.updateEngine(a.getApplicationContext()))).start();
        }

        private void toast(String s) { a.runOnUiThread(() -> Toast.makeText(a, s, Toast.LENGTH_LONG).show()); }

        private void ask() {
            ArrayList<String> p = new ArrayList<>();
            if (Build.VERSION.SDK_INT >= 33) p.add(Manifest.permission.POST_NOTIFICATIONS);
            if (Build.VERSION.SDK_INT < 29) p.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            for (String x : p) if (a.checkSelfPermission(x) != PackageManager.PERMISSION_GRANTED) { a.requestPermissions(p.toArray(new String[0]), 31); return; }
        }
    }
}
