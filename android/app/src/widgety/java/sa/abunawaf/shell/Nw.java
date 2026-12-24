package sa.abunawaf.shell;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.*;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** الأشكال الأربعون الجديدة: الخلفية مرسومة، والساعات فوقها حيّة • برمجة أبو نواف */
public class Nw {
    static final int RT = Nv.R, L = Nv.L, M = Nv.M, N = 40;
    /** المقاس: 0 مربع صغير، 1 عريض، 2 كبير */
    static final int[] SZ = {0,0,0,0,0,0,0,0, 0,0,1,1,1,1,1, 0,0,1,1,0,0, 0,0,1,1,0,0, 2,1, 0,0,0,0,1,1,1,0,0,1,2};
    static final int[] LAY = {R.layout.n01, R.layout.n02, R.layout.n03, R.layout.n04, R.layout.n05, R.layout.n06, R.layout.n07, R.layout.n08, R.layout.n09, R.layout.n10,
        R.layout.n11, R.layout.n12, R.layout.n13, R.layout.n14, R.layout.n15, R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n_art,
        R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n28, R.layout.n29, R.layout.n30,
        R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n_art, R.layout.n37, R.layout.n38, R.layout.n39, R.layout.n_art};
    static final int[] WR = {R.id.w0, R.id.w1, R.id.w2, R.id.w3, R.id.w4, R.id.w5, R.id.w6, R.id.w7};
    static final int[] CH = {R.id.c0, R.id.c1, R.id.c2, R.id.c3, R.id.c4, R.id.c5, R.id.c6, R.id.c7};
    static final ExecutorService EX = Executors.newSingleThreadExecutor();

    static float dw(int n) { return n < 30 ? (SZ[n - 1] == 0 ? 440 : 760) : (SZ[n - 1] == 0 ? 400 : 824); }
    static float dh(int n) { return n < 30 ? (SZ[n - 1] == 0 ? 440 : SZ[n - 1] == 1 ? 360 : 760) : (SZ[n - 1] == 2 ? 860 : 400); }
    static Class<?> cls(int n) { return Nk.ALL[n - 1]; }
    static String theme(Context c) { return Wg.sp(c).getString("ipTheme", "glass"); }

    /* ===================== التحديث ===================== */
    static void updateAll(final Context c) {
        if (Looper.myLooper() == Looper.getMainLooper()) { EX.execute(() -> run(c)); return; }
        run(c);
    }
    static synchronized void run(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c); Nd d = null;
        for (int n = 1; n <= N; n++) try {
            int[] ids = m.getAppWidgetIds(new ComponentName(c, cls(n)));
            if (ids == null || ids.length == 0) continue;
            if (d == null) d = new Nd(c);
            for (int id : ids) m.updateAppWidget(id, build(c, n, d, m.getAppWidgetOptions(id)));
        } catch (Throwable e) { android.util.Log.e("Widgety", "شكل " + n, e); }
    }
    static boolean any(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int n = 1; n <= N; n++) { int[] i = m.getAppWidgetIds(new ComponentName(c, cls(n))); if (i != null && i.length > 0) return true; }
        return false;
    }

    /* ===================== التركيب ===================== */
    static class B {
        Context c; RemoteViews v; float s, ox, oy, W, H, den;
        void box(int i, double x, double y, double w, double h) {
            int l = Math.round((float) (ox + x * s)), t = Math.round((float) (oy + y * s)), r = Math.round((float) (W - ox - (x + w) * s) + 0f), b = Math.round((float) (H - oy - (y + h) * s));
            place(WR[i], l, t, r, b, w * s, h * s);
        }
        void place(int id, int l, int t, int r, int b, double w, double h) {
            if (Build.VERSION.SDK_INT >= 31) {
                v.setViewLayoutWidth(id, (float) (l + w), TypedValue.COMPLEX_UNIT_PX); v.setViewLayoutHeight(id, (float) (t + h), TypedValue.COMPLEX_UNIT_PX);
                v.setViewPadding(id, l, t, 0, 0);
            } else v.setViewPadding(id, l, t, Math.max(0, r), Math.max(0, b));
        }
        /** ساعة رقمية أو عدّاد: نفس مكان النص المرسوم بالضبط */
        void text(int i, double x, double y, double size, String color, String f, int al) {
            float px = (float) (size * s); Paint p = new Paint(); p.setTypeface(Nv.font(c, f)); p.setTextSize(px); Paint.FontMetrics fm = p.getFontMetrics();
            int top = Math.round((float) (oy + y * s) + fm.ascent), X = Math.round((float) (ox + x * s)), w = Math.round(W), l = 0, r = 0;
            if (al == L) l = X; else if (al == RT) r = w - X; else if (X * 2 >= w) l = 2 * X - w; else r = w - 2 * X;
            if (top < 0) top = 0;
            if (Build.VERSION.SDK_INT >= 31) v.setViewLayoutWidth(WR[i], W, TypedValue.COMPLEX_UNIT_PX);
            v.setViewPadding(WR[i], l, top, r, 0);
            v.setTextViewTextSize(CH[i], TypedValue.COMPLEX_UNIT_PX, px); v.setTextColor(CH[i], Nv.col(color));
        }
    }

    static RemoteViews build(Context c, int n, Nd d, Bundle o) {
        float den = c.getResources().getDisplayMetrics().density;
        int w = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), h = o == null ? 0 : o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        if (c.getResources().getConfiguration().orientation == 2 && o != null) { w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH); h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT); }
        int z = SZ[n - 1];
        if (w < 40) w = z == 0 ? 155 : 330;
        if (h < 40) h = z == 2 ? 330 : 155;
        float DW = dw(n), DH = dh(n); B b = new B(); b.c = c; b.den = den; b.W = w * den; b.H = h * den; b.s = Math.min(b.W / DW, b.H / DH);
        float cw = DW * b.s, chh = DH * b.s; b.ox = (b.W - cw) / 2; b.oy = (b.H - chh) / 2;
        String th = theme(c); boolean glass = th.equals("glass");
        RemoteViews v = b.v = new RemoteViews(c.getPackageName(), n == 30 && glass ? R.layout.n30g : LAY[n - 1]);
        float k = Math.min(1f, 1100f / Math.max(cw, chh));
        v.setImageViewBitmap(R.id.art, art(c, n, d, th, Math.max(1, Math.round(cw * k)), Math.max(1, Math.round(chh * k)), 26 * den * k));
        b.place(R.id.artw, Math.round(b.ox), Math.round(b.oy), Math.round(b.ox), Math.round(b.oy), cw, chh);
        v.setOnClickPendingIntent(R.id.root, Wg.openApp(c));
        String F = "#ffffff";
        if (n <= 8 || n == 30) b.box(0, 0, 0, DW, DH);
        switch (n) {
            case 9: b.text(0, 220, 216, 250, "#fff3e8", "R9", M); b.text(1, 220, 406, 250, "#5e1408", "R9", M); break;
            case 10: b.text(0, 150, 205, 190, "#17382d", "R1", M); b.text(1, 150, 385, 190, "#17382d", "R3", M); break;
            case 11: b.text(0, 380, 170, 150, F, "R1", M); break;
            case 12: b.text(0, 205, 234, 216, "#f6f3ea", "D7", M); b.text(1, 555, 234, 216, "#f6f3ea", "D7", M); b.box(2, 46, 155, 318, 5); b.box(3, 396, 155, 318, 5); break;
            case 13: b.text(0, 40, 234, 158, "#f3e8d6", "D7", L); break;
            case 14: b.text(0, 380, 212, 110, F, "R3", M); break;
            case 15: for (int i = 0; i < 3; i++) { String q = dayAt(TZ[i]) ? "#1b2140" : F; int x = new int[]{633, 380, 127}[i]; b.text(i * 2, x, 210, 86, q, "D7", M); b.text(i * 2 + 1, x, 262, 27, q, "R4", M); } break;
            case 28: b.text(0, 722, 150, 150, F, "R3", RT); break;
            case 29: b.box(0, 24, 34, 292, 292); left(b, 1, d, 352, 290, 22, "#7b6f5c", L); break;
            case 37: left(b, 0, d, 364, 342, 31, th.equals("light") ? "#111318" : F, RT); break;
            case 38: cities(b, th); break;
            case 39: music(b, th); break;
        }
        return v;
    }
    static void left(B b, int i, Nd d, double x, double y, double size, String col, int al) {
        b.text(i, x, y, size, col, "R5", al);
        b.v.setChronometer(CH[i], SystemClock.elapsedRealtime() + (d.nxAt - System.currentTimeMillis()), "باقي %s", true);
        if (Build.VERSION.SDK_INT >= 24) b.v.setChronometerCountDown(CH[i], true);
    }
    static final String[] TZ = {null, "Europe/London", "America/New_York", "Asia/Tokyo"};
    static boolean dayAt(String tz) { Calendar k = tz == null ? Calendar.getInstance() : Calendar.getInstance(TimeZone.getTimeZone(tz)); int h = k.get(Calendar.HOUR_OF_DAY); return h >= 6 && h < 18; }
    static String cityBg(int i, boolean day) { return day ? new String[]{"#ffd95e", "#ffb48f", "#9fd8e8"}[i] : new String[]{"#1b2140", "#2c2f63", "#432f66"}[i]; }
    static void cities(B b, String th) {
        for (int i = 0; i < 4; i++) {
            double x = i % 2 == 1 ? 108 : 292, y = i < 2 ? 96 : 276; boolean dy = dayAt(TZ[i]);
            if (Build.VERSION.SDK_INT >= 31) {
                b.box(i, x - 66, y - 66, 132, 132); b.box(i + 4, x - 66, y - 66, 132, 132);
                b.v.setViewVisibility(WR[i], dy ? View.VISIBLE : View.GONE); b.v.setViewVisibility(WR[i + 4], dy ? View.GONE : View.VISIBLE);
            } else b.text(i, x, y + 13, 38, dy ? "#111318" : "#ffffff", "D7", M);
        }
    }
    static void music(B b, String th) {
        Context c = b.c; JSONObject m = Wg.media(c); boolean acc = m.optBoolean("access"), has = m.optBoolean("has"), play = m.optBoolean("playing");
        b.text(0, 40, 214, 26, th.equals("light") ? "#7b7f89" : "#c8ffffff", "R4", L);
        long base = SystemClock.elapsedRealtime() - m.optLong("pos");
        b.v.setChronometer(CH[0], base, null, has && play); b.v.setViewVisibility(CH[0], has && m.optLong("dur") > 0 ? View.VISIBLE : View.INVISIBLE);
        b.box(1, 40, 250, 142, 120); b.box(2, 196, 250, 124, 120); b.box(3, 330, 250, 142, 120);
        PendingIntent op = Wg.openApp(c);
        b.v.setOnClickPendingIntent(CH[1], acc ? Wg.action(c, WgReceiver.A_PREV) : op); b.v.setOnClickPendingIntent(CH[2], acc ? Wg.action(c, WgReceiver.A_TOGGLE) : op); b.v.setOnClickPendingIntent(CH[3], acc ? Wg.action(c, WgReceiver.A_NEXT) : op);
    }

    /* ===================== الرسم ===================== */
    static Bitmap art(Context c, int n, Nd d, String th, int w, int h, float rad) {
        Bitmap a = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); Canvas k = new Canvas(a);
        k.save(); k.scale(w / dw(n), h / dh(n)); Nv v = new Nv(c, k);
        try { if (n < 30) Na.draw(v, n, d); else Ni.draw(v, n, d, th); } finally { k.restore(); }
        Bitmap o = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); Canvas q = new Canvas(o); Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new BitmapShader(a, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        rad = Math.min(rad, Math.min(w, h) * .2f); q.drawRoundRect(new RectF(0, 0, w, h), rad, rad, p); a.recycle();
        if (n >= 30 && th.equals("glass")) { // لمعة حافة الزجاج
            float s = Math.max(2f, w / dw(n) * 2.4f); p.reset(); p.setAntiAlias(true); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s);
            p.setShader(new LinearGradient(0, 0, w, h, new int[]{0xDDFFFFFF, 0x44FFFFFF, 0x33FFFFFF, 0x99FFFFFF}, new float[]{0, .35f, .7f, 1}, Shader.TileMode.CLAMP));
            q.drawRoundRect(new RectF(s / 2, s / 2, w - s / 2, h - s / 2), rad, rad, p);
        }
        return o;
    }
    static Bitmap cover(Context c) {
        try { MediaController mc = Wg.hasAccess(c) ? Wg.controller(c) : null; MediaMetadata md = mc == null ? null : mc.getMetadata(); if (md == null) return null;
            Bitmap b = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART); return b != null ? b : md.getBitmap(MediaMetadata.METADATA_KEY_ART);
        } catch (Throwable e) { return null; }
    }
}
