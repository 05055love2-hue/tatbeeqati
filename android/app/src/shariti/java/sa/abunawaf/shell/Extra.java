package sa.abunawaf.shell;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.core.app.NotificationManagerCompat;

import org.json.JSONObject;

/** جسر شريطي: صفحة الإعدادات تكلّم الجوال من هنا (window.SH) • برمجة أبو نواف */
public class Extra {
    public static void attach(Activity a, WebView w) {
        w.addJavascriptInterface(new Js(a), "SH");
    }

    static class Js {
        final Activity a;

        Js(Activity a) { this.a = a; }

        void go(Intent i) {
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
            } catch (Throwable e) {
                try { a.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable ignored) {}
            }
        }

        @JavascriptInterface
        public boolean accOn() {
            if (ShService.me != null) return true;
            try {
                String s = Settings.Secure.getString(a.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
                String me = new ComponentName(a, ShService.class).flattenToString();
                return s != null && s.contains(me);
            } catch (Throwable e) { return false; }
        }

        @JavascriptInterface
        public boolean notifOn() {
            try { return NotificationManagerCompat.getEnabledListenerPackages(a).contains(a.getPackageName()); }
            catch (Throwable e) { return false; }
        }

        @JavascriptInterface
        public boolean brightOn() { return Sh.canBright(a); }

        @JavascriptInterface public void openAcc() { go(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
        @JavascriptInterface public void openNotif() { go(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); }
        @JavascriptInterface public void openBright() {
            go(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + a.getPackageName())));
        }

        @JavascriptInterface
        public void setCfg(String json) {
            try { new JSONObject(json); } catch (Exception e) { return; }
            Sh.sp(a).edit().putString("cfg", json).apply();
        }

        @JavascriptInterface
        public String getCfg() { return Sh.sp(a).getString("cfg", "{}"); }

        /** يطلع الشريط الحقيقي للتجربة */
        @JavascriptInterface
        public boolean test() {
            final ShService s = ShService.me;
            if (s == null) return false;
            s.h.post(s::show);
            return true;
        }
    }
}
