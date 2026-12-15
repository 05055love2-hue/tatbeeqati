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
        w.addJavascriptInterface(new Js(a), "LW");
        Lw.schedule(a.getApplicationContext());
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(a, "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(a, new String[]{"android.permission.POST_NOTIFICATIONS"}, 77);
    }

    static class Js {
        final Activity a;
        Js(Activity a) { this.a = a; }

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
