package sa.abunawaf.shell;

import android.content.Context;
import android.graphics.*;

import java.util.HashMap;

/** أدوات الرسم للأشكال الجديدة: إحداثيات ثابتة لكل شكل، وتتكبّر حسب مقاس الويدجت • برمجة أبو نواف */
class Nv {
    final Context x; final Canvas c; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    static final HashMap<String, Typeface> F = new HashMap<>();
    static final int R = 0, L = 1, M = 2; // محاذاة: يمين، يسار، وسط

    Nv(Context x, Canvas c) { this.x = x; this.c = c; }

    /** الخطوط: P=بلكس K=كوفي M=مسيري C=روماني A=أميري (داخل التطبيق)، R=خط النظام D=النظام المضغوط */
    static synchronized Typeface font(Context x, String k) {
        Typeface t = F.get(k);
        if (t != null) return t;
        try {
            switch (k) {
                case "R1": t = Typeface.create("sans-serif-thin", 0); break;
                case "R3": t = Typeface.create("sans-serif-light", 0); break;
                case "R4": t = Typeface.create("sans-serif", 0); break;
                case "R5": t = Typeface.create("sans-serif-medium", 0); break;
                case "R7": t = Typeface.create("sans-serif", Typeface.BOLD); break;
                case "R9": t = Typeface.create("sans-serif-black", 0); break;
                case "D7": t = Typeface.create("sans-serif-condensed", Typeface.BOLD); break;
                default: t = Typeface.createFromAsset(x.getAssets(), "nf/" + k + ".ttf");
            }
        } catch (Throwable e) { t = Typeface.DEFAULT; }
        F.put(k, t);
        return t;
    }

    static int col(String s) { return Color.parseColor(s); }
    static float px(double r, double a) { return (float) (r * Math.sin(Math.toRadians(a))); }
    static float py(double r, double a) { return (float) (-r * Math.cos(Math.toRadians(a))); }

    Paint fill(int color) { p.reset(); p.setAntiAlias(true); p.setFilterBitmap(true); p.setSubpixelText(true); p.setColor(color); return p; }
    Paint line(int color, double w, boolean round) { fill(color); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth((float) w); p.setStrokeCap(round ? Paint.Cap.ROUND : Paint.Cap.BUTT); return p; }

    void t(String s, double x0, double y, double size, String color, String f, int al) { t(s, x0, y, size, col(color), f, al, 0); }
    void t(String s, double x0, double y, double size, String color, String f, int al, double max) { t(s, x0, y, size, col(color), f, al, max); }
    void t(String s, double x0, double y, double size, int color, String f, int al, double max) {
        if (s == null || s.isEmpty()) return;
        fill(color); p.setTypeface(font(x, f)); p.setTextSize((float) size);
        p.setTextAlign(al == R ? Paint.Align.RIGHT : al == L ? Paint.Align.LEFT : Paint.Align.CENTER);
        if (max > 0) { float w = p.measureText(s); if (w > max) p.setTextSize((float) (size * max / w)); }
        c.drawText(s, (float) x0, (float) y, p);
    }
    /** نص ملفوف مع زاوية القرص */
    void tr(String s, double cx, double cy, double r, double a, double dy, double size, String color, String f) {
        c.save(); c.translate((float) cx + px(r, a), (float) cy + py(r, a)); c.rotate((float) a); t(s, 0, dy, size, color, f, M); c.restore();
    }
    void r(double x0, double y, double w, double h, double rad, String color) { r(x0, y, w, h, rad, fill(col(color))); }
    void r(double x0, double y, double w, double h, double rad, Paint q) { c.drawRoundRect(new RectF((float) x0, (float) y, (float) (x0 + w), (float) (y + h)), (float) rad, (float) rad, q); }
    void o(double x0, double y, double r, String color) { c.drawCircle((float) x0, (float) y, (float) r, fill(col(color))); }
    void o(double x0, double y, double r, Paint q) { c.drawCircle((float) x0, (float) y, (float) r, q); }
    void os(double x0, double y, double r, String color, double w) { c.drawCircle((float) x0, (float) y, (float) r, line(col(color), w, false)); }
    void ln(double x1, double y1, double x2, double y2, String color, double w, boolean round) { c.drawLine((float) x1, (float) y1, (float) x2, (float) y2, line(col(color), w, round)); }
    /** شرطة على محيط الدائرة */
    void tk(double cx, double cy, double r1, double r2, double a, String color, double w, boolean round) {
        ln(cx + px(r1, a), cy + py(r1, a), cx + px(r2, a), cy + py(r2, a), color, w, round);
    }
    void arc(double cx, double cy, double r, double from, double sweep, Paint q) { c.drawArc(new RectF((float) (cx - r), (float) (cy - r), (float) (cx + r), (float) (cy + r)), (float) from, (float) sweep, false, q); }
    void ring(double cx, double cy, double r, double w, double pct, String color, String track) {
        os(cx, cy, r, track, w);
        if (pct > 0) arc(cx, cy, r, -90, Math.min(100, pct) * 3.6, line(col(color), w, true));
    }
    Paint lg(double x0, double y0, double x1, double y1, int[] cs, float[] st) { fill(0xFFFFFFFF); p.setShader(new LinearGradient((float) x0, (float) y0, (float) x1, (float) y1, cs, st, Shader.TileMode.CLAMP)); return p; }
    Paint rg(double cx, double cy, double r, int[] cs, float[] st) { fill(0xFFFFFFFF); p.setShader(new RadialGradient((float) cx, (float) cy, (float) r, cs, st, Shader.TileMode.CLAMP)); return p; }
    static int[] cs(String... a) { int[] o = new int[a.length]; for (int i = 0; i < a.length; i++) o[i] = col(a[i]); return o; }

    void path(String d, String color) { c.drawPath(P(d), fill(col(color))); }
    void path(String d, double tx, double ty, double sc, double rot, String color) {
        c.save(); c.translate((float) tx, (float) ty); c.rotate((float) rot); c.scale((float) sc, (float) sc); path(d, color); c.restore();
    }

    static Path P(String d) {
        Path o = new Path(); float cx = 0, cy = 0, qx = 0, qy = 0; char cmd = 'M'; int i = 0, n = d.length(); float[] a = new float[6];
        while (i < n) {
            char ch = d.charAt(i);
            if (ch == ' ' || ch == ',') { i++; continue; }
            if (Character.isLetter(ch)) { cmd = ch; i++; if (cmd == 'Z' || cmd == 'z') { o.close(); continue; } }
            int need = "HhVv".indexOf(cmd) >= 0 ? 1 : "QqSs".indexOf(cmd) >= 0 ? 4 : "Cc".indexOf(cmd) >= 0 ? 6 : 2, k = 0;
            while (k < need) {
                while (i < n && (d.charAt(i) == ' ' || d.charAt(i) == ',')) i++;
                int s = i; if (i < n && (d.charAt(i) == '-' || d.charAt(i) == '+')) i++;
                while (i < n && (Character.isDigit(d.charAt(i)) || d.charAt(i) == '.')) i++;
                if (s == i) return o;
                a[k++] = Float.parseFloat(d.substring(s, i));
            }
            while (i < n && (d.charAt(i) == ' ' || d.charAt(i) == ',')) i++;
            boolean rel = Character.isLowerCase(cmd); float bx = rel ? cx : 0, by = rel ? cy : 0;
            switch (Character.toUpperCase(cmd)) {
                case 'M': cx = a[0] + bx; cy = a[1] + by; o.moveTo(cx, cy); cmd = rel ? 'l' : 'L'; break;
                case 'L': cx = a[0] + bx; cy = a[1] + by; o.lineTo(cx, cy); break;
                case 'H': cx = a[0] + bx; o.lineTo(cx, cy); break;
                case 'V': cy = a[0] + by; o.lineTo(cx, cy); break;
                case 'Q': qx = a[0] + bx; qy = a[1] + by; cx = a[2] + bx; cy = a[3] + by; o.quadTo(qx, qy, cx, cy); break;
                case 'T': qx = 2 * cx - qx; qy = 2 * cy - qy; cx = a[0] + bx; cy = a[1] + by; o.quadTo(qx, qy, cx, cy); break;
                case 'C': o.cubicTo(a[0] + bx, a[1] + by, a[2] + bx, a[3] + by, a[4] + bx, a[5] + by); cx = a[4] + bx; cy = a[5] + by; break;
            }
        }
        return o;
    }

    /* ---------- أيقونات الطقس ---------- */
    void sun(double x0, double y, double r, String color) { o(x0, y, r, color); for (int i = 0; i < 8; i++) tk(x0, y, r * 1.4, r * 1.85, i * 45, color, r * .24, true); }
    void cloud(double x0, double y, double s, int color) {
        c.save(); c.translate((float) x0, (float) y); c.scale((float) s, (float) s);
        Path q = new Path(); q.addCircle(-22, 4, 18, Path.Direction.CW); q.addCircle(2, -10, 25, Path.Direction.CW); q.addCircle(27, 4, 18, Path.Direction.CW);
        q.addRoundRect(new RectF(-40, 2, 45, 22), 10, 10, Path.Direction.CW);
        c.drawPath(q, fill(color)); c.restore();
    }
    void moon(double x0, double y, double s, String color) {
        Path a = new Path(), b = new Path(); float S = (float) s;
        a.addCircle((float) x0, (float) y, 20 * S, Path.Direction.CW); b.addCircle((float) x0 + 11 * S, (float) y - 8 * S, 16.5f * S, Path.Direction.CW);
        a.op(b, Path.Op.DIFFERENCE); c.drawPath(a, fill(col(color)));
    }
    /** الأيقونة حسب رمز الطقس. ink = لون الغيم (أبيض في الأغلب) */
    void wx(int code, boolean day, double x0, double y, double s) {
        int W = 0xFFFFFFFF; String S = "#ffc94d", N = "#dfe6ff";
        if (code == 0) { if (day) sun(x0, y, 15 * s, S); else moon(x0, y, .95 * s, N); return; }
        if (code < 0 || code <= 2) { if (day) sun(x0 + 12 * s, y - 9 * s, 11 * s, S); else moon(x0 + 13 * s, y - 10 * s, .62 * s, N); cloud(x0 - 4 * s, y + 5 * s, .6 * s, W); return; }
        if (code == 45 || code == 48) { for (int i = 0; i < 4; i++) ln(x0 - (i % 2 == 0 ? 22 : 16) * s, y + (i * 11 - 16) * s, x0 + (i % 2 == 0 ? 16 : 22) * s, y + (i * 11 - 16) * s, "#ffffff", 4 * s, true); return; }
        boolean storm = code >= 95, snow = (code >= 71 && code <= 77) || code == 85 || code == 86, rain = code >= 51 && !storm && !snow;
        if (!storm && !snow && !rain) { cloud(x0, y + 1 * s, .72 * s, W); return; }
        cloud(x0, y - 3 * s, .62 * s, W);
        if (storm) path("M4 12 L-8 28 H0 L-4 42 L10 24 H2 Z", x0, y, s * .85, 0, S);
        else for (int i = 0; i < 3; i++) { double q = x0 + (i * 13 - 13) * s; if (snow) o(q, y + 21 * s, 2.8 * s, "#ffffff"); else ln(q, y + 17 * s, q - 4 * s, y + 26 * s, "#6fc0ff", 3.5 * s, true); }
    }
}
