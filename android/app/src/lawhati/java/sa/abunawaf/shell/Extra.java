package sa.abunawaf.shell;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

/** جسر لوحتي: الواجهة تعطي التطبيق كلمة السر عشان يشيك بالخلفية وينبهك (window.LW) • برمجة أبو نواف */
public class Extra {
    public static void attach(Activity a, WebView w) {
        final Lock lock = new Lock(a, w);
        w.addJavascriptInterface(new Js(a, lock), "LW");
        lock.start();
        Lw.schedule(a.getApplicationContext());
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(a, "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(a, new String[]{"android.permission.POST_NOTIFICATIONS"}, 77);
    }

    static class Js {
        final Activity a;
        final Lock lock;
        Js(Activity a, Lock lock) { this.a = a; this.lock = lock; }

        // القفل بالبصمة
        @JavascriptInterface
        public boolean canLock() { return Lock.can(a); }

        @JavascriptInterface
        public boolean lockOn() { return Lock.isOn(a); }

        @JavascriptInterface
        public void setLock(boolean on) { lock.set(on); }

        @JavascriptInterface
        public void setPass(String p) {
            Lw.sp(a).edit().putString("pass", p == null ? "" : p.trim()).apply();
            Lw.checkSoon(a.getApplicationContext());
        }

        @JavascriptInterface
        public String getPass() { return Lw.sp(a).getString("pass", ""); }

        // الواجهة شافت كل شي: ما نرجع ننبه على القديم
        @JavascriptInterface
        public void seen() { Lw.checkSoon(a.getApplicationContext()); }

        @JavascriptInterface
        public void test() { Lw.notify(a.getApplicationContext(), 9, "🔔 التنبيهات شغالة", "أول ما أحد يشترك أو يرسل لك، يجيك إشعار هنا"); }
    }
}
