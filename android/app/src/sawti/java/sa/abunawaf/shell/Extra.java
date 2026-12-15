package sa.abunawaf.shell;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.core.app.NotificationManagerCompat;

import org.json.JSONObject;

/** جسر صوتي: الواجهة تكلّم الجوال من هنا (window.SW) • برمجة أبو نواف */
public class Extra {
    public static void attach(Activity a, WebView w) {
        w.addJavascriptInterface(new Js(a), "SW");
    }

    static class Js {
        final Activity a;
        final AudioManager am;

        Js(Activity a) {
            this.a = a;
            this.am = (AudioManager) a.getSystemService(Activity.AUDIO_SERVICE);
        }

        void open(String action) {
            try {
                Intent i = new Intent(action);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
            } catch (Throwable e) {
                try { a.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable ignored) {}
            }
        }

        /** هل خدمة لوحة الصوت شغالة؟ */
        @JavascriptInterface
        public boolean accOn() {
            if (SwService.me != null) return true;
            try {
                String s = Settings.Secure.getString(a.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
                String me = new ComponentName(a, SwService.class).flattenToString();
                return s != null && s.contains(me);
            } catch (Throwable e) { return false; }
        }

        @JavascriptInterface
        public boolean notifOn() {
            try { return NotificationManagerCompat.getEnabledListenerPackages(a).contains(a.getPackageName()); }
            catch (Throwable e) { return false; }
        }

        @JavascriptInterface
        public boolean dndOn() {
            if (Build.VERSION.SDK_INT < 23) return true;
            try { return ((NotificationManager) a.getSystemService(Activity.NOTIFICATION_SERVICE)).isNotificationPolicyAccessGranted(); }
            catch (Throwable e) { return false; }
        }

        @JavascriptInterface public void openAcc() { open(Settings.ACTION_ACCESSIBILITY_SETTINGS); }
        @JavascriptInterface public void openNotif() { open("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"); }
        @JavascriptInterface public void openDnd() { open("android.settings.NOTIFICATION_POLICY_ACCESS_SETTINGS"); }

        @JavascriptInterface
        public void setCfg(String json) {
            try { new JSONObject(json); } catch (Exception e) { return; }
            Sw.sp(a).edit().putString("cfg", json).apply();
        }

        @JavascriptInterface
        public String getCfg() { return Sw.sp(a).getString("cfg", "{}"); }

        @JavascriptInterface
        public int getVol(String s) { return Sw.pct(am, Sw.streamOf(s)); }

        @JavascriptInterface
        public void setVol(String s, int p) {
            int st = Sw.streamOf(s);
            Sw.setPct(am, st, p);
            if (st == AudioManager.STREAM_MUSIC && SwService.me != null && Sw.on(a, "lock"))
                Sw.sp(a).edit().putInt("lockLv", p).apply();
        }

        /** يطلع لوحة الصوت الحقيقية فوق الشاشة للتجربة */
        @JavascriptInterface
        public boolean testVol() {
            final SwService s = SwService.me;
            if (s == null) return false;
            s.h.post(() -> s.showVol(AudioManager.STREAM_MUSIC, Sw.pct(am, AudioManager.STREAM_MUSIC)));
            return true;
        }

        @JavascriptInterface
        public boolean testNotif() {
            final SwService s = SwService.me;
            if (s == null) return false;
            s.h.post(() -> s.showNotif("واتساب", "com.whatsapp", "أبو فهد", "السلام عليكم، وينك؟"));
            return true;
        }

        @JavascriptInterface
        public String history() { return Sw.sp(a).getString("hist", "[]"); }

        @JavascriptInterface
        public void clearHistory() { Sw.sp(a).edit().remove("hist").apply(); }

        @JavascriptInterface
        public String perApp() { return Sw.sp(a).getString("pa", "{}"); }

        @JavascriptInterface
        public void clearPerApp() { Sw.sp(a).edit().remove("pa").remove("baseLv").apply(); }

        @JavascriptInterface
        public void setRinger(int mode) {
            try { am.setRingerMode(mode); } catch (Throwable e) {
                try { if (mode == AudioManager.RINGER_MODE_SILENT) am.setRingerMode(AudioManager.RINGER_MODE_VIBRATE); } catch (Throwable ignored) {}
            }
        }

        @JavascriptInterface
        public int getRinger() { return am.getRingerMode(); }
    }
}
