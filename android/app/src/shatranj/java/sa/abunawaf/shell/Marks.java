package sa.abunawaf.shell;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/** إطار أخضر على مربعي أفضل نقلة فوق لوحة اللعبة الحقيقية (ما يمنع اللمس) */
public class Marks extends View {
    static Marks cur;
    static Rect board; // مكان اللوحة على الشاشة
    int a = -1, b = -1;
    final Paint pFrom = new Paint(Paint.ANTI_ALIAS_FLAG), pTo = new Paint(Paint.ANTI_ALIAS_FLAG);

    Marks(Context c) {
        super(c);
        pFrom.setStyle(Paint.Style.STROKE); pFrom.setColor(Color.argb(200, 34, 197, 94));
        pTo.setStyle(Paint.Style.STROKE); pTo.setColor(Color.argb(255, 34, 197, 94));
    }

    static void setBoard(Rect r) { board = r; if (cur != null) cur.invalidate(); }

    static void set(Context c, int from, int to) {
        if (board == null || from < 0) { if (cur != null) { cur.a = cur.b = -1; cur.invalidate(); } return; }
        if (cur == null) {
            try {
                cur = new Marks(c.getApplicationContext());
                WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1, -1,
                        Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                        PixelFormat.TRANSLUCENT);
                lp.gravity = Gravity.TOP | Gravity.START;
                if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).addView(cur, lp);
            } catch (Exception e) { cur = null; return; }
        }
        cur.a = from; cur.b = to; cur.invalidate();
    }

    static void hide() {
        if (cur == null) return;
        try { ((WindowManager) cur.getContext().getSystemService(Context.WINDOW_SERVICE)).removeView(cur); } catch (Exception ignored) {}
        cur = null;
    }

    @Override protected void onDraw(Canvas c) {
        if (board == null || a < 0) return;
        int[] loc = new int[2]; getLocationOnScreen(loc);
        float cell = board.width() / 8f, sw = cell * 0.09f;
        pFrom.setStrokeWidth(sw * 0.7f); pTo.setStrokeWidth(sw);
        draw(c, a, pFrom, cell, loc, sw * 0.7f);
        draw(c, b, pTo, cell, loc, sw);
    }

    private void draw(Canvas c, int i, Paint p, float cell, int[] loc, float sw) {
        float x = board.left + (i % 8) * cell - loc[0], y = board.top + (i / 8) * cell - loc[1];
        float in = sw / 2 + 1;
        c.drawRoundRect(x + in, y + in, x + cell - in, y + cell - in, cell * 0.08f, cell * 0.08f, p);
    }
}
