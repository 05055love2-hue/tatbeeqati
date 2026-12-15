package sa.abunawaf.shell;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** أزرار الموسيقى + التحديث الدوري + بعد تشغيل الجوال */
public class WgReceiver extends BroadcastReceiver {
    static final String A_TICK = "sa.abunawaf.widgety.TICK";
    static final String A_TOGGLE = "sa.abunawaf.widgety.TOGGLE";
    static final String A_PREV = "sa.abunawaf.widgety.PREV";
    static final String A_NEXT = "sa.abunawaf.widgety.NEXT";

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction() == null ? "" : i.getAction();
        final Context ap = c.getApplicationContext();
        if (a.equals(A_TOGGLE) || a.equals(A_PREV) || a.equals(A_NEXT)) {
            Wg.cmd(ap, a.equals(A_PREV) ? "prev" : a.equals(A_NEXT) ? "next" : "toggle");
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> Wg.updateAll(ap), 400);
            return;
        }
        final PendingResult r = goAsync();
        Wg.refresh(ap, r::finish);
    }
}
