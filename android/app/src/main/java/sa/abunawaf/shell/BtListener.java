package sa.abunawaf.shell;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * لانشراتي: يسمح لنا نقرأ اسم الأغنية من مشغّل البلوتوث ونتحكم فيه (بعد ما المستخدم يفعّل الإذن).
 * بعض شاشات السيارة ما تعطي اسم الأغنية إلا في إشعار برنامج البلوتوث، فنحفظ آخر عنوان ونص بس
 * لكل برنامج في الذاكرة (ما ينحفظ شي ولا يطلع من الجهاز) • برمجة أبو نواف
 */
public class BtListener extends NotificationListenerService {
    /** pkg -> {title, text, time} */
    static final Map<String, String[]> LAST = new LinkedHashMap<>();
    /** pkg -> صورة إشعار المشغّل (صورة المقطع في يوتيوب) — في الذاكرة بس */
    static final Map<String, android.graphics.Bitmap> ICON = new LinkedHashMap<>();

    static android.graphics.Bitmap icon(String pkg) { synchronized (ICON) { return ICON.get(pkg); } }

    @Override
    public void onListenerConnected() {
        try { for (StatusBarNotification n : getActiveNotifications()) keep(n); } catch (Exception ignored) {}
    }

    @Override
    public void onNotificationPosted(StatusBarNotification n) { keep(n); }

    @Override
    public void onNotificationRemoved(StatusBarNotification n) {
        synchronized (LAST) { LAST.remove(n.getPackageName()); }
        synchronized (ICON) { ICON.remove(n.getPackageName()); }
    }

    /** صورة المقطع من إشعار المشغّل (يوتيوب يحطها صورة كبيرة في الإشعار) */
    private void keepIcon(StatusBarNotification n, Bundle e) {
        if (!e.containsKey(Notification.EXTRA_MEDIA_SESSION)) return;
        android.graphics.Bitmap b = null;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                android.graphics.drawable.Icon ic = n.getNotification().getLargeIcon();
                if (ic != null) {
                    android.graphics.drawable.Drawable d = ic.loadDrawable(this);
                    if (d instanceof android.graphics.drawable.BitmapDrawable) b = ((android.graphics.drawable.BitmapDrawable) d).getBitmap();
                }
            }
        } catch (Exception ignored) {}
        try {
            if (b == null) { Object o = e.get(Notification.EXTRA_LARGE_ICON); if (o instanceof android.graphics.Bitmap) b = (android.graphics.Bitmap) o; }
            if (b == null) { Object o = e.get(Notification.EXTRA_PICTURE); if (o instanceof android.graphics.Bitmap) b = (android.graphics.Bitmap) o; }
        } catch (Exception ignored) {}
        synchronized (ICON) {
            ICON.remove(n.getPackageName());
            if (b != null) ICON.put(n.getPackageName(), b);
            while (ICON.size() > 6) ICON.remove(ICON.keySet().iterator().next());
        }
    }

    private void keep(StatusBarNotification n) {
        try {
            if (getPackageName().equals(n.getPackageName())) return;
            Bundle e = n.getNotification().extras;
            if (e == null) return;
            keepIcon(n, e);
            CharSequence t = e.getCharSequence(Notification.EXTRA_TITLE), x = e.getCharSequence(Notification.EXTRA_TEXT);
            if (t == null && x == null) return;
            synchronized (LAST) {
                LAST.remove(n.getPackageName());
                LAST.put(n.getPackageName(), new String[]{t == null ? "" : t.toString(), x == null ? "" : x.toString(), String.valueOf(System.currentTimeMillis())});
                while (LAST.size() > 20) LAST.remove(LAST.keySet().iterator().next());
            }
        } catch (Exception ignored) {}
    }
}
