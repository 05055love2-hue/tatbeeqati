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
import java.net.URLEncoder;

/** لوحتي بالخلفية: كل ربع ساعة يشيك على الموقع، وإذا فيه مشترك أو رسالة جديدة يطلّع إشعار • برمجة أبو نواف */
public class Lw extends BroadcastReceiver {
    static final String SITE = "https://tatbeeqati-app.pages.dev";
    static final String CH = "lw_main";

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("lawhati", Context.MODE_PRIVATE); }

    static PendingIntent pi(Context c) {
        Intent i = new Intent(c, Lw.class).setAction("sa.abunawaf.lawhati.CHECK");
        return PendingIntent.getBroadcast(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 60_000,
                AlarmManager.INTERVAL_FIFTEEN_MINUTES, pi(c));
    }

    static void checkSoon(final Context c) { new Thread(() -> check(c)).start(); }

    @Override
    public void onReceive(Context c, Intent i) {
        final Context app = c.getApplicationContext();
        String a = i.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) schedule(app);
        final PendingResult pr = goAsync();
        new Thread(() -> { try { check(app); } finally { pr.finish(); } }).start();
    }

    static synchronized void check(Context c) {
        SharedPreferences s = sp(c);
        String pass = s.getString("pass", "");
        if (pass.isEmpty()) return;
        boolean first = !s.getBoolean("init", false);
        long lastT = s.getLong("lastT", 0), lastAct = s.getLong("lastAct", 0), lastMsg = s.getLong("lastMsg", 0);
        long maxT = lastT, maxAct = lastAct, maxMsg = lastMsg;
        try {
            String txt = get(SITE + "/api/codes", pass);
            if (txt != null) {
                JSONObject d = new JSONObject(txt);
                JSONArray cs = d.optJSONArray("codes");
                if (d.optBoolean("ok") && cs != null) {
                    for (int k = 0; k < cs.length(); k++) {
                        JSONObject x = cs.getJSONObject(k);
                        String src = x.optString("src"), code = x.optString("code");
                        long t = x.optLong("t", 0), act = x.isNull("act_t") ? 0 : x.optLong("act_t", 0);
                        boolean newPay = ("paypal".equals(src) || "rmz".equals(src)) && t > lastT;
                        boolean newAct = act > lastAct;
                        maxT = Math.max(maxT, t); maxAct = Math.max(maxAct, act);
                        if (first || !(newPay || newAct)) continue;
                        String who = x.optString("payer", "");
                        String amt = x.optString("amount", "");
                        int id = 100 + Math.abs(code.hashCode() % 800);
                        if (newPay) {
                            boolean pend = "paypal".equals(src) && !"COMPLETED".equals(x.optString("pstatus"));
                            notify(c, id, pend ? "🟡 مشترك جديد (الدفعة معلّقة)" : "rmz".equals(src) ? "💳 مشترك جديد بمدى" : "💰 مشترك جديد في لانشراتي",
                                    (who.isEmpty() ? "مشترك" : who) + (amt.isEmpty() ? "" : " · " + amt + " " + x.optString("cur", "")));
                        } else if ("unknown".equals(src)) {
                            notify(c, id, "🔴 انفعّل كود ما له دفعة مسجّلة", "الشاشة " + x.optString("dev") + " · افتح لوحتي وشيك");
                        } else {
                            notify(c, id, "✅ انفعّل اشتراك", "الشاشة " + x.optString("dev"));
                        }
                    }
                }
            }
            String mt = get(SITE + "/api/messages", pass);
            if (mt != null) {
                JSONObject d = new JSONObject(mt);
                JSONArray it = d.optJSONArray("items");
                if (d.optBoolean("ok") && it != null) {
                    int n = 0; JSONObject one = null;
                    for (int k = 0; k < it.length(); k++) {
                        JSONObject m = it.getJSONObject(k);
                        long id = m.optLong("id", 0);
                        if (id > lastMsg) { n++; if (one == null) one = m; }
                        maxMsg = Math.max(maxMsg, id);
                    }
                    if (!first && n > 0) {
                        if (n == 1) {
                            String nm = one.optString("name", "");
                            String body = one.optString("body", "");
                            notify(c, 50, "📥 رسالة جديدة" + (nm.isEmpty() ? "" : " من " + nm), body.length() > 120 ? body.substring(0, 120) + "…" : body);
                        } else notify(c, 50, "📥 عندك " + n + " رسائل جديدة", "افتح لوحتي وشوفها");
                    }
                }
            }
            // ⏳ اشتراك باقي عليه أسبوع أو أقل: تنبيه مرة وحدة لكل كود
            String sm = get(SITE + "/api/summary", pass);
            if (sm != null) {
                JSONObject d = new JSONObject(sm);
                JSONArray ex = d.optJSONArray("expiring");
                String warned = s.getString("warned", ",");
                if (d.optBoolean("ok") && ex != null) {
                    long now = System.currentTimeMillis();
                    for (int k = 0; k < ex.length(); k++) {
                        JSONObject x = ex.getJSONObject(k);
                        String code = x.optString("code"), exp = x.optString("exp");
                        long end;
                        try { java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US); f.setTimeZone(java.util.TimeZone.getTimeZone("UTC")); end = f.parse(exp + " 23:59").getTime(); } catch (Exception e2) { continue; }
                        // الأيام الباقية من الخادم (نفس حساب قفل الاشتراك)، ولو ما جت نحسبها هنا
                        long left = x.has("left") ? x.optLong("left") : (end - now) / 86400000L;
                        if (left < 0 || left > 7 || warned.contains("," + code + ",")) continue;
                        warned += code + ",";
                        if (first) continue;
                        String who = x.optString("payer", "");
                        notify(c, 900 + Math.abs(code.hashCode() % 90), "⏳ اشتراك قرب يخلص",
                                (who.isEmpty() ? "الشاشة " + x.optString("dev") : who) + " · ينتهي " + exp + (left == 0 ? " (اليوم)" : " · باقي " + left + " يوم"));
                    }
                    if (warned.length() > 4000) warned = "," + warned.substring(warned.length() - 2000);
                    s.edit().putString("warned", warned).apply();
                }
            }
            // 🛠️ طلب مدفوع ينتظر كود، و📦 مخزون قرب يخلص (مرة وحدة لكل طلب، ومرة باليوم لكل منتج)
            String al = get(SITE + "/api/alerts", pass);
            if (al != null) {
                JSONObject d = new JSONObject(al);
                if (d.optBoolean("ok")) {
                    String seen = s.getString("alSeen", ",");
                    String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(new java.util.Date());
                    JSONArray ns = d.optJSONArray("nostock");
                    if (ns != null) for (int k = 0; k < ns.length(); k++) {
                        JSONObject x = ns.getJSONObject(k);
                        String key = "n" + x.optLong("id");
                        if (seen.contains("," + key + ",")) continue;
                        seen += key + ",";
                        if (!first) notify(c, 700 + (int) (x.optLong("id") % 90), "🛠️ طلب مدفوع ينتظر كود", x.optString("no") + " · " + x.optString("pname") + " · أضف أكواد للمخزون");
                    }
                    JSONArray lw = d.optJSONArray("low");
                    if (lw != null) for (int k = 0; k < lw.length(); k++) {
                        JSONObject x = lw.getJSONObject(k);
                        String key = "l" + x.optString("id") + today;
                        if (seen.contains("," + key + ",")) continue;
                        seen += key + ",";
                        if (!first) notify(c, 800 + Math.abs(x.optString("id").hashCode() % 90), "📦 مخزون الأكواد قرب يخلص", x.optString("name") + " · باقي " + x.optInt("avail"));
                    }
                    // 🚨 كود انفعّل على أكثر من شاشة (مرة وحدة لكل كود، وينبّه مرة ثانية لو زادت الشاشات)
                    JSONArray sh = d.optJSONArray("shared");
                    if (sh != null) for (int k = 0; k < sh.length(); k++) {
                        JSONObject x = sh.getJSONObject(k);
                        String key = "s" + x.optString("code") + "x" + x.optInt("n");
                        if (seen.contains("," + key + ",")) continue;
                        seen += key + ",";
                        if (!first) notify(c, 600 + Math.abs(x.optString("code").hashCode() % 90), "🚨 كود انفعّل على أكثر من شاشة",
                                "الشاشة " + x.optString("dev") + " · " + x.optInt("n") + " شاشات بنفس الكود");
                    }
                    if (seen.length() > 4000) seen = "," + seen.substring(seen.length() - 2000);
                    s.edit().putString("alSeen", seen).apply();
                }
            }
        } catch (Exception ignored) {}
        s.edit().putLong("lastT", maxT).putLong("lastAct", maxAct).putLong("lastMsg", maxMsg).putBoolean("init", true).apply();
    }

    static String get(String url, String pass) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(20000);
            c.setRequestProperty("X-Pass", URLEncoder.encode(pass, "UTF-8").replace("+", "%20"));
            if (c.getResponseCode() != 200) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192]; int r;
            while ((r = in.read(b)) > 0) o.write(b, 0, r);
            return o.toString("UTF-8");
        } catch (Exception e) {
            return null;
        } finally { if (c != null) c.disconnect(); }
    }

    static void notify(Context c, int id, String title, String text) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null) {
            NotificationChannel ch = new NotificationChannel(CH, "المشتركين والرسائل", NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(ch);
        }
        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        PendingIntent p = open == null ? null : PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.stat_notify_chat)
                .setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
        if (p != null) b.setContentIntent(p);
        try { nm.notify(id, b.build()); } catch (Exception ignored) {}
    }
}
