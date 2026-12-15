package sa.abunawaf.shell;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.List;

/** يتابع الأغنية الشغالة ويحدّث ويدجتات الموسيقى، ويتابع البطارية */
public class MediaListener extends NotificationListenerService {
    private final Handler h = new Handler(Looper.getMainLooper());
    private final List<MediaController> watched = new ArrayList<>();
    private MediaSessionManager msm;
    private BroadcastReceiver bat;
    private final Runnable upd = () -> Wg.updateAll(getApplicationContext());

    private final MediaController.Callback cb = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata m) { soon(); }
        @Override public void onPlaybackStateChanged(PlaybackState s) { soon(); }
        @Override public void onSessionDestroyed() { soon(); }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener sl = this::watch;

    void soon() { h.removeCallbacks(upd); h.postDelayed(upd, 300); }

    void watch(List<MediaController> l) {
        for (MediaController m : watched) try { m.unregisterCallback(cb); } catch (Exception ignored) {}
        watched.clear();
        if (l != null) for (MediaController m : l) { try { m.registerCallback(cb, h); watched.add(m); } catch (Exception ignored) {} }
        soon();
    }

    @Override
    public void onListenerConnected() {
        try {
            msm = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
            ComponentName me = new ComponentName(this, MediaListener.class);
            msm.addOnActiveSessionsChangedListener(sl, me);
            watch(msm.getActiveSessions(me));
        } catch (Exception ignored) {}
        try {
            bat = new BroadcastReceiver() {
                int last = -2;
                @Override public void onReceive(Context c, Intent i) {
                    int l = i.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1) * 10 + i.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, 0);
                    if (l != last) { last = l; soon(); }
                }
            };
            registerReceiver(bat, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        } catch (Exception ignored) {}
        soon();
    }

    @Override
    public void onListenerDisconnected() {
        try { if (msm != null) msm.removeOnActiveSessionsChangedListener(sl); } catch (Exception ignored) {}
        try { if (bat != null) unregisterReceiver(bat); } catch (Exception ignored) {}
        bat = null;
        watch(null);
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {}
    @Override public void onNotificationRemoved(StatusBarNotification sbn) {}
}
