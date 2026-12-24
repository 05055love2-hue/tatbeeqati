package sa.abunawaf.shell;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.BatteryManager;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** قلب الويدجتات: يرسم كل الأشكال ويحدّثها • برمجة أبو نواف */
public class Wg {
    static final String P = "wg";
    static final String[] KINDS = {"clock", "weather", "cw", "analog", "wide", "square", "bar", "prayer", "count", "battery"};
    static final Class<?>[] CLS = {WClock.class, WWeather.class, WCw.class, WAnalog.class, WWide.class, WSquare.class, WBar.class, WPrayer.class, WCount.class, WBattery.class};
    static final int[] LAY = {R.layout.w_clock, R.layout.w_weather, R.layout.w_cw, R.layout.w_analog, R.layout.w_wide, R.layout.w_square, R.layout.w_bar, R.layout.w_prayer, R.layout.w_count, R.layout.w_battery};
    static final int[] BG = {R.drawable.bg_clock, R.drawable.bg_weather, R.drawable.bg_cw, R.drawable.bg_analog, R.drawable.bg_wide, R.drawable.bg_square, R.drawable.bg_bar, R.drawable.bg_square, R.drawable.bg_bar, R.drawable.bg_weather};
    static final int[] COLORS = {R.drawable.bgc_0, R.drawable.bgc_1, R.drawable.bgc_2, R.drawable.bgc_3, R.drawable.bgc_4, R.drawable.bgc_5, R.drawable.bgc_6, R.drawable.bgc_7, R.drawable.bgc_8, R.drawable.bgc_9};

    static SharedPreferences sp(Context c) { return c.getSharedPreferences(P, Context.MODE_PRIVATE); }

    static int flags() { return PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0); }

    static PendingIntent action(Context c, String a) {
        Intent i = new Intent(c, WgReceiver.class).setAction(a);
        return PendingIntent.getBroadcast(c, a.hashCode(), i, flags());
    }

    static PendingIntent openApp(Context c) {
        Intent i = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, 1, i, flags());
    }

    /* ===================== الموسيقى ===================== */
    static boolean hasAccess(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(c.getPackageName());
    }

    static MediaController controller(Context c) {
        try {
            MediaSessionManager m = (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
            List<MediaController> l = m.getActiveSessions(new ComponentName(c, MediaListener.class));
            if (l == null || l.isEmpty()) return null;
            for (MediaController mc : l) {
                PlaybackState st = mc.getPlaybackState();
                if (st != null && st.getState() == PlaybackState.STATE_PLAYING) return mc;
            }
            return l.get(0);
        } catch (Throwable e) { return null; }
    }

    /** نفس شكل اللي يقرأه التطبيق: access, has, title, artist, playing, pos, dur */
    static JSONObject media(Context c) {
        JSONObject o = new JSONObject();
        try {
            boolean acc = hasAccess(c);
            o.put("access", acc);
            MediaController mc = acc ? controller(c) : null;
            o.put("has", mc != null);
            if (mc != null) {
                MediaMetadata md = mc.getMetadata();
                PlaybackState st = mc.getPlaybackState();
                String t = md == null ? "" : md.getString(MediaMetadata.METADATA_KEY_TITLE);
                String a = md == null ? "" : md.getString(MediaMetadata.METADATA_KEY_ARTIST);
                long dur = md == null ? 0 : md.getLong(MediaMetadata.METADATA_KEY_DURATION);
                long pos = 0;
                boolean play = st != null && st.getState() == PlaybackState.STATE_PLAYING;
                if (st != null) {
                    pos = st.getPosition();
                    if (play) pos += (long) ((SystemClock.elapsedRealtime() - st.getLastPositionUpdateTime()) * st.getPlaybackSpeed());
                }
                o.put("title", t == null ? "" : t);
                o.put("artist", a == null ? "" : a);
                o.put("playing", play);
                o.put("pos", Math.max(0, pos));
                o.put("dur", Math.max(0, dur));
            }
        } catch (Exception ignored) {}
        return o;
    }

    static boolean cmd(Context c, String a) {
        MediaController mc = controller(c);
        if (mc == null) return false;
        MediaController.TransportControls t = mc.getTransportControls();
        PlaybackState st = mc.getPlaybackState();
        boolean playing = st != null && st.getState() == PlaybackState.STATE_PLAYING;
        switch (a) {
            case "prev": t.skipToPrevious(); break;
            case "next": t.skipToNext(); break;
            case "play": t.play(); break;
            case "pause": t.pause(); break;
            default: if (playing) t.pause(); else t.play();
        }
        return true;
    }

    /* ===================== الطقس ===================== */
    static int wxIcon(int code, boolean day) {
        if (code < 0) return R.drawable.wx_part;
        if (code == 0) return day ? R.drawable.wx_sun : R.drawable.wx_moon;
        if (code <= 2) return day ? R.drawable.wx_part : R.drawable.wx_moon;
        if (code == 3) return R.drawable.wx_cloud;
        if (code == 45 || code == 48) return R.drawable.wx_fog;
        if (code >= 95) return R.drawable.wx_storm;
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return R.drawable.wx_rain;
        return R.drawable.wx_cloud;
    }

    static String wxText(int code) {
        if (code < 0) return "الطقس";
        if (code == 0) return "صحو";
        if (code <= 2) return "غائم جزئيًا";
        if (code == 3) return "غائم";
        if (code == 45 || code == 48) return "ضباب";
        if (code >= 51 && code <= 57) return "رذاذ";
        if ((code >= 61 && code <= 67) || (code >= 80 && code <= 82)) return "مطر";
        if (code >= 71 && code <= 77) return "ثلج";
        if (code >= 95) return "عواصف رعدية";
        return "غائم";
    }

    static double lat(Context c) { try { return Double.parseDouble(sp(c).getString("lat", "24.71")); } catch (Exception e) { return 24.71; } }
    static double lon(Context c) { try { return Double.parseDouble(sp(c).getString("lon", "46.68")); } catch (Exception e) { return 46.68; } }
    static String city(Context c) { return sp(c).getString("city", "الرياض"); }

    /** يجيب الطقس من النت (يشتغل في الخلفية) */
    static void fetchWx(Context c) {
        java.net.HttpURLConnection h = null;
        try {
            String u = "https://api.open-meteo.com/v1/forecast?latitude=" + lat(c) + "&longitude=" + lon(c)
                    + "&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1";
            h = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
            h.setConnectTimeout(12000); h.setReadTimeout(15000);
            java.io.InputStream in = h.getInputStream();
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[4096]; int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            in.close();
            JSONObject d = new JSONObject(o.toString("UTF-8"));
            JSONObject cur = d.getJSONObject("current"), dl = d.getJSONObject("daily");
            sp(c).edit()
                .putInt("t", (int) Math.round(cur.getDouble("temperature_2m")))
                .putInt("code", cur.getInt("weather_code"))
                .putBoolean("day", cur.optInt("is_day", 1) == 1)
                .putInt("hi", (int) Math.round(dl.getJSONArray("temperature_2m_max").getDouble(0)))
                .putInt("lo", (int) Math.round(dl.getJSONArray("temperature_2m_min").getDouble(0)))
                .putLong("wxAt", System.currentTimeMillis())
                .apply();
        } catch (Exception ignored) {
        } finally { if (h != null) h.disconnect(); }
    }

    /* ===================== التاريخ الهجري ===================== */
    static String hijri() {
        if (Build.VERSION.SDK_INT < 24) return "";
        try {
            android.icu.util.IslamicCalendar ic = new android.icu.util.IslamicCalendar();
            ic.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
            android.icu.text.SimpleDateFormat f = new android.icu.text.SimpleDateFormat("d MMMM y", new Locale("ar"));
            f.setCalendar(ic);
            return f.format(new java.util.Date()) + " هـ";
        } catch (Throwable e) { return ""; }
    }

    /** [سنة، شهر (1-12)، يوم] هجري لتاريخ معيّن */
    static int[] hijriOf(Calendar g) {
        if (Build.VERSION.SDK_INT < 24) return null;
        try {
            android.icu.util.IslamicCalendar ic = new android.icu.util.IslamicCalendar();
            ic.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
            ic.setTimeInMillis(g.getTimeInMillis());
            return new int[]{ic.get(android.icu.util.Calendar.YEAR), ic.get(android.icu.util.Calendar.MONTH) + 1, ic.get(android.icu.util.Calendar.DAY_OF_MONTH)};
        } catch (Throwable e) { return null; }
    }

    /* ===================== العدّ التنازلي ===================== */
    static final String[] MONTHS = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    static final String[] DAYS = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};

    static Calendar today() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c;
    }

    /** نفس قاعدة تطبيق مواعيد الصرف: الجمعة يتقدّم للخميس، والسبت يتأخر للأحد */
    static Calendar shift(Calendar d) {
        int w = d.get(Calendar.DAY_OF_WEEK);
        if (w == Calendar.FRIDAY) d.add(Calendar.DAY_OF_MONTH, -1);
        else if (w == Calendar.SATURDAY) d.add(Calendar.DAY_OF_MONTH, 1);
        return d;
    }

    static Calendar monthly(int day) {
        Calendar t = today();
        for (int k = 0; k < 3; k++) {
            Calendar d = today();
            d.set(Calendar.DAY_OF_MONTH, 1);
            d.add(Calendar.MONTH, k);
            d.set(Calendar.DAY_OF_MONTH, Math.min(day, d.getActualMaximum(Calendar.DAY_OF_MONTH)));
            shift(d);
            if (!d.before(t)) return d;
        }
        return null;
    }

    /** أول يوم ميلادي يوافق يوم/شهر هجري معيّن (خلال سنة ونص) */
    static Calendar hijriNext(int hm, int hd) {
        Calendar d = today();
        for (int i = 0; i < 400; i++) {
            int[] h = hijriOf(d);
            if (h == null) return null;
            if (h[1] == hm && h[2] == hd) return d;
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        return null;
    }

    /** {الاسم، الإيموجي، التاريخ} */
    static Object[] countEvent(Context c) {
        SharedPreferences s = sp(c);
        String k = s.getString("cd", "gov");
        switch (k) {
            case "citizen": return new Object[]{"حساب المواطن", "🏠", monthly(10)};
            case "daman": return new Object[]{"الضمان المطوّر", "🤝", monthly(1)};
            case "ramadan": return new Object[]{"رمضان", "🌙", hijriNext(9, 1)};
            case "fitr": return new Object[]{"عيد الفطر", "🎉", hijriNext(10, 1)};
            case "adha": return new Object[]{"عيد الأضحى", "🐑", hijriNext(12, 10)};
            case "custom": {
                Calendar d = null;
                long ms = s.getLong("cdDate", 0);
                if (ms > 0) { d = Calendar.getInstance(); d.setTimeInMillis(ms); d.set(Calendar.HOUR_OF_DAY, 0); d.set(Calendar.MINUTE, 0); d.set(Calendar.SECOND, 0); d.set(Calendar.MILLISECOND, 0); }
                return new Object[]{s.getString("cdName", "مناسبتي"), "⭐", d};
            }
            default: return new Object[]{"راتب الدولة", "🏛️", monthly(27)};
        }
    }

    /* ===================== الرسم ===================== */
    static int bgFor(Context c, int k) {
        SharedPreferences s = sp(c);
        if (s.getBoolean("glass", true)) return R.drawable.bg_glass;
        int col = s.getInt("color", -1);
        if (col >= 0 && col < COLORS.length) return COLORS[col];
        return BG[k];
    }

    static RemoteViews build(Context c, int k) {
        SharedPreferences s = sp(c);
        boolean glass = s.getBoolean("glass", true);
        String kind = KINDS[k];
        RemoteViews v = new RemoteViews(c.getPackageName(), LAY[k]);
        v.setInt(R.id.root, "setBackgroundResource", bgFor(c, k));
        v.setOnClickPendingIntent(R.id.root, openApp(c));

        // الهجري
        if (kind.equals("clock") || kind.equals("cw") || kind.equals("wide")) {
            String h = hijri();
            v.setTextViewText(R.id.hijri, h);
            v.setViewVisibility(R.id.hijri, h.isEmpty() || !s.getBoolean("showHijri", true) ? View.GONE : View.VISIBLE);
        }

        // الطقس
        if (kind.equals("weather") || kind.equals("cw") || kind.equals("wide") || kind.equals("square") || kind.equals("bar")) {
            boolean has = s.getLong("wxAt", 0) > 0;
            int code = has ? s.getInt("code", -1) : -1;
            v.setTextViewText(R.id.temp, has ? s.getInt("t", 0) + "°" : "--");
            v.setImageViewResource(R.id.icon, wxIcon(code, s.getBoolean("day", true)));
            String cond = wxText(code);
            if (kind.equals("square")) cond = city(c) + "\n" + cond + (has ? " · " + s.getInt("hi", 0) + "°/" + s.getInt("lo", 0) + "°" : "");
            else if (kind.equals("weather") || kind.equals("wide") || kind.equals("cw")) cond = cond + " · " + city(c);
            v.setTextViewText(R.id.cond, cond);
            if (kind.equals("weather") || kind.equals("cw") || kind.equals("wide"))
                v.setTextViewText(R.id.hilo, has ? "العظمى " + s.getInt("hi", 0) + "° · الصغرى " + s.getInt("lo", 0) + "°" : "");
        }

        // اللوحات الداخلية
        if (kind.equals("wide")) {
            int pn = glass ? R.drawable.pn_glass : R.drawable.pn_solid;
            v.setInt(R.id.wxPanel, "setBackgroundResource", pn);
            v.setInt(R.id.clockPanel, "setBackgroundResource", pn);
            v.setInt(R.id.musicRow, "setBackgroundResource", pn);
        }
        if (kind.equals("square")) v.setInt(R.id.musicRow, "setBackgroundResource", glass ? R.drawable.sq_card_glass : R.drawable.sq_card);

        // الموسيقى
        if (kind.equals("wide") || kind.equals("square") || kind.equals("bar")) {
            JSONObject m = media(c);
            boolean acc = m.optBoolean("access"), has = m.optBoolean("has"), play = m.optBoolean("playing");
            String t, a;
            if (!acc) { t = "اربط الموسيقى"; a = "اضغط هنا"; }
            else if (!has) { t = "ما فيه أغنية شغالة"; a = "شغّل أي تطبيق موسيقى"; }
            else { t = m.optString("title"); if (t.isEmpty()) t = "بدون اسم"; a = m.optString("artist"); }
            v.setTextViewText(R.id.title, t);
            v.setTextViewText(R.id.artist, a);
            boolean white = kind.equals("square");
            v.setImageViewResource(R.id.play, play ? (white ? R.drawable.ic_pause_w : R.drawable.ic_pause_d) : (white ? R.drawable.ic_play_w : R.drawable.ic_play_d));
            v.setOnClickPendingIntent(R.id.play, acc ? action(c, WgReceiver.A_TOGGLE) : openApp(c));
            if (!kind.equals("bar")) {
                v.setOnClickPendingIntent(R.id.prev, acc ? action(c, WgReceiver.A_PREV) : openApp(c));
                v.setOnClickPendingIntent(R.id.next, acc ? action(c, WgReceiver.A_NEXT) : openApp(c));
            }
        }

        // مواقيت الصلاة
        if (kind.equals("prayer")) {
            long[] T = Prayer.today(c);
            long now = System.currentTimeMillis();
            int nx = -1;
            for (int i = 0; i < 5; i++) if (T[i] > now) { nx = i; break; }
            long target; String name;
            if (nx >= 0) { target = T[nx]; name = Prayer.NAMES[nx]; }
            else { target = Prayer.tomorrowFajr(c); name = Prayer.NAMES[0]; }
            int[] pc = {R.id.pc0, R.id.pc1, R.id.pc2, R.id.pc3, R.id.pc4};
            int[] pn = {R.id.pn0, R.id.pn1, R.id.pn2, R.id.pn3, R.id.pn4};
            int[] pt = {R.id.pt0, R.id.pt1, R.id.pt2, R.id.pt3, R.id.pt4};
            for (int i = 0; i < 5; i++) {
                v.setTextViewText(pn[i], Prayer.NAMES[i]);
                v.setTextViewText(pt[i], Prayer.hm(T[i]));
                v.setInt(pc[i], "setBackgroundResource", i == (nx < 0 ? 0 : nx) ? R.drawable.pill_on : R.drawable.pill);
            }
            v.setTextViewText(R.id.pnext, name + "  " + Prayer.hm(target));
            v.setTextViewText(R.id.pcity, city(c));
            long base = SystemClock.elapsedRealtime() + (target - now);
            v.setChronometer(R.id.pleft, base, null, true);
            if (Build.VERSION.SDK_INT >= 24) v.setChronometerCountDown(R.id.pleft, true);
        }

        // العدّ التنازلي
        if (kind.equals("count")) {
            Object[] e = countEvent(c);
            Calendar d = (Calendar) e[2];
            v.setTextViewText(R.id.cname, (String) e[0]);
            v.setTextViewText(R.id.cemoji, (String) e[1]);
            if (d == null) {
                v.setTextViewText(R.id.cdays, "--"); v.setTextViewText(R.id.cunit, "");
                v.setTextViewText(R.id.cdate, "اختر التاريخ من التطبيق");
            } else {
                long days = Math.round((d.getTimeInMillis() - today().getTimeInMillis()) / 86400000.0);
                if (days <= 0) { v.setTextViewText(R.id.cdays, "اليوم"); v.setTextViewText(R.id.cunit, "🎉"); }
                else { v.setTextViewText(R.id.cdays, String.valueOf(days)); v.setTextViewText(R.id.cunit, days == 1 ? "يوم" : (days == 2 ? "يومين" : (days <= 10 ? "أيام" : "يوم"))); }
                v.setTextViewText(R.id.cdate, DAYS[d.get(Calendar.DAY_OF_WEEK) - 1] + " " + d.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[d.get(Calendar.MONTH)]);
            }
        }

        // البطارية
        if (kind.equals("battery")) {
            Intent b = c.getApplicationContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int lv = -1; boolean ch = false;
            if (b != null) {
                int l = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), sc = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (l >= 0 && sc > 0) lv = Math.round(l * 100f / sc);
                int st = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                ch = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
            }
            v.setTextViewText(R.id.bpct, lv < 0 ? "--%" : lv + "%");
            v.setProgressBar(R.id.bbar, 100, Math.max(0, lv), false);
            v.setTextViewText(R.id.bicon, ch ? "⚡" : (lv >= 0 && lv <= 20 ? "🪫" : "🔋"));
            v.setTextViewText(R.id.bstate, ch ? (lv >= 100 ? "مشحونة بالكامل" : "يشحن الحين") : (lv >= 0 && lv <= 20 ? "اشحن جوالك قريب" : "البطارية"));
        }
        return v;
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int k = 0; k < KINDS.length; k++) {
            try {
                int[] ids = m.getAppWidgetIds(new ComponentName(c, CLS[k]));
                if (ids == null || ids.length == 0) continue;
                RemoteViews v = build(c, k);
                m.updateAppWidget(ids, v);
            } catch (Throwable ignored) {}
        }
        Nw.updateAll(c); // الأشكال الجديدة
    }

    static boolean anyMusic(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int k = 4; k <= 6; k++) {
            int[] ids = m.getAppWidgetIds(new ComponentName(c, CLS[k]));
            if (ids != null && ids.length > 0) return true;
        }
        return false;
    }

    /* ===================== الجدولة ===================== */
    static void schedule(Context c) {
        long now = System.currentTimeMillis();
        long next = now + 30 * 60_000L;
        Calendar mid = today(); mid.add(Calendar.DAY_OF_MONTH, 1);
        next = Math.min(next, mid.getTimeInMillis() + 5_000);
        long[] T = Prayer.today(c);
        for (long t : T) if (t > now) { next = Math.min(next, t + 2_000); break; }
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = action(c, WgReceiver.A_TICK);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
            else if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
            else am.setExact(AlarmManager.RTC_WAKEUP, next, pi);
        } catch (Throwable e) {
            try { am.set(AlarmManager.RTC_WAKEUP, next, pi); } catch (Throwable ignored) {}
        }
    }

    /** تحديث كامل: الطقس إذا قديم + كل الويدجتات + الموعد الجاي */
    static void refresh(final Context c, final Runnable done) {
        new Thread(() -> {
            try {
                if (System.currentTimeMillis() - sp(c).getLong("wxAt", 0) > 30 * 60_000L) fetchWx(c);
                if (Nw.any(c)) Nd.fetch(c);
                updateAll(c);
                schedule(c);
            } catch (Throwable ignored) {
            } finally { if (done != null) done.run(); }
        }).start();
    }
}
