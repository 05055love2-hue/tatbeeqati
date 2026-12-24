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
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Shader;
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
        if (j != null) { j = withSelf(a, j); remember(j); cache(j); }
        later(j == null ? 0 : 4000);
    }

    /** القائمة المحفوظة من نسخة قديمة ما فيها لانشراتي: نضيفه أول القائمة على طول، ما ننتظر التجديد */
    private static String withSelf(Context c, String j) {
        if (j.contains("\"" + c.getPackageName())) return j;
        try {
            JSONArray l = new JSONArray(j), o = new JSONArray(); PackageManager pm = c.getPackageManager(); ApplicationInfo i = c.getApplicationInfo();
            o.put(new JSONObject().put("n", i.loadLabel(pm).toString()).put("pkg", c.getPackageName()).put("img", data(full(i.loadIcon(pm), false))));
            for (int k = 0; k < l.length(); k++) o.put(l.get(k));
            return o.toString();
        } catch (Throwable e) { return j; }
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
        if (!p.isEmpty() && p.indexOf(':') < 0) try { t = c.getPackageManager().getPackageInfo(p, 0).lastUpdateTime; } catch (Throwable e) { p = ""; }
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
                boolean in = p.startsWith("in:"), my = p.startsWith("my:");
                JSONObject set = my ? IconSet.index(a, p.substring(3)) : null; JSONArray mine = set == null ? null : set.optJSONArray("l");
                Pack pk = p.isEmpty() || in || my ? null : Pack.load(a, p);
                // الحزمة انحذفت من الشاشة: نرجع للأيقونات الأصلية
                if (!p.isEmpty() && !in && pk == null && mine == null) { sp(a).edit().remove("pack").commit(); bump(a); }
                if (!active(a)) { saved(a).delete(); btn(a).delete(); now = new HashMap<>(); cache(base); return; }
                JSONArray l = new JSONArray(base);
                for (int i = 0; i < l.length(); i++) {
                    JSONObject o = l.getJSONObject(i);
                    try {
                        Bitmap b = null;
                        String key = o.getString("pkg"), pp = key.split("/")[0];
                        if (mine != null && !mine(a, key).exists()) {
                            int n = IconSet.match(mine, pp, o.optString("n"), kind(a, pp, o.optString("n")));
                            if (n >= 0) b = BitmapFactory.decodeFile(new File(IconSet.dir(a, p.substring(3)), n + ".png").getPath());
                        }
                        if (b == null) b = one(a, pk, mine != null ? "soft" : in ? p.substring(3) : null, o.getString("pkg"), o.optString("n"));
                        if (b != null) o.put("img", data(b));
                    } catch (Throwable ignored) {}
                }
                String j = l.toString();
                remember(j); cache(j); write(saved(a), j.getBytes("UTF-8"));
                write(btn(a), buttons(a, l, pk, mine, p).getBytes("UTF-8"));
            } catch (Throwable ignored) {}
        }
    }

    // ---------- أزرار الواجهات نفسها (خرائط، موسيقى، بلوتوث...) ----------
    static final String[] BTN = {"maps", "phone", "music", "bt", "yt", "radio", "video", "set", "apps", "recent", "files", "cam", "photos", "web", "msg", "mail", "store", "cal", "clock", "calc",
        "car", "home", "salati", "wx", "sport", "earth", "taq", "look", "add"};
    private static File btn(Context c) { return new File(c.getFilesDir(), "appbuttons.json"); }

    /** صورة لكل زر بنفس الشكل المختار، ومعها مربّع فاضي للأزرار الخاصة بالواجهة */
    private static String buttons(Context c, JSONArray apps, Pack pk, JSONArray set, String pack) throws Exception {
        String st = pack.startsWith("in:") ? pack.substring(3) : null; JSONObject out = new JSONObject();
        Map<String, String> has = new HashMap<>(); // التطبيق المثبت لكل وظيفة
        PackageManager pm = c.getPackageManager();
        for (int i = 0; i < apps.length(); i++) {
            String key = apps.getJSONObject(i).getString("pkg"), p = key.split("/")[0], k = p.equals("com.google.android.youtube") ? "yt" : kind(c, p, apps.getJSONObject(i).optString("n"));
            if (k != null && (!has.containsKey(k) || mine(c, key).exists())) has.put(k, key);
        }
        for (String k : BTN) try {
            Bitmap b = null; String app = has.get(k);
            File f = mine(c, "kind:" + k); if (!f.exists() && app != null) f = mine(c, app);
            if (f.exists()) b = BitmapFactory.decodeFile(f.getPath());
            else if (pack.isEmpty()) continue;
            else if (set != null) {
                int n = IconSet.match(set, k.equals("yt") ? "com.google.android.youtube" : "kind." + k, "", k);
                if (n >= 0) b = BitmapFactory.decodeFile(new File(IconSet.dir(c, pack.substring(3)), n + ".png").getPath());
            } else if (pk != null) {
                Drawable d = k.equals("yt") ? pk.icon(null, "com.google.android.youtube") : null;
                for (String[] g : KIND) if (d == null && g[0].equals(k)) for (int i = 1; i < g.length && d == null; i++) d = pk.icon(null, g[i]);
                if (d != null) b = fit(draw(d));
            }
            // «ناعمة» و«دائرية» و«رمادية» وحزم المتجر: أيقونة التطبيق الحقيقي إذا مثبت
            boolean real = st == null || st.equals("soft") || st.equals("round") || st.equals("gray");
            if (b == null && real && app != null) b = styled(c, st == null ? "soft" : st, "-", "", pm.getApplicationIcon(app.split("/")[0]));
            if (b == null) b = drawn(c, st == null ? "color" : st, k);
            if (b != null) out.put(k, data(b));
        } catch (Throwable ignored) {}
        if (!pack.isEmpty()) out.put("_tile", data(tile(st == null || st.equals("soft") ? "color" : st))).put("_tint", "gold".equals(st) ? "#ffe3a0" : "neon".equals(st) ? "#7df9ff" : "#ffffff");
        return out.toString();
    }

    private static Bitmap drawn(Context c, String st, String k) {
        Bitmap a = art(c, k); if (a == null) return null;
        if (st.equals("color") || st.equals("soft")) return a;
        if (st.equals("round")) {
            Bitmap o = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(o); float m = S * .06f;
            cv.drawBitmap(a, null, new RectF(-m, -m, S + m, S + m), new Paint(Paint.FILTER_BITMAP_FLAG)); Path p = new Path(); p.addCircle(S / 2f, S / 2f, S / 2f - 1.5f, Path.Direction.CW); cut(cv, p); return o;
        }
        if (st.equals("gray")) return grey(a);
        Bitmap g = art(c, k + "-g"); return g == null ? a : onTile(st, g, false);
    }

    private static Bitmap tile(String st) {
        if (st.equals("round")) { Bitmap o = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888); Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setShader(new LinearGradient(0, 0, 0, S, 0xFF3A4252, 0xFF12151C, Shader.TileMode.CLAMP)); new Canvas(o).drawCircle(S / 2f, S / 2f, S / 2f - 1.5f, p); return o; }
        // الأشكال الملوّنة: أي زر ما نعرفه ياخذ مربّع ملوّن مثل اللي جنبه، مو مربّع أسود
        if (st.equals("color")) return onTile("color", null, false);
        return onTile(st.equals("glass") || st.equals("gold") || st.equals("neon") ? st : "night", null, false);
    }

    private static Bitmap one(Context c, Pack pk, String style, String key, String label) throws Exception {
        File f = mine(c, key);
        if (f.exists()) { Bitmap b = BitmapFactory.decodeFile(f.getPath()); if (b != null) return b; }
        if (pk == null && style == null) return null;
        PackageManager pm = c.getPackageManager();
        String p = key.split("/")[0];
        ComponentName cn = null;
        if (key.indexOf('/') > 0) cn = new ComponentName(p, key.substring(p.length() + 1));
        else {
            Intent i = pm.getLaunchIntentForPackage(p); if (i == null) i = pm.getLeanbackLaunchIntentForPackage(p);
            if (i != null) cn = i.getComponent();
        }
        if (style != null) return styled(c, style, p, label, cn != null ? pm.getActivityIcon(cn) : pm.getApplicationIcon(p));
        Drawable d = pk.icon(cn, p);
        Bitmap b = d == null ? null : fit(draw(d));
        if (b != null) return b;
        // ما له أيقونة في الحزمة: أيقونته الأصلية بنفس القصّة عشان الشكل يبقى موحّد
        Drawable own = cn != null ? pm.getActivityIcon(cn) : pm.getApplicationIcon(p);
        return Build.VERSION.SDK_INT >= 26 && own instanceof AdaptiveIconDrawable ? fit(draw(own)) : null;
    }

    // ---------- الأشكال الجاهزة (تصميم خاص بلانشراتي) ----------
    static final String[] STYLES = {"soft", "color", "glass", "night", "gold", "neon", "round", "gray"};

    private static Bitmap styled(Context c, String st, String p, String label, Drawable d) {
        if (st.equals("soft")) return full(d, false);
        if (st.equals("round")) return full(d, true);
        if (st.equals("gray")) {
            return grey(full(d, false));
        }
        String k = kind(c, p, label);
        if (st.equals("color")) { Bitmap b = k == null ? null : art(c, k); return b != null ? b : full(d, false); }
        // الباقي: الرسمة لحالها على مربّع موحّد
        Bitmap g = k == null ? null : art(c, k + "-g");
        if (g == null) g = glyph(d);
        boolean whole = g == null; // أيقونة قديمة بدون رسمة منفصلة: نحطها كاملة ومصغّرة داخل المربّع
        if (whole) g = full(d, false);
        return onTile(st, g, whole);
    }

    private static Bitmap grey(Bitmap f) {
        Bitmap o = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888);
        ColorMatrix m = new ColorMatrix(); m.setSaturation(0);
        Paint q = new Paint(Paint.FILTER_BITMAP_FLAG); q.setColorFilter(new ColorMatrixColorFilter(m));
        new Canvas(o).drawBitmap(f, null, new Rect(0, 0, S, S), q); return o;
    }

    private static Bitmap onTile(String st, Bitmap g, boolean whole) {
        if (g != null && st.equals("gold")) g = ramp(g, 0xFF8A5A12, 0xFFFFE9A8);
        if (g != null && st.equals("neon")) g = ramp(g, 0xFF6A3DFF, 0xFF7DF9FF);
        int top, bot, r1, r2;
        if (st.equals("glass")) { top = 0x80FFFFFF; bot = 0x33FFFFFF; r1 = 0xE6FFFFFF; r2 = 0x40FFFFFF; }
        else if (st.equals("gold")) { top = 0xFF2B2418; bot = 0xFF0E0B06; r1 = 0xFFFFE3A0; r2 = 0xFF7A5012; }
        else if (st.equals("neon")) { top = 0xFF141236; bot = 0xFF070714; r1 = 0xFF7DF9FF; r2 = 0xFF8A3DFF; }
        else if (st.equals("color")) { top = 0xFF8FA6FF; bot = 0xFF4438C8; r1 = 0xCCFFFFFF; r2 = 0x40FFFFFF; }
        else { top = 0xFF3A4252; bot = 0xFF12151C; r1 = 0x66FFFFFF; r2 = 0x14FFFFFF; if (g != null && dark(g)) { top = 0xFFE9EDF4; bot = 0xFFB9C2D0; } }
        Bitmap o = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(o);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG); t.setShader(new LinearGradient(0, 0, 0, S, top, bot, Shader.TileMode.CLAMP));
        cv.drawPath(shape(), t);
        float m = whole ? S * .17f : 0;
        if (g != null) cv.drawBitmap(g, null, new RectF(m, m, S - m, S - m), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        cut(cv, shape());
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG); q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(st.equals("night") ? 2f : 3f);
        q.setShader(new LinearGradient(0, 0, S * .6f, S, r1, r2, Shader.TileMode.CLAMP)); cv.drawPath(shape(), q);
        return o;
    }

    /** الأيقونة الأصلية كاملة بقصّة وحدة */
    private static Bitmap full(Drawable d, boolean round) {
        Path cutP = shape(); if (round) { cutP = new Path(); cutP.addCircle(S / 2f, S / 2f, S / 2f - 1.5f, Path.Direction.CW); }
        Bitmap o = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(o);
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        Bitmap raw = draw(d);
        if (Build.VERSION.SDK_INT >= 26 && d instanceof AdaptiveIconDrawable) { cv.drawColor(-1); cv.drawBitmap(raw, null, new RectF(0, 0, S, S), p); }
        else {
            int[] b = box(raw); if (b == null) return raw;
            int w = b[2] - b[0] + 1, h = b[3] - b[1] + 1; Rect src = new Rect(b[0], b[1], b[2] + 1, b[3] + 1); float q = w / (float) h;
            if (q > .92f && q < 1.08f && b[4] > w * h * .86f) { // مربّع جاهز: يعبّي القصّة، وزواياه بلون حافته
                cv.drawColor(raw.getPixel(b[0] + w / 2, b[1] + h / 20 + 1) | 0xFF000000); cv.drawBitmap(raw, src, new RectF(-3, -3, S + 3, S + 3), p);
            } else { cv.drawColor(-1); float k = S * (round ? .64f : .72f) / Math.max(w, h), x = (S - w * k) / 2, y = (S - h * k) / 2; cv.drawBitmap(raw, src, new RectF(x, y, x + w * k, y + h * k), p); }
        }
        cut(cv, cutP);
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG); q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(1.6f);
        q.setShader(new LinearGradient(0, 0, S * .5f, S, 0x8CFFFFFF, 0x1FFFFFFF, Shader.TileMode.CLAMP)); cv.drawPath(cutP, q);
        return o;
    }

    /** الرسمة بدون خلفيتها (للأيقونات الحديثة)، أو null إذا ما تنفصل */
    private static Bitmap glyph(Drawable d) {
        if (Build.VERSION.SDK_INT < 26 || !(d instanceof AdaptiveIconDrawable)) return null;
        Drawable f = ((AdaptiveIconDrawable) d).getForeground(); if (f == null) return null;
        Bitmap b = Bitmap.createBitmap(R, R, Bitmap.Config.ARGB_8888); int e = R / 4;
        f.setBounds(-e, -e, R + e, R + e); f.draw(new Canvas(b));
        int[] x = box(b); return x == null || x[4] < R * R * .03f || x[4] > R * R * .7f ? null : b;
    }

    private static int[] box(Bitmap raw) {
        int[] px = new int[R * R]; raw.getPixels(px, 0, R, 0, 0, R, R);
        int l = R, t = R, r = -1, b = -1, n = 0;
        for (int y = 0; y < R; y++) for (int x = 0; x < R; x++) if (px[y * R + x] >>> 24 > 200) {
            n++; if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y;
        }
        return r < 0 ? null : new int[]{l, t, r, b, n};
    }

    private static void cut(Canvas cv, Path p) {
        Bitmap mask = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888); new Canvas(mask).drawPath(p, new Paint(Paint.ANTI_ALIAS_FLAG));
        Paint q = new Paint(); q.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN)); cv.drawBitmap(mask, 0, 0, q);
    }

    private static float lum(int c) { return ((c >> 16 & 255) * .3f + (c >> 8 & 255) * .59f + (c & 255) * .11f) / 255f; }
    private static float mean(int[] px) { float s = 0; int n = 0; for (int c : px) if (c >>> 24 > 128) { s += lum(c); n++; } return n == 0 ? 1 : s / n; }
    private static int[] pixels(Bitmap b) { int[] px = new int[b.getWidth() * b.getHeight()]; b.getPixels(px, 0, b.getWidth(), 0, 0, b.getWidth(), b.getHeight()); return px; }
    private static boolean dark(Bitmap b) { return mean(pixels(b)) < .22f; }

    /** نلوّن الرسمة كلها بتدرّج واحد، والغامق يصير فاتح عشان يبان */
    private static Bitmap ramp(Bitmap b, int lo, int hi) {
        int[] px = pixels(b); boolean inv = mean(px) < .35f;
        for (int i = 0; i < px.length; i++) {
            int c = px[i]; if (c >>> 24 == 0) continue;
            float t = lum(c); if (inv) t = 1 - t; t = .12f + .88f * t;
            int v = c & 0xFF000000;
            for (int s = 0; s <= 16; s += 8) v |= Math.round((lo >> s & 255) + ((hi >> s & 255) - (lo >> s & 255)) * t) << s;
            px[i] = v;
        }
        return Bitmap.createBitmap(px, b.getWidth(), b.getHeight(), Bitmap.Config.ARGB_8888);
    }

    private static Bitmap art(Context c, String n) {
        try (InputStream i = c.getAssets().open("ic/" + n + ".webp")) { return BitmapFactory.decodeStream(i); } catch (Throwable e) { return null; }
    }

    private static final String[][] KIND = {
        {"phone", "com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer"},
        {"msg", "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms", "com.android.messaging"},
        {"cam", "com.google.android.GoogleCamera", "com.sec.android.app.camera", "com.android.camera", "com.android.camera2"},
        {"cal", "com.google.android.calendar", "com.samsung.android.calendar", "com.android.calendar"},
        {"clock", "com.google.android.deskclock", "com.sec.android.app.clockpackage", "com.android.deskclock"},
        {"calc", "com.google.android.calculator", "com.sec.android.app.popupcalculator", "com.android.calculator2"},
        {"cont", "com.google.android.contacts", "com.samsung.android.app.contacts", "com.android.contacts"},
        {"photos", "com.google.android.apps.photos", "com.sec.android.gallery3d", "com.android.gallery3d"},
        {"files", "com.google.android.apps.nbu.files", "com.google.android.documentsui", "com.android.documentsui", "com.sec.android.app.myfiles"},
        {"set", "com.android.settings", "com.android.car.settings"}, {"maps", "com.google.android.apps.maps"}, {"mail", "com.google.android.gm", "com.android.email"},
        {"store", "com.android.vending"}, {"music", "com.android.music", "com.google.android.music", "com.sec.android.app.music"}, {"note", "com.google.android.keep"},
        {"web", "com.android.chrome", "com.android.browser", "org.chromium.chrome", "com.sec.android.app.sbrowser"}, {"rec", "com.android.soundrecorder"},
        {"salati", "sa.abunawaf.salati"}, {"fahs", "sa.abunawaf.fahs"}, {"pdf", "sa.abunawaf.pdf"}, {"taq", "sa.abunawaf.taqweemi"}, {"wid", "sa.abunawaf.widgety"},
    };
    /** برامج الشاشة نفسها نعرفها من اسمها (عربي أو إنجليزي أو صيني) */
    private static final String[][] NAME = {
        {"radio", "راديو|الراديو|radio|收音"}, {"video", "فيديو|video|视频"}, {"music", "موسيق|music|音乐"},
        {"phone", "هاتف|اتصال|phone|dial|电话"}, {"bt", "بلوتوث|bluetooth|蓝牙|\\bbt\\b"}, {"set", "إعداد|اعداد|setting|设置"},
        {"files", "ملفات|file ?manager|\\bfiles?\\b|文件"}, {"cam", "كاميرا|camera|\\bdvr\\b"}, {"photos", "معرض|gallery|图库"},
        {"web", "متصفح|browser|浏览器"}, {"clock", "\\bclock\\b|^الساعة"}, {"cal", "تقويم|calendar"}, {"calc", "حاسبة|calculator"},
    };
    private static String kind(Context c, String p, String label) {
        for (String[] k : KIND) for (int i = 1; i < k.length; i++) if (k[i].equals(p)) return k[0];
        try { if ((c.getPackageManager().getApplicationInfo(p, 0).flags & ApplicationInfo.FLAG_SYSTEM) == 0) return null; } catch (Throwable e) { return null; }
        if (p.startsWith("com.google.")) return null;
        String n = label == null ? "" : label.toLowerCase(java.util.Locale.ROOT);
        for (String[] k : NAME) if (java.util.regex.Pattern.compile(k[1]).matcher(n).find()) return k[0];
        return null;
    }

    private static volatile String prev = null;
    /** صورة صغيرة لكل شكل على أربع تطبيقات من شاشتك */
    private static String previews(Context c) {
        if (prev != null) return prev;
        PackageManager pm = c.getPackageManager(); List<String> l = new ArrayList<>();
        for (String p : new String[]{"com.google.android.youtube", "com.google.android.apps.maps", "com.android.settings", "com.android.vending", "com.whatsapp", "com.android.chrome", "com.google.android.dialer", "com.android.dialer", "com.android.music", "com.android.calculator2", "com.android.documentsui"})
            if (l.size() < 4) try { if (pm.getLaunchIntentForPackage(p) != null) l.add(p); } catch (Throwable ignored) {}
        JSONObject out = new JSONObject();
        for (String st : STYLES) try {
            Bitmap b = Bitmap.createBitmap(l.size() * 104, 96, Bitmap.Config.ARGB_8888); Canvas cv = new Canvas(b);
            for (int i = 0; i < l.size(); i++)
                cv.drawBitmap(styled(c, st, l.get(i), "", pm.getApplicationIcon(l.get(i))), null, new Rect(i * 104 + 4, 0, i * 104 + 100, 96), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
            ByteArrayOutputStream o = new ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.PNG, 90, o);
            out.put(st, "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP));
        } catch (Throwable ignored) {}
        return prev = out.toString();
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

    /** أي صورة يعطيها السايق: مربّع بنفس الحجم والقصّة */
    static Bitmap fitAny(Bitmap m) {
        Bitmap b = Bitmap.createBitmap(R, R, Bitmap.Config.ARGB_8888); float k = R / (float) Math.max(m.getWidth(), m.getHeight()), w = m.getWidth() * k, h = m.getHeight() * k;
        new Canvas(b).drawBitmap(m, null, new RectF((R - w) / 2, (R - h) / 2, (R + w) / 2, (R + h) / 2), new Paint(Paint.FILTER_BITMAP_FLAG));
        return fit(b);
    }

    private static WeakReference<Js> last = new WeakReference<>(null);
    /** رجع من اختيار الملف أو المجلد */
    static void picked(final String j) {
        final Js x = last.get(); if (x == null) return;
        new Thread(new Runnable() { public void run() {
            String o = j;
            try {
                JSONObject q = new JSONObject(j);
                if (q.has("id")) {
                    sp(x.a).edit().putString("pack", "my:" + q.getString("id")).commit(); bump(x.a); rebuild(x.a);
                    JSONArray l = IconSet.index(x.a, q.getString("id")).getJSONArray("l"), apps = new JSONArray(read(saved(x.a))); int m = 0;
                    for (int i = 0; i < apps.length(); i++) { JSONObject a = apps.getJSONObject(i); String p = a.getString("pkg").split("/")[0]; if (IconSet.match(l, p, a.optString("n"), kind(x.a, p, a.optString("n"))) >= 0) m++; }
                    o = q.put("m", m).put("t", apps.length()).toString();
                }
            } catch (Throwable ignored) {}
            final String z = o;
            x.w.post(new Runnable() { public void run() { try { x.w.evaluateJavascript("window.onIcoSet&&onIcoSet(" + z + ")", null); } catch (Throwable ignored) {} } });
        } }).start();
    }

    static String text(File f) throws Exception {
        try (InputStream i = new FileInputStream(f)) { byte[] b = new byte[(int) f.length()]; int n = 0, k; while (n < b.length && (k = i.read(b, n, b.length - n)) > 0) n += k; return new String(b, 0, n, "UTF-8"); }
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
        Js(Activity a, WebView w) { this.a = a; this.w = w; last = new WeakReference<>(this); }

        /** يفتح اختيار ملف مضغوط (أو مجلد)، والنتيجة توصل لـ onIcoSet */
        @JavascriptInterface public void addSet(boolean tree) {
            try { a.startActivity(new Intent(a, IcoPick.class).putExtra("tree", tree)); } catch (Throwable e) { picked("{\"err\":\"nopick\"}"); }
        }

        @JavascriptInterface public String sets() {
            JSONArray out = new JSONArray(); String[] l = IconSet.root(a).list(); if (l == null) return "[]"; Arrays.sort(l);
            for (String id : l) try {
                JSONObject x = IconSet.index(a, id); JSONArray q = x.getJSONArray("l");
                out.put(new JSONObject().put("id", id).put("n", x.getString("n")).put("c", q.length()).put("img", data(BitmapFactory.decodeFile(new File(IconSet.dir(a, id), q.getJSONObject(0).getInt("f") + ".png").getPath()))));
            } catch (Throwable ignored) {}
            return out.toString();
        }

        /** صور المجموعة صفحة صفحة، عشان السايق يختار منها لتطبيق معيّن */
        @JavascriptInterface public String setPage(String id, int from, int n) {
            JSONArray out = new JSONArray();
            try {
                JSONArray q = IconSet.index(a, id).getJSONArray("l");
                for (int i = from; i < q.length() && i < from + n; i++) try {
                    JSONObject o = q.getJSONObject(i);
                    out.put(new JSONObject().put("f", o.getInt("f")).put("n", o.getString("n")).put("img", data(BitmapFactory.decodeFile(new File(IconSet.dir(a, id), o.getInt("f") + ".png").getPath()))));
                } catch (Throwable ignored) {}
            } catch (Throwable ignored) {}
            return out.toString();
        }

        @JavascriptInterface public void setFrom(String pkg, String id, int f) {
            boolean ok = false;
            try { File s = new File(IconSet.dir(a, id), f + ".png"); byte[] b = new byte[(int) s.length()]; try (java.io.DataInputStream i = new java.io.DataInputStream(new FileInputStream(s))) { i.readFully(b); } write(mine(a, pkg), b); ok = true; } catch (Throwable ignored) {}
            done(ok);
        }

        @JavascriptInterface public void dropSet(String id) {
            IconSet.drop(IconSet.dir(a, id)); if (Icons.pack(a).equals("my:" + id)) sp(a).edit().remove("pack").commit(); done(true);
        }

        @JavascriptInterface public String sig() { return Icons.sig(a); }
        /** صور أزرار الواجهات بالشكل المختار */
        @JavascriptInterface public String kinds() { try { return active(a) && btn(a).exists() ? text(btn(a)) : "{}"; } catch (Throwable e) { return "{}"; } }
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

        /** صور الأشكال الجاهزة توصل لـ onIcoPrev */
        @JavascriptInterface public void styles() {
            new Thread(new Runnable() { public void run() {
                final String j; try { j = previews(a); } catch (Throwable e) { return; }
                w.post(new Runnable() { public void run() { try { w.evaluateJavascript("window.onIcoPrev&&onIcoPrev(" + j + ")", null); } catch (Throwable ignored) {} } });
            } }).start();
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
