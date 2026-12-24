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
        w.addJavascriptInterface(new Dl(a, w), "Dl");
        // نجهّز المحرك من الحين عشان أول تحميل يكون أسرع
        if (Dl.supported()) new Thread(() -> { try { DlService.init(a.getApplicationContext()); } catch (Throwable ignored) {} }).start();
    }

    public static class Dl {
        private final Activity a;
        private final WebView web;
        private android.app.Dialog box;
        Dl(Activity a, WebView w) { this.a = a; web = w; }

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

        /** يفتح صفحة سناب العامة قدام المستخدم لحظات، يشغّل عليها كود القراءة، ثم يقفلها ويرجّع النتيجة لـ onSnapPage */
        @JavascriptInterface
        public void browse(String url, String js) {
            a.runOnUiThread(() -> {
                if (box != null || !snapUrl(Uri.parse(url))) return;
                final WebView v = new WebView(a);
                final boolean[] end = {false};
                final android.app.Dialog d = new android.app.Dialog(a, android.R.style.Theme_Black_NoTitleBar);
                box = d;
                v.getSettings().setJavaScriptEnabled(true);
                v.getSettings().setDomStorageEnabled(true);
                v.getSettings().setAllowFileAccess(false);
                v.getSettings().setMediaPlaybackRequiresUserGesture(true);
                v.setWebViewClient(new android.webkit.WebViewClient() {
                    @Override public boolean shouldOverrideUrlLoading(WebView w, android.webkit.WebResourceRequest r) { return r.isForMainFrame() && !snapUrl(r.getUrl()); }
                });
                android.widget.Button x = new android.widget.Button(a);
                x.setText("✕  أجيب السنابة من صفحة سناب... (اضغط للإلغاء)");
                x.setOnClickListener(b -> d.cancel());
                android.widget.LinearLayout l = new android.widget.LinearLayout(a);
                l.setOrientation(android.widget.LinearLayout.VERTICAL);
                l.setFitsSystemWindows(true);
                l.addView(x, new android.widget.LinearLayout.LayoutParams(-1, -2));
                l.addView(v, new android.widget.LinearLayout.LayoutParams(-1, 0, 1));
                d.setContentView(l);
                final String[] res = {"\"\""};
                d.setOnDismissListener(q -> {
                    end[0] = true; box = null;
                    v.stopLoading(); v.destroy();
                    web.evaluateJavascript("window.onSnapPage&&onSnapPage(" + res[0] + ")", null);
                });
                d.show();
                v.loadUrl(url);
                final long t0 = System.currentTimeMillis();
                final Runnable[] tick = {null};
                tick[0] = () -> {
                    if (end[0] || a.isDestroyed()) return;
                    if (System.currentTimeMillis() - t0 > 30000) { d.dismiss(); return; }
                    v.evaluateJavascript(js, r -> {
                        if (end[0]) return;
                        if (r != null && r.startsWith("\"") && r.length() > 2) { res[0] = r; d.dismiss(); }
                        else v.postDelayed(tick[0], 700);
                    });
                };
                v.postDelayed(tick[0], 1500);
            });
        }

        private static boolean snapUrl(Uri u) {
            String h = String.valueOf(u.getHost());
            return "https".equals(u.getScheme()) && (h.equals("snapchat.com") || h.endsWith(".snapchat.com"));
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
