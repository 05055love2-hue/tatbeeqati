package sa.abunawaf.shell;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

/** أساس كل الويدجتات */
public class WBase extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        final PendingResult r = goAsync();
        Wg.refresh(c.getApplicationContext(), r::finish);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, android.os.Bundle o) {
        Wg.updateAll(c);
    }

    @Override
    public void onEnabled(Context c) {
        Wg.schedule(c);
    }
}
