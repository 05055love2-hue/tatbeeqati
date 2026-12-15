package sa.abunawaf.shell;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/** ويدجت تقويمي */
public class TqWRem extends AppWidgetProvider {
    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        Tq.updateWidgets(c);
        Tq.scheduleDay(c);
    }
}
