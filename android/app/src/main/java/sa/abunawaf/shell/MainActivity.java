package sa.abunawaf.shell;

import android.Manifest;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.webkit.WebViewAssetLoader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * الواجهة الأساسية لكل تطبيقات أبو نواف:
 * تفتح صفحة التطبيق (assets/index.html) وتعطيها أدوات الجهاز عن طريق كائن Android.
 */
public class MainActivity extends Activity {
    private BtMedia btMedia;

    private static final String HOME = "https://appassets.androidplatform.net/assets/index.html";
    private static final int REQ_FILE = 11;
    private static final int REQ_PERM = 12;
    private static final int REQ_SAVE = 13;
    private String pendingSave = null;
    private boolean immersive = false;

    private WebView web;
    private FrameLayout root;
    private View customView;
    private WebChromeClient.CustomViewCallback customCb;
    private ValueCallback<Uri[]> fileCb;
    private boolean fullscreen = false;
    private String sharedText = "";
    private long pendingInstallId = -1;
    private long lastDlId = -1; // آخر تحميل تطبيق، عشان عداد النسبة
    private BroadcastReceiver dlReceiver;
    private WebChromeClient chrome;
    private Compat compat;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String apk = BuildConfig.APK_NAME;
        if (apk.equals("car-theme") || apk.equals("mushaghli") || apk.equals("lanshrati") || apk.equals("tv-launcher")) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }

        root = new FrameLayout(this);
        web = new WebView(this);
        // لانشراتي: خلفية سودا بدل البيضا، عشان ما تومض الشاشة أبيض وقت التشغيل أو تغيير الواجهة
        if ("lanshrati".equals(apk)) {
            getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK));
            root.setBackgroundColor(android.graphics.Color.BLACK);
            web.setBackgroundColor(android.graphics.Color.BLACK);
        }
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setGeolocationEnabled(true);
        s.setAllowFileAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setUserAgentString(s.getUserAgentString() + " TatbeeqatiApp/" + BuildConfig.VERSION_NAME);
        android.content.SharedPreferences sp = getSharedPreferences("shell", MODE_PRIVATE);
        s.setTextZoom(sp.getInt("textZoom", 100));
        // بعد كل تحديث: نمسح النسخة القديمة المحفوظة عشان تظهر الواجهة الجديدة فورًا
        if (sp.getInt("lastVer", -1) != BuildConfig.VERSION_CODE) {
            web.clearCache(true);
            sp.edit().putInt("lastVer", BuildConfig.VERSION_CODE).apply();
        }
        immersive = sp.getBoolean("immersive", defImmersive());
        if (immersive) setFull(true);

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                if (!r.isForMainFrame()) return false;
                openExternal(u.toString());
                return true;
            }

            // لو محرك الصفحة طاح (ذاكرة الشاشة امتلت): نرجّع الواجهة بدل ما يقفل التطبيق كله
            // ويطلع للمستخدم قائمة «اختر اللانشر»
            @android.annotation.TargetApi(26)
            @Override
            public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) {
                rendererGone(v);
                return true;
            }

            @Override
            public void onPageStarted(WebView v, String url, Bitmap fav) {
                if (compat != null) compat.onPageStarted();
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                // لانشراتي: الحقوق في الإعدادات بس، مو على الواجهة
                if (!"lanshrati".equals(BuildConfig.APK_NAME)) v.evaluateJavascript(creditScript(), null);
            }
        });

        chrome = new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb) {
                // الموقع بس لصفحات التطبيق نفسه، مو لأي صفحة خارجية داخله (مثل فيديو أو إعلان)
                boolean mine = origin != null && Uri.parse(origin).getHost() != null
                        && "appassets.androidplatform.net".equals(Uri.parse(origin).getHost());
                if (!mine) { cb.invoke(origin, false, false); return; }
                askPerms(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION});
                cb.invoke(origin, true, true);
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback cb) {
                customView = view;
                customCb = cb;
                root.addView(view, new FrameLayout.LayoutParams(-1, -1));
                setFull(true);
            }

            @Override
            public void onHideCustomView() {
                if (customView != null) root.removeView(customView);
                customView = null;
                if (customCb != null) customCb.onCustomViewHidden();
                setFull(fullscreen);
            }

            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    Intent i = p.createIntent();
                    if (p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE)
                        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    startActivityForResult(i, REQ_FILE);
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }
        };
        web.setWebChromeClient(chrome);

        web.addJavascriptInterface(new Bridge(), "Android");
        compat = new Compat(this, root, web);
        compat.attach();
        warmApps();
        // لانشراتي: مشغّل البلوتوث داخل الواجهة
        // ومعها مشغّلي وثيم هادي: قراءة مقطع اليوتيوب المعدّل والتحكم فيه داخل المربع
        if (java.util.Arrays.asList("lanshrati", "mushaghli", "car-theme").contains(BuildConfig.APK_NAME)) { btMedia = new BtMedia(this, web); btMedia.attach(); }
        // إضافات خاصة ببعض التطبيقات (مثل ويدجتي): كلاس Extra موجود بس في التطبيق اللي يحتاجه
        try {
            Class.forName("sa.abunawaf.shell.Extra")
                .getMethod("attach", Activity.class, WebView.class)
                .invoke(null, this, web);
        } catch (Throwable ignored) {}

        dlReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                long id = i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                if (id == pendingInstallId) {
                    pendingInstallId = -1;
                    installDownloaded(id);
                }
            }
        };
        IntentFilter f = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(dlReceiver, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(dlReceiver, f);

        readShare(getIntent());
        web.loadUrl(HOME);
        new android.os.Handler(getMainLooper()).postDelayed(() -> checkUpdate(false), 8000);
        pingInstall();
    }

    /* ================= التحديث التلقائي ================= */
    String myDevId() {
        try {
            String id = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
            if (id == null) id = "x";
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(("tatbeeqati:" + id).getBytes("UTF-8"));
            String ab = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 10; i++) sb.append(ab.charAt((h[i] & 0xff) % 32));
            return sb.toString();
        } catch (Exception e) {
            return "UNKNOWN000";
        }
    }

    /** عدّاد التثبيت: التطبيق يقول للموقع «أنا مثبّت على هذا الجهاز» مرة باليوم (لانشراتي عنده عدّاده الخاص) */
    private void pingInstall() {
        final String apk = BuildConfig.APK_NAME;
        if (apk.equals("lanshrati") || apk.equals("lawhati")) return;
        final android.content.SharedPreferences sp = getSharedPreferences("shell", MODE_PRIVATE);
        final String d = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date());
        if (d.equals(sp.getString("pingDay", ""))) return;
        new Thread(() -> {
            java.net.HttpURLConnection c = null;
            try {
                JSONObject j = new JSONObject();
                j.put("dev", myDevId()); j.put("app", apk); j.put("ver", BuildConfig.VERSION_NAME);
                c = (java.net.HttpURLConnection) new java.net.URL("https://tatbeeqati-app.pages.dev/api/ping").openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(15000);
                c.setRequestMethod("POST"); c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.getOutputStream().write(j.toString().getBytes("UTF-8"));
                if (c.getResponseCode() == 200) sp.edit().putString("pingDay", d).apply();
            } catch (Exception ignored) {
            } finally { if (c != null) c.disconnect(); }
        }).start();
    }

    private static final String UPD_BASE = "https://github.com/05055love2-hue/tatbeeqati/releases/latest/download/";
    private boolean updBusy = false;

    private String fetchText(String url) {
        java.net.HttpURLConnection c = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(15000); c.setReadTimeout(20000);
            c.setRequestProperty("Cache-Control", "no-cache");
            java.io.InputStream in = c.getInputStream();
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0 && o.size() < 500_000) o.write(b, 0, n);
            in.close();
            return o.toString("UTF-8");
        } catch (Exception e) {
            return null;
        } finally { if (c != null) c.disconnect(); }
    }

    /** manual = المستخدم ضغط بنفسه (نعلمه بالنتيجة حتى لو ما فيه تحديث) */
    void checkUpdate(final boolean manual) {
        final android.content.SharedPreferences sp = getSharedPreferences("shell", MODE_PRIVATE);
        long last = sp.getLong("updLast", 0);
        if (!manual && System.currentTimeMillis() - last < 3 * 3600_000L) return;
        if (updBusy) return;
        updBusy = true;
        if (manual) toast("أتحقق من التحديث...");
        new Thread(() -> {
            try {
                String txt = fetchText(UPD_BASE + "versions.json");
                if (txt == null) { if (manual) toast("ما قدرت أتحقق، تأكد من الإنترنت"); return; }
                sp.edit().putLong("updLast", System.currentTimeMillis()).apply();
                JSONObject all = new JSONObject(txt);
                JSONObject me = all.optJSONObject(BuildConfig.APK_NAME);
                if (me == null) { if (manual) toast("تطبيقك على آخر نسخة ✅"); return; }
                String hash = me.optString("hash"), ver = all.optString("version");
                if (hash.isEmpty() || hash.equals(BuildConfig.SRC_HASH)) { if (manual) toast("تطبيقك على آخر نسخة ✅ (v" + BuildConfig.VERSION_NAME + ")"); return; }
                runOnUiThread(() -> startUpdate(ver, manual));
            } catch (Exception e) {
                if (manual) toast("ما قدرت أتحقق من التحديث");
            } finally { updBusy = false; }
        }).start();
    }

    private void startUpdate(String ver, boolean manual) {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            new android.app.AlertDialog.Builder(this)
                .setTitle("فيه تحديث جديد 🎉")
                .setMessage("نسخة جديدة v" + ver + " جاهزة.\nعشان يتحدث التطبيق لحاله، اسمح له مرة وحدة بتثبيت التحديثات.")
                .setPositiveButton("اسمح", (d, w) -> {
                    Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { startActivity(i); } catch (Exception ignored) {}
                    getSharedPreferences("shell", MODE_PRIVATE).edit().putLong("updLast", 0).apply();
                })
                .setNegativeButton("بعدين", null).show();
            return;
        }
        if (pendingInstallId != -1) return;
        toast("ينزل التحديث v" + ver + " ⬇️");
        try {
            String name = BuildConfig.APK_NAME + "-update.apk";
            File f = new File(getExternalFilesDir(null), name);
            if (f.exists()) f.delete();
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(UPD_BASE + BuildConfig.APK_NAME + ".apk"));
            r.setTitle(getString(R.string.app_name) + " — تحديث v" + ver);
            r.setMimeType("application/vnd.android.package-archive");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE);
            r.setDestinationUri(Uri.fromFile(f));
            pendingInstallId = ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
        } catch (Exception e) {
            toast("ما قدرت أنزّل التحديث");
        }
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        if (readShare(i)) {
            web.evaluateJavascript("window.onShared&&window.onShared(" + JSONObject.quote(sharedText) + ")", null);
        }
    }

    private boolean readShare(Intent i) {
        if (i != null && Intent.ACTION_SEND.equals(i.getAction())) {
            String t = i.getStringExtra(Intent.EXTRA_TEXT);
            if (t != null) { sharedText = t; return true; }
        }
        // رابط التفعيل بعد الدفع: lanshrati://activate?code=XXXX
        if (i != null && Intent.ACTION_VIEW.equals(i.getAction()) && i.getData() != null) {
            String c = i.getData().getQueryParameter("code");
            if (c != null) { sharedText = "lic:" + c; return true; }
        }
        return false;
    }

    @Override
    protected void onDestroy() {
        try { unregisterReceiver(dlReceiver); } catch (Exception ignored) {}
        if (compat != null) compat.destroy();
        if (btMedia != null) btMedia.destroy();
        super.onDestroy();
    }

    /* الواجهة ظاهرة ولا فيه تطبيق ثاني فوقها: لو مخفية نوقف تحديث اسم الأغنية واليوتيوب عشان ما تتعب الشاشة
       (الأذان وتنبيه ساهر والسرعة ما يتأثرون) */
    static volatile boolean shown = true;
    static boolean bgSave() { return !shown && "lanshrati".equals(BuildConfig.APK_NAME); }

    @Override
    protected void onStart() { super.onStart(); shown = true; }

    @Override
    protected void onStop() { shown = false; super.onStop(); }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) { checkUpdate(false); pingInstall(); }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && (immersive || fullscreen) && customView == null) setFull(true);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] p, int[] g) {
        super.onRequestPermissionsResult(req, p, g);
        if (compat != null) compat.onPerms(p, g);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (compat != null && compat.onResult(req, res, data)) return;
        if (req == REQ_SAVE) {
            boolean ok = false;
            if (res == RESULT_OK && data != null && data.getData() != null && pendingSave != null) {
                try (java.io.OutputStream o = getContentResolver().openOutputStream(data.getData())) {
                    o.write(pendingSave.getBytes("UTF-8"));
                    ok = true;
                } catch (Exception ignored) {}
            }
            pendingSave = null;
            web.evaluateJavascript("window.onSaved&&window.onSaved(" + ok + ")", null);
            return;
        }
        if (req == REQ_FILE && fileCb != null) {
            Uri[] out = null;
            if (res == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount();
                    out = new Uri[n];
                    for (int k = 0; k < n; k++) out[k] = data.getClipData().getItemAt(k).getUri();
                } else if (data.getData() != null) {
                    out = new Uri[]{data.getData()};
                }
            }
            fileCb.onReceiveValue(out);
            fileCb = null;
            return;
        }
        super.onActivityResult(req, res, data);
    }

    @Override
    public void onBackPressed() {
        if (compat != null && compat.onBack()) return;
        if (customView != null) {
            chrome.onHideCustomView();
            return;
        }
        web.evaluateJavascript("(window.appBack&&window.appBack())?'1':'0'", v -> {
            if ("\"1\"".equals(v)) return;
            if (web.canGoBack()) { web.goBack(); return; }
            if (isLauncher()) return;
            finish();
        });
    }

    /* أزرار الدركسون: لانشراتي يقول وش الأزرار اللي يبي يمسكها ("*" = كلها، وقت التعريف) • برمجة أبو نواف */
    static final java.util.Set<Integer> WHEEL = java.util.Collections.synchronizedSet(new java.util.HashSet<Integer>());
    static volatile boolean wheelAll = false;

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();
        boolean sys = code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN
                || code == KeyEvent.KEYCODE_VOLUME_MUTE || code == KeyEvent.KEYCODE_HOME || code == KeyEvent.KEYCODE_POWER;
        if (!sys && web != null && (wheelAll || WHEEL.contains(code))) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0)
                web.evaluateJavascript("window.onWheel&&onWheel(" + code + ")", null);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_BACK) { onBackPressed(); return true; }
        return super.onKeyDown(code, e);
    }

    private boolean isLauncher() {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo r = getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
        return r != null && r.activityInfo != null && getPackageName().equals(r.activityInfo.packageName);
    }

    // لانشراتي: الشريط اللي فوق مخفي من البداية عشان الواجهة تاخذ الشاشة كاملة وتطلع أوضح
    private boolean defImmersive() { return "lanshrati".equals(BuildConfig.APK_NAME); }

    private static final int FULL_FLAGS = View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
    private boolean barWatch = false;
    private final Runnable reHide = () -> { if ((immersive || fullscreen) && customView == null) applyFull(true); };

    // الشريط اللي فوق: إذا طلع لحاله (من الشاشة) نرجّع نخفيه بهدوء بعد ثانيتين،
    // والواجهة ما تتحرك ولا ترمش لأن مقاسها ثابت (الشريط يطلع فوقها بدون ما يصغّرها)
    private void setFull(boolean on) {
        View d = getWindow().getDecorView();
        if (!barWatch) {
            barWatch = true;
            d.setOnSystemUiVisibilityChangeListener(v -> {
                d.removeCallbacks(reHide);
                if ((v & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0 && (immersive || fullscreen)) d.postDelayed(reHide, 2000);
            });
        }
        d.removeCallbacks(reHide);
        applyFull(on);
    }

    private void applyFull(boolean on) {
        Window w = getWindow();
        View d = w.getDecorView();
        if (on) {
            w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            if (d.getSystemUiVisibility() != FULL_FLAGS) d.setSystemUiVisibility(FULL_FLAGS);
        } else {
            w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        }
    }

    private void askPerms(String[] p) {
        if (Build.VERSION.SDK_INT >= 23) {
            for (String x : p) {
                if (checkSelfPermission(x) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(p, REQ_PERM);
                    return;
                }
            }
        }
    }

    private void toast(final String m) {
        runOnUiThread(() -> Toast.makeText(this, m, Toast.LENGTH_LONG).show());
    }

    private boolean openExternal(String url) {
        try {
            Intent i;
            if (url.startsWith("intent:")) i = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
            else i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (ActivityNotFoundException e) {
            if (url.startsWith("intent:")) {
                try {
                    Intent i = Intent.parseUri(url, Intent.URI_INTENT_SCHEME);
                    String fb = i.getStringExtra("browser_fallback_url");
                    if (fb != null) return openExternal(fb);
                } catch (Exception ignored) {}
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private String creditScript() {
        String v = BuildConfig.VERSION_NAME;
        return "(function(){if(document.getElementById('abuCredit'))return;"
                + "var d=document.createElement('div');d.id='abuCredit';"
                + "d.textContent='برمجة أبو نواف · v" + v + "';"
                + "d.style.cssText='position:fixed;left:8px;bottom:6px;z-index:2147483000;font:600 11px sans-serif;"
                + "color:rgba(255,255,255,.75);background:rgba(0,0,0,.35);padding:3px 8px;border-radius:10px;direction:rtl';"
                + "d.onclick=function(){try{Android.checkUpdateNow()}catch(e){}};"
                + "document.body.appendChild(d);})()";
    }

    private String iconData(Drawable dr) {
        try {
            int sz = 72;
            Bitmap bm = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bm);
            dr.setBounds(0, 0, sz, sz);
            dr.draw(c);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            bm.compress(Bitmap.CompressFormat.PNG, 90, o);
            return "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return "";
        }
    }

    private void installDownloaded(long id) {
        try {
            DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            Uri u = dm.getUriForDownloadedFile(id);
            if (u == null) { toast("ما اكتمل التحميل، جرّب مرة ثانية"); return; }
            Uri inst = u;
            if ("file".equals(u.getScheme())) {
                inst = FileProvider.getUriForFile(this, getPackageName() + ".files", new File(u.getPath()));
            }
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(inst, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            toast("ما قدرت أفتح التثبيت: " + e.getMessage());
        }
    }

    /** الأدوات اللي تقدر صفحة التطبيق تستخدمها */
    private class Bridge {

        @JavascriptInterface
        public String version() { return BuildConfig.VERSION_NAME; }

        @JavascriptInterface
        public String apkName() { return BuildConfig.APK_NAME; }

        @JavascriptInterface
        public boolean openIntent(String uri) { if (twice(uri)) return true; return openExternal(uri); }

        @JavascriptInterface
        public boolean openApp(String pkg) {
            if (twice(pkg)) return true;
            if (openSelf(pkg)) return true;
            try {
                Intent c = compIntent(pkg);
                if (c != null) { startActivity(c); return true; }
                Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i == null) i = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
                if (i == null) return false;
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public boolean isInstalled(String pkg) {
            try { getPackageManager().getPackageInfo(pkg, 0); return true; }
            catch (Exception e) { return false; }
        }

        @JavascriptInterface
        public String installedVersion(String pkg) {
            try { return getPackageManager().getPackageInfo(pkg, 0).versionName; }
            catch (Exception e) { return ""; }
        }

        @JavascriptInterface
        public String listApps() { return appsJson(); }

        @JavascriptInterface
        public void toggleFullscreen() {
            runOnUiThread(() -> { fullscreen = !fullscreen; setFull(fullscreen); });
        }

        @JavascriptInterface
        public void toast(String m) { MainActivity.this.toast(m); }

        @JavascriptInterface
        public void setTextZoom(final int z) {
            getSharedPreferences("shell", MODE_PRIVATE).edit().putInt("textZoom", z).apply();
            runOnUiThread(() -> web.getSettings().setTextZoom(z));
        }

        @JavascriptInterface
        public String deviceId() { return myDevId(); }

        @JavascriptInterface
        public void setWheel(String csv) {
            WHEEL.clear(); wheelAll = false;
            if (csv == null) return;
            for (String p : csv.split(",")) {
                p = p.trim();
                if (p.equals("*")) wheelAll = true;
                else if (!p.isEmpty()) try { WHEEL.add(Integer.parseInt(p)); } catch (Exception ignored) {}
            }
        }

        @JavascriptInterface
        public long trialStart() {
            android.content.SharedPreferences sp = getSharedPreferences("shell", MODE_PRIVATE);
            long t = sp.getLong("trialStart", 0);
            if (t == 0) {
                t = System.currentTimeMillis();
                try { t = getPackageManager().getPackageInfo(getPackageName(), 0).firstInstallTime; } catch (Exception ignored) {}
                sp.edit().putLong("trialStart", t).apply();
            }
            return t;
        }

        // الواي فاي: تشغيل وإيقاف من داخل التطبيق
        @JavascriptInterface
        public boolean wifiOn() {
            try {
                android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
                return wm != null && wm.isWifiEnabled();
            } catch (Exception e) { return false; }
        }

        @SuppressWarnings("deprecation")
        @JavascriptInterface
        public boolean setWifi(boolean on) {
            boolean ok = false;
            try {
                android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
                if (wm != null) ok = wm.setWifiEnabled(on);
            } catch (Exception ignored) {}
            if (!ok) {
                runOnUiThread(() -> {
                    try {
                        Intent i = new Intent(android.os.Build.VERSION.SDK_INT >= 29 ? "android.settings.panel.action.WIFI" : android.provider.Settings.ACTION_WIFI_SETTINGS);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                    } catch (Exception ignored) {}
                });
            }
            return ok;
        }

        @JavascriptInterface
        public int getTextZoom() { return getSharedPreferences("shell", MODE_PRIVATE).getInt("textZoom", 100); }

        @JavascriptInterface
        public void setImmersive(final boolean on) {
            getSharedPreferences("shell", MODE_PRIVATE).edit().putBoolean("immersive", on).apply();
            runOnUiThread(() -> { immersive = on; fullscreen = on; setFull(on); });
        }

        @JavascriptInterface
        public boolean getImmersive() { return getSharedPreferences("shell", MODE_PRIVATE).getBoolean("immersive", defImmersive()); }

        @JavascriptInterface
        public boolean saveAs(String name, String text) {
            try {
                pendingSave = text;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, name);
                startActivityForResult(i, REQ_SAVE);
                return true;
            } catch (Exception e) {
                pendingSave = null;
                return false;
            }
        }

        @JavascriptInterface
        public String sharedText() { return sharedText; }

        @JavascriptInterface
        public void share(String text) {
            Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(i, "مشاركة").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }

        @JavascriptInterface
        public boolean download(String url, String name) {
            try {
                DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                r.setTitle(name);
                r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        /* يجيب صفحة أو بيانات من الإنترنت (يستخدمه «حمّل» عشان يعرف رابط المقطع) */
        @JavascriptInterface
        public String httpGet(String url) {
            java.net.HttpURLConnection c = null;
            try {
                c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                c.setConnectTimeout(15000); c.setReadTimeout(20000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
                c.setRequestProperty("Accept", "application/json,text/plain,*/*");
                java.io.InputStream in = c.getResponseCode() >= 400 ? c.getErrorStream() : c.getInputStream();
                if (in == null) return "";
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                byte[] b = new byte[8192]; int n;
                while ((n = in.read(b)) > 0 && o.size() < 3_000_000) o.write(b, 0, n);
                in.close();
                return o.toString("UTF-8");
            } catch (Exception e) {
                return "";
            } finally { if (c != null) c.disconnect(); }
        }

        /* تحميل مع «هوية متصفح» عشان بعض المواقع ترفض بدونها */
        @JavascriptInterface
        public boolean downloadWeb(String url, String name, String referer) {
            try {
                DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                r.addRequestHeader("User-Agent", "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
                if (referer != null && !referer.isEmpty()) r.addRequestHeader("Referer", referer);
                r.setTitle(name);
                r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "حمّل/" + name);
                ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public void checkUpdateNow() { runOnUiThread(() -> checkUpdate(true)); }

        @JavascriptInterface
        public String srcHash() { return BuildConfig.SRC_HASH; }

        @JavascriptInterface
        public boolean canInstall() {
            return Build.VERSION.SDK_INT < 26 || getPackageManager().canRequestPackageInstalls();
        }

        @JavascriptInterface
        public void allowInstall() {
            if (Build.VERSION.SDK_INT >= 26) {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            }
        }

        @JavascriptInterface
        public boolean installApk(String url, String name) {
            // نركّب بس من إصدارات أبو نواف نفسها، عشان ما تقدر أي صفحة غريبة تركّب شي
            if (url == null || !url.startsWith("https://github.com/05055love2-hue/tatbeeqati/releases/")) return false;
            try {
                File dir = getExternalFilesDir(null);
                name = String.valueOf(name).replaceAll("[^A-Za-z0-9._-]", "");
                if (name.isEmpty()) name = "app.apk";
                File f = new File(dir, name);
                if (f.exists()) f.delete();
                DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                r.setTitle(name);
                r.setMimeType("application/vnd.android.package-archive");
                r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE);
                r.setDestinationUri(Uri.fromFile(f));
                pendingInstallId = ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
                lastDlId = pendingInstallId;
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        /** عداد التحميل: كم تحمّل من آخر تطبيق (النسبة والحجم والحالة) */
        @JavascriptInterface
        public String dlProgress() {
            JSONObject o = new JSONObject();
            try {
                o.put("s", "none");
                if (lastDlId == -1) return o.toString();
                DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                android.database.Cursor c = dm.query(new DownloadManager.Query().setFilterById(lastDlId));
                if (c != null) {
                    if (c.moveToFirst()) {
                        long done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                        long total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                        int st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                        o.put("d", done); o.put("t", total);
                        o.put("p", total > 0 ? (int) (done * 100 / total) : -1);
                        o.put("s", st == DownloadManager.STATUS_SUCCESSFUL ? "ok" : st == DownloadManager.STATUS_FAILED ? "fail"
                            : st == DownloadManager.STATUS_PAUSED ? "wait" : st == DownloadManager.STATUS_PENDING ? "wait" : "run");
                    }
                    c.close();
                }
            } catch (Exception ignored) {}
            return o.toString();
        }

        /** إلغاء التحميل الجاري */
        @JavascriptInterface
        public void dlCancel() {
            try {
                if (lastDlId != -1) ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).remove(lastDlId);
                if (pendingInstallId == lastDlId) pendingInstallId = -1;
                lastDlId = -1;
            } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public String storageInfo() {
            JSONObject o = new JSONObject();
            try {
                StatFs st = new StatFs(Environment.getDataDirectory().getPath());
                o.put("total", st.getTotalBytes());
                o.put("free", st.getAvailableBytes());
                long cache = dirSize(getCacheDir()) + dirSize(getExternalCacheDir());
                o.put("myCache", cache);
            } catch (Exception ignored) {}
            return o.toString();
        }

        @JavascriptInterface
        public long clearMyCache() {
            long before = dirSize(getCacheDir()) + dirSize(getExternalCacheDir());
            runOnUiThread(() -> web.clearCache(true));
            deleteIn(getCacheDir());
            deleteIn(getExternalCacheDir());
            return before;
        }

        @JavascriptInterface
        public boolean openSettings(String action) {
            try {
                Intent i = new Intent(action);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }

    /* منع الفتح مرتين: لو انضغط نفس التطبيق مرتين ورا بعض (أقل من ثانية) نفتحه مرة وحدة بس */
    private String lastOpen = "";
    private long lastOpenAt = 0;
    private synchronized boolean twice(String k) {
        long now = android.os.SystemClock.uptimeMillis();
        if (k != null && k.equals(lastOpen) && now - lastOpenAt < 1000) return true;
        lastOpen = k == null ? "" : k; lastOpenAt = now;
        return false;
    }

    /** "الحزمة/الشاشة": بعض شاشات السيارة تحط كذا تطبيق (بلوتوث، راديو، موسيقى) في حزمة وحدة، فنفتح الشاشة نفسها */
    static Intent compIntent(String v) {
        if (v == null || v.indexOf('/') < 0) return null;
        String[] a = v.split("/", 2);
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        i.setComponent(new android.content.ComponentName(a[0], a[1]));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return i;
    }

    private boolean recreating = false;

    void rendererGone(WebView v) {
        try { if (v.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) v.getParent()).removeView(v); } catch (Throwable ignored) {}
        try { v.destroy(); } catch (Throwable ignored) {}
        if (recreating) return;
        recreating = true;
        runOnUiThread(() -> { try { recreate(); } catch (Throwable t) { finish(); startActivity(getIntent()); } });
    }

    /* قائمة تطبيقات الشاشة: كانت تنبني من جديد (مع رسم كل الأيقونات) كل ما ضغطت تغيير تطبيق،
       وهذا اللي كان يعلّق الشاشة ويطيّح التطبيق. الحين تنبني مرة وحدة في الخلفية وتنحفظ،
       وتتجدد بس إذا نزّلت أو حذفت تطبيق */
    private static volatile String appsCache = null;
    private static final Object appsLock = new Object();
    private static boolean appsWatch = false;
    private static java.lang.ref.WeakReference<MainActivity> cur = new java.lang.ref.WeakReference<>(null);

    void warmApps() {
        cur = new java.lang.ref.WeakReference<>(this);
        if (!appsWatch) {
            appsWatch = true;
            try {
                IntentFilter f = new IntentFilter();
                f.addAction(Intent.ACTION_PACKAGE_ADDED);
                f.addAction(Intent.ACTION_PACKAGE_REMOVED);
                f.addAction(Intent.ACTION_PACKAGE_CHANGED);
                f.addAction(Intent.ACTION_PACKAGE_REPLACED);
                f.addDataScheme("package");
                getApplicationContext().registerReceiver(new BroadcastReceiver() {
                    @Override public void onReceive(Context c, Intent i) { appsCache = null; warmLater(); }
                }, f);
            } catch (Throwable ignored) {}
        }
        warmLater();
    }

    private static void warmLater() {
        new Thread(() -> {
            try { Thread.sleep(2500); } catch (InterruptedException ignored) {}
            MainActivity a = cur.get();
            if (appsCache == null && a != null) try { a.appsJson(); } catch (Throwable ignored) {}
        }).start();
    }

    private static boolean selfInApps() { return "lanshrati".equals(BuildConfig.APK_NAME); }

    /* ضغط «لانشراتي» من صفحة التطبيقات: يفتح صفحته داخل نفس الشاشة */
    boolean openSelf(String pkg) {
        if (pkg == null || !selfInApps()) return false;
        if (!pkg.equals(getPackageName()) && !pkg.startsWith(getPackageName() + "/")) return false;
        runOnUiThread(() -> web.evaluateJavascript("window.lnOpen&&lnOpen()", null));
        return true;
    }

    String appsJson() {
        String c = appsCache;
        if (c != null) return c;
        synchronized (appsLock) {
            if (appsCache != null) return appsCache;
            String r = buildAppsJson();
            if (r.length() > 2) appsCache = r;
            return r;
        }
    }

    private String buildAppsJson() {
        JSONArray out = new JSONArray();
        PackageManager pm = getPackageManager();
        String[] cats = {Intent.CATEGORY_LAUNCHER, "android.intent.category.LEANBACK_LAUNCHER"};
        List<ResolveInfo> all = new ArrayList<>();
        java.util.Map<String, Integer> perPkg = new java.util.HashMap<>();
        Set<String> seen = new HashSet<>();
        for (String cat : cats) {
            try {
                for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) {
                    String p = r.activityInfo.packageName, k = p + "/" + r.activityInfo.name;
                    // لانشراتي يطلع بين التطبيقات (بدل زره على الواجهات)، وباقي تطبيقاتنا ما تعرض نفسها
                    if ((p.equals(getPackageName()) && !selfInApps()) || !seen.add(k)) continue;
                    if (p.equals(getPackageName())) all.add(0, r); else all.add(r);
                    perPkg.put(p, perPkg.containsKey(p) ? perPkg.get(p) + 1 : 1);
                }
            } catch (Throwable ignored) {}
        }
        // كل تطبيق لحاله: لو صار خطأ في واحد ما يوقف الباقي
        Set<String> names = new HashSet<>();
        for (ResolveInfo r : all) {
            try {
                String p = r.activityInfo.packageName;
                String n = niceName(r.loadLabel(pm).toString(), p);
                // نفس التطبيق بنفس الاسم مرتين (شاشتين له بنفس الاسم): نعرضه مرة وحدة
                if (!names.add(p + "|" + n)) continue;
                JSONObject o = new JSONObject();
                o.put("n", n);
                o.put("pkg", perPkg.get(p) > 1 ? p + "/" + r.activityInfo.name : p);
                String img = "";
                try { img = iconData(r.loadIcon(pm)); } catch (Throwable ignored) {}
                o.put("img", img);
                out.put(o);
            } catch (Throwable ignored) {}
        }
        return out.toString();
    }

    /* اسم التطبيق: بعض تطبيقات النظام ما لها اسم وتطلع باسمها التقني (مثل com.xxx.yyy)، نخليه اسم مقروء */
    static String niceName(String n, String pkg) {
        n = n == null ? "" : n.trim();
        if (n.isEmpty() || n.matches("(?i)[a-z0-9_]+(\\.[a-z0-9_]+)+") || n.equalsIgnoreCase(pkg)) {
            String src = n.isEmpty() ? pkg : n;
            String[] parts = src.split("\\.");
            String last = parts[parts.length - 1];
            if (parts.length > 1 && last.matches("(?i)(app|android|ui|main|launcher|activity)")) last = parts[parts.length - 2];
            last = last.replace('_', ' ').trim();
            if (last.isEmpty()) return src;
            return Character.toUpperCase(last.charAt(0)) + last.substring(1);
        }
        return n;
    }

    private static long dirSize(File d) {
        if (d == null || !d.exists()) return 0;
        if (d.isFile()) return d.length();
        long n = 0;
        File[] fs = d.listFiles();
        if (fs != null) for (File f : fs) n += dirSize(f);
        return n;
    }

    private static void deleteIn(File d) {
        if (d == null) return;
        File[] fs = d.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            if (f.isDirectory()) deleteIn(f);
            f.delete();
        }
    }
}
