package sa.abunawaf.shell;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

import java.util.Locale;

/**
 * قلب شريطي: يحس لما تسحب من فوق ويطلع الشريط الجديد،
 * ويسكّر الشريط القديم إذا انفتح • برمجة أبو نواف
 */
public class ShService extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
    static ShService me;

    final Handler h = new Handler(Looper.getMainLooper());
    private WindowManager wm;

    private WebView panel;
    private WindowManager.LayoutParams plp;
    private boolean ready = false, showing = false;
    private String pending = null;

    private View edge;
    private long lastShow = 0;

    @Override
    protected void onServiceConnected() {
        me = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        Sh.sp(this).registerOnSharedPreferenceChangeListener(this);
        ensurePanel();
        setEdge();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String k) {
        if ("cfg".equals(k)) h.post(() -> {
            setEdge();
            if (panel != null && ready) panel.evaluateJavascript("window.applyCfg&&applyCfg()", null);
        });
    }

    float dp() { return getResources().getDisplayMetrics().density; }

    /* ================= منطقة السحب فوق ================= */
    void setEdge() {
        if (wm == null) return;
        if (edge != null) { try { wm.removeView(edge); } catch (Throwable ignored) {} edge = null; }
        if (!Sh.on(this, "edge", true)) return;
        final float d = dp();
        int hh = Math.max(6, Sh.cfg(this).optInt("edgeH", 14));
        edge = new View(this);
        edge.setBackgroundColor(Sh.on(this, "showEdge", false) ? 0x557F77DD : Color.TRANSPARENT);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, (int) (hh * d),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.y = 0;
        edge.setOnTouchListener(new View.OnTouchListener() {
            float y0;
            boolean done;
            @Override
            public boolean onTouch(View v, MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: y0 = ev.getRawY(); done = false; break;
                    case MotionEvent.ACTION_MOVE:
                        if (!done && ev.getRawY() - y0 > 22 * d) { done = true; show(); }
                        break;
                }
                return true;
            }
        });
        try { wm.addView(edge, lp); } catch (Throwable t) { edge = null; }
    }

    /* ================= الشريط نفسه ================= */
    void ensurePanel() {
        if (panel != null || wm == null) return;
        try {
            panel = new WebView(this);
            panel.setBackgroundColor(Color.TRANSPARENT);
            WebSettings ws = panel.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setAllowFileAccess(true);
            ws.setDomStorageEnabled(true);
            panel.addJavascriptInterface(new Js(), "SH");
            panel.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView v, String u) {
                    ready = true;
                    if (pending != null) { v.evaluateJavascript(pending, null); pending = null; }
                }
            });
            panel.loadUrl("file:///android_asset/panel.html");
            plp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    flags(false), PixelFormat.TRANSLUCENT);
            plp.gravity = Gravity.TOP | Gravity.START;
            panel.setVisibility(View.GONE);
            wm.addView(panel, plp);
        } catch (Throwable t) {
            panel = null;
        }
    }

    static int flags(boolean touch) {
        int f = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        if (!touch) f |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        return f;
    }

    void run(String js) {
        if (panel == null) return;
        if (ready) panel.evaluateJavascript(js, null); else pending = js;
    }

    void show() {
        ensurePanel();
        if (panel == null || showing) return;
        showing = true;
        lastShow = System.currentTimeMillis();
        plp.flags = flags(true);
        try { wm.updateViewLayout(panel, plp); } catch (Throwable ignored) {}
        panel.setVisibility(View.VISIBLE);
        run("window.openP&&openP()");
    }

    /** anim = نخلي الواجهة تسوي حركة الإغلاق بنفسها */
    void hide(boolean anim) {
        if (panel == null || !showing) return;
        showing = false;
        if (anim) run("window.closeP&&closeP()");
        h.postDelayed(() -> {
            if (showing || panel == null) return;
            panel.setVisibility(View.GONE);
            plp.flags = flags(false);
            try { wm.updateViewLayout(panel, plp); } catch (Throwable ignored) {}
        }, 320);
    }

    void refresh() {
        if (showing) run("window.loadN&&loadN()");
    }

    /* ================= نسكّر الشريط القديم ونطلع الجديد ================= */
    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (e.getPackageName() == null || !"com.android.systemui".contentEquals(e.getPackageName())) return;
        if (!Sh.on(this, "hideOld", true) || showing) return;
        if (!isShade(e)) return;
        if (Build.VERSION.SDK_INT >= 31) performGlobalAction(15); // GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE
        else performGlobalAction(GLOBAL_ACTION_BACK);
        h.postDelayed(this::show, 180);
    }

    static boolean isShade(AccessibilityEvent e) {
        StringBuilder b = new StringBuilder();
        try { for (CharSequence c : e.getText()) b.append(c).append(' '); } catch (Throwable ignored) {}
        if (e.getContentDescription() != null) b.append(e.getContentDescription()).append(' ');
        if (e.getClassName() != null) b.append(e.getClassName());
        String s = b.toString().toLowerCase(Locale.ROOT);
        return s.contains("shade") || s.contains("notification") || s.contains("quick settings")
                || s.contains("statusbarwindow") || s.contains("notificationpanel")
                || s.contains("إشعار") || s.contains("الإشعارات") || s.contains("الإعدادات السريعة");
    }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        if (showing && e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP) h.post(() -> hide(true));
            return true;
        }
        return false;
    }

    void openApp(Intent i) {
        hide(true);
        try { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); } catch (Throwable ignored) {}
    }

    /* ================= جسر الواجهة (window.SH) ================= */
    class Js {
        @JavascriptInterface
        public String state() {
            JSONObject o = new JSONObject();
            try {
                o.put("wifi", Sh.wifiOn(ShService.this));
                o.put("bt", Sh.btOn());
                o.put("vol", Sh.vol(ShService.this));
                o.put("bright", Sh.bright(ShService.this));
                o.put("canBright", Sh.canBright(ShService.this));
                o.put("notif", ShNotif.me != null);
                o.put("ver", BuildConfig.VERSION_NAME);
            } catch (Exception ignored) {}
            return o.toString();
        }

        @JavascriptInterface
        public String cfg() { return Sh.cfg(ShService.this).toString(); }

        @JavascriptInterface
        public String notifs() {
            ShNotif n = ShNotif.me;
            return n == null ? "null" : n.list();
        }

        @JavascriptInterface
        public void open(final String key) {
            h.post(() -> {
                ShNotif n = ShNotif.me;
                hide(true);
                if (n != null) n.open(key);
            });
        }

        @JavascriptInterface
        public void dismiss(String key) { ShNotif n = ShNotif.me; if (n != null) n.dismiss(key); }

        @JavascriptInterface
        public void clearAll() { ShNotif n = ShNotif.me; if (n != null) n.clearAll(); }

        @JavascriptInterface
        public boolean wifi() {
            if (Sh.toggleWifi(ShService.this)) return true;
            h.post(() -> openApp(new Intent(Build.VERSION.SDK_INT >= 29 ? "android.settings.panel.action.WIFI" : Settings.ACTION_WIFI_SETTINGS)));
            return false;
        }

        @JavascriptInterface
        public boolean bt() {
            if (Sh.toggleBt()) return true;
            h.post(() -> openApp(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
            return false;
        }

        @JavascriptInterface
        public void page(final String which) {
            h.post(() -> {
                switch (which) {
                    case "wifi": openApp(new Intent(Settings.ACTION_WIFI_SETTINGS)); break;
                    case "bt": openApp(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)); break;
                    case "data": openApp(new Intent(Settings.ACTION_WIRELESS_SETTINGS)); break;
                    case "hotspot": hide(true); Sh.openHotspot(ShService.this); break;
                    case "sound": openApp(new Intent(Settings.ACTION_SOUND_SETTINGS)); break;
                    case "display": openApp(new Intent(Settings.ACTION_DISPLAY_SETTINGS)); break;
                    case "app": {
                        Intent i = getPackageManager().getLaunchIntentForPackage(getPackageName());
                        if (i != null) openApp(i);
                        break;
                    }
                    default: openApp(new Intent(Settings.ACTION_SETTINGS));
                }
            });
        }

        @JavascriptInterface
        public void setVol(int p) { Sh.setVol(ShService.this, p); }

        @JavascriptInterface
        public boolean setBright(int p) {
            if (Sh.setBright(ShService.this, p)) return true;
            h.post(() -> openApp(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()))));
            return false;
        }

        @JavascriptInterface
        public void act(final String a) {
            h.post(() -> {
                switch (a) {
                    case "home": hide(true); performGlobalAction(GLOBAL_ACTION_HOME); break;
                    case "lock":
                        hide(false);
                        if (Build.VERSION.SDK_INT >= 28) performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
                        break;
                    case "shot":
                        hide(false);
                        if (Build.VERSION.SDK_INT >= 28) h.postDelayed(() -> performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT), 600);
                        break;
                    case "recents": hide(true); performGlobalAction(GLOBAL_ACTION_RECENTS); break;
                }
            });
        }

        @JavascriptInterface
        public void close() { h.post(() -> hide(false)); }
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        me = null;
        try { Sh.sp(this).unregisterOnSharedPreferenceChangeListener(this); } catch (Throwable ignored) {}
        h.removeCallbacksAndMessages(null);
        if (edge != null) { try { wm.removeView(edge); } catch (Throwable ignored) {} edge = null; }
        if (panel != null) { try { wm.removeView(panel); panel.destroy(); } catch (Throwable ignored) {} panel = null; }
        super.onDestroy();
    }
}
