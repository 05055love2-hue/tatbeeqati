package sa.abunawaf.shell;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * أدوات التطبيقات القديمة (مشغّلي، فخامة، سيارتي) عشان تشتغل داخل التطبيقات الجديدة:
 * Native, YT/YTN (يوتيوب داخل الشاشة), MP/MPN (الخريطة), BlackScr, X.
 */
public class Compat {
    static final int REQ_VOICE = 41;
    static final int REQ_PERMS = 42;

    final Activity act;
    final FrameLayout root;
    final WebView main;
    final Handler ui = new Handler(Looper.getMainLooper());
    final SharedPreferences prefs;
    Overlay yt, map;
    View black;
    float oldBright = -1f;
    TextToSpeech tts;
    boolean ttsReady = false;

    // OBD
    BluetoothSocket obdSock;
    InputStream obdIn;
    OutputStream obdOut;
    final Object obdLock = new Object();
    final List<JSONObject> scanFound = new ArrayList<>();
    BroadcastReceiver scanRx;

    Compat(Activity a, FrameLayout r, WebView w) {
        act = a; root = r; main = w;
        prefs = a.getSharedPreferences("compat", Context.MODE_PRIVATE);
    }

    void attach() {
        yt = new Overlay("https://m.youtube.com", true);
        map = new Overlay("https://www.google.com/maps", false);
        main.addJavascriptInterface(new NativeJs(), "Native");
        main.addJavascriptInterface(yt, "YT");
        main.addJavascriptInterface(yt, "YTN");
        main.addJavascriptInterface(map, "MP");
        main.addJavascriptInterface(map, "MPN");
        main.addJavascriptInterface(new BlackJs(), "BlackScr");
        main.addJavascriptInterface(new XJs(), "X");
    }

    void js(final String code) {
        ui.post(() -> main.evaluateJavascript(code, null));
    }

    static String q(String s) { return JSONObject.quote(s == null ? "" : s); }

    /** يرجع true إذا تعامل مع زر الرجوع */
    boolean onBack() {
        if (black != null) { blackOff(); return true; }
        if (yt.full != null) { yt.chrome.onHideCustomView(); return true; }
        return false;
    }

    void onPageStarted() {
        yt.hideNow();
        map.hideNow();
    }

    boolean onResult(int req, int res, Intent data) {
        if (req != REQ_VOICE) return false;
        String t = "";
        if (res == Activity.RESULT_OK && data != null) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) t = r.get(0);
        }
        js("window.onVoice&&window.onVoice(" + q(t) + ")");
        return true;
    }

    void onPerms(String[] p, int[] g) {
        for (int i = 0; i < p.length; i++) {
            if (Manifest.permission.RECORD_AUDIO.equals(p[i])) {
                js("window.onMicPerm&&window.onMicPerm(" + (g[i] == PackageManager.PERMISSION_GRANTED) + ")");
            }
        }
    }

    void blackOff() {
        ui.post(() -> {
            if (black != null) { root.removeView(black); black = null; }
            WindowManager.LayoutParams lp = act.getWindow().getAttributes();
            lp.screenBrightness = oldBright;
            act.getWindow().setAttributes(lp);
        });
    }

    /* ========== يوتيوب / الخريطة فوق الصفحة ========== */
    class Overlay {
        final String home;
        final boolean isYt;
        WebView w;
        View full;
        WebChromeClient chrome;
        String homeUrl;
        volatile String info = "";
        volatile boolean playing = false;
        String adblock = null;
        // تخطّي الإعلانات: مطفي إلا إذا شغّله المستخدم من الإعدادات (في لانشراتي)
        boolean adOn() { return adblock != null && (!"lanshrati".equals(BuildConfig.APK_NAME) || "1".equals(prefs.getString("adskip", ""))); }
        Runnable poll;

        Overlay(String h, boolean y) { home = h; homeUrl = h; isYt = y; }

        void ensure() {
            if (w != null) return;
            w = new WebView(act);
            WebSettings s = w.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setMediaPlaybackRequiresUserGesture(false);
            s.setGeolocationEnabled(true);
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
            w.setBackgroundColor(Color.BLACK);
            if (isYt) adblock = readAsset("adblock.js");
            w.setWebViewClient(new WebViewClient() {
                @Override
                public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                    String sc = r.getUrl().getScheme();
                    if ("http".equals(sc) || "https".equals(sc)) return false;
                    // صفحة الخرائط (وأحيانًا يوتيوب) تحاول تفتح التطبيق الخارجي لحالها أول ما تفتح:
                    // نمنعها، وما نفتح تطبيق برا إلا إذا المستخدم ضغط بنفسه
                    if (!r.hasGesture()) return true;
                    try {
                        Intent i = r.getUrl().toString().startsWith("intent:")
                                ? Intent.parseUri(r.getUrl().toString(), Intent.URI_INTENT_SCHEME)
                                : new Intent(Intent.ACTION_VIEW, r.getUrl());
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        act.startActivity(i);
                    } catch (Exception ignored) {}
                    return true;
                }

                @android.annotation.TargetApi(26)
                @Override
                public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) {
                    if (v == w) w = null;
                    ((MainActivity) act).rendererGone(v);
                    return true;
                }

                @Override
                public void onPageStarted(WebView v, String url, android.graphics.Bitmap f) {
                    if (adOn()) v.evaluateJavascript(adblock, null);
                }

                @Override
                public void onPageFinished(WebView v, String url) {
                    if (adOn()) v.evaluateJavascript(adblock, null);
                }
            });
            chrome = new WebChromeClient() {
                @Override
                public void onShowCustomView(View view, CustomViewCallback cb) {
                    full = view;
                    root.addView(view, new FrameLayout.LayoutParams(-1, -1));
                }

                @Override
                public void onHideCustomView() {
                    if (full != null) root.removeView(full);
                    full = null;
                }

                @Override
                public void onGeolocationPermissionsShowPrompt(String o, android.webkit.GeolocationPermissions.Callback cb) {
                    cb.invoke(o, true, true);
                }
            };
            w.setWebChromeClient(chrome);
            w.setVisibility(View.GONE);
            root.addView(w, new FrameLayout.LayoutParams(10, 10));
            w.loadUrl(homeUrl);
            if (isYt) {
                poll = new Runnable() {
                    @Override public void run() {
                        if (MainActivity.bgSave()) { ui.postDelayed(this, 5000); return; }
                        if (w != null) {
                            w.evaluateJavascript("(function(){var v=document.querySelector('video');var t=(document.title||'').replace(/ - YouTube( Music)?$/,'');"
                                    + "var a=document.querySelector('.slim-owner-channel-name,.ytm-slim-owner-renderer a,.byline a');"
                                    + "return JSON.stringify({t:v&&v.src?t:'',u:location.href,p:!!(v&&!v.paused&&!v.ended),c:v?v.currentTime||0:0,d:v&&isFinite(v.duration)?v.duration:0,a:a?a.textContent.trim():''})})()", val -> {
                                try {
                                    String s2 = new JSONArray("[" + val + "]").getString(0);
                                    info = s2;
                                    playing = new JSONObject(s2).optBoolean("p");
                                } catch (Exception ignored) {}
                            });
                        }
                        ui.postDelayed(this, 1000);
                    }
                };
                ui.postDelayed(poll, 1500);
            }
        }

        void hideNow() {
            ui.post(() -> { if (w != null) w.setVisibility(View.GONE); });
        }

        @JavascriptInterface
        public void show(final int x, final int y, final int wd, final int ht) {
            ui.post(() -> {
                ensure();
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.max(1, wd), Math.max(1, ht));
                // مهم: نثبّته من اليسار فوق، لأن التطبيق عربي (من اليمين لليسار) وكان يلصق المربع على اليمين
                lp.gravity = android.view.Gravity.TOP | android.view.Gravity.LEFT;
                lp.leftMargin = x; lp.topMargin = y;
                w.setLayoutParams(lp);
                w.setVisibility(View.VISIBLE);
                w.bringToFront();
                if (black != null) black.bringToFront();
            });
        }

        @JavascriptInterface
        public void hide() { hideNow(); }

        @JavascriptInterface
        public void run(final String code) {
            ui.post(() -> { ensure(); w.evaluateJavascript(code, null); });
        }

        @JavascriptInterface
        public void back() {
            ui.post(() -> { ensure(); if (w.canGoBack()) w.goBack(); });
        }

        @JavascriptInterface
        public void home() {
            ui.post(() -> { ensure(); w.loadUrl(homeUrl); });
        }

        @JavascriptInterface
        public void load(final String url) {
            ui.post(() -> { ensure(); w.loadUrl(url); });
        }

        @JavascriptInterface
        public void setMode(final String url, final String ua) {
            ui.post(() -> {
                ensure();
                w.getSettings().setUserAgentString(ua == null || ua.isEmpty() ? null : ua);
                if (url != null && !url.isEmpty()) { homeUrl = url; w.loadUrl(url); }
            });
        }

        @JavascriptInterface
        public void setDesktop(final boolean on) {
            ui.post(() -> {
                ensure();
                w.getSettings().setUserAgentString(on
                        ? "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
                        : null);
                w.reload();
            });
        }

        @JavascriptInterface
        public void voice() {
            startVoice();
        }
    }

    String readAsset(String name) {
        try (InputStream in = act.getAssets().open(name)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            return o.toString("UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    boolean startVoice() {
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "تكلّم…");
            if (i.resolveActivity(act.getPackageManager()) == null) return false;
            act.startActivityForResult(i, REQ_VOICE);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /* ========== Native ========== */
    class NativeJs {
        @JavascriptInterface
        public String getApps() {
            return ((MainActivity) act).appsJson();
        }

        boolean launch(String pkg) {
            if (((MainActivity) act).openSelf(pkg)) return true;
            try {
                Intent c = MainActivity.compIntent(pkg);
                if (c != null) { act.startActivity(c); return true; }
                PackageManager pm = act.getPackageManager();
                Intent i = pm.getLaunchIntentForPackage(pkg);
                if (i == null) i = pm.getLeanbackLaunchIntentForPackage(pkg);
                if (i == null) return false;
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                act.startActivity(i);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface public boolean open(String pkg) { return launch(pkg); }
        @JavascriptInterface public boolean openApp(String pkg) { return launch(pkg); }
        @JavascriptInterface public boolean openSide(String pkg) { return false; }
        @JavascriptInterface public boolean openInBox(String pkg, int x, int y, int w, int h) { return false; }

        @JavascriptInterface
        public boolean openAction(String action) {
            try {
                Intent i = new Intent(action);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                act.startActivity(i);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public boolean openUrl(String url) {
            try {
                Intent i = url.startsWith("intent:") ? Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                        : new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                act.startActivity(i);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public void vol(int d) {
            AudioManager am = (AudioManager) act.getSystemService(Context.AUDIO_SERVICE);
            int dir = d > 0 ? AudioManager.ADJUST_RAISE : d < 0 ? AudioManager.ADJUST_LOWER : AudioManager.ADJUST_SAME;
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI);
        }

        @JavascriptInterface
        public void mediaKey(int code) {
            AudioManager am = (AudioManager) act.getSystemService(Context.AUDIO_SERVICE);
            long t = SystemClock.uptimeMillis();
            am.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0));
            am.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0));
        }

        @JavascriptInterface
        public String status() {
            JSONObject o = new JSONObject();
            try {
                ConnectivityManager cm = (ConnectivityManager) act.getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkInfo ni = cm.getActiveNetworkInfo();
                boolean conn = ni != null && ni.isConnected();
                WifiManager wm = (WifiManager) act.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                boolean wOn = wm != null && wm.isWifiEnabled();
                int lvl = -1;
                if (wm != null && wOn) {
                    WifiInfo wi = wm.getConnectionInfo();
                    if (wi != null && wi.getNetworkId() != -1) lvl = WifiManager.calculateSignalLevel(wi.getRssi(), 4);
                }
                o.put("wOn", wOn || conn);
                o.put("wConn", conn);
                o.put("wLvl", conn ? (lvl < 0 ? 3 : lvl) : -1);
            } catch (Exception ignored) {}
            try {
                BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
                boolean on = ba != null && ba.isEnabled();
                boolean c = false;
                if (on) {
                    c = ba.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED
                            || ba.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED;
                }
                o.put("bOn", on);
                o.put("bConn", c);
            } catch (Exception e) {
                try { o.put("bOn", false); o.put("bConn", false); } catch (Exception ignored) {}
            }
            try {
                LocationManager lm = (LocationManager) act.getSystemService(Context.LOCATION_SERVICE);
                o.put("gps", lm != null && lm.isProviderEnabled(LocationManager.GPS_PROVIDER));
            } catch (Exception ignored) {}
            try {
                AudioManager am = (AudioManager) act.getSystemService(Context.AUDIO_SERVICE);
                int mx = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                o.put("vol", mx > 0 ? am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / mx : -1);
            } catch (Exception ignored) {}
            try {
                Intent b = act.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                int lv = b == null ? -1 : b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int sc = b == null ? -1 : b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                int stt = b == null ? -1 : b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                int plug = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
                // شاشات السيارة غالبًا ما فيها بطارية
                boolean present = b != null && b.getBooleanExtra(BatteryManager.EXTRA_PRESENT, false);
                o.put("bat", present && lv >= 0 && sc > 0 ? lv * 100 / sc : -1);
                o.put("chg", stt == BatteryManager.BATTERY_STATUS_CHARGING || plug != 0);
            } catch (Exception ignored) {}
            return o.toString();
        }

        @JavascriptInterface
        public boolean saveFile(String name, String data) {
            try {
                File dir = act.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                if (dir == null) return false;
                dir.mkdirs();
                try (FileOutputStream f = new FileOutputStream(new File(dir, name))) {
                    f.write(data.getBytes("UTF-8"));
                }
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }

    /* ========== الشاشة السودا ========== */
    class BlackJs {
        @JavascriptInterface
        public void on() {
            ui.post(() -> {
                if (black != null) return;
                black = new View(act);
                black.setBackgroundColor(Color.BLACK);
                black.setOnClickListener(v -> blackOff());
                root.addView(black, new FrameLayout.LayoutParams(-1, -1));
                WindowManager.LayoutParams lp = act.getWindow().getAttributes();
                oldBright = lp.screenBrightness;
                lp.screenBrightness = 0.01f;
                act.getWindow().setAttributes(lp);
            });
        }

        @JavascriptInterface
        public void off() { blackOff(); }
    }

    /* ========== X: الصوت والإعدادات والقطعة ========== */
    class XJs {
        @JavascriptInterface public String getPref(String k) { return prefs.getString(k, ""); }
        @JavascriptInterface public void setPref(String k, String v) { prefs.edit().putString(k, v).apply(); }

        @JavascriptInterface
        public void speak(final String t) {
            ui.post(() -> {
                if (tts == null) {
                    tts = new TextToSpeech(act, st -> {
                        ttsReady = st == TextToSpeech.SUCCESS;
                        if (ttsReady) {
                            tts.setLanguage(new Locale("ar"));
                            tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "x");
                        }
                    });
                } else if (ttsReady) {
                    tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "x");
                }
            });
        }

        @JavascriptInterface public boolean listen() { return startVoice(); }
        @JavascriptInterface public String wave() { return ""; }
        @JavascriptInterface public boolean waveStart() { return false; }
        @JavascriptInterface public boolean waveStop() { return false; }
        @JavascriptInterface public boolean ytPlaying() { return yt.playing; }
        @JavascriptInterface public String ytInfo() { return yt.info; }

        @JavascriptInterface
        public boolean canOverlay() {
            return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(act);
        }

        @JavascriptInterface
        public void openOverlay() {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + act.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                act.startActivity(i);
            } catch (Exception ignored) {}
        }

        @JavascriptInterface public String notes() { return "[]"; }
        @JavascriptInterface public boolean delNote(String n) { return false; }
        @JavascriptInterface public boolean recStart() { return false; }
        @JavascriptInterface public String recStop() { return ""; }

        /* القطعة OBD عن طريق البلوتوث العادي */
        @JavascriptInterface
        public String obdPaired() {
            JSONArray a = new JSONArray();
            try {
                BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
                if (ba != null) {
                    Set<BluetoothDevice> s = ba.getBondedDevices();
                    for (BluetoothDevice d : s) {
                        JSONObject o = new JSONObject();
                        o.put("n", d.getName() == null ? d.getAddress() : d.getName());
                        o.put("a", d.getAddress());
                        a.put(o);
                    }
                }
            } catch (Exception ignored) {}
            return a.toString();
        }

        @JavascriptInterface
        public boolean obdScan() {
            try {
                final BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
                if (ba == null || !ba.isEnabled()) return false;
                if (Build.VERSION.SDK_INT >= 23 && act.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    act.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_PERMS);
                    return false;
                }
                synchronized (scanFound) { scanFound.clear(); }
                if (scanRx == null) {
                    scanRx = new BroadcastReceiver() {
                        @Override public void onReceive(Context c, Intent i) {
                            BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                            if (d == null) return;
                            try {
                                JSONObject o = new JSONObject();
                                o.put("n", d.getName() == null ? d.getAddress() : d.getName());
                                o.put("a", d.getAddress());
                                synchronized (scanFound) { scanFound.add(o); }
                            } catch (Exception ignored) {}
                        }
                    };
                    act.registerReceiver(scanRx, new IntentFilter(BluetoothDevice.ACTION_FOUND));
                }
                ba.startDiscovery();
                ui.postDelayed(() -> {
                    try { ba.cancelDiscovery(); } catch (Exception ignored) {}
                    JSONArray a = new JSONArray();
                    synchronized (scanFound) { for (JSONObject o : scanFound) a.put(o); }
                    js("window.onObdScan&&window.onObdScan(" + a + ",'')");
                }, 8000);
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public void obdConnect(final String addr) {
            new Thread(() -> {
                boolean ok = false;
                String msg = "";
                try {
                    obdClose();
                    BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
                    try { ba.cancelDiscovery(); } catch (Exception ignored) {}
                    BluetoothDevice d = ba.getRemoteDevice(addr);
                    UUID spp = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
                    BluetoothSocket s;
                    try {
                        s = d.createRfcommSocketToServiceRecord(spp);
                        s.connect();
                    } catch (Exception e1) {
                        s = d.createInsecureRfcommSocketToServiceRecord(spp);
                        s.connect();
                    }
                    synchronized (obdLock) { obdSock = s; obdIn = s.getInputStream(); obdOut = s.getOutputStream(); }
                    ok = true;
                } catch (Exception e) {
                    msg = "ما قدرت أتصل بالقطعة";
                }
                js("window.onObdConn&&window.onObdConn(" + ok + "," + q(msg) + ")");
            }).start();
        }

        @JavascriptInterface
        public void obdSend(final int id, final String cmd) {
            new Thread(() -> {
                String out = "";
                synchronized (obdLock) {
                    try {
                        if (obdOut != null) {
                            while (obdIn.available() > 0) obdIn.read();
                            obdOut.write((cmd + "\r").getBytes("US-ASCII"));
                            obdOut.flush();
                            StringBuilder sb = new StringBuilder();
                            long end = System.currentTimeMillis() + 5000;
                            while (System.currentTimeMillis() < end) {
                                if (obdIn.available() > 0) {
                                    int c = obdIn.read();
                                    if (c == '>') break;
                                    sb.append((char) c);
                                } else {
                                    Thread.sleep(20);
                                }
                            }
                            out = sb.toString().trim();
                        }
                    } catch (Exception e) {
                        out = "";
                    }
                }
                js("window.onObdResp&&window.onObdResp(" + id + "," + q(out) + ")");
            }).start();
        }

        @JavascriptInterface
        public void obdOff() { obdClose(); }
    }

    void obdClose() {
        synchronized (obdLock) {
            try { if (obdSock != null) obdSock.close(); } catch (Exception ignored) {}
            obdSock = null; obdIn = null; obdOut = null;
        }
    }

    void destroy() {
        obdClose();
        try { if (scanRx != null) act.unregisterReceiver(scanRx); } catch (Exception ignored) {}
        if (tts != null) tts.shutdown();
    }
}
