package sa.abunawaf.shell;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.TimeZone;

/** بيانات الأشكال الجديدة: الوقت والهجري والطقس والبطارية والصلاة • برمجة أبو نواف */
class Nd {
    static final String[] HM = {"محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"};
    final long now = System.currentTimeMillis();
    final Calendar g = Calendar.getInstance();
    int gd, gm, gy, wd; int hd, hm, hy; String city;
    boolean has; int t, hi, lo, code = -1, feels, hum, wind, dir, rain; boolean day = true;
    int[] hT = new int[24], hC = new int[24], hH = new int[24]; boolean[] hD = new boolean[24]; int hn;
    int[] dHi = new int[5], dLo = new int[5], dC = new int[5]; int dn;
    int bat = -1, sto = 0, ram = 0; boolean ch;
    long rise, set; long[] pr; int nx; long nxAt, nxPrev; String nxName;
    String evName; long evDays = -1;

    Nd(Context c) {
        SharedPreferences s = Wg.sp(c);
        gd = g.get(Calendar.DAY_OF_MONTH); gm = g.get(Calendar.MONTH); gy = g.get(Calendar.YEAR); wd = g.get(Calendar.DAY_OF_WEEK) - 1;
        int[] h = Wg.hijriOf(g); if (h != null) { hy = h[0]; hm = h[1]; hd = h[2]; }
        city = Wg.city(c);
        has = s.getLong("wxAt", 0) > 0;
        if (has) { t = s.getInt("t", 0); hi = s.getInt("hi", 0); lo = s.getInt("lo", 0); code = s.getInt("code", -1); day = s.getBoolean("day", true); feels = t; }
        try { if (s.contains("nwx")) parse(new JSONObject(s.getString("nwx", "{}"))); } catch (Throwable ignored) {}
        pr = Prayer.today(c); nx = -1;
        for (int i = 0; i < 5; i++) if (pr[i] > now) { nx = i; break; }
        if (nx < 0) { nxAt = Prayer.tomorrowFajr(c); nxPrev = pr[4]; nx = 0; }
        else { nxAt = pr[nx]; nxPrev = nx > 0 ? pr[nx - 1] : pr[4] - 86400000L; }
        nxName = Prayer.NAMES[nx]; if (nx == 1 && wd == 5) nxName = "الجمعة";
        set = pr[3]; rise = sunrise(c);
        Object[] e = Wg.countEvent(c); evName = (String) e[0];
        if (e[2] != null) evDays = Math.round((((Calendar) e[2]).getTimeInMillis() - Wg.today().getTimeInMillis()) / 86400000.0);
        try {
            Intent b = c.getApplicationContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int l = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100), st = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            if (l >= 0 && sc > 0) bat = Math.round(l * 100f / sc);
            ch = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
        } catch (Throwable ignored) {}
        try { StatFs f = new StatFs(Environment.getDataDirectory().getPath()); sto = (int) (100 - f.getAvailableBytes() * 100 / f.getTotalBytes()); } catch (Throwable ignored) {}
        try { ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo(); ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(m); ram = (int) (100 - m.availMem * 100 / m.totalMem); } catch (Throwable ignored) {}
    }

    String temp() { return has ? t + "°" : "--"; }
    String hiT() { return has ? "العظمى " + hi + "°" : ""; }
    String loT() { return has ? "الصغرى " + lo + "°" : ""; }
    String cond() { return has ? Wg.wxText(code) : "جاري تحميل الطقس"; }
    String wdN() { return Wg.DAYS[wd]; }
    String gM() { return Wg.MONTHS[gm]; }
    String hM() { return hm > 0 ? HM[hm - 1] : ""; }
    String hij() { return hm > 0 ? hd + " " + hM() : ""; }
    String hijY() { return hm > 0 ? hij() + " " + hy : ""; }
    String unit(long d) { return d == 1 ? "يوم" : d == 2 ? "يومين" : d <= 10 ? "أيام" : "يوم"; }
    String evLeft() { return evDays < 0 ? "اختر التاريخ من التطبيق" : evDays == 0 ? "اليوم" : evDays == 1 ? "بكرة" : evDays == 2 ? "بعد يومين" : "بعد " + evDays + " " + unit(evDays); }
    static String hour(int h) { return (h % 12 == 0 ? 12 : h % 12) + (h < 12 ? "ص" : "م"); }

    private long sunrise(Context c) {
        double lat = Wg.lat(c), lng = Wg.lon(c); int y = gy, m = gm + 1, d = gd;
        if (m <= 2) { y--; m += 12; }
        double A = Math.floor(y / 100.0), B = 2 - A + Math.floor(A / 4);
        double jd = Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + B - 1524.5 - lng / 360.0;
        double tz = TimeZone.getDefault().getOffset(now) / 3600000.0;
        double v = Prayer.sunAngle(jd, 6 / 24.0, 0.833, lat, true) + tz - lng / 15;
        return Wg.today().getTimeInMillis() + (long) (v * 3600000);
    }

    private void parse(JSONObject o) throws Exception {
        JSONObject cur = o.getJSONObject("current"), H = o.getJSONObject("hourly"), D = o.getJSONObject("daily");
        long at = now + o.optLong("utc_offset_seconds") * 1000L; Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC")); u.setTimeInMillis(at);
        String key = String.format(java.util.Locale.US, "%04d-%02d-%02dT%02d:00", u.get(Calendar.YEAR), u.get(Calendar.MONTH) + 1, u.get(Calendar.DAY_OF_MONTH), u.get(Calendar.HOUR_OF_DAY));
        String td = key.substring(0, 10);
        JSONArray T = H.getJSONArray("time"); int i0 = -1;
        for (int i = 0; i < T.length(); i++) if (T.getString(i).equals(key)) { i0 = i; break; }
        if (i0 < 0) return; // بيانات قديمة
        for (int i = i0; i < T.length() && hn < 24; i++, hn++) {
            hT[hn] = (int) Math.round(H.getJSONArray("temperature_2m").optDouble(i, 0)); hC[hn] = H.getJSONArray("weather_code").optInt(i, 0);
            hD[hn] = H.getJSONArray("is_day").optInt(i, 1) == 1; hH[hn] = Integer.parseInt(T.getString(i).substring(11, 13));
        }
        rain = H.getJSONArray("precipitation_probability").optInt(i0, 0);
        JSONArray DT = D.getJSONArray("time"); int d0 = -1;
        for (int i = 0; i < DT.length(); i++) if (DT.getString(i).equals(td)) { d0 = i; break; }
        if (d0 >= 0) for (int i = d0; i < DT.length() && dn < 5; i++, dn++) {
            dHi[dn] = (int) Math.round(D.getJSONArray("temperature_2m_max").optDouble(i, 0)); dLo[dn] = (int) Math.round(D.getJSONArray("temperature_2m_min").optDouble(i, 0)); dC[dn] = D.getJSONArray("weather_code").optInt(i, 0);
        }
        has = true; t = (int) Math.round(cur.getDouble("temperature_2m")); code = cur.getInt("weather_code"); day = cur.optInt("is_day", 1) == 1;
        feels = (int) Math.round(cur.optDouble("apparent_temperature", t)); hum = cur.optInt("relative_humidity_2m"); wind = (int) Math.round(cur.optDouble("wind_speed_10m", 0)); dir = cur.optInt("wind_direction_10m");
        if (dn > 0) { hi = dHi[0]; lo = dLo[0]; }
    }

    /** طقس الساعات والأيام: مرة كل نص ساعة، أو إذا تغيّر المكان */
    static void fetch(Context c) {
        SharedPreferences s = Wg.sp(c); String loc = Wg.lat(c) + "," + Wg.lon(c);
        if (loc.equals(s.getString("nwxLoc", "")) && System.currentTimeMillis() - s.getLong("nwxAt", 0) < 30 * 60_000L) return;
        java.net.HttpURLConnection h = null;
        try {
            h = (java.net.HttpURLConnection) new java.net.URL("https://api.open-meteo.com/v1/forecast?latitude=" + Wg.lat(c) + "&longitude=" + Wg.lon(c)
                + "&current=temperature_2m,weather_code,is_day,apparent_temperature,relative_humidity_2m,wind_speed_10m,wind_direction_10m"
                + "&hourly=temperature_2m,weather_code,is_day,precipitation_probability&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=7").openConnection();
            h.setConnectTimeout(8000); h.setReadTimeout(8000);
            java.io.InputStream in = h.getInputStream(); java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            in.close(); String j = o.toString("UTF-8"); new JSONObject(j).getJSONObject("hourly");
            s.edit().putString("nwx", j).putString("nwxLoc", loc).putLong("nwxAt", System.currentTimeMillis()).apply();
        } catch (Throwable ignored) {
        } finally { if (h != null) h.disconnect(); }
    }
}
