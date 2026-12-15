package sa.abunawaf.shell;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.List;

/**
 * يقرأ محتوى تطبيق الشطرنج عن طريق «إمكانية الوصول» (بدون تصوير الشاشة):
 * أسماء المربعات والقطع، أو قائمة النقلات، ويرسلها للوحة المساعد.
 */
public class ChessA11y extends AccessibilityService {
    static ChessA11y inst;
    static volatile boolean want = false;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean pending = false;
    private String lastSent = "";

    static boolean enabled(Context c) {
        if (inst != null) return true;
        try {
            String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return s != null && s.contains(new ComponentName(c, ChessA11y.class).flattenToShortString().replace(c.getPackageName() + "/", ""));
        } catch (Exception e) { return false; }
    }

    static void kick() { ChessA11y x = inst; if (x != null) { x.lastSent = ""; x.h.post(x::scan); x.loop(); } }

    @Override protected void onServiceConnected() { inst = this; if (want) kick(); }
    @Override public boolean onUnbind(android.content.Intent i) { inst = null; return super.onUnbind(i); }
    @Override public void onDestroy() { inst = null; super.onDestroy(); }
    @Override public void onInterrupt() {}

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (!want || pending) return;
        CharSequence p = e.getPackageName();
        if (p != null && p.toString().equals(getPackageName())) return;
        pending = true;
        h.postDelayed(this::scan, 300);
    }

    // بعض التطبيقات ما تبلّغ عن كل تغيير، فنقرأ كل ثانية ونص بعد
    private boolean looping = false;
    private void loop() {
        if (looping) return;
        looping = true;
        h.postDelayed(new Runnable() { public void run() {
            if (!want) { looping = false; return; }
            scan(); h.postDelayed(this, 1500);
        }}, 1500);
    }

    private AccessibilityNodeInfo pickRoot() {
        try {
            List<AccessibilityWindowInfo> ws = getWindows();
            for (AccessibilityWindowInfo w : ws) {
                if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
                AccessibilityNodeInfo r = w.getRoot();
                if (r == null) continue;
                CharSequence p = r.getPackageName();
                if (p != null && p.toString().equals(getPackageName())) continue;
                return r;
            }
        } catch (Exception ignored) {}
        AccessibilityNodeInfo r = getRootInActiveWindow();
        if (r != null && r.getPackageName() != null && r.getPackageName().toString().equals(getPackageName())) return null;
        return r;
    }

    private void scan() {
        pending = false;
        if (!want) return;
        AccessibilityNodeInfo root = pickRoot();
        if (root == null) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int sw = dm.widthPixels, sh = dm.heightPixels;
        StringBuilder items = new StringBuilder(), boards = new StringBuilder();
        ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
        q.add(root);
        int n = 0, ni = 0;
        Rect b = new Rect();
        while (!q.isEmpty() && n < 5000) {
            AccessibilityNodeInfo x = q.poll(); n++;
            if (x == null) continue;
            x.getBoundsInScreen(b);
            CharSequence t = x.getText(), d = x.getContentDescription();
            String id = x.getViewIdResourceName();
            String txt = (t != null ? t.toString() : "");
            if (d != null && !d.toString().equals(txt)) txt = txt.isEmpty() ? d.toString() : txt + " · " + d;
            if (txt.isEmpty() && id != null && id.matches(".*[a-hA-H][1-8].*")) txt = id.substring(id.indexOf('/') + 1);
            if (!txt.isEmpty() && ni < 1500) {
                if (txt.length() > 400) txt = txt.substring(0, 400);
                if (ni++ > 0) items.append(',');
                items.append('[').append(JSONObject.quote(txt)).append(',').append(b.left).append(',').append(b.top)
                        .append(',').append(b.width()).append(',').append(b.height()).append(']');
            }
            int w = b.width(), hh = b.height();
            if (w > sw * 0.6 && hh > 0 && Math.abs(w - hh) < w * 0.08) {
                if (boards.length() > 0) boards.append(',');
                boards.append('[').append(b.left).append(',').append(b.top).append(',').append(w).append(',').append(hh).append(']');
            }
            for (int i = 0; i < x.getChildCount(); i++) {
                try { q.add(x.getChild(i)); } catch (Exception ignored) {}
            }
        }
        String pkg = root.getPackageName() != null ? root.getPackageName().toString() : "";
        String json = "{pkg:" + JSONObject.quote(pkg) + ",sw:" + sw + ",sh:" + sh + ",items:[" + items + "],boards:[" + boards + "]}";
        if (json.equals(lastSent)) return; // ما تغيّر شي
        lastSent = json;
        Bubble.js("window.onTree&&onTree(" + json + ")");
    }
}
