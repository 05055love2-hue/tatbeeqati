package sa.abunawaf.shell;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.Base64;
import android.util.Xml;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * لانشراتي: حزم الأيقونات اللي يثبّتها السايق من المتجر، وتغيير أيقونة أي تطبيق بصورة من عنده (window.ICO) • برمجة أبو نواف
 * كل الواجهات تاخذ الأيقونات من نفس القائمة (Android.listApps)، فنبدّل الصور فيها مرة وحدة وتطلع في الكل.
 * إذا ما اختار شي: ما نلمس القائمة أبدًا، وتبقى مثل ما كانت.
 */
final class Icons {
    private static final int S = 144, R = 288;
    private static final Object LOCK = new Object();
    private static WeakReference<Activity> act = new WeakReference<>(null);
    private static boolean watching = false;
    /** أيقونة كل تطبيق بعد التبديل، لصفحة «المفتوحة» */
    private static volatile Map<String, String> now = new HashMap<>();

    static void attach(final Activity a, WebView w) {
        act = new WeakReference<>(a);
        w.addJavascriptInterface(new Js(a, w), "ICO");
        if (!watching) {
            watching = true;
            IntentFilter f = new IntentFilter();
            f.addAction(Intent.ACTION_PACKAGE_ADDED); f.addAction(Intent.ACTION_PACKAGE_REMOVED);
            f.addAction(Intent.ACTION_PACKAGE_CHANGED); f.addAction(Intent.ACTION_PACKAGE_REPLACED);
            f.addDataScheme("package");
            a.getApplicationContext().registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    if (Intent.ACTION_PACKAGE_REMOVED.equals(i.getAction()) && i.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return;
                    if (active(c)) later(0);
                }
            }, f);
        }
        if (!active(a)) return;
        // نفتح بآخر قائمة محفوظة على طول، وبالخلفية نجددها لو تغيّر شي وقت ما كان مقفول
        String j = read(saved(a));
        if (j != null) { remember(j); cache(j); }
        later(j == null ? 0 : 4000);
    }

    private static void later(final long ms) {
        Thread t = new Thread(new Runnable() { public void run() {
            try { if (ms > 0) Thread.sleep(ms); } catch (InterruptedException ignored) {}
            Activity a = act.get(); if (a != null) rebuild(a);
        } });
        t.setPriority(Thread.MIN_PRIORITY); t.start();
    }

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("icons", Context.MODE_PRIVATE); }
    private static String pack(Context c) { return sp(c).getString("pack", ""); }
    private static File dir(Context c) { return new File(c.getFilesDir(), "appicons"); }
    private static File saved(Context c) { return new File(c.getFilesDir(), "appicons.json"); }
    private static File mine(Context c, String key) { return new File(dir(c), key.replaceAll("[^A-Za-z0-9.]", "_") + ".png"); }
    static boolean active(Context c) {
        if (!pack(c).isEmpty()) return true;
        String[] l = dir(c).list(); return l != null && l.length > 0;
    }

    /** بصمة الاختيار الحالي: لو تغيّرت، الواجهة تجدد الأيقونات المحفوظة عندها */
    private static String sig(Context c) {
        if (!active(c)) return "";
        String p = pack(c); long t = 0;
        if (!p.isEmpty()) try { t = c.getPackageManager().getPackageInfo(p, 0).lastUpdateTime; } catch (Throwable e) { p = ""; }
        return p + ":" + t + ":" + sp(c).getInt("n", 0);
    }
    private static void bump(Context c) { sp(c).edit().putInt("n", sp(c).getInt("n", 0) + 1).commit(); }

    static String img(String pkg) { return now.get(pkg); }

    private static void remember(String j) {
        Map<String, String> m = new HashMap<>();
        try {
            JSONArray l = new JSONArray(j);
            for (int i = 0; i < l.length(); i++) {
                JSONObject o = l.getJSONObject(i); String k = o.getString("pkg").split("/")[0];
                if (!m.containsKey(k)) m.put(k, o.optString("img"));
            }
        } catch (Throwable ignored) {}
        now = m;
    }

    private static void cache(String j) {
        try { Field f = MainActivity.class.getDeclaredField("appsCache"); f.setAccessible(true); f.set(null, j); } catch (Throwable ignored) {}
    }

    private static void rebuild(Activity a) {
        synchronized (LOCK) {
            try {
                Method m = MainActivity.class.getDeclaredMethod("buildAppsJson"); m.setAccessible(true);
                String base = (String) m.invoke(a);
                if (base == null || base.length() < 3) return;
                String p = pack(a);
                Pack pk = p.isEmpty() ? null : Pack.load(a, p);
                // الحزمة انحذفت من الشاشة: نرجع للأيقونات الأصلية
                if (!p.isEmpty() && pk == null) { sp(a).edit().remove("pack").commit(); bump(a); }
                if (!active(a)) { saved(a).delete(); now = new HashMap<>(); cache(base); return; }
                JSONArray l = new JSONArray(base);
                for (int i = 0; i < l.length(); i++) {
                    JSONObject o = l.getJSONObject(i);
                    try {
                        Bitmap b = one(a, pk, o.getString("pkg"));
                        if (b != null) o.put("img", data(b));
                    } catch (Throwable ignored) {}
                }
                String j = l.toString();
                remember(j); cache(j); write(saved(a), j.getBytes("UTF-8"));
            } catch (Throwable ignored) {}
        }
    }

    private static Bitmap one(Context c, Pack pk, String key) throws Exception {
        File f = mine(c, key);
        if (f.exists()) { Bitmap b = BitmapFactory.decodeFile(f.getPath()); if (b != null) return b; }
        if (pk == null) return null;
        PackageManager pm = c.getPackageManager();
        String p = key.split("/")[0];
        ComponentName cn = null;
        if (key.indexOf('/') > 0) cn = new ComponentName(p, key.substring(p.length() + 1));
        else {
            Intent i = pm.getLaunchIntentForPackage(p); if (i == null) i = pm.getLeanbackLaunchIntentForPackage(p);
            if (i != null) cn = i.getComponent();
        }
        Drawable d = pk.icon(cn, p);
        Bitmap b = d == null ? null : fit(draw(d));
        if (b != null) return b;
        // ما له أيقونة في الحزمة: أيقونته الأصلية بنفس القصّة عشان الشكل يبقى موحّد
        Drawable own = cn != null ? pm.getActivityIcon(cn) : pm.getApplicationIcon(p);
        return Build.VERSION.SDK_INT >= 26 && own instanceof AdaptiveIconDrawable ? fit(draw(own)) : null;
    }

    // ---------- الرسم ----------
    private static Bitmap draw(Drawable d) {
        Bitmap b = Bitmap.createBitmap(R, R, Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(b);
        if (Build.VERSION.SDK_INT >= 26 && d instanceof AdaptiveIconDrawable) {
            int e = R / 4;
            for (Drawable x : new Drawable[]{((AdaptiveIconDrawable) d).getBackground(), ((AdaptiveIconDrawable) d).getForeground()})
                if (x != null) { x.setBounds(-e, -e, R + e, R + e); x.draw(cv); }
        } else { d.setBounds(0, 0, R, R); d.draw(cv); }
        return b;
    }

    /** نوحّد الحجم: نشيل الفراغ الشفاف، والمربّع الكامل نقصّ حوافه */
    private static Bitmap fit(Bitmap raw) {
        int[] px = new int[R * R]; raw.getPixels(px, 0, R, 0, 0, R, R);
        int l = R, t = R, r = -1, b = -1, n = 0;
        for (int y = 0; y < R; y++) for (int x = 0; x < R; x++) if (px[y * R + x] >>> 24 > 200) {
            n++; if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y;
        }
        if (r < 0) return null;
        int w = r - l + 1, h = b - t + 1; float q = w / (float) h;
        boolean box = w > R * .6f && q > .92f && q < 1.08f;
        Bitmap out = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(out);
        cv.drawBitmap(raw, box ? new Rect(l, t, r + 1, b + 1) : null, new RectF(1, 1, S - 1, S - 1), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        if (box && n > w * h * .985f) {
            Bitmap mask = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
            new Canvas(mask).drawPath(shape(), new Paint(Paint.ANTI_ALIAS_FLAG));
            Paint p = new Paint(); p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
            cv.drawBitmap(mask, 0, 0, p);
        }
        return out;
    }

    private static Path shape() {
        Path p = new Path(); float c = S / 2f, r = c - 1.5f;
        for (int i = 0; i <= 120; i++) {
            double a = 2 * Math.PI * i / 120, x = Math.cos(a), y = Math.sin(a);
            float X = c + r * (float) (Math.pow(Math.abs(x), .4) * Math.signum(x)), Y = c + r * (float) (Math.pow(Math.abs(y), .4) * Math.signum(y));
            if (i == 0) p.moveTo(X, Y); else p.lineTo(X, Y);
        }
        p.close(); return p;
    }

    private static String data(Bitmap b) {
        Bitmap s = b.getWidth() == 96 ? b : Bitmap.createScaledBitmap(b, 96, 96, true);
        ByteArrayOutputStream o = new ByteArrayOutputStream(); s.compress(Bitmap.CompressFormat.PNG, 90, o);
        return "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
    }

    private static String read(File f) {
        try (InputStream i = new FileInputStream(f)) {
            byte[] b = new byte[(int) f.length()]; int n = 0, k;
            while (n < b.length && (k = i.read(b, n, b.length - n)) > 0) n += k;
            String s = new String(b, 0, n, "UTF-8"); new JSONArray(s); return s;
        } catch (Throwable e) { return null; }
    }

    private static void write(File f, byte[] b) throws Exception {
        File t = new File(f.getPath() + ".tmp"); f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(t)) { o.write(b); }
        if (!t.renameTo(f)) throw new java.io.IOException();
    }

    // ---------- الحزمة ----------
    private static final class Pack {
        final String pkg; final Resources res; final Map<String, String> exact = new HashMap<>(), by = new HashMap<>();
        Pack(String p, Resources r) { pkg = p; res = r; }

        static Set<String> installed(PackageManager pm) {
            Set<String> out = new HashSet<>(); List<Intent> l = new ArrayList<>();
            for (String s : new String[]{"org.adw.launcher.THEMES", "org.adw.launcher.icons.ACTION_PICK_ICON", "com.novalauncher.THEME", "com.gau.go.launcherex.theme"}) l.add(new Intent(s));
            for (String s : new String[]{"com.anddoes.launcher.THEME", "com.teslacoilsw.launcher.THEME"}) l.add(new Intent(Intent.ACTION_MAIN).addCategory(s));
            for (Intent i : l) try { for (ResolveInfo r : pm.queryIntentActivities(i, 0)) out.add(r.activityInfo.packageName); } catch (Throwable ignored) {}
            return out;
        }

        static Pack load(Context c, String pkg) {
            try {
                Resources res = c.getPackageManager().getResourcesForApplication(pkg);
                Pack p = new Pack(pkg, res);
                int id = res.getIdentifier("appfilter", "xml", pkg);
                if (id != 0) p.go(res.getXml(id));
                else {
                    int raw = res.getIdentifier("appfilter", "raw", pkg);
                    try (InputStream i = raw != 0 ? res.openRawResource(raw) : res.getAssets().open("appfilter.xml")) {
                        XmlPullParser x = Xml.newPullParser(); x.setInput(i, null);
                        try { p.go(x); } catch (Throwable ignored) {} // خطأ في الملف: نكتفي باللي انقرا قبله
                    }
                }
                return p.by.isEmpty() ? null : p;
            } catch (Throwable e) { return null; }
        }

        private void go(XmlPullParser x) throws Exception {
            for (int e = x.getEventType(); e != XmlPullParser.END_DOCUMENT; e = x.next()) {
                if (e != XmlPullParser.START_TAG || !"item".equals(x.getName())) continue;
                String a = x.getAttributeValue(null, "component"), d = x.getAttributeValue(null, "drawable");
                if (a == null || d == null || d.isEmpty()) continue;
                int i = a.indexOf('{'), j = a.indexOf('}'); if (i < 0 || j < i) continue;
                ComponentName cn = ComponentName.unflattenFromString(a.substring(i + 1, j)); if (cn == null) continue;
                String k = cn.flattenToString();
                if (!exact.containsKey(k)) exact.put(k, d);
                if (!by.containsKey(cn.getPackageName())) by.put(cn.getPackageName(), d);
            }
        }

        Drawable icon(ComponentName cn, String p) {
            Drawable d = cn == null ? null : get(exact.get(cn.flattenToString()));
            if (d == null) d = get(by.get(p));
            // برامج الشاشات الصينية ما تعرفها الحزم: ناخذ أيقونة تطبيق معروف بنفس الوظيفة
            if (d == null) for (String[] g : SAME) if (Arrays.asList(g).contains(p)) for (String q : g) if ((d = get(by.get(q))) != null) return d;
            return d;
        }

        private Drawable get(String n) {
            if (n == null) return null;
            try {
                int id = res.getIdentifier(n, "drawable", pkg); if (id == 0) id = res.getIdentifier(n, "mipmap", pkg);
                return id == 0 ? null : res.getDrawableForDensity(id, 480, null);
            } catch (Throwable e) { return null; }
        }
    }

    private static final String[][] SAME = {
        {"com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer"},
        {"com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms", "com.android.messaging"},
        {"com.google.android.GoogleCamera", "com.sec.android.app.camera", "com.android.camera", "com.android.camera2"},
        {"com.google.android.calendar", "com.samsung.android.calendar", "com.android.calendar"},
        {"com.google.android.deskclock", "com.sec.android.app.clockpackage", "com.android.deskclock"},
        {"com.google.android.calculator", "com.sec.android.app.popupcalculator", "com.android.calculator2"},
        {"com.google.android.contacts", "com.samsung.android.app.contacts", "com.android.contacts"},
        {"com.sec.android.app.music", "com.miui.player", "com.android.music"},
        {"com.sec.android.gallery3d", "com.miui.gallery", "com.android.gallery3d"},
        {"com.sec.android.app.myfiles", "com.android.documentsui", "com.android.fileexplorer"},
        {"com.android.settings", "com.android.car.settings"},
    };

    // ---------- الواجهة ----------
    static final class Js {
        final Activity a; final WebView w;
        Js(Activity a, WebView w) { this.a = a; this.w = w; }

        @JavascriptInterface public String sig() { return Icons.sig(a); }
        @JavascriptInterface public String pack() { return Icons.pack(a); }

        @JavascriptInterface public String packs() {
            JSONArray out = new JSONArray(); PackageManager pm = a.getPackageManager();
            for (String p : Pack.installed(pm)) try {
                if (p.equals(a.getPackageName())) continue;
                ApplicationInfo i = pm.getApplicationInfo(p, 0);
                Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888); Drawable d = i.loadIcon(pm); d.setBounds(0, 0, 96, 96); d.draw(new Canvas(b));
                out.put(new JSONObject().put("pkg", p).put("n", i.loadLabel(pm).toString()).put("img", data(b)));
            } catch (Throwable ignored) {}
            return out.toString();
        }

        /** التطبيقات اللي غيّر السايق أيقونتها بصورة */
        @JavascriptInterface public boolean has(String pkg) { return mine(a, pkg).exists(); }

        @JavascriptInterface public void setPack(String pkg) {
            sp(a).edit().putString("pack", pkg == null ? "" : pkg).commit(); done(true);
        }

        @JavascriptInterface public void setIcon(final String pkg, final String dataUrl) {
            boolean ok = false;
            try {
                byte[] b = Base64.decode(dataUrl.substring(dataUrl.indexOf(',') + 1), Base64.DEFAULT);
                Bitmap src = BitmapFactory.decodeByteArray(b, 0, b.length);
                Bitmap out = fit(Bitmap.createScaledBitmap(src, R, R, true).copy(Bitmap.Config.ARGB_8888, false));
                ByteArrayOutputStream o = new ByteArrayOutputStream(); out.compress(Bitmap.CompressFormat.PNG, 100, o);
                write(mine(a, pkg), o.toByteArray()); ok = true;
            } catch (Throwable ignored) {}
            done(ok);
        }

        @JavascriptInterface public void clearIcon(String pkg) { mine(a, pkg).delete(); done(true); }

        private void done(final boolean ok) {
            if (ok) bump(a);
            new Thread(new Runnable() { public void run() {
                if (ok) rebuild(a);
                w.post(new Runnable() { public void run() { try { w.evaluateJavascript("window.onIcons&&onIcons(" + ok + ")", null); } catch (Throwable ignored) {} } });
            } }).start();
        }
    }
}
