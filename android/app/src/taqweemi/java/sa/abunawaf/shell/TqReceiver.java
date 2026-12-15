package sa.abunawaf.shell;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** يصحّي تقويمي وقت التنبيه، وكل يوم بعد نص الليل، وبعد تشغيل الجوال */
public class TqReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Tq.refresh(c.getApplicationContext());
    }
}
