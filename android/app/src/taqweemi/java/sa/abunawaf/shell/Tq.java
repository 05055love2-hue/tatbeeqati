package sa.abunawaf.shell;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.widget.RemoteViews;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

/** تقويمي: التنبيهات والويدجت والتاريخ على قفل الشاشة • برمجة أبو نواف */
public class Tq {
    static final String ACT_ALARM = "sa.abunawaf.tq.ALARM";
    static final String ACT_DAY = "sa.abunawaf.tq.DAY";
    static final String CH = "tq", CH_LOCK = "tq_lock";
    static final int LOCK_ID = 1;

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("tq", Context.MODE_PRIVATE); }

    static int piFlags() {
        return PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
    }

    static void channels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager m = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (m == null) return;
        NotificationChannel a = new NotificationChannel(CH, "تنبيهات تقويمي", NotificationManager.IMPORTANCE_DEFAULT);
        a.setDescription("المناسبات ومواعيد الصرف والمواسم ومواعيدك");
        m.createNotificationChannel(a);
        NotificationChannel b = new NotificationChannel(CH_LOCK, "تاريخ اليوم", NotificationManager.IMPORTANCE_LOW);
        b.setDescription("تاريخ اليوم الهجري والميلادي على قفل الشاشة");
        b.setShowBadge(false);
        b.setSound(null, null);
        m.createNotificationChannel(b);
    }

    static PendingIntent openApp(Context c, int req) {
        Intent i = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (i == null) i = new Intent(c, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, req, i, piFlags());
    }

    static void notify(Context c, int id, String title, String body) {
        channels(c);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CH)
                .setSmallIcon(R.drawable.tq_small)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(openApp(c, 10))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);
        try { NotificationManagerCompat.from(c).notify(id, b.build()); } catch (SecurityException ignored) {}
    }

    /* ===== التنبيهات المجدولة ===== */
    static void fireDue(Context c) {
        SharedPreferences p = sp(c);
        long last = p.getLong("lastFired", 0), now = System.currentTimeMillis(), maxT = last;
        try {
            JSONArray a = new JSONArray(p.getString("alarms", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                long t = o.getLong("t");
                if (t > last && t <= now + 60000) {
                    // ما نرسل تنبيه قديم مرّ عليه أكثر من 6 ساعات (مثلًا الجوال كان طافي)
                    if (now - t < 6 * 3600000L) notify(c, (int) (t / 60000 % 100000) + i, o.optString("ti"), o.optString("b"));
                    if (t > maxT) maxT = t;
                }
            }
        } catch (Exception ignored) {}
        if (maxT > last) p.edit().putLong("lastFired", maxT).apply();
    }

    static void scheduleNext(Context c) {
        SharedPreferences p = sp(c);
        long now = System.currentTimeMillis(), next = Long.MAX_VALUE;
        try {
            JSONArray a = new JSONArray(p.getString("alarms", "[]"));
            for (int i = 0; i < a.length(); i++) {
                long t = a.getJSONObject(i).getLong("t");
                if (t > now && t < next) next = t;
            }
        } catch (Exception ignored) {}
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(c, TqReceiver.class).setAction(ACT_ALARM);
        PendingIntent pi = PendingIntent.getBroadcast(c, 1, i, piFlags());
        am.cancel(pi);
        if (next == Long.MAX_VALUE) return;
        if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi);
        else am.set(AlarmManager.RTC_WAKEUP, next, pi);
    }

    /* ===== كل يوم بعد نص الليل: الويدجت والقفل ===== */
    static void scheduleDay(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar k = Calendar.getInstance();
        k.add(Calendar.DAY_OF_MONTH, 1);
        k.set(Calendar.HOUR_OF_DAY, 0);
        k.set(Calendar.MINUTE, 0);
        k.set(Calendar.SECOND, 20);
        Intent i = new Intent(c, TqReceiver.class).setAction(ACT_DAY);
        PendingIntent pi = PendingIntent.getBroadcast(c, 2, i, piFlags());
        if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, k.getTimeInMillis(), pi);
        else am.set(AlarmManager.RTC_WAKEUP, k.getTimeInMillis(), pi);
    }

    static String todayKey() {
        Calendar k = Calendar.getInstance();
        return String.format(Locale.US, "%04d/%02d/%02d", k.get(Calendar.YEAR), k.get(Calendar.MONTH) + 1, k.get(Calendar.DAY_OF_MONTH));
    }

    static JSONObject today(Context c) {
        try {
            JSONObject d = new JSONObject(sp(c).getString("days", "{}"));
            Object o = d.opt(todayKey());
            if (o instanceof JSONObject) return (JSONObject) o;
            if (o instanceof JSONArray) {
                JSONArray a = (JSONArray) o;
                return new JSONObject().put("w", a.getString(0)).put("h", a.getString(1)).put("g", a.getString(2));
            }
        } catch (Exception ignored) {}
        return null;
    }

    static String dg(Context c, String s) {
        if (s == null || !sp(c).getBoolean("ar", false)) return s == null ? "" : s;
        String ad = "٠١٢٣٤٥٦٧٨٩";
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) b.append(ch >= '0' && ch <= '9' ? ad.charAt(ch - '0') : ch);
        return b.toString();
    }

    static String num(JSONArray a) {
        int n = a.optInt(0, -1);
        return n < 0 ? "—" : n == 0 ? "اليوم" : String.valueOf(n);
    }

    static int[] ids(Context c, Class<?> k) {
        try { return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, k)); } catch (Exception e) { return new int[0]; }
    }

    static final java.util.HashMap<String, Integer> BG = new java.util.HashMap<>();
    static {
        BG.put("tq_bg_date", R.drawable.tq_bg_date);
        BG.put("tq_ov_date", R.drawable.tq_ov_date);
        BG.put("tq_neon_date", R.drawable.tq_neon_date);
        BG.put("tq_ovneon_date", R.drawable.tq_ovneon_date);
        BG.put("tq_bg_sal", R.drawable.tq_bg_sal);
        BG.put("tq_ov_sal", R.drawable.tq_ov_sal);
        BG.put("tq_neon_sal", R.drawable.tq_neon_sal);
        BG.put("tq_ovneon_sal", R.drawable.tq_ovneon_sal);
        BG.put("tq_bg_sea", R.drawable.tq_bg_sea);
        BG.put("tq_ov_sea", R.drawable.tq_ov_sea);
        BG.put("tq_neon_sea", R.drawable.tq_neon_sea);
        BG.put("tq_ovneon_sea", R.drawable.tq_ovneon_sea);
        BG.put("tq_bg_sea2", R.drawable.tq_bg_sea2);
        BG.put("tq_ov_sea2", R.drawable.tq_ov_sea2);
        BG.put("tq_neon_sea2", R.drawable.tq_neon_sea2);
        BG.put("tq_ovneon_sea2", R.drawable.tq_ovneon_sea2);
        BG.put("tq_bg_occ", R.drawable.tq_bg_occ);
        BG.put("tq_ov_occ", R.drawable.tq_ov_occ);
        BG.put("tq_neon_occ", R.drawable.tq_neon_occ);
        BG.put("tq_ovneon_occ", R.drawable.tq_ovneon_occ);
        BG.put("tq_bg_rem", R.drawable.tq_bg_rem);
        BG.put("tq_ov_rem", R.drawable.tq_ov_rem);
        BG.put("tq_neon_rem", R.drawable.tq_neon_rem);
        BG.put("tq_ovneon_rem", R.drawable.tq_ovneon_rem);
        BG.put("tq_bg_hol", R.drawable.tq_bg_hol);
        BG.put("tq_ov_hol", R.drawable.tq_ov_hol);
        BG.put("tq_neon_hol", R.drawable.tq_neon_hol);
        BG.put("tq_ovneon_hol", R.drawable.tq_ovneon_hol);
        BG.put("tq_s_gold", R.drawable.tq_s_gold); BG.put("tq_os_gold", R.drawable.tq_os_gold);
        BG.put("tq_s_sunset", R.drawable.tq_s_sunset); BG.put("tq_os_sunset", R.drawable.tq_os_sunset);
        BG.put("tq_s_desert", R.drawable.tq_s_desert); BG.put("tq_os_desert", R.drawable.tq_os_desert);
        BG.put("tq_s_emerald", R.drawable.tq_s_emerald); BG.put("tq_os_emerald", R.drawable.tq_os_emerald);
        BG.put("tq_s_rose", R.drawable.tq_s_rose); BG.put("tq_os_rose", R.drawable.tq_os_rose);
        BG.put("tq_s_ocean", R.drawable.tq_s_ocean); BG.put("tq_os_ocean", R.drawable.tq_os_ocean);
        BG.put("tq_s_purple", R.drawable.tq_s_purple); BG.put("tq_os_purple", R.drawable.tq_os_purple);
        BG.put("tq_glass", R.drawable.tq_glass);
        BG.put("tq_ov_glass", R.drawable.tq_ov_glass);
        BG.put("tq_light", R.drawable.tq_light);
        BG.put("tq_ov_light", R.drawable.tq_ov_light);
        BG.put("tq_black", R.drawable.tq_black);
        BG.put("tq_ov_black", R.drawable.tq_ov_black);
    }

    static final String[][] KC = {
            {"date", "#173a63", "#0b1220", "#f5c25b", "#c58a1c"},
            {"sal", "#0f6b4c", "#0b1f1a", "#4fd1a1", "#0f6b4c"},
            {"sea", "#3b6fa8", "#0c1a2e", "#9ad1ff", "#2f6fe0"},
            {"sea2", "#8a6326", "#24170a", "#f5c25b", "#a3711c"},
            {"occ", "#6a3fa0", "#1a0f2e", "#c9a2ff", "#6a3fa0"},
            {"rem", "#a3561a", "#2a1608", "#ffb36b", "#c26a1e"},
            {"hol", "#1f7a8c", "#0a2128", "#7ee0f0", "#1f7a8c"},
    };

    /** الألوان الجديدة (نفسها في الواجهة STY2): {الاسم، النص، الثانوي، الرقم، المميّز، فاتح؟} */
    static final String[][] STY2 = {
            {"gold", "#FF2A1A00", "#BF2A1A00", "#FF3A2400", "#FF5A3A00", "1"},
            {"sunset", "#FFFFFFFF", "#D9FFFFFF", "#FFFFFFFF", "#FFFFE29A", "0"},
            {"desert", "#FF3B2410", "#FF6B4A2B", "#FF5A2E0C", "#FF7A3E10", "1"},
            {"emerald", "#FFFFFFFF", "#D9FFFFFF", "#FFFFFFFF", "#FFA7F3D0", "0"},
            {"rose", "#FFFFFFFF", "#E6FFFFFF", "#FFFFFFFF", "#FFFFF3F8", "0"},
            {"ocean", "#FFFFFFFF", "#D9FFFFFF", "#FFFFFFFF", "#FF9EE7FF", "0"},
            {"purple", "#FFFFFFFF", "#D9FFFFFF", "#FFFFFFFF", "#FFE0C8FF", "0"},
    };

    static String[] kc(String k) {
        for (String[] x : KC) if (x[0].equals(k)) return x;
        return KC[0];
    }

    static JSONObject cfg(Context c) {
        try { return new JSONObject(sp(c).getString("cfg", "{}")); } catch (Exception e) { return new JSONObject(); }
    }

    static String shape(JSONObject cfg, String k) {
        JSONObject s = cfg.optJSONObject("shape");
        return s == null ? "sq" : s.optString(k, "sq");
    }

    static int col(String h) { return android.graphics.Color.parseColor(h); }

    /** الشكل: [الخلفية، النص، النص الثانوي، الرقم، المميّز، خلفية الصف] */
    static int[] look(JSONObject cfg, String k, boolean round) {
        String s = cfg.optString("style", "classic");
        for (String[] x : STY2) if (x[0].equals(s)) {
            Integer b2 = BG.get((round ? "tq_os_" : "tq_s_") + s);
            return new int[]{b2 == null ? R.drawable.tq_bg : b2, col(x[1]), col(x[2]), col(x[3]), col(x[4]), "1".equals(x[5]) ? R.drawable.tq_row_d : R.drawable.tq_row};
        }
        String[] c = kc(k);
        Integer bg;
        int tx = col("#FFFFFF"), sub = col("#CCFFFFFF"), num = col("#FFFFFF"), acc = "date".equals(k) ? col("#F5C25B") : col("#FFFFFF"), row = R.drawable.tq_row;
        switch (s) {
            case "glass": bg = BG.get(round ? "tq_ov_glass" : "tq_glass"); acc = col("#F5C25B"); break;
            case "light": bg = BG.get(round ? "tq_ov_light" : "tq_light"); tx = col("#0F1A2A"); sub = col("#5F6F86"); num = col(c[4]); acc = col(c[4]); row = R.drawable.tq_row_d; break;
            case "black": bg = BG.get(round ? "tq_ov_black" : "tq_black"); sub = col("#A6FFFFFF"); num = col("#F5C25B"); acc = col("#F5C25B"); break;
            case "neon": bg = BG.get((round ? "tq_ovneon_" : "tq_neon_") + c[0]); sub = col("#A6FFFFFF"); num = col(c[3]); acc = col(c[3]); break;
            default: bg = BG.get((round ? "tq_ov_" : "tq_bg_") + c[0]);
        }
        return new int[]{bg == null ? R.drawable.tq_bg : bg, tx, sub, num, acc, row};
    }

    static void sz(RemoteViews v, int id, float sp) { v.setTextViewTextSize(id, android.util.TypedValue.COMPLEX_UNIT_SP, sp); }

    static final Object[][] COUNTS = {
            {TqWSal.class, "sal"}, {TqWSea.class, "sea"}, {TqWSea2.class, "sea2"}, {TqWOcc.class, "occ"}, {TqWRem.class, "rem"}, {TqWHol.class, "hol"},
    };

    static void updateWidgets(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        JSONObject d = today(c), cfg = cfg(c);
        String w = d == null ? "تقويمي" : dg(c, d.optString("w")), h = d == null ? "افتح التطبيق مرة" : dg(c, d.optString("h")), g = d == null ? "عشان يتحدّث التاريخ" : dg(c, d.optString("g"));
        int[] a = ids(c, TqWidget.class);
        String dsh = shape(cfg, "date");
        if (a != null && a.length > 0 && ("full".equals(dsh) || "page".equals(dsh) || "strip".equals(dsh))) {
            m.updateAppWidget(a, dateShape(c, cfg, dsh, d, w, h, g));
            a = null;
        }
        if (a != null && a.length > 0) {
            boolean round = "round".equals(dsh);
            int[] L = look(cfg, "date", round);
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.tq_widget);
            v.setInt(R.id.tqRoot, "setBackgroundResource", L[0]);
            v.setTextViewText(R.id.tqWd, w); v.setTextColor(R.id.tqWd, L[4]);
            v.setTextViewText(R.id.tqH, h); v.setTextColor(R.id.tqH, L[1]); sz(v, R.id.tqH, round ? 18 : 24);
            v.setTextViewText(R.id.tqG, g); v.setTextColor(R.id.tqG, L[2]);
            v.setOnClickPendingIntent(R.id.tqRoot, openApp(c, 11));
            m.updateAppWidget(a, v);
        }
        for (Object[] k : COUNTS) {
            int[] x = ids(c, (Class<?>) k[0]);
            if (x == null || x.length == 0) continue;
            String key = (String) k[1], shp = shape(cfg, key);
            boolean round = "round".equals(shp), bar = "bar".equals(shp);
            int[] L = look(cfg, key, round);
            JSONArray q = d == null ? null : d.optJSONArray(key);
            String t = q == null ? "تقويمي" : dg(c, q.optString(1)), n = q == null ? "—" : dg(c, num(q)), u = q != null && q.optInt(0, -1) > 0 ? "يوم" : "",
                    s1 = q == null ? "افتح التطبيق مرة" : dg(c, q.optString(2)), s2 = q == null ? "" : dg(c, q.optString(3, ""));
            RemoteViews v;
            if (bar) {
                v = new RemoteViews(c.getPackageName(), R.layout.tq_bar);
                v.setInt(R.id.tbRoot, "setBackgroundResource", L[0]);
                v.setTextViewText(R.id.tbN, n); v.setTextColor(R.id.tbN, L[3]);
                v.setTextViewText(R.id.tbU, u); v.setTextColor(R.id.tbU, L[2]);
                v.setTextViewText(R.id.tbT, t); v.setTextColor(R.id.tbT, L[1]);
                v.setTextViewText(R.id.tbS, s1); v.setTextColor(R.id.tbS, L[2]);
                v.setProgressBar(R.id.tbP, 100, q == null ? 0 : Math.max(0, Math.min(100, q.optInt(4, 0))), false);
                v.setOnClickPendingIntent(R.id.tbRoot, openApp(c, 13));
            } else {
                v = new RemoteViews(c.getPackageName(), R.layout.tq_count);
                v.setInt(R.id.tcRoot, "setBackgroundResource", L[0]);
                v.setTextViewText(R.id.tcT, t); v.setTextColor(R.id.tcT, L[1]); sz(v, R.id.tcT, round ? 12.5f : 14);
                v.setTextViewText(R.id.tcN, n); v.setTextColor(R.id.tcN, L[3]); sz(v, R.id.tcN, round ? 32 : 40);
                v.setTextViewText(R.id.tcU, u); v.setTextColor(R.id.tcU, L[2]);
                v.setTextViewText(R.id.tcS, s1); v.setTextColor(R.id.tcS, L[2]); sz(v, R.id.tcS, round ? 11 : 12);
                v.setTextViewText(R.id.tcS2, s2); v.setTextColor(R.id.tcS2, L[2]);
                v.setViewVisibility(R.id.tcS2, s2.isEmpty() || round ? android.view.View.GONE : android.view.View.VISIBLE);
                v.setOnClickPendingIntent(R.id.tcRoot, openApp(c, 13));
            }
            m.updateAppWidget(x, v);
        }
        int[] tw = ids(c, TqWTwo.class);
        if (tw != null && tw.length > 0) {
            boolean wide = "wide".equals(shape(cfg, "two"));
            int[] L = look(cfg, "sal", false);
            RemoteViews v = new RemoteViews(c.getPackageName(), wide ? R.layout.tq_two_w : R.layout.tq_two);
            v.setInt(R.id.t2Root, "setBackgroundResource", L[0]);
            JSONArray two = d == null ? null : d.optJSONArray("two");
            int[][] B = {{R.id.t2a, R.id.t2aT, R.id.t2aN, R.id.t2aU, R.id.t2aS}, {R.id.t2b, R.id.t2bT, R.id.t2bN, R.id.t2bU, R.id.t2bS}};
            for (int i = 0; i < 2; i++) {
                JSONArray q = two == null ? null : two.optJSONArray(i);
                v.setInt(B[i][0], "setBackgroundResource", L[5]);
                v.setTextViewText(B[i][1], q == null ? (i == 0 ? "💵 الراتب" : "🏠 حساب المواطن") : dg(c, q.optString(1))); v.setTextColor(B[i][1], L[1]);
                v.setTextViewText(B[i][2], q == null ? "—" : dg(c, num(q))); v.setTextColor(B[i][2], L[3]);
                v.setTextViewText(B[i][3], q != null && q.optInt(0, -1) > 0 ? "يوم" : ""); v.setTextColor(B[i][3], L[2]);
                v.setTextViewText(B[i][4], q == null ? "افتح التطبيق مرة" : dg(c, q.optString(2))); v.setTextColor(B[i][4], L[2]);
            }
            v.setOnClickPendingIntent(R.id.t2Root, openApp(c, 19));
            m.updateAppWidget(tw, v);
        }
        int[] li = ids(c, TqWList.class);
        if (li != null && li.length > 0) {
            int[] L = look(cfg, "date", false);
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.tq_list);
            v.setInt(R.id.tlRoot, "setBackgroundResource", L[0]);
            v.setTextColor(R.id.tlT, L[4]);
            int[] tr = {R.id.tr0, R.id.tr1, R.id.tr2, R.id.tr3, R.id.tr4, R.id.tr5}, tl = {R.id.tl0, R.id.tl1, R.id.tl2, R.id.tl3, R.id.tl4, R.id.tl5}, tn = {R.id.tn0, R.id.tn1, R.id.tn2, R.id.tn3, R.id.tn4, R.id.tn5};
            JSONArray rows = d == null ? null : d.optJSONArray("list");
            for (int i = 0; i < 6; i++) {
                JSONArray r = rows == null ? null : rows.optJSONArray(i);
                if (r == null) { v.setViewVisibility(tr[i], android.view.View.GONE); continue; }
                v.setViewVisibility(tr[i], android.view.View.VISIBLE);
                v.setInt(tr[i], "setBackgroundResource", L[5]);
                int dn = r.optInt(0);
                String pre = r.optString(2, "");
                v.setTextViewText(tl[i], dg(c, r.optString(1))); v.setTextColor(tl[i], L[1]);
                v.setTextViewText(tn[i], dg(c, dn == 0 ? "اليوم" : (pre.isEmpty() ? "" : pre + " بعد ") + dn + " يوم")); v.setTextColor(tn[i], L[3]);
            }
            v.setOnClickPendingIntent(R.id.tlRoot, openApp(c, 15));
            m.updateAppWidget(li, v);
        }
        int[] al = ids(c, TqWAll.class);
        if (al != null && al.length > 0) {
            int[] L = look(cfg, "date", false);
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.tq_all);
            v.setInt(R.id.taRoot, "setBackgroundResource", L[0]);
            v.setTextViewText(R.id.taW, w); v.setTextColor(R.id.taW, L[4]);
            v.setTextViewText(R.id.taH, h); v.setTextColor(R.id.taH, L[1]);
            v.setTextViewText(R.id.taG, g); v.setTextColor(R.id.taG, L[2]);
            String[] keys = {"sal", "sea", "occ"};
            int[] tv = {R.id.taS, R.id.taE, R.id.taO};
            for (int i = 0; i < 3; i++) {
                JSONArray q = d == null ? null : d.optJSONArray(keys[i]);
                String t = q == null ? "" : q.optString(1) + " · " + (q.optInt(0, -1) == 0 ? "اليوم" : q.optInt(0) + " يوم");
                v.setTextViewText(tv[i], dg(c, t)); v.setTextColor(tv[i], L[1]);
                v.setInt(tv[i], "setBackgroundResource", L[5]);
            }
            v.setOnClickPendingIntent(R.id.taRoot, openApp(c, 14));
            m.updateAppWidget(al, v);
        }
    }

    static String cntTxt(Context c, JSONArray q) {
        if (q == null) return "—";
        int n = q.optInt(0, -1);
        return dg(c, n < 0 ? "—" : n == 0 ? "اليوم" : n + " يوم");
    }

    /** ويدجت تاريخ اليوم بأشكاله الجديدة: شامل، ورقة تقويم، شريط */
    static RemoteViews dateShape(Context c, JSONObject cfg, String shp, JSONObject d, String w, String h, String g) {
        int[] L = look(cfg, "date", false);
        RemoteViews v;
        if ("full".equals(shp)) {
            v = new RemoteViews(c.getPackageName(), R.layout.tq_date_full);
            v.setInt(R.id.tdfRoot, "setBackgroundResource", L[0]);
            v.setTextViewText(R.id.tdfW, w); v.setTextColor(R.id.tdfW, L[4]);
            v.setTextViewText(R.id.tdfH, h); v.setTextColor(R.id.tdfH, L[1]);
            v.setTextViewText(R.id.tdfG, g); v.setTextColor(R.id.tdfG, L[2]);
            JSONArray oc = d == null ? null : d.optJSONArray("occ"), ho = d == null ? null : d.optJSONArray("hol");
            int[][] rows = {{R.id.tdfR1, R.id.tdfO, R.id.tdfON}, {R.id.tdfR2, R.id.tdfL, R.id.tdfLN}};
            JSONArray[] qs = {oc, ho};
            for (int i = 0; i < 2; i++) {
                JSONArray q = qs[i];
                v.setViewVisibility(rows[i][0], q == null ? android.view.View.GONE : android.view.View.VISIBLE);
                if (q == null) continue;
                v.setInt(rows[i][0], "setBackgroundResource", L[5]);
                v.setTextViewText(rows[i][1], dg(c, q.optString(1))); v.setTextColor(rows[i][1], L[1]);
                v.setTextViewText(rows[i][2], cntTxt(c, q)); v.setTextColor(rows[i][2], L[3]);
            }
            v.setOnClickPendingIntent(R.id.tdfRoot, openApp(c, 16));
        } else if ("page".equals(shp)) {
            v = new RemoteViews(c.getPackageName(), R.layout.tq_date_page);
            v.setInt(R.id.tdpRoot, "setBackgroundResource", L[0]);
            JSONArray p = d == null ? null : d.optJSONArray("pg");
            v.setTextViewText(R.id.tdpT, p == null ? "تقويمي" : dg(c, p.optString(1))); v.setTextColor(R.id.tdpT, L[4]);
            v.setTextViewText(R.id.tdpN, p == null ? "—" : dg(c, p.optString(0))); v.setTextColor(R.id.tdpN, L[3]);
            v.setTextViewText(R.id.tdpW, p == null ? w : dg(c, p.optString(2))); v.setTextColor(R.id.tdpW, L[1]);
            v.setTextViewText(R.id.tdpH, p == null ? h : dg(c, p.optString(3))); v.setTextColor(R.id.tdpH, L[2]);
            v.setOnClickPendingIntent(R.id.tdpRoot, openApp(c, 17));
        } else {
            v = new RemoteViews(c.getPackageName(), R.layout.tq_date_strip);
            v.setInt(R.id.tdsRoot, "setBackgroundResource", L[0]);
            v.setTextViewText(R.id.tdsW, w); v.setTextColor(R.id.tdsW, L[4]);
            v.setTextViewText(R.id.tdsH, h); v.setTextColor(R.id.tdsH, L[1]);
            v.setTextViewText(R.id.tdsG, g); v.setTextColor(R.id.tdsG, L[2]);
            v.setOnClickPendingIntent(R.id.tdsRoot, openApp(c, 18));
        }
        return v;
    }

    static void updateLock(Context c) {
        NotificationManagerCompat nm = NotificationManagerCompat.from(c);
        if (!sp(c).getBoolean("lock", false)) { nm.cancel(LOCK_ID); return; }
        channels(c);
        JSONObject d = today(c);
        if (d == null) return;
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, CH_LOCK)
                .setSmallIcon(R.drawable.tq_small)
                .setContentTitle(dg(c, d.optString("w") + " · " + d.optString("h")))
                .setContentText(dg(c, d.optString("g")))
                .setContentIntent(openApp(c, 12))
                .setOngoing(true)
                .setShowWhen(false)
                .setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_LOW);
        try { nm.notify(LOCK_ID, b.build()); } catch (SecurityException ignored) {}
    }

    static void refresh(Context c) {
        fireDue(c);
        scheduleNext(c);
        scheduleDay(c);
        updateWidgets(c);
        updateLock(c);
    }
}
