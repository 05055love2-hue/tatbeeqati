package sa.abunawaf.shell;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/** برّي بالخلفية: كل ربع ساعة يشيك على استغاثة غرفة الرحلة، وكل ٣ ساعات على المطر والسيول عند مكانك • برمجة أبو نواف */
public class Br extends BroadcastReceiver {
    static final String SITE = "https://tatbeeqati-app.pages.dev";
    static final String CH = "br_alerts";

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("barri", Context.MODE_PRIVATE); }

    static PendingIntent pi(Context c) {
        Intent i = new Intent(c, Br.class).setAction("sa.abunawaf.barri.CHECK");
        return PendingIntent.getBroadcast(c, 2, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 120_000,
                AlarmManager.INTERVAL_FIFTEEN_MINUTES, pi(c));
    }

    static void checkSoon(final Context c) { new Thread(() -> check(c, true)).start(); }

    @Override
    public void onReceive(Context c, Intent i) {
        final Context app = c.getApplicationContext();
        String a = i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) schedule(app);
        final PendingResult pr = goAsync();
        new Thread(() -> { try { check(app, false); } finally { pr.finish(); } }).start();
    }

    static synchronized void check(Context c, boolean weatherNow) {
        SharedPreferences s = sp(c);
        // 🆘 استغاثة من أحد بالغرفة
        String room = s.getString("room", ""), dev = s.getString("dev", "");
        if (!room.isEmpty()) {
            try {
                long last = s.getLong("sosId", 0), max = last;
                String t = get(SITE + "/api/barri-room?code=" + room + "&since=" + last);
                if (t != null) {
                    JSONObject d = new JSONObject(t);
                    JSONArray ev = d.optJSONArray("events");
                    String me = dev.length() >= 6 ? dev.substring(dev.length() - 6) : dev;
                    for (int k = 0; ev != null && k < ev.length(); k++) {
                        JSONObject e = ev.getJSONObject(k);
                        max = Math.max(max, e.optLong("id"));
                        if ("sos".equals(e.optString("kind")) && !me.equals(e.optString("from")))
                            notify(c, 600 + (int) (e.optLong("id") % 50), "🆘 نداء استغاثة من " + e.optString("name"), "افتح مواقع الربيع وشوف مكانه على الخريطة");
                    }
                    s.edit().putLong("sosId", max).apply();
                }
            } catch (Exception ignored) {}
        }
        // 🌧️ المطر والسيول
        if (!s.getBoolean("alert", false)) return;
        long now = System.currentTimeMillis();
        if (!weatherNow && now - s.getLong("wxT", 0) < 3 * 3600_000L) return;
        s.edit().putLong("wxT", now).apply();
        try {
            float lat = s.getFloat("lat", 0), lon = s.getFloat("lon", 0);
            if (lat == 0) return;
            String t = get(String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f&daily=precipitation_sum,precipitation_probability_max&forecast_days=2&timezone=Asia%%2FRiyadh", lat, lon));
            if (t == null) return;
            JSONObject d = new JSONObject(t).getJSONObject("daily");
            JSONArray day = d.getJSONArray("time"), mm = d.getJSONArray("precipitation_sum"), pr = d.getJSONArray("precipitation_probability_max");
            for (int k = 0; k < day.length(); k++) {
                double m = mm.optDouble(k, 0); int p = pr.optInt(k, 0);
                String key = "n_" + day.getString(k);
                if (m < 3 || p < 40 || s.getBoolean(key, false)) continue;
                s.edit().putBoolean(key, true).apply();
                String when = k == 0 ? "اليوم" : "بكرة";
                if (m >= 20) notify(c, 500 + k, "⚠️ احتمال سيول " + when, "متوقع " + Math.round(m) + " ملم عند مكانك (" + p + "٪). ابتعد عن الأودية ومجاري السيول");
                else notify(c, 500 + k, "🌧️ متوقع مطر " + when, "حوالي " + Math.round(m) + " ملم عند مكانك (" + p + "٪)");
            }
        } catch (Exception ignored) {}
    }

    static String get(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(20000);
            if (c.getResponseCode() != 200) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192]; int r;
            while ((r = in.read(b)) > 0) o.write(b, 0, r);
            return o.toString("UTF-8");
        } catch (Exception e) { return null; } finally { if (c != null) c.disconnect(); }
    }

    static void notify(Context c, int id, String title, String text) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null)
            nm.createNotificationChannel(new NotificationChannel(CH, "تنبيهات البر", NotificationManager.IMPORTANCE_HIGH));
        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        PendingIntent p = open == null ? null : PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.stat_sys_warning).setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
        if (p != null) b.setContentIntent(p);
        try { nm.notify(id, b.build()); } catch (Exception ignored) {}
    }
}
