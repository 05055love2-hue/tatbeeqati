package sa.abunawaf.shell;

import android.app.Activity;
import android.app.Application;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.webkit.WebView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * تحديث لانشراتي لحاله • برمجة أبو نواف
 * - يتحقق كل ربع ساعة وكل ما رجعت للانشراتي (بدل مرة كل 3 ساعات)
 * - ينزّل التحديث بالخلفية، ويركّبه بدون أي ضغطة إذا الأندرويد يسمح (أندرويد 12 وفوق)
 * - وإذا الأندرويد يطلب ضغطة «تثبيت»، تطلع الشاشة والسيارة واقفة بس
 */
final class Upd {
    static final String BASE = "https://github.com/05055love2-hue/tatbeeqati/releases/latest/download/";
    static final long EVERY = 15 * 60_000L, ASK_GAP = 2 * 3600_000L;
    /** نسخة قوقل بلاي: المتجر يحدّثها، وما يسمح للتطبيق يحدّث نفسه (البناء يقلبها true لملف AAB بس) */
    static final boolean STORE = false;
    static Activity A;
    static WebView W;
    static Handler H;
    static volatile boolean busy = false;
    static volatile int session = -1;
    static volatile Intent confirm = null;
    static volatile String readyVer = "", readyHash = "";

    static boolean inited = false;

    static void attach(Activity a, WebView w) {
        A = a; W = w;
        oldOff();
        if (inited || STORE) { if (STORE && !inited) { inited = true; storeWatch(a); } return; }
        inited = true;
        H = new Handler(Looper.getMainLooper());
        Context app = a.getApplicationContext();
        try {
            BroadcastReceiver r = new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) { onStatus(i); }
            };
            IntentFilter f = new IntentFilter(act());
            if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(r, f, Context.RECEIVER_NOT_EXPORTED);
            else app.registerReceiver(r, f);
        } catch (Throwable ignored) {}
        try {
            a.getApplication().registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityResumed(Activity x) { if (x == A) oldOff(); if (x == A) H.postDelayed(new Runnable() { public void run() { check(false); } }, 4000); }
                public void onActivityCreated(Activity x, Bundle b) {}
                public void onActivityStarted(Activity x) {}
                public void onActivityPaused(Activity x) {}
                public void onActivityStopped(Activity x) {}
                public void onActivitySaveInstanceState(Activity x, Bundle b) {}
                public void onActivityDestroyed(Activity x) {}
            });
        } catch (Throwable ignored) {}
        H.postDelayed(new Runnable() { public void run() { check(false); H.postDelayed(this, EVERY); } }, 20000);
    }

    /**
     * الطريقة القديمة (المشتركة مع باقي التطبيقات) كانت تسبق هذي أول ما تشتغل السيارة، فينزل التحديث مرتين
     * وتطلع شاشة «تثبيت» والسيارة ماشية. نقول لها إنها تحققت الحين قبل ما تبدأ.
     */
    static void oldOff() {
        try { A.getSharedPreferences("shell", Context.MODE_PRIVATE).edit().putLong("updLast", System.currentTimeMillis()).apply(); } catch (Throwable ignored) {}
    }

    /** نسخة المتجر: نوقف الطريقة القديمة كل ما رجعت الواجهة، وما نحمّل ولا نركّب شي */
    static void storeWatch(Activity a) {
        a.getApplication().registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            public void onActivityResumed(Activity x) { if (x == A) oldOff(); }
            public void onActivityCreated(Activity x, Bundle b) {}
            public void onActivityStarted(Activity x) {}
            public void onActivityPaused(Activity x) {}
            public void onActivityStopped(Activity x) {}
            public void onActivitySaveInstanceState(Activity x, Bundle b) {}
            public void onActivityDestroyed(Activity x) {}
        });
    }

    static String act() { return A.getPackageName() + ".UPD_STATUS"; }
    static SharedPreferences sp() { return A.getSharedPreferences("lsupd", Context.MODE_PRIVATE); }
    static void toast(final String t) { A.runOnUiThread(new Runnable() { public void run() { try { Toast.makeText(A, t, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {} } }); }
    static void js(final String code) { if (W != null) W.post(new Runnable() { public void run() { try { W.evaluateJavascript(code, null); } catch (Throwable ignored) {} } }); }
    static boolean canInstall() { return Build.VERSION.SDK_INT < 26 || A.getPackageManager().canRequestPackageInstalls(); }

    /** manual = المستخدم ضغط «حدّث» بنفسه */
    static void check(final boolean manual) {
        if (STORE) { if (manual) toast("التحديث من قوقل بلاي"); return; }
        if (A == null || busy) return;
        long now = System.currentTimeMillis();
        if (!manual && now - sp().getLong("chk", 0) < 10 * 60_000L) return;
        if (!manual && confirm != null) { ask(false); return; }
        busy = true;
        if (manual) toast("أتحقق من التحديث…");
        new Thread(new Runnable() { public void run() {
            try {
                // نوقف الطريقة القديمة (مرة كل 3 ساعات) عشان ما ينزل التحديث مرتين
                A.getSharedPreferences("shell", Context.MODE_PRIVATE).edit().putLong("updLast", System.currentTimeMillis()).apply();
                String txt = get(BASE + "versions.json");
                if (txt == null) { if (manual) toast("ما قدرت أتحقق، تأكد إن النت شغّال"); return; }
                sp().edit().putLong("chk", System.currentTimeMillis()).apply();
                JSONObject all = new JSONObject(txt), me = all.optJSONObject(BuildConfig.APK_NAME);
                String hash = me == null ? "" : me.optString("hash"), ver = all.optString("version");
                if (hash.isEmpty() || hash.equals(BuildConfig.SRC_HASH)) {
                    if (manual) toast("✅ عندك آخر نسخة v" + BuildConfig.VERSION_NAME);
                    clean(null);
                    return;
                }
                if (!canInstall()) {
                    if (manual) A.runOnUiThread(new Runnable() { public void run() { allow(); } });
                    else js("window.LS_updPerm&&LS_updPerm(" + JSONObject.quote(ver) + ")");
                    return;
                }
                File f = new File(A.getExternalFilesDir(null), "lanshrati-" + hash.replaceAll("[^A-Za-z0-9]", "") + ".apk");
                if (!f.exists() || !valid(f)) {
                    if (manual) toast("ينزل التحديث v" + ver + " ⬇️");
                    File p = new File(f.getPath() + ".part");
                    if (!download(BASE + BuildConfig.APK_NAME + ".apk", p) || !p.renameTo(f) || !valid(f)) {
                        f.delete(); p.delete();
                        if (manual) toast("ما اكتمل تنزيل التحديث، جرّب مرة ثانية");
                        return;
                    }
                }
                clean(f);
                final File ff = f; final String v = ver, h = hash;
                install(ff, v, h, manual); // إحنا في خيط بالخلفية: النسخ ما يعلّق الشاشة
            } catch (Throwable e) {
                if (manual) toast("ما قدرت أكمّل التحديث");
            } finally { busy = false; }
        } }).start();
    }

    static void allow() {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + A.getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            A.startActivity(i);
            toast("اسمح للانشراتي بتثبيت التحديثات مرة وحدة، وارجع");
        } catch (Throwable ignored) {}
    }

    /** نتأكد إن الملف لانشراتي نفسه وأحدث من اللي عندك */
    static boolean valid(File f) {
        try {
            PackageInfo p = A.getPackageManager().getPackageArchiveInfo(f.getPath(), 0);
            PackageInfo me = A.getPackageManager().getPackageInfo(A.getPackageName(), 0);
            return p != null && A.getPackageName().equals(p.packageName) && p.versionCode > me.versionCode;
        } catch (Throwable e) { return false; }
    }

    static void clean(File keep) {
        try {
            File[] l = A.getExternalFilesDir(null).listFiles();
            if (l != null) for (File x : l) if (x.getName().startsWith("lanshrati-") && (keep == null || !x.equals(keep))) x.delete();
        } catch (Throwable ignored) {}
    }

    static String get(String url) {
        java.net.HttpURLConnection c = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            c.setInstanceFollowRedirects(true); c.setConnectTimeout(15000); c.setReadTimeout(20000);
            c.setRequestProperty("Cache-Control", "no-cache");
            InputStream in = c.getInputStream();
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0 && o.size() < 500_000) o.write(b, 0, n);
            in.close();
            return o.toString("UTF-8");
        } catch (Throwable e) { return null; } finally { if (c != null) c.disconnect(); }
    }

    static boolean download(String url, File to) {
        java.net.HttpURLConnection c = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            c.setInstanceFollowRedirects(true); c.setConnectTimeout(20000); c.setReadTimeout(60000);
            if (c.getResponseCode() != 200) return false;
            InputStream in = c.getInputStream();
            OutputStream o = new FileOutputStream(to);
            byte[] b = new byte[65536]; int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            o.close(); in.close();
            return to.length() > 100_000;
        } catch (Throwable e) { return false; } finally { if (c != null) c.disconnect(); }
    }

    /** نركّب بطريقة الأندرويد الرسمية: بدون ضغطة لو يسمح، وإلا تطلع شاشة «تثبيت» */
    static void install(final File f, String ver, String hash, boolean manual) {
        readyVer = ver; readyHash = hash;
        if (session != -1) { if (manual) ask(true); return; }
        try {
            PackageInstaller pi = A.getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            p.setAppPackageName(A.getPackageName());
            p.setSize(f.length());
            if (Build.VERSION.SDK_INT >= 31) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
            int id = pi.createSession(p);
            PackageInstaller.Session s = pi.openSession(id);
            try (InputStream in = new FileInputStream(f); OutputStream o = s.openWrite("lanshrati.apk", 0, f.length())) {
                byte[] b = new byte[65536]; int n;
                while ((n = in.read(b)) > 0) o.write(b, 0, n);
                s.fsync(o);
            } catch (Throwable e) { try { s.abandon(); } catch (Throwable ignored) {} throw e; }
            Intent i = new Intent(act()).setPackage(A.getPackageName());
            int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            session = id; sp().edit().putBoolean("manual", manual).apply();
            s.commit(PendingIntent.getBroadcast(A.getApplicationContext(), 4711, i, fl).getIntentSender());
            s.close();
        } catch (Throwable e) {
            session = -1;
            long now = System.currentTimeMillis();
            if (manual || now - sp().getLong("ask_" + hash, 0) > ASK_GAP) { sp().edit().putLong("ask_" + hash, now).apply(); A.runOnUiThread(new Runnable() { public void run() { viewInstall(f); } }); }
        }
    }

    static void onStatus(Intent i) {
        int id = i.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -2);
        if (id != session) return;
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent c = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (c == null || A.getPackageName().equals(c.getPackage())) { session = -1; return; }
            confirm = c;
            ask(sp().getBoolean("manual", false));
            return;
        }
        session = -1; confirm = null;
        if (st == PackageInstaller.STATUS_SUCCESS) return; // التطبيق يرجع يفتح لحاله بالنسخة الجديدة
        if (sp().getBoolean("manual", false)) toast("ما تم التحديث، جرّب «حدّث» مرة ثانية");
    }

    /** الأندرويد يبي ضغطة «تثبيت»: نطلب من الواجهة تطلعها والسيارة واقفة */
    static void ask(boolean manual) {
        if (confirm == null) return;
        if (manual) { go(); return; }
        if (System.currentTimeMillis() - sp().getLong("ask_" + readyHash, 0) < ASK_GAP) return;
        js("window.LS_updAsk?LS_updAsk(" + JSONObject.quote(readyVer) + "):(window.RUN&&RUN.updGo())");
    }

    /** نطلع شاشة «تثبيت» حق الأندرويد */
    static void go() {
        A.runOnUiThread(new Runnable() { public void run() {
            Intent c = confirm;
            if (c == null) { check(true); return; }
            confirm = null; // كل شاشة تطلع مرة؛ لو قفلتها نرجع نجهّز تحديث جديد بعدين
            sp().edit().putLong("ask_" + readyHash, System.currentTimeMillis()).apply();
            try { c.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); A.startActivity(c); }
            catch (Throwable e) { session = -1; }
            // لو قفل الشاشة بدون ما يثبّت، الجلسة تنلغي ونقدر نبدأ وحدة جديدة
            H.postDelayed(new Runnable() { public void run() { session = -1; } }, 10 * 60_000L);
        } });
    }

    /** الطريقة القديمة لو الأولى ما اشتغلت على الشاشة */
    static void viewInstall(File f) {
        try {
            Uri u = FileProvider.getUriForFile(A, A.getPackageName() + ".files", f);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(u, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            A.startActivity(i);
        } catch (Throwable e) { toast("ما قدرت أفتح التثبيت"); }
    }
}
