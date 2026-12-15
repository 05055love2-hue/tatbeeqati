package sa.abunawaf.shell;

import android.app.Notification;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.speech.tts.TextToSpeech;

import org.json.JSONObject;

import java.util.Locale;

/** صوتي: يستقبل الإشعارات ويطلعها بالشكل المختار، ويقراها ويحفظها • برمجة أبو نواف */
public class SwNotif extends NotificationListenerService {
    private final Handler h = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean ttsOk = false;
    private String lastSig = "";
    private long lastAt = 0;

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            if (sbn == null) return;
            final String pkg = sbn.getPackageName();
            if (pkg == null || pkg.equals(getPackageName()) || "android".equals(pkg)) return;
            Notification n = sbn.getNotification();
            if (n == null || n.extras == null) return;
            if ((n.flags & Notification.FLAG_ONGOING_EVENT) != 0) return;
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
            Bundle x = n.extras;
            CharSequence t = x.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence b = x.getCharSequence(Notification.EXTRA_TEXT);
            final String title = t == null ? "" : t.toString();
            final String text = cut(b == null ? "" : b.toString(), 200);
            if (title.isEmpty() && text.isEmpty()) return;

            long now = System.currentTimeMillis();
            String sig = pkg + "|" + title + "|" + text;
            if (sig.equals(lastSig) && now - lastAt < 4000) return;
            lastSig = sig;
            lastAt = now;

            JSONObject c = Sw.cfg(this);
            if (Sw.on(this, "mute") && Sw.has(c.optJSONArray("muteList"), pkg)) {
                try { cancelNotification(sbn.getKey()); } catch (Throwable ignored) {}
                return;
            }
            final String app = label(pkg);
            if (Sw.on(this, "history")) {
                JSONObject o = new JSONObject();
                o.put("a", app); o.put("p", pkg); o.put("t", title); o.put("x", text); o.put("w", sbn.getPostTime());
                Sw.addHistory(this, o);
            }
            if (c.optBoolean("nOn", true)) {
                h.post(() -> { if (SwService.me != null) SwService.me.showNotif(app, pkg, title, text); });
            }
            if (Sw.on(this, "read")) speak(title, text);
            if (Sw.on(this, "flash")) flash();
        } catch (Throwable ignored) {}
    }

    static String cut(String s, int n) { return s.length() > n ? s.substring(0, n) + "…" : s; }

    String label(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Throwable e) { return pkg; }
    }

    void speak(String title, String text) {
        try {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            if (am.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;
        } catch (Throwable ignored) {}
        final String s = "رسالة من " + title + ". " + text;
        if (tts == null) {
            tts = new TextToSpeech(getApplicationContext(), st -> {
                ttsOk = st == TextToSpeech.SUCCESS;
                if (ttsOk) {
                    try { tts.setLanguage(new Locale("ar")); } catch (Throwable ignored) {}
                    tts.speak(s, TextToSpeech.QUEUE_ADD, null, "sw");
                }
            });
        } else if (ttsOk) {
            tts.speak(s, TextToSpeech.QUEUE_ADD, null, "sw");
        }
    }

    void flash() {
        if (Build.VERSION.SDK_INT < 23) return;
        try {
            final CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            String id = null;
            for (String i : cm.getCameraIdList()) {
                Boolean fl = cm.getCameraCharacteristics(i).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (fl != null && fl) { id = i; break; }
            }
            if (id == null) return;
            final String cid = id;
            for (int k = 0; k < 6; k++) {
                final boolean on = k % 2 == 0;
                h.postDelayed(() -> { try { cm.setTorchMode(cid, on); } catch (Throwable ignored) {} }, k * 180L);
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public void onDestroy() {
        if (tts != null) { try { tts.shutdown(); } catch (Throwable ignored) {} tts = null; }
        super.onDestroy();
    }
}
