package sa.abunawaf.shell;

import android.annotation.TargetApi;
import android.app.Activity;
import android.app.Application;
import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** قفل لوحتي بالبصمة أو رمز الجوال: غطاء فوق الواجهة لين تتأكد من صاحب الجوال • برمجة أبو نواف */
class Lock implements Application.ActivityLifecycleCallbacks {
    /** لو رجعت خلال دقيقة (مثل ما ترسل واتساب وترجع) ما يطلب البصمة مرة ثانية */
    private static final long GRACE = 60_000L;
    private static boolean open = false;
    private static long left = 0;

    private final Activity a;
    private final WebView web;
    private View cover;
    private boolean asking = false;

    Lock(Activity a, WebView web) { this.a = a; this.web = web; }

    static boolean isOn(Context c) { return Lw.sp(c).getBoolean("lock", false); }

    /** البصمة مع رمز الجوال كبديل تحتاج أندرويد 10 وفوق، وقفل شاشة مفعّل */
    static boolean can(Context c) {
        if (Build.VERSION.SDK_INT < 29) return false;
        KeyguardManager k = (KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE);
        return k != null && k.isDeviceSecure();
    }

    void start() {
        a.getApplication().registerActivityLifecycleCallbacks(this);
        // بدون طبقة التظليل الفاتحة اللي يحطها أندرويد فوق الصفحة مع الكيبورد الخارجي
        if (Build.VERSION.SDK_INT >= 26) web.setDefaultFocusHighlightEnabled(false);
        if (needed()) cover();
    }

    private boolean needed() { return isOn(a) && can(a) && !open; }

    /** تشغيل القفل أو إيقافه: لازم يتأكد من صاحب الجوال في الحالتين */
    void set(final boolean on) {
        a.runOnUiThread(() -> {
            if (!can(a)) { tell(); return; }
            ask(on ? "تشغيل القفل" : "إيقاف القفل", () -> {
                Lw.sp(a).edit().putBoolean("lock", on).apply();
                open = true;
                tell();
            }, this::tell);
        });
    }

    private void tell() { try { web.evaluateJavascript("window.onLock&&onLock()", null); } catch (Throwable ignored) {} }

    private void unlock() { ask("افتح لوحتي", () -> { open = true; uncover(); }, null); }

    private void ask(String title, final Runnable yes, final Runnable no) {
        if (asking || Build.VERSION.SDK_INT < 29) return;
        asking = true;
        try { prompt(title, yes, no); }
        catch (Throwable t) { asking = false; if (no != null) no.run(); }
    }

    @TargetApi(29)
    @SuppressWarnings("deprecation")
    private void prompt(String title, final Runnable yes, final Runnable no) {
        BiometricPrompt.Builder b = new BiometricPrompt.Builder(a).setTitle(title).setSubtitle("بالبصمة أو رمز الجوال");
        if (Build.VERSION.SDK_INT >= 30)
            b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        else b.setDeviceCredentialAllowed(true);
        b.build().authenticate(new CancellationSignal(), a.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) { asking = false; yes.run(); }
            @Override public void onAuthenticationError(int code, CharSequence msg) { asking = false; if (no != null) no.run(); }
        });
    }

    private int dp(int v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }

    private void cover() {
        if (cover != null) return;
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setBackgroundColor(Color.rgb(28, 35, 43));
        l.setClickable(true);
        l.setFocusable(true);
        l.setFocusableInTouchMode(true);
        TextView t = new TextView(a);
        t.setText("لوحتي");
        t.setTextColor(Color.WHITE);
        t.setTextSize(30);
        t.setGravity(Gravity.CENTER);
        TextView s = new TextView(a);
        s.setText("مقفلة بالبصمة");
        s.setTextColor(Color.rgb(184, 194, 204));
        s.setTextSize(16);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, dp(6), 0, dp(28));
        Button b = new Button(a);
        b.setText("افتح");
        b.setTextSize(18);
        b.setTextColor(Color.rgb(28, 35, 43));
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.rgb(240, 165, 0));
        g.setCornerRadius(dp(16));
        b.setBackground(g);
        b.setOnClickListener(v -> unlock());
        l.addView(t);
        l.addView(s);
        l.addView(b, new LinearLayout.LayoutParams(dp(200), dp(56)));
        cover = l;
        // الواجهة نفسها تنخفي تحت الغطاء، عشان ما ينقرأ منها شي (حتى من قارئ الشاشة)
        web.setVisibility(View.INVISIBLE);
        ((ViewGroup) a.getWindow().getDecorView()).addView(l, new ViewGroup.LayoutParams(-1, -1));
        l.requestFocus();
        InputMethodManager im = (InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (im != null) im.hideSoftInputFromWindow(l.getWindowToken(), 0);
    }

    private void uncover() {
        web.setVisibility(View.VISIBLE);
        if (cover != null) ((ViewGroup) cover.getParent()).removeView(cover);
        cover = null;
    }

    @Override public void onActivityStarted(Activity x) {
        if (x != a) return;
        if (!asking && open && left > 0 && SystemClock.elapsedRealtime() - left > GRACE) open = false;
        if (needed()) cover();
        else if (cover != null && !asking) uncover(); // القفل انشال من الجوال نفسه
    }
    @Override public void onActivityResumed(Activity x) {
        if (x == a && cover != null && !asking && needed()) web.postDelayed(() -> { if (cover != null && !a.isFinishing()) unlock(); }, 250);
    }
    @Override public void onActivityStopped(Activity x) { if (x == a && !asking) left = SystemClock.elapsedRealtime(); }
    @Override public void onActivityDestroyed(Activity x) { if (x == a) a.getApplication().unregisterActivityLifecycleCallbacks(this); }
    @Override public void onActivityCreated(Activity x, Bundle b) {}
    @Override public void onActivityPaused(Activity x) {}
    @Override public void onActivitySaveInstanceState(Activity x, Bundle b) {}
}
