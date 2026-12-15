package sa.abunawaf.shell;

import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import org.json.JSONObject;

import java.nio.ByteBuffer;

/** الربط التلقائي: نصوّر الشاشة كل شوي، نلقى لوحة الشطرنج، ونرسل حالة المربعات للوحة المساعد */
public class Link {
    private static MediaProjection mp;
    private static VirtualDisplay vd;
    private static ImageReader ir;
    private static HandlerThread th;
    private static Handler h;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static volatile boolean on = false;
    private static BoardScan.Rect rect;     // مكان اللوحة في الصورة الصغيرة
    private static Rect screenRect;         // مكانها على الشاشة الحقيقية
    static Rect screenBoard;                // من إمكانية الوصول
    private static int cw, ch, realW, realH, fails, bad;
    private static float scale;
    private static int[] px;
    private static boolean have = false;
    static int scans = 0;

    static boolean active() { return on; }
    private static double[][] lastQ;

    /** صورة لِلّي يشوفه المساعد (عشان نصلّح لو فيه مشكلة) */
    static void snap(Context c) {
        if (!on || h == null || !have) { Bubble.js("toast('ما فيه صورة الحين')"); return; }
        h.post(() -> {
            try {
                android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(px, cw, ch, android.graphics.Bitmap.Config.ARGB_8888)
                        .copy(android.graphics.Bitmap.Config.ARGB_8888, true);
                android.graphics.Canvas cv = new android.graphics.Canvas(bm);
                android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(2); p.setColor(0xFFFF2D55);
                if (rect != null) {
                    float cell = rect.s / 8f;
                    for (int k = 0; k <= 8; k++) {
                        cv.drawLine(rect.x + k * cell, rect.y, rect.x + k * cell, rect.y + rect.s, p);
                        cv.drawLine(rect.x, rect.y + k * cell, rect.x + rect.s, rect.y + k * cell, p);
                    }
                    if (lastQ != null) {
                        android.graphics.Paint t = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
                        t.setColor(0xFF0066FF); t.setTextSize(cell * 0.28f); t.setFakeBoldText(true);
                        for (int i = 0; i < 64; i++) cv.drawText(String.valueOf((int) lastQ[i][0]), rect.x + (i % 8) * cell + cell * 0.3f, rect.y + (i / 8) * cell + cell * 0.6f, t);
                    }
                } else {
                    p.setTextSize(30); p.setStyle(android.graphics.Paint.Style.FILL); cv.drawText("NO BOARD", 20, 60, p);
                }
                String name = "chess-helper-" + System.currentTimeMillis() + ".png";
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    android.content.ContentValues v = new android.content.ContentValues();
                    v.put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name);
                    v.put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png");
                    v.put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AbuNawaf");
                    android.net.Uri u = c.getContentResolver().insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                    try (java.io.OutputStream o = c.getContentResolver().openOutputStream(u)) { bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); }
                } else {
                    java.io.File f = new java.io.File(c.getExternalFilesDir(null), name);
                    try (java.io.FileOutputStream o = new java.io.FileOutputStream(f)) { bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o); }
                }
                Bubble.js("toast('📷 انحفظت الصورة في الاستوديو (AbuNawaf)، أرسلها لي')");
            } catch (Throwable e) {
                Bubble.js("toast(" + JSONObject.quote("ما انحفظت: " + e.getMessage()) + ")");
            }
        });
    }


    static void begin(Context c, int code, Intent data) {
        stop(null);
        try {
            MediaProjectionManager m = (MediaProjectionManager) c.getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            mp = m.getMediaProjection(code, data);
            if (mp == null) throw new IllegalStateException("no projection");
            mp.registerCallback(new MediaProjection.Callback() {
                @Override public void onStop() { main.post(() -> stop("وقفت مشاركة الشاشة، فوقف الربط")); }
            }, main);

            DisplayMetrics dm = new DisplayMetrics();
            ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(dm);
            realW = dm.widthPixels; realH = dm.heightPixels;
            int div = realW > 800 ? 2 : 1; // نصوّر بنص الدقة: أسرع وتكفي
            cw = realW / div; ch = realH / div; scale = realW / (float) cw;
            px = new int[cw * ch];

            th = new HandlerThread("chess-link"); th.start();
            h = new Handler(th.getLooper());
            ir = ImageReader.newInstance(cw, ch, PixelFormat.RGBA_8888, 2);
            vd = mp.createVirtualDisplay("chess-link", cw, ch, Math.max(1, dm.densityDpi / div),
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, ir.getSurface(), null, h);
            on = true; have = false; scans = 0; rect = null; screenRect = null; fails = 0; bad = 0;
            Bubble.js("onLinkState(true,'🔎 أدور على لوحة الشطرنج في الشاشة…')");
            main.post(() -> { Bubble b = Bubble.current; if (b != null) b.setCompact(true); });
            h.postDelayed(Link::tick, 900);
        } catch (Throwable e) {
            stop("ما قدرت أبدأ الربط: " + e.getMessage());
        }
    }

    static void stop(String msg) {
        boolean was = on;
        on = false;
        try { if (vd != null) vd.release(); } catch (Exception ignored) {}
        try { if (ir != null) ir.close(); } catch (Exception ignored) {}
        try { if (mp != null) mp.stop(); } catch (Exception ignored) {}
        try { if (th != null) th.quitSafely(); } catch (Exception ignored) {}
        vd = null; ir = null; mp = null; th = null; h = null; rect = null; screenRect = null;
        if (!ChessA11y.want) main.post(() -> { Marks.setBoard(null); Marks.hide(); });
        if (was || msg != null) Bubble.js("window.onLinkState&&onLinkState(false" + (msg != null ? "," + JSONObject.quote(msg) : "") + ")");
    }

    /** وين نحط سطر النصيحة: فوق اللوحة أو تحتها (المكان الأوسع) */
    static int compactY(Bubble b, int height, int topMin) {
        Rect r = screenRect != null ? screenRect : screenBoard;
        if (r == null) return topMin;
        int H = realH > 0 ? realH : b.ctx.getResources().getDisplayMetrics().heightPixels;
        int above = r.top, below = H - r.bottom;
        if (above >= below) return Math.max(topMin, r.top - height - b.dpx(6));
        return Math.min(H - height - b.dpx(8), r.bottom + b.dpx(6));
    }

    private static boolean grab() {
        Image img = null;
        try {
            img = ir.acquireLatestImage();
            if (img == null) return false;
            Image.Plane pl = img.getPlanes()[0];
            ByteBuffer buf = pl.getBuffer();
            int ps = pl.getPixelStride(), rs = pl.getRowStride();
            for (int y = 0; y < ch; y++) {
                int o = y * rs, d = y * cw;
                for (int x = 0; x < cw; x++) {
                    int i = o + x * ps;
                    px[d + x] = 0xFF000000 | ((buf.get(i) & 255) << 16) | ((buf.get(i + 1) & 255) << 8) | (buf.get(i + 2) & 255);
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        } finally { if (img != null) img.close(); }
    }

    private static void tick() {
        if (!on || h == null) return;
        try {
            if (grab()) have = true;
            // الشاشة الثابتة ما تعطي صورة جديدة، فنعيد قراءة آخر صورة عشان النقلة تثبت وتنحسب
            if (have) { if (rect == null) findBoard(); else readBoard(); }
        } catch (Throwable e) {
            Bubble.lastError = "الربط: " + e;
        }
        if (on && h != null) h.postDelayed(Link::tick, rect == null ? 1200 : 450);
    }

    private static void findBoard() {
        main.post(() -> Marks.set(null, -1, -1)); // نشيل الإطارات عشان ما تخرّب البحث
        BoardScan.Rect r = BoardScan.find(px, cw, ch);
        if (r == null || r.s < cw * 0.4) {
            if (fails++ % 4 == 0)
                Bubble.js("onLinkState(true,'ما لقيت اللوحة… افتح تطبيق الشطرنج وخلّ اللوحة كاملة ظاهرة')");
            return;
        }
        rect = r; fails = 0; bad = 0;
        screenRect = new Rect(Math.round(r.x * scale), Math.round(r.y * scale), Math.round((r.x + r.s) * scale), Math.round((r.y + r.s) * scale));
        final Rect sr = screenRect;
        main.post(() -> {
            Marks.setBoard(sr); // لازم على الخيط الرئيسي، وإلا يطيح الربط بصمت
            Bubble b = Bubble.current;
            if (b != null && b.compact) { b.setCompact(false); b.setCompact(true); } // نحرّك السطر بعيد عن اللوحة
        });
        Bubble.js("onLinkState(true,'✅ لقيت اللوحة! العب عادي وأنا أتابع')");
    }

    private static void readBoard() {
        // اللوحة لازالت مكانها؟ (لو طلعت من اللعبة أو تغيّر مكانها ندوّرها من جديد)
        if (!BoardScan.still(px, cw, ch, rect)) {
            if (++bad >= 4) { rect = null; screenRect = null; main.post(() -> Marks.setBoard(null)); }
            return;
        }
        bad = 0; scans++;
        double[][] q = BoardScan.read(px, cw, ch, rect);
        lastQ = q;
        // المربعات اللي تحت نوافذنا ما نعتمد عليها
        Rect mine = null;
        Bubble b = Bubble.current;
        if (b != null) mine = b.visibleRect();
        StringBuilder s = new StringBuilder(2600);
        StringBuilder rgb = new StringBuilder(1400), lum = new StringBuilder(400), ex = new StringBuilder(200);
        float cell = rect.s / 8f;
        for (int i = 0; i < 64; i++) {
            if (i > 0) { s.append(','); rgb.append(','); lum.append(','); ex.append(','); }
            s.append((int) q[i][0]);
            rgb.append((int) q[i][1]).append(',').append((int) q[i][2]).append(',').append((int) q[i][3]);
            lum.append((int) q[i][4]);
            int x0 = Math.round((rect.x + (i % 8) * cell) * scale), y0 = Math.round((rect.y + (i / 8) * cell) * scale);
            int sz = Math.round(cell * scale);
            boolean hidden = mine != null && Rect.intersects(mine, new Rect(x0 + sz / 5, y0 + sz / 5, x0 + sz - sz / 5, y0 + sz - sz / 5));
            ex.append(hidden ? 1 : 0);
        }
        Bubble.js("window.onScan&&onScan({std:[" + s + "],rgb:[" + rgb + "],lum:[" + lum + "],ex:[" + ex + "]})");
    }
}
