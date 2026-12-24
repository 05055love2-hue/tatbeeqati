package com.monadhif.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONArray;
import org.json.JSONObject;

/** الصور المتشابهة: بصمة شكل لكل صورة، ونقترح الأوضح — برمجة أبو نواف */
public class Similar {
    static class P {
        Engine.F f; long a, b; int r, g, bl, w, h; double sh; boolean flat;
        double score() { return sh * Math.sqrt((double) w * h); }
    }

    static boolean candidate(Engine.F f) {
        String l = f.p.toLowerCase(Locale.ROOT), e = Engine.ext(l);
        return Engine.cat(e).equals("images") && !e.equals("gif") && !e.equals("dng") && !l.contains("screenshot") && !l.contains("sticker") && !l.contains("/.");
    }

    static P analyze(Engine.F f) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.p, o);
        if (o.outWidth < 200 || o.outHeight < 200) return null;
        P p = new P(); p.f = f; p.w = o.outWidth; p.h = o.outHeight;
        int s = 1; while (Math.max(p.w, p.h) / (s * 2) >= 480) s *= 2;
        o.inJustDecodeBounds = false; o.inSampleSize = s;
        Bitmap bm = BitmapFactory.decodeFile(f.p, o);
        if (bm == null) return null;
        int w = bm.getWidth(), h = bm.getHeight();
        int[] px = new int[w * h];
        bm.getPixels(px, 0, w, 0, 0, w, h); bm.recycle();
        long R = 0, G = 0, B = 0; double S = 0, S2 = 0;
        int[] y = new int[px.length];
        for (int i = 0; i < px.length; i++) {
            int c = px[i], r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
            R += r; G += g; B += b; y[i] = (r * 77 + g * 150 + b * 29) >> 8; S += y[i]; S2 += (double) y[i] * y[i];
        }
        double n = px.length;
        p.r = (int) (R / n); p.g = (int) (G / n); p.bl = (int) (B / n);
        p.flat = S2 / n - (S / n) * (S / n) < 60;
        p.a = hash(y, w, h, 9, 8, true); p.b = hash(y, w, h, 8, 9, false);
        double L = 0, L2 = 0; long k = 0;
        for (int j = 1; j < h - 1; j++) for (int i = 1; i < w - 1; i++) {
            int q = j * w + i, v = 4 * y[q] - y[q - 1] - y[q + 1] - y[q - w] - y[q + w];
            L += v; L2 += (double) v * v; k++;
        }
        p.sh = L2 / k - (L / k) * (L / k);
        return p;
    }

    static long hash(int[] y, int w, int h, int cw, int ch, boolean hor) {
        double[] c = new double[cw * ch];
        for (int j = 0; j < ch; j++) for (int i = 0; i < cw; i++) {
            int x0 = i * w / cw, x1 = Math.max(x0 + 1, (i + 1) * w / cw), y0 = j * h / ch, y1 = Math.max(y0 + 1, (j + 1) * h / ch);
            long s = 0; for (int b = y0; b < y1; b++) for (int a = x0; a < x1; a++) s += y[b * w + a];
            c[j * cw + i] = (double) s / ((x1 - x0) * (y1 - y0));
        }
        long r = 0;
        for (int j = 0; j < 8; j++) for (int i = 0; i < 8; i++)
            r = r << 1 | (c[j * cw + i] > (hor ? c[j * cw + i + 1] : c[(j + 1) * cw + i]) + 0.5 ? 1 : 0);
        return r;
    }

    static boolean same(P x, P z) {
        if (x.flat || z.flat) return false;
        double ra = (double) x.w / x.h, rb = (double) z.w / z.h;
        if (Math.abs(ra - rb) > 0.06 * ra) return false;
        if (Math.abs(x.r - z.r) > 28 || Math.abs(x.g - z.g) > 28 || Math.abs(x.bl - z.bl) > 28) return false;
        int d = Long.bitCount(x.a ^ z.a) + Long.bitCount(x.b ^ z.b);
        return d <= (Math.abs(x.f.m - z.f.m) <= 3 * 60000L ? 20 : 8);
    }

    static JSONArray find(Context c, List<Engine.F> all, Engine.Progress pr, More m) throws Exception {
        List<Engine.F> in = new ArrayList<>();
        for (Engine.F f : all) if (candidate(f)) in.add(f);
        Collections.sort(in, (a, b) -> Long.compare(b.m, a.m));
        if (in.size() > 12000) in = in.subList(0, 12000);
        // بصمات الفحص السابق عشان المرة الثانية تكون سريعة
        File cf = new File(c.getFilesDir(), "sim.txt");
        Map<String, String[]> old = new HashMap<>();
        try { for (String l : Trash.read(cf).split("\n")) { String[] t = l.split("\t"); if (t.length == 12) old.put(t[0] + "\t" + t[1] + "\t" + t[2], t); } } catch (Exception ignored) {}
        final Map<String, P> got = new ConcurrentHashMap<>();
        final AtomicInteger done = new AtomicInteger();
        final int total = Math.max(1, in.size());
        ExecutorService ex = Executors.newFixedThreadPool(Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors())));
        for (final Engine.F f : in) {
            String[] t = old.get(f.p + "\t" + f.s + "\t" + f.m);
            if (t != null) {
                P p = new P(); p.f = f; p.a = Long.parseLong(t[3]); p.b = Long.parseLong(t[4]); p.r = Integer.parseInt(t[5]); p.g = Integer.parseInt(t[6]); p.bl = Integer.parseInt(t[7]);
                p.w = Integer.parseInt(t[8]); p.h = Integer.parseInt(t[9]); p.sh = Double.parseDouble(t[10]); p.flat = t[11].equals("1");
                got.put(f.p, p); done.incrementAndGet(); continue;
            }
            ex.execute(() -> {
                if (!m.stop) try { P p = analyze(f); if (p != null) got.put(f.p, p); } catch (Throwable ignored) {}
                int d = done.incrementAndGet();
                if (d % 8 == 0) pr.on("", d * 97 / total);
            });
        }
        ex.shutdown();
        ex.awaitTermination(3, TimeUnit.HOURS);
        StringBuilder sb = new StringBuilder();
        List<P> l = new ArrayList<>();
        for (Engine.F f : in) {
            P p = got.get(f.p); if (p == null) continue; l.add(p);
            if (f.p.indexOf('\n') < 0 && f.p.indexOf('\t') < 0)
                sb.append(f.p).append('\t').append(f.s).append('\t').append(f.m).append('\t').append(p.a).append('\t').append(p.b).append('\t').append(p.r).append('\t').append(p.g).append('\t').append(p.bl)
                    .append('\t').append(p.w).append('\t').append(p.h).append('\t').append(p.sh).append('\t').append(p.flat ? 1 : 0).append('\n');
        }
        Trash.write(cf, sb.toString().getBytes("UTF-8"));
        if (m.stop) return null;
        // كل مجموعة تنقاس على صورة وحدة، عشان ما تتسلسل صور مختلفة مع بعض
        List<List<P>> gs = new ArrayList<>();
        boolean[] used = new boolean[l.size()];
        for (int i = 0; i < l.size(); i++) {
            if (used[i]) continue;
            List<P> g = null; P a = l.get(i);
            for (int j = i + 1; j < l.size(); j++) if (!used[j] && same(a, l.get(j))) {
                if (g == null) { g = new ArrayList<>(); g.add(a); }
                g.add(l.get(j)); used[j] = true;
            }
            if (g != null) gs.add(g);
        }
        JSONArray out = new JSONArray();
        List<Object[]> o = new ArrayList<>();
        for (List<P> g : gs) {
            Collections.sort(g, (x, z) -> Double.compare(z.score(), x.score()));
            long waste = 0; JSONArray a = new JSONArray();
            for (int i = 0; i < g.size(); i++) { P p = g.get(i); if (i > 0) waste += p.f.s; a.put(p.f.json().put("w", p.w).put("h", p.h)); }
            o.add(new Object[]{waste, a});
        }
        Collections.sort(o, (x, z) -> Long.compare((Long) z[0], (Long) x[0]));
        for (int i = 0; i < o.size() && i < 300; i++) out.put(o.get(i)[1]);
        pr.on("", 100);
        return out;
    }
}
