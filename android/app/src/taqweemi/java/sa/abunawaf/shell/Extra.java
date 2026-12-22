package sa.abunawaf.shell;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import org.json.JSONArray;

import java.io.File;
import java.io.FileOutputStream;

/** جسر تقويمي: الواجهة تكلّم الجوال من هنا (window.TQ) • برمجة أبو نواف */
public class Extra {
    public static void attach(Activity a, WebView w) {
        w.addJavascriptInterface(new Js(a), "TQ");
        Tq.refresh(a.getApplicationContext());
    }

    static class Js {
        final Activity a;
        Js(Activity a) { this.a = a; }

        @JavascriptInterface
        public void setAlarms(String json) {
            try { new JSONArray(json); } catch (Exception e) { return; }
            Tq.sp(a).edit().putString("alarms", json).apply();
            Tq.scheduleNext(a.getApplicationContext());
        }

        @JavascriptInterface
        public void setDays(String json) {
            Tq.sp(a).edit().putString("days", json).apply();
            Tq.updateWidgets(a.getApplicationContext());
            Tq.updateLock(a.getApplicationContext());
        }

        @JavascriptInterface
        public void setDigits(boolean ar) {
            Tq.sp(a).edit().putBoolean("ar", ar).apply();
            Tq.updateWidgets(a.getApplicationContext());
            Tq.updateLock(a.getApplicationContext());
        }

        @JavascriptInterface
        public void setWgCfg(String json) {
            Tq.sp(a).edit().putString("cfg", json).apply();
            Tq.updateWidgets(a.getApplicationContext());
        }

        @JavascriptInterface
        public void setLock(boolean on) {
            Tq.sp(a).edit().putBoolean("lock", on).apply();
            Tq.updateLock(a.getApplicationContext());
        }

        @JavascriptInterface
        public void notifyNow(String title, String body) {
            Tq.notify(a.getApplicationContext(), 99, title, body);
        }

        @JavascriptInterface
        public void askNotif() {
            if (Build.VERSION.SDK_INT < 33) return;
            if (ContextCompat.checkSelfPermission(a, "android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED) return;
            a.runOnUiThread(() -> ActivityCompat.requestPermissions(a, new String[]{"android.permission.POST_NOTIFICATIONS"}, 77));
        }

        @JavascriptInterface
        public boolean pinWidget(String kind) {
            if (Build.VERSION.SDK_INT < 26) return false;
            Class<?> k = "sal".equals(kind) ? TqWSal.class : "sea".equals(kind) ? TqWSea.class : "occ".equals(kind) ? TqWOcc.class : "hol".equals(kind) ? TqWHol.class : "two".equals(kind) ? TqWTwo.class
                    : "rem".equals(kind) ? TqWRem.class : "all".equals(kind) ? TqWAll.class : "sea2".equals(kind) ? TqWSea2.class
                    : "list".equals(kind) ? TqWList.class : TqWidget.class;
            try {
                AppWidgetManager m = AppWidgetManager.getInstance(a);
                if (!m.isRequestPinAppWidgetSupported()) return false;
                return m.requestPinAppWidget(new ComponentName(a, k), null, null);
            } catch (Exception e) { return false; }
        }

        @JavascriptInterface
        public boolean shareImage(String b64) {
            try {
                byte[] png = Base64.decode(b64, Base64.DEFAULT);
                File f = new File(a.getCacheDir(), "taqweemi.png");
                try (FileOutputStream o = new FileOutputStream(f)) { o.write(png); }
                Uri u = FileProvider.getUriForFile(a, a.getPackageName() + ".files", f);
                Intent s = new Intent(Intent.ACTION_SEND).setType("image/png")
                        .putExtra(Intent.EXTRA_STREAM, u)
                        .putExtra(Intent.EXTRA_TEXT, "تطبيق تقويمي · برمجة أبو نواف")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                a.runOnUiThread(() -> a.startActivity(Intent.createChooser(s, "شارك البطاقة")));
                return true;
            } catch (Exception e) { return false; }
        }
    }
}
