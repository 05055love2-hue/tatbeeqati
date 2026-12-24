package sa.abunawaf.shell;

import android.app.Activity;
import android.appwidget.*;
import android.content.ComponentName;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.widget.FrameLayout;

/** يعرض الويدجتات عن طريق نظام أندرويد نفسه، عشان نصوّرها ونفحصها */
public class TestHost extends Activity {
    AppWidgetHost h;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String[] ids = getIntent().getStringExtra("n").split("-"); String th = getIntent().getStringExtra("th");
        Wg.sp(this).edit().putString("ipTheme", th == null ? "glass" : th).putString("lat", "24.47").putString("lon", "39.61").putString("city", "المدينة المنورة").commit();
        float D = getResources().getDisplayMetrics().density; int W = (int) (getResources().getDisplayMetrics().widthPixels / D);
        FrameLayout f = new FrameLayout(this); f.setLayoutDirection(0); f.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF4B8FD0, 0xFF6A5CC9, 0xFFC96A92})); setContentView(f);
        h = new AppWidgetHost(this, 77); h.deleteHost(); h = new AppWidgetHost(this, 78 + (int) (System.nanoTime() % 1000)); h.startListening(); AppWidgetManager m = AppWidgetManager.getInstance(this);
        int y = 28, col = 0, cell = (W - 30) / 2;
        for (String s : ids) {
            boolean old = s.startsWith("o"); int n = Integer.parseInt(old ? s.substring(1) : s), z = old ? 1 : Nw.SZ[n - 1];
            int w = z == 0 ? cell : W - 20, hh = z == 0 ? cell : z == 1 ? 172 : 385;
            if (z != 0 && col == 1) { col = 0; y += cell + 10; }
            int id = h.allocateAppWidgetId(); ComponentName cn = new ComponentName(this, old ? Wg.CLS[n] : Nw.cls(n)); Bundle o = new Bundle();
            o.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w); o.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w); o.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, hh); o.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, hh);
            if (!m.bindAppWidgetIdIfAllowed(id, cn, o)) { Log.e("WTEST", "BINDFAIL " + s); continue; }
            AppWidgetHostView v = h.createView(this, id, m.getAppWidgetInfo(id)); v.setAppWidget(id, m.getAppWidgetInfo(id)); v.setPadding(0, 0, 0, 0);
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams((int) (w * D), (int) (hh * D)); p.gravity = 51; p.leftMargin = (int) ((10 + (z == 0 ? col * (cell + 10) : 0)) * D); p.topMargin = (int) (y * D); f.addView(v, p);
            if (z == 0) { col++; if (col == 2) { col = 0; y += cell + 10; } } else y += hh + 10;
        }
        f.postDelayed(() -> check(f), 9000);
    }
    void check(FrameLayout f) {
        for (int i = 0; i < f.getChildCount(); i++) { android.view.View r = ((FrameLayout) f.getChildAt(i)).getChildCount() > 0 ? ((FrameLayout) f.getChildAt(i)).getChildAt(0) : null; android.view.View a = r == null ? null : r.findViewById(R.id.art);
            boolean ok = a instanceof android.widget.ImageView && ((android.widget.ImageView) a).getDrawable() != null || r != null && a == null && !(r instanceof android.widget.TextView);
            Log.i("WTEST", (ok ? "OK " : "BAD ") + ((AppWidgetHostView) f.getChildAt(i)).getAppWidgetInfo().provider.getShortClassName()); }
        Log.i("WTEST", "DONE");
    }
}
