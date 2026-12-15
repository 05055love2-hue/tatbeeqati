package sa.abunawaf.shell;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;

import org.json.JSONObject;

/** جسر مساعد الشطرنج: الصفحة تشغّل الفقاعة من هنا (window.Chess) */
public class Extra {
    static boolean hooked = false;

    public static void attach(final Activity a, final WebView w) {
        w.addJavascriptInterface(new Js(a), "Chess");
        if (hooked) return;
        hooked = true;
        // لما يرجع من صفحة السماح: نشغّل الفقاعة لحالها
        a.getApplication().registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            public void onActivityResumed(Activity x) {
                if (!(x instanceof MainActivity)) return;
                if (x.getSharedPreferences("chess", 0).getBoolean("pending", false) && canDraw(x)) start(x);
                try { ((MainActivity) x).getWindow().getDecorView().postDelayed(() -> refresh(w), 400); } catch (Exception ignored) {}
            }
            public void onActivityCreated(Activity x, Bundle b) {}
            public void onActivityStarted(Activity x) {}
            public void onActivityPaused(Activity x) {}
            public void onActivityStopped(Activity x) {}
            public void onActivitySaveInstanceState(Activity x, Bundle b) {}
            public void onActivityDestroyed(Activity x) {}
        });
    }

    static void refresh(WebView w) {
        try { w.evaluateJavascript("window.onChessStatus&&onChessStatus()", null); } catch (Exception ignored) {}
    }

    static boolean canDraw(Activity a) {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(a);
    }

    static boolean isXiaomi() {
        String m = (Build.MANUFACTURER + " " + Build.BRAND).toLowerCase();
        return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco");
    }

    static class Js {
        final Activity a;
        Js(Activity a) { this.a = a; }

        @JavascriptInterface
        public String status() {
            try {
                JSONObject o = new JSONObject();
                o.put("perm", canDraw(a));
                o.put("on", Bubble.current != null);
                o.put("err", Bubble.lastError);
                o.put("xiaomi", isXiaomi());
                o.put("phone", Build.MANUFACTURER + " · أندرويد " + Build.VERSION.RELEASE);
                return o.toString();
            } catch (Exception e) { return "{}"; }
        }

        @JavascriptInterface
        public void startBubble() {
            a.runOnUiThread(() -> {
                if (!canDraw(a)) { askPermission(a); return; }
                start(a);
            });
        }

        @JavascriptInterface
        public void openPermission() { a.runOnUiThread(() -> askPermission(a)); }

        /** شاومي: صلاحية «عرض النوافذ المنبثقة أثناء العمل في الخلفية» */
        @JavascriptInterface
        public void openXiaomi() {
            a.runOnUiThread(() -> {
                try {
                    Intent i = new Intent("miui.intent.action.APP_PERM_EDITOR");
                    i.setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity");
                    i.putExtra("extra_pkgname", a.getPackageName());
                    a.startActivity(i);
                } catch (Exception e) {
                    try { a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()))); } catch (Exception ignored) {}
                }
            });
        }

        @JavascriptInterface
        public void resumePending() {}

        @JavascriptInterface
        public void stopBubble() {
            a.runOnUiThread(() -> {
                a.stopService(new Intent(a, BubbleService.class));
                Bubble.hide();
            });
        }

        @JavascriptInterface
        public boolean running() { return Bubble.current != null; }
    }

    static void askPermission(Activity a) {
        Toast.makeText(a, "فعّل «السماح بالظهور فوق التطبيقات» لمساعد الشطرنج، وارجع للتطبيق", Toast.LENGTH_LONG).show();
        a.getSharedPreferences("chess", 0).edit().putBoolean("pending", true).apply();
        try {
            a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName())));
        } catch (Exception e) {
            try { a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)); } catch (Exception ignored) {}
        }
    }

    static void start(final Activity a) {
        a.getSharedPreferences("chess", 0).edit().putBoolean("pending", false).apply();
        Intent i = new Intent(a, BubbleService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) a.startForegroundService(i); else a.startService(i);
        } catch (Throwable e) {
            Bubble.lastError = "تشغيل الخدمة: " + e;
        }
        // لو الخدمة ما ظهّرت الفقاعة خلال ثانية: نظهرها مباشرة
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (Bubble.current == null) Bubble.show(a.getApplicationContext(), null);
            if (Bubble.current != null) {
                Toast.makeText(a, "الفقاعة ♞ ظاهرة الحين، افتح تطبيق الشطرنج", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(a, "ما ظهرت الفقاعة: " + Bubble.lastError, Toast.LENGTH_LONG).show();
            }
        }, 1200);
    }
}
