package com.mushaghli.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** يفتح مشغّلي لحاله أول ما تشتغل السيارة (إذا الخيار مفعّل) */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        if (!"1".equals(Extras.prefs(c).getString("autostart", "1"))) return;
        try {
            Intent i = new Intent(c, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            c.startActivity(i);
        } catch (Exception ignored) { }
    }
}
