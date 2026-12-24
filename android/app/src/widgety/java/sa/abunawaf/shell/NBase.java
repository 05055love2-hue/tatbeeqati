package sa.abunawaf.shell;

import android.appwidget.AppWidgetManager;
import android.content.Context;

/** أساس الأشكال الجديدة: يرسم على طول، وبعدها يجيب الطقس */
public class NBase extends WBase {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        final Context a = c.getApplicationContext(); final PendingResult r = goAsync();
        new Thread(() -> { try { Nw.run(a); } finally { Wg.refresh(a, r::finish); } }).start();
    }
    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, android.os.Bundle o) { Nw.updateAll(c.getApplicationContext()); }
}
