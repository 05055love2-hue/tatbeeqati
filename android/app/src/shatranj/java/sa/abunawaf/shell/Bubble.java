package sa.abunawaf.shell;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.webkit.WebViewAssetLoader;

/** الفقاعة اللي تطلع فوق تطبيق الشطرنج، وتفتح لوحة المساعد */
public class Bubble {
    static Bubble current;
    static String lastError = "";
    final Context ctx;
    Runnable onClose;

    private WindowManager wm;
    private FrameLayout bubble;
    private LinearLayout panel;
    private WebView web;
    private WindowManager.LayoutParams bp, pp;
    private boolean panelShown = false;
    boolean compact = false;
    private int fullW, fullH, fullX, fullY;
    private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());

    private int dp(float v) { return Math.round(v * ctx.getResources().getDisplayMetrics().density); }
    private android.content.SharedPreferences sp() { return ctx.getSharedPreferences("chess", 0); }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    Bubble(Context c) { ctx = c; }

    /** يظهر الفقاعة. يرجع false لو صار خطأ (والسبب في lastError) */
    static synchronized boolean show(Context c, Runnable onClose) {
        if (current != null) { current.onClose = onClose != null ? onClose : current.onClose; return true; }
        Bubble x = new Bubble(c);
        x.onClose = onClose;
        try {
            x.wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            x.makeBubble();
            x.wm.addView(x.bubble, x.bp);
            current = x;
            lastError = "";
        } catch (Throwable e) {
            lastError = "الفقاعة: " + e;
            return false;
        }
        try { x.makePanel(); } catch (Throwable e) { lastError = "اللوحة: " + e; }
        return true;
    }

    static synchronized void hide() {
        Bubble x = current; current = null;
        Marks.hide();
        if (x == null) return;
        try { if (x.panelShown) x.wm.removeView(x.panel); else x.wm.removeView(x.bubble); } catch (Exception ignored) {}
        try { if (x.web != null) x.web.destroy(); } catch (Exception ignored) {}
    }

    private void close() {
        Runnable r = onClose;
        hide();
        if (r != null) r.run();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void makeBubble() {
        bubble = new FrameLayout(ctx);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#1f7a34"));
        bg.setStroke(dp(2), Color.WHITE);
        bubble.setBackground(bg);
        bubble.setElevation(dp(6));
        TextView t = new TextView(ctx);
        t.setText("♞");
        t.setTextColor(Color.WHITE);
        t.setTextSize(30);
        t.setGravity(Gravity.CENTER);
        bubble.addView(t, new FrameLayout.LayoutParams(-1, -1));

        bp = new WindowManager.LayoutParams(dp(56), dp(56), overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        bp.gravity = Gravity.TOP | Gravity.START;
        bp.x = sp().getInt("bx", dp(8));
        bp.y = sp().getInt("by", dp(160));

        bubble.setOnTouchListener(new Dragger(bp, true, this::showPanel));
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void makePanel() {
        DisplayMetrics m = ctx.getResources().getDisplayMetrics();
        int w = Math.min(m.widthPixels - dp(12), dp(360));
        int h = Math.min(m.heightPixels - dp(60), w + dp(150));
        fullW = w; fullH = h;

        panel = new LinearLayout(ctx);
        panel.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#16181d"));
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), Color.parseColor("#3a404c"));
        panel.setBackground(bg);
        panel.setClipToOutline(true);
        panel.setElevation(dp(10));

        // الشريط العلوي: للسحب + تصغير + إغلاق
        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(10), 0, dp(4), 0);
        head.setBackgroundColor(Color.parseColor("#22262e"));
        TextView title = new TextView(ctx);
        title.setText("♞ مساعد الشطرنج  ·  برمجة أبو نواف v" + BuildConfig.VERSION_NAME);
        title.setTextColor(Color.parseColor("#c9d1d9"));
        title.setTextSize(12);
        title.setSingleLine(true);
        head.addView(title, new LinearLayout.LayoutParams(0, -1, 1f));
        title.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        head.addView(headBtn("—", v -> { if (Link.active() || ChessA11y.want) setCompact(!compact); else hidePanel(); }), new LinearLayout.LayoutParams(dp(40), -1));
        head.addView(headBtn("✕", v -> { ChessA11y.want = false; Link.stop(null); close(); }), new LinearLayout.LayoutParams(dp(40), -1));
        panel.addView(head, new LinearLayout.LayoutParams(-1, dp(38)));

        web = makeWeb();
        panel.addView(web, new LinearLayout.LayoutParams(-1, 0, 1f));

        pp = new WindowManager.LayoutParams(w, h, overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        pp.gravity = Gravity.TOP | Gravity.START;
        pp.x = (m.widthPixels - w) / 2;
        pp.y = sp().getInt("py", dp(70));
        head.setOnTouchListener(new Dragger(pp, false, null));
    }

    private boolean revived = false;

    /** صفحة المساعد (لوحة الشطرنج والمحرك) */
    @SuppressLint("SetJavaScriptEnabled")
    private WebView makeWeb() {
        WebView web = new WebView(ctx);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(ctx)).build();
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
            // لو صفحة المساعد طاحت (غالبًا الذاكرة ما كفت المحرك القوي في الجوال):
            // نرجّعها بدل ما يطيح التطبيق كله ويرجع بدون ربط (وهذا اللي كان يخفي التحديد)
            @android.annotation.TargetApi(26)
            @Override public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) {
                sp().edit().putBoolean("lite", true).apply(); // من الحين نستخدم المحرك الخفيف في هالجوال
                main.post(() -> reviveWeb(v));
                return true;
            }
            @Override public void onPageFinished(WebView v, String url) {
                if (!revived || v != Bubble.this.web) return;
                revived = false;
                // نرجّع الوضع مثل ما كان: السطر المصغّر والربط
                v.evaluateJavascript("window.setCompact&&setCompact(" + compact + ")", null);
                if (Link.active()) v.evaluateJavascript("window.onLinkState&&onLinkState(true)", null);
                else if (ChessA11y.want) v.evaluateJavascript("window.autoLink&&autoLink()", null);
            }
        });
        web.setBackgroundColor(Color.parseColor("#16181d"));
        web.addJavascriptInterface(new LinkJs(), "Link");
        web.loadUrl("https://appassets.androidplatform.net/assets/panel.html" + (sp().getBoolean("lite", false) ? "?lite=1" : ""));
        return web;
    }

    /** نبني صفحة المساعد من جديد مكان اللي طاحت (اللعبة محفوظة فترجع مثل ما كانت) */
    private void reviveWeb(WebView dead) {
        if (dead != web || panel == null) return;
        int idx = panel.indexOfChild(dead);
        try { panel.removeView(dead); } catch (Exception ignored) {}
        try { dead.destroy(); } catch (Exception ignored) {}
        try {
            revived = true;
            web = makeWeb();
            panel.addView(web, idx >= 0 ? idx : panel.getChildCount(), new LinearLayout.LayoutParams(-1, 0, 1f));
        } catch (Throwable e) { web = null; lastError = "اللوحة: " + e; }
    }

    /** أوامر الربط اللي تجي من اللوحة (window.Link) */
    class LinkJs {
        @android.webkit.JavascriptInterface public void start() {
            main.post(() -> {
                try {
                    Intent i = new Intent(ctx, CaptureActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
                    ctx.startActivity(i);
                } catch (Exception e) { js("onLinkState(false," + org.json.JSONObject.quote("ما قدرت أطلب مشاركة الشاشة: " + e.getMessage()) + ")"); }
            });
        }
        @android.webkit.JavascriptInterface public void stop() { main.post(() -> { Link.stop(null); setCompact(false); }); }
        @android.webkit.JavascriptInterface public void snap() { Link.snap(ctx); }
        // مفعّلة وشغّالة فعلًا (أحيانًا أندرويد يوقفها وهي باينة مفعّلة في الإعدادات)
        @android.webkit.JavascriptInterface public boolean a11yOn() { return ChessA11y.inst != null; }
        @android.webkit.JavascriptInterface public boolean a11yStuck() { return ChessA11y.inst == null && ChessA11y.enabled(ctx); }
        @android.webkit.JavascriptInterface public void a11yWant(boolean on) { ChessA11y.want = on; if (on) ChessA11y.kick(); else main.post(() -> Marks.setBoard(null)); }
        @android.webkit.JavascriptInterface public void openA11y() {
            main.post(() -> {
                try { ctx.startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (Exception e) { js("toast('افتح الإعدادات ← إمكانية الوصول')"); }
            });
        }
        @android.webkit.JavascriptInterface public void compactNow() { main.post(() -> setCompact(true)); }
        @android.webkit.JavascriptInterface public void setBoard(int x, int y, int s) {
            main.post(() -> {
                android.graphics.Rect r = new android.graphics.Rect(x, y, x + s, y + s);
                if (!r.equals(Marks.board)) { Marks.setBoard(r); Link.screenBoard = r; if (compact) { compact = false; setCompact(true); } }
            });
        }
        @android.webkit.JavascriptInterface public void copy(String t) {
            main.post(() -> {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("chess", t));
            });
        }
        @android.webkit.JavascriptInterface public void expand() { main.post(() -> setCompact(false)); }
        @android.webkit.JavascriptInterface public void mark(int a, int b) { main.post(() -> Marks.set(ctx, a, b)); }
    }

    /** نرسل أمر للوحة (JavaScript) */
    static void js(final String code) {
        final Bubble x = current;
        if (x == null || x.web == null) return;
        x.main.post(() -> { try { x.web.evaluateJavascript(code, null); } catch (Exception ignored) {} });
    }

    /** الوضع المصغّر: سطر النصيحة بس، بعيد عن اللوحة */
    void setCompact(boolean c) {
        if (!panelShown) showPanel();
        if (!panelShown || c == compact) return;
        compact = c;
        DisplayMetrics m = ctx.getResources().getDisplayMetrics();
        if (c) {
            fullX = pp.x; fullY = pp.y;
            pp.width = m.widthPixels - dp(16); pp.height = dp(96); pp.x = dp(8);
            pp.y = Link.compactY(this, dp(96), dp(30));
        } else {
            pp.width = fullW; pp.height = fullH; pp.x = fullX; pp.y = fullY;
        }
        try { wm.updateViewLayout(panel, pp); } catch (Exception ignored) {}
        js("window.setCompact&&setCompact(" + c + ")");
    }

    /** مكان نوافذنا على الشاشة (عشان نتجاهل المربعات اللي تحتها وقت القراءة) */
    android.graphics.Rect visibleRect() {
        View v = panelShown ? panel : bubble;
        int[] loc = new int[2];
        try { v.getLocationOnScreen(loc); } catch (Exception e) { return null; }
        if (v.getWidth() == 0) return null;
        return new android.graphics.Rect(loc[0], loc[1], loc[0] + v.getWidth(), loc[1] + v.getHeight());
    }

    int dpx(float v) { return dp(v); }

    private TextView headBtn(String txt, View.OnClickListener l) {
        TextView b = new TextView(ctx);
        b.setText(txt);
        b.setTextColor(Color.WHITE);
        b.setTextSize(17);
        b.setGravity(Gravity.CENTER);
        b.setOnClickListener(l);
        return b;
    }

    private void showPanel() {
        if (panelShown) return;
        if (panel == null || web == null) {
            // اللوحة ما انبنت أول مرة (مثلًا WebView كان يتحدث): نحاول من جديد
            try { makePanel(); } catch (Throwable e) { lastError = "اللوحة: " + e; return; }
        }
        try { wm.removeView(bubble); } catch (Exception ignored) {}
        try { wm.addView(panel, pp); panelShown = true; }
        catch (Throwable e) { lastError = "اللوحة: " + e; try { wm.addView(bubble, bp); } catch (Exception ignored) {} return; }
        web.evaluateJavascript("window.reloadGame&&reloadGame()", null);
    }

    private void hidePanel() {
        if (!panelShown) return;
        panelShown = false;
        try { wm.removeView(panel); } catch (Exception ignored) {}
        try { wm.addView(bubble, bp); } catch (Exception ignored) {}
    }

    /** سحب النافذة بالإصبع، والضغطة الخفيفة = فتح */
    private class Dragger implements View.OnTouchListener {
        final WindowManager.LayoutParams p; final boolean isBubble; final Runnable onTap;
        int sx, sy; float tx, ty; boolean moved;
        Dragger(WindowManager.LayoutParams p, boolean isBubble, Runnable onTap) { this.p = p; this.isBubble = isBubble; this.onTap = onTap; }

        @Override public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    sx = p.x; sy = p.y; tx = e.getRawX(); ty = e.getRawY(); moved = false; return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - tx, dy = e.getRawY() - ty;
                    if (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6)) moved = true;
                    if (moved) {
                        p.x = sx + (int) dx; p.y = Math.max(0, sy + (int) dy);
                        try { wm.updateViewLayout(isBubble ? bubble : panel, p); } catch (Exception ignored) {}
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved) { if (onTap != null) onTap.run(); else v.performClick(); }
                    else sp().edit()
                            .putInt(isBubble ? "bx" : "px", p.x).putInt(isBubble ? "by" : "py", p.y).apply();
                    return true;
            }
            return false;
        }
    }

}
