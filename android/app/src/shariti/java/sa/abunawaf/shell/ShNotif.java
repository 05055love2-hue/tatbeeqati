package sa.abunawaf.shell;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;

/** شريطي: يقرأ الإشعارات عشان تطلع داخل الشريط الجديد • برمجة أبو نواف */
public class ShNotif extends NotificationListenerService {
    static ShNotif me;
    private static final Map<String, String> icons = new HashMap<>();
    private static final Map<String, String> labels = new HashMap<>();

    @Override
    public void onListenerConnected() {
        me = this;
        changed();
    }

    @Override
    public void onListenerDisconnected() {
        if (me == this) me = null;
    }

    @Override
    public void onDestroy() {
        if (me == this) me = null;
        super.onDestroy();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) { changed(); }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) { changed(); }

    /** نخبر الشريط إذا كان مفتوح عشان يحدّث القائمة */
    private void changed() {
        final ShService s = ShService.me;
        if (s != null) s.h.post(s::refresh);
    }

    private StatusBarNotification find(String key) {
        try {
            for (StatusBarNotification n : getActiveNotifications()) if (n.getKey().equals(key)) return n;
        } catch (Throwable ignored) {}
        return null;
    }

    /** قائمة الإشعارات الحالية كـ JSON، الأحدث أول */
    String list() {
        JSONArray a = new JSONArray();
        try {
            StatusBarNotification[] all = getActiveNotifications();
            if (all == null) return "[]";
            java.util.Arrays.sort(all, (x, y) -> Long.compare(y.getPostTime(), x.getPostTime()));
            for (StatusBarNotification sbn : all) {
                String pkg = sbn.getPackageName();
                if (pkg == null || pkg.equals(getPackageName())) continue;
                Notification n = sbn.getNotification();
                if (n == null || n.extras == null) continue;
                if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
                Bundle x = n.extras;
                CharSequence t = x.getCharSequence(Notification.EXTRA_TITLE);
                CharSequence b = x.getCharSequence(Notification.EXTRA_TEXT);
                String title = t == null ? "" : t.toString();
                String text = b == null ? "" : b.toString();
                if (title.isEmpty() && text.isEmpty()) continue;
                if (text.length() > 160) text = text.substring(0, 160) + "…";
                JSONObject o = new JSONObject();
                o.put("k", sbn.getKey());
                o.put("p", pkg);
                o.put("a", label(pkg));
                o.put("i", icon(pkg));
                o.put("t", title);
                o.put("x", text);
                o.put("w", sbn.getPostTime());
                o.put("c", sbn.isClearable());
                a.put(o);
                if (a.length() >= 40) break;
            }
        } catch (Throwable ignored) {}
        return a.toString();
    }

    /** يفتح الإشعار (مثل لو ضغطته في الشريط القديم) */
    boolean open(String key) {
        StatusBarNotification sbn = find(key);
        if (sbn == null) return false;
        try {
            PendingIntent pi = sbn.getNotification().contentIntent;
            if (pi != null) pi.send();
            else {
                android.content.Intent i = getPackageManager().getLaunchIntentForPackage(sbn.getPackageName());
                if (i != null) { i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); }
            }
            if ((sbn.getNotification().flags & Notification.FLAG_AUTO_CANCEL) != 0) cancelNotification(key);
            return true;
        } catch (Throwable e) { return false; }
    }

    void dismiss(String key) {
        try { cancelNotification(key); } catch (Throwable ignored) {}
    }

    void clearAll() {
        try { cancelAllNotifications(); } catch (Throwable ignored) {}
    }

    String label(String pkg) {
        String l = labels.get(pkg);
        if (l != null) return l;
        try {
            PackageManager pm = getPackageManager();
            l = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Throwable e) { l = pkg; }
        labels.put(pkg, l);
        return l;
    }

    String icon(String pkg) {
        String s = icons.get(pkg);
        if (s != null) return s;
        s = "";
        try {
            Drawable d = getPackageManager().getApplicationIcon(pkg);
            Bitmap bm;
            if (d instanceof BitmapDrawable && ((BitmapDrawable) d).getBitmap() != null) {
                bm = Bitmap.createScaledBitmap(((BitmapDrawable) d).getBitmap(), 72, 72, true);
            } else {
                bm = Bitmap.createBitmap(72, 72, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bm);
                d.setBounds(0, 0, 72, 72);
                d.draw(c);
            }
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            bm.compress(Bitmap.CompressFormat.PNG, 100, o);
            s = "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
        } catch (Throwable ignored) {}
        icons.put(pkg, s);
        return s;
    }
}
