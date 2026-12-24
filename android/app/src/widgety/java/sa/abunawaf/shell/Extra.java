package sa.abunawaf.shell;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONObject;

/** جسر ويدجتي: الواجهة تكلّم الويدجتات من هنا (window.WG) */
public class Extra {
    public static void attach(Activity a, WebView w) {
        w.addJavascriptInterface(new Js(a), "WG");
        Wg.refresh(a.getApplicationContext(), null);
    }

    static class Js {
        final Activity a;
        Js(Activity a) { this.a = a; }

        SharedPreferences sp() { return Wg.sp(a); }

        @JavascriptInterface
        public boolean pin(String kind) {
            if (Build.VERSION.SDK_INT < 26) return false;
            for (int k = 0; k < Wg.KINDS.length; k++) {
                if (!Wg.KINDS[k].equals(kind)) continue;
                try {
                    AppWidgetManager m = AppWidgetManager.getInstance(a);
                    if (!m.isRequestPinAppWidgetSupported()) return false;
                    return m.requestPinAppWidget(new ComponentName(a, Wg.CLS[k]), null, null);
                } catch (Exception e) { return false; }
            }
            return false;
        }

        /** الأشكال الجديدة: رقم الشكل من 1 إلى 40 */
        @JavascriptInterface
        public boolean pinN(int n) {
            if (Build.VERSION.SDK_INT < 26 || n < 1 || n > Nw.N) return false;
            try {
                AppWidgetManager m = AppWidgetManager.getInstance(a);
                return m.isRequestPinAppWidgetSupported() && m.requestPinAppWidget(new ComponentName(a, Nw.cls(n)), null, null);
            } catch (Exception e) { return false; }
        }

        /** لون مجموعة الآيفون: glass / light / dark */
        @JavascriptInterface
        public void setIp(String t) { sp().edit().putString("ipTheme", "light".equals(t) || "dark".equals(t) ? t : "glass").apply(); Nw.updateAll(a.getApplicationContext()); }

        @JavascriptInterface
        public String getIp() { return Nw.theme(a); }

        @JavascriptInterface
        public void keepOn(final boolean on) {
            a.runOnUiThread(() -> {
                if (on) a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }

        @JavascriptInterface
        public String media() { return Wg.media(a).toString(); }

        @JavascriptInterface
        public void cmd(String c) { Wg.cmd(a, c); Wg.updateAll(a); }

        @JavascriptInterface
        public void openAppInfo() {
            try { a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()))); } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void openAccess() {
            try { a.startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); } catch (Exception ignored) {}
        }

        /* مكان الجوال */
        @JavascriptInterface public void locAsk() { Loc.ask(a); }
        @JavascriptInterface public void locStart(boolean fresh) { Loc.start(a.getApplicationContext(), fresh); }
        @JavascriptInterface public String locState() { return Loc.state(a.getApplicationContext()); }
        @JavascriptInterface public void locSettings() {
            try { a.startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)); } catch (Exception ignored) {}
        }

        /** الطقس والمكان من الواجهة */
        @JavascriptInterface
        public void saveWx(String json) {
            try {
                JSONObject o = new JSONObject(json);
                SharedPreferences.Editor e = sp().edit();
                if (o.has("lat")) e.putString("lat", o.getString("lat"));
                if (o.has("lon")) e.putString("lon", o.getString("lon"));
                if (o.has("city")) e.putString("city", o.getString("city"));
                if (o.has("t")) {
                    e.putInt("t", o.getInt("t")).putInt("code", o.optInt("code", -1)).putBoolean("day", o.optBoolean("day", true))
                     .putInt("hi", o.optInt("hi")).putInt("lo", o.optInt("lo")).putLong("wxAt", System.currentTimeMillis());
                }
                e.apply();
                Wg.updateAll(a);
                Wg.schedule(a);
                final android.content.Context ap = a.getApplicationContext();
                Nw.EX.execute(() -> { if (Nw.any(ap)) { Nd.fetch(ap); Nw.run(ap); } });
            } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void setGlass(boolean on) { sp().edit().putBoolean("glass", on).apply(); Wg.updateAll(a); }

        /** لون الويدجت: -1 = اللون الأصلي لكل شكل */
        @JavascriptInterface
        public void setColor(int i) { sp().edit().putInt("color", i).apply(); Wg.updateAll(a); }

        @JavascriptInterface
        public void setHijri(boolean on) { sp().edit().putBoolean("showHijri", on).apply(); Wg.updateAll(a); }

        /** العدّ التنازلي: gov / citizen / daman / ramadan / fitr / adha / custom */
        @JavascriptInterface
        public void setCount(String k, String name, double dateMs) {
            sp().edit().putString("cd", k).putString("cdName", name == null || name.trim().isEmpty() ? "مناسبتي" : name.trim()).putLong("cdDate", (long) dateMs).apply();
            Wg.updateAll(a);
        }

        @JavascriptInterface
        public String battery() {
            try {
                Intent b = a.getApplicationContext().registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                int l = b.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1), sc = b.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100);
                int st = b.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1);
                boolean ch = st == android.os.BatteryManager.BATTERY_STATUS_CHARGING || st == android.os.BatteryManager.BATTERY_STATUS_FULL;
                return "{\"level\":" + Math.round(l * 100f / sc) + ",\"charging\":" + ch + "}";
            } catch (Exception e) { return "{}"; }
        }

        /** يرجّع اللي يحتاجه التطبيق عشان يعرض نفس اللي في الويدجت */
        @JavascriptInterface
        public String state() {
            JSONObject o = new JSONObject();
            try {
                SharedPreferences s = sp();
                o.put("glass", s.getBoolean("glass", true));
                o.put("color", s.getInt("color", -1));
                o.put("hijriOn", s.getBoolean("showHijri", true));
                o.put("hijri", Wg.hijri());
                o.put("cd", s.getString("cd", "gov"));
                o.put("cdName", s.getString("cdName", ""));
                o.put("cdDate", s.getLong("cdDate", 0));
                Object[] e = Wg.countEvent(a);
                java.util.Calendar d = (java.util.Calendar) e[2];
                o.put("cdLabel", e[0]); o.put("cdEmoji", e[1]);
                o.put("cdAt", d == null ? 0 : d.getTimeInMillis());
                long[] T = Prayer.today(a);
                org.json.JSONArray arr = new org.json.JSONArray();
                for (long t : T) arr.put(t);
                o.put("prayers", arr);
                o.put("fajr2", Prayer.tomorrowFajr(a));
                o.put("city", Wg.city(a));
            } catch (Exception ignored) {}
            return o.toString();
        }
    }
}
