package com.monadhif.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import org.json.JSONObject;

/** مرة باليوم: يفضّي اللي كمّل ٣٠ يوم في السلة، وينبّه لو المساحة قربت تمتلي، ويرسل تقرير الشهر — برمجة أبو نواف */
public class DailyJob extends JobService {
    static final int ID = 703, FULL = 90;

    static void schedule(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js.getPendingJob(ID) != null) return;
            js.schedule(new JobInfo.Builder(ID, new ComponentName(c, DailyJob.class)).setPeriodic(24L * 3600 * 1000).setPersisted(true).build());
        } catch (Exception ignored) {}
    }

    @Override
    public boolean onStartJob(JobParameters p) {
        new Thread(() -> { try { run(this); } catch (Throwable ignored) {} jobFinished(p, false); }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters p) { return false; }

    static int used() {
        StatFs st = new StatFs(Environment.getDataDirectory().getPath());
        return (int) (100 - st.getAvailableBytes() * 100 / Math.max(1, st.getTotalBytes()));
    }

    static void run(Context c) {
        Trash.purge(c, null, true);
        SharedPreferences sp = c.getSharedPreferences("nz", 0);
        long now = System.currentTimeMillis();
        if (sp.getBoolean("fullAlert", true)) {
            int u = used();
            if (u >= sp.getInt("fullAt", FULL) && now - sp.getLong("fullLast", 0) > 3L * 24 * 3600 * 1000) {
                sp.edit().putLong("fullLast", now).apply();
                note(c, 57, "⚠️ ذاكرة جوالك قربت تمتلي", "مستخدم " + u + "٪ من المساحة. افتح منظّف وشوف وش تقدر تفضّي");
            }
        }
        String m = Hist.month(now), last = sp.getString("repMonth", null);
        if (last == null) sp.edit().putString("repMonth", m).apply();
        else if (!last.equals(m)) {
            sp.edit().putString("repMonth", m).apply();
            JSONObject o = Hist.of(c, last);
            if (sp.getBoolean("monthRep", true) && o != null && o.optLong("b") > 0)
                note(c, 58, "📊 وفّرت " + CleanWidget.sz(o.optLong("b")) + " الشهر اللي راح", "حذفنا " + o.optInt("n") + " ملف. افتح منظّف وشوف التقرير كامل");
        }
        CleanWidget.updateAll(c);
    }

    static void note(Context c, int id, String title, String text) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel("alerts", "تنبيه المساحة والتقرير", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(c, 8, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = (Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, "alerts") : new Notification.Builder(c))
            .setSmallIcon(android.R.drawable.ic_menu_delete).setContentTitle(title).setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true).setContentIntent(open);
        nm.notify(id, b.build());
    }
}
