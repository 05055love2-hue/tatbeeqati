package sa.abunawaf.shell;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Process;
import android.provider.Settings;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** لانشراتي: التطبيقات المفتوحة بالخلفية (window.RUN) • برمجة أبو نواف */
public class Extra {
    /**
     * الضغطة المطوّلة في الواجهة وفي يوتيوب الداخلي: نمنع قائمة النظام وتحديد النص وسحب الصور،
     * لأنها تمسك اللمس والشاشة ما تستجيب بعدها. خانات الكتابة تبقى عادية (لصق ونسخ).
     */
    private static void calm(final View v) {
        if (!(v instanceof WebView)) return;
        final WebView p = (WebView) v;
        p.setHapticFeedbackEnabled(false);
        p.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View x) {
                try { return p.getHitTestResult().getType() != WebView.HitTestResult.EDIT_TEXT_TYPE; } catch (Throwable e) { return true; }
            }
        });
    }
    private static final String NODRAG = "if(!window.__lnNd){window.__lnNd=1;addEventListener('dragstart',function(e){e.preventDefault()},true)}";
    private static void guard(final WebView w) {
        calm(w);
        if (!(w.getParent() instanceof ViewGroup)) return;
        ((ViewGroup) w.getParent()).setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
            @Override public void onChildViewAdded(View parent, View c) {
                if (!(c instanceof WebView)) return;
                calm(c);
                c.setOnTouchListener(new View.OnTouchListener() {
                    @Override public boolean onTouch(View x, MotionEvent e) {
                        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) try { ((WebView) x).evaluateJavascript(NODRAG, null); } catch (Throwable ignored) {}
                        return false;
                    }
                });
            }
            @Override public void onChildViewRemoved(View parent, View c) {}
        });
    }

    public static void attach(Activity a, final WebView w) {
        try { guard(w); } catch (Throwable ignored) {}
        w.addJavascriptInterface(new Js(a), "RUN");
        // حزم الأيقونات وتغيير أيقونة أي تطبيق
        try { Icons.attach(a, w); } catch (Throwable ignored) {}
        try { Gps.attach(a, w); } catch (Throwable ignored) {}
        try { Voice.attach(a, w); } catch (Throwable ignored) {}
        // أجهزة البلوتوث الحقيقية (المقترنة والمتصلة) للوحة البلوتوث
        try { BtDev.attach(a, w); } catch (Throwable ignored) {}
        // بوصلة حقيقية من حساس الشاشة (بدل العداد إذا طلبها السايق)
        try { Compass.attach(a, w); } catch (Throwable ignored) {}
        // التحديث التلقائي: كل ربع ساعة، وبدون ضغطة إذا الأندرويد يسمح
        try { Upd.attach(a, w); } catch (Throwable ignored) {}
        // قراءات «فحص سيارتي» توصل هنا وتطلع في مربع الواجهة
        try {
            android.content.BroadcastReceiver r = new android.content.BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    // أي تطبيق بالجهاز يقدر يرسل هذي الرسالة، فنقبلها بس إذا كانت بيانات JSON
                    // ونعيد كتابتها بأنفسنا، عشان ما ينحقن فيها كود يشتغل داخل الواجهة
                    String raw = i.getStringExtra("j");
                    if (raw == null) return;
                    final String j;
                    try { j = new JSONObject(raw).toString(); } catch (Throwable e) { return; }
                    w.post(new Runnable() { public void run() {
                        try { w.evaluateJavascript("window.onObd&&onObd(" + j + ")", null); } catch (Exception ignored) {}
                    } });
                }
            };
            android.content.IntentFilter f = new android.content.IntentFilter("sa.abunawaf.OBD");
            if (Build.VERSION.SDK_INT >= 33) a.registerReceiver(r, f, Context.RECEIVER_EXPORTED);
            else a.registerReceiver(r, f);
            // لما تنقفل الشاشة (أو تنفتح من جديد) نشيل المستقبِل، عشان ما يتكرر ولا يمسك الواجهة القديمة بالذاكرة
            a.getApplication().registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityDestroyed(Activity x) {
                    if (x != a) return;
                    try { a.unregisterReceiver(r); } catch (Throwable ignored) {}
                    a.getApplication().unregisterActivityLifecycleCallbacks(this);
                    BtDev.close(a); Voice.close(a);
                    // يوتيوب والخريطة فوق الواجهة: بدون هذا يبقى الصوت شغّال والذاكرة محجوزة بعد ما تنقفل الواجهة
                    try {
                        // فحص حالة يوتيوب كل ثانية كان يستمر للأبد ويمسك الواجهة القديمة كلها بالذاكرة
                        java.lang.reflect.Field cf = MainActivity.class.getDeclaredField("compat");
                        cf.setAccessible(true);
                        final Compat cp = (Compat) cf.get(a);
                        if (cp != null) { cp.ui.removeCallbacksAndMessages(null); cp.yt.w = null; cp.map.w = null; }
                    } catch (Throwable ignored) {}
                    try { kill(a.findViewById(android.R.id.content)); } catch (Throwable ignored) {}
                }
                @Override public void onActivityCreated(Activity x, android.os.Bundle b) {}
                @Override public void onActivityStarted(Activity x) {}
                @Override public void onActivityResumed(Activity x) {}
                @Override public void onActivityPaused(Activity x) {}
                @Override public void onActivityStopped(Activity x) {}
                @Override public void onActivitySaveInstanceState(Activity x, android.os.Bundle b) {}
            });
        } catch (Throwable ignored) {}
    }

    private static void kill(android.view.View v) {
        if (v instanceof WebView) {
            android.view.ViewParent p = v.getParent();
            if (p instanceof android.view.ViewGroup) ((android.view.ViewGroup) p).removeView(v);
            ((WebView) v).destroy();
        } else if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) kill(g.getChildAt(i));
        }
    }

    static class Js {
        final Activity a;
        Js(Activity a) { this.a = a; }

        /** سطوع الشاشة داخل لانشراتي (من الإعدادات أو السحب على يسار الشاشة): -1 يعني سطوع الجهاز */
        @JavascriptInterface
        public void bright(final float v) {
            a.runOnUiThread(new Runnable() { public void run() {
                try {
                    android.view.WindowManager.LayoutParams lp = a.getWindow().getAttributes();
                    lp.screenBrightness = v < 0 ? -1f : Math.max(0.02f, Math.min(1f, v));
                    a.getWindow().setAttributes(lp);
                } catch (Throwable ignored) {}
            } });
        }

        /** «حدّث الحين»: يتحقق وينزّل ويركّب */
        @JavascriptInterface
        public void updNow() { Upd.check(true); }

        /** الواجهة تقول السيارة واقفة: طلّع شاشة «تثبيت» */
        @JavascriptInterface
        public void updGo() { Upd.go(); }

        /** خلّ الشاشة منوّرة دايم وهي على لانشراتي */
        @JavascriptInterface
        public void keepOn(final boolean on) {
            a.runOnUiThread(new Runnable() { public void run() {
                try {
                    if (on) a.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                    else a.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                } catch (Throwable ignored) {}
            } });
        }

        @JavascriptInterface
        public boolean hasAccess() {
            try {
                AppOpsManager ao = (AppOpsManager) a.getSystemService(Context.APP_OPS_SERVICE);
                int m = ao.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), a.getPackageName());
                if (m == AppOpsManager.MODE_DEFAULT && Build.VERSION.SDK_INT >= 23)
                    return a.checkCallingOrSelfPermission("android.permission.PACKAGE_USAGE_STATS") == PackageManager.PERMISSION_GRANTED;
                return m == AppOpsManager.MODE_ALLOWED;
            } catch (Throwable e) { return false; }
        }

        /** يفتح صفحة «الوصول لبيانات الاستخدام» عشان يسمح للانشراتي */
        @JavascriptInterface
        public boolean openAccess() {
            String[] acts = {Settings.ACTION_USAGE_ACCESS_SETTINGS};
            for (String s : acts) {
                try {
                    Intent i = new Intent(s);
                    if (Build.VERSION.SDK_INT >= 29) i.setData(Uri.parse("package:" + a.getPackageName()));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    a.startActivity(i);
                    return true;
                } catch (Throwable ignored) {}
                try {
                    Intent i = new Intent(s).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    a.startActivity(i);
                    return true;
                } catch (Throwable ignored) {}
            }
            try {
                Intent i = new Intent("android.intent.action.MAIN").setComponent(new ComponentName("com.android.settings", "com.android.settings.Settings$UsageAccessSettingsActivity"));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return true;
            } catch (Throwable ignored) {}
            return false;
        }

        /** شاشة «التطبيقات الأخيرة» حقت النظام (لو الشاشة تسمح) */
        @JavascriptInterface
        public boolean systemRecents() {
            String[][] c = {
                {"com.android.systemui", "com.android.systemui.recents.RecentsActivity"},
                {"com.android.systemui", "com.android.systemui.recent.RecentsActivity"},
                {"com.android.launcher3", "com.android.quickstep.RecentsActivity"},
            };
            for (String[] x : c) {
                try {
                    Intent i = new Intent().setComponent(new ComponentName(x[0], x[1]));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    a.startActivity(i);
                    return true;
                } catch (Throwable ignored) {}
            }
            return false;
        }

        /** التطبيقات اللي اشتغلت آخر ساعات، الأحدث أول */
        @JavascriptInterface
        public String list() {
            JSONArray out = new JSONArray();
            try {
                UsageStatsManager um = (UsageStatsManager) a.getSystemService(Context.USAGE_STATS_SERVICE);
                long now = System.currentTimeMillis(), from = now - 8L * 3600 * 1000;
                Map<String, Long> last = new HashMap<>();
                Map<String, Boolean> fg = new HashMap<>();
                UsageEvents ev = um.queryEvents(from, now);
                UsageEvents.Event e = new UsageEvents.Event();
                while (ev.hasNextEvent()) {
                    ev.getNextEvent(e);
                    int t = e.getEventType();
                    String p = e.getPackageName();
                    if (t == UsageEvents.Event.MOVE_TO_FOREGROUND) { last.put(p, e.getTimeStamp()); fg.put(p, true); }
                    else if (t == UsageEvents.Event.MOVE_TO_BACKGROUND) { last.put(p, e.getTimeStamp()); fg.put(p, false); }
                }
                if (last.isEmpty()) {
                    for (android.app.usage.UsageStats s : um.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, from, now))
                        if (s.getLastTimeUsed() > from) last.put(s.getPackageName(), s.getLastTimeUsed());
                }
                PackageManager pm = a.getPackageManager();
                Set<String> homes = new HashSet<>();
                try {
                    for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0))
                        homes.add(r.activityInfo.packageName);
                } catch (Throwable ignored) {}
                List<Map.Entry<String, Long>> l = new ArrayList<>(last.entrySet());
                java.util.Collections.sort(l, (x, y) -> Long.compare(y.getValue(), x.getValue()));
                for (Map.Entry<String, Long> en : l) {
                    String p = en.getKey();
                    if (p.equals(a.getPackageName()) || homes.contains(p) || p.equals("com.android.systemui")) continue;
                    Intent li = pm.getLaunchIntentForPackage(p);
                    if (li == null) li = pm.getLeanbackLaunchIntentForPackage(p);
                    if (li == null) continue;
                    try {
                        JSONObject o = new JSONObject();
                        o.put("pkg", p);
                        o.put("n", pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString());
                        o.put("t", en.getValue());
                        String ci = Icons.img(p);
                        o.put("img", ci != null && !ci.isEmpty() ? ci : icon(pm.getApplicationIcon(p)));
                        out.put(o);
                    } catch (Throwable ignored) {}
                    if (out.length() >= 24) break;
                }
            } catch (Throwable ignored) {}
            return out.toString();
        }


        /** آخر مكان يعرفه الجهاز (GPS أو الشبكة) بدون انتظار: "lat,lng" أو فاضي */
        @JavascriptInterface
        public String lastLoc() {
            try {
                android.location.LocationManager lm = (android.location.LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
                android.location.Location best = null;
                for (String p : lm.getProviders(false)) {
                    try {
                        android.location.Location l = lm.getLastKnownLocation(p);
                        if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                    } catch (Throwable ignored) {}
                }
                if (best != null) return best.getLatitude() + "," + best.getLongitude() + "," + best.getTime();
            } catch (Throwable ignored) {}
            return "";
        }

        /** هل لانشراتي هو الواجهة الأساسية؟ */
        @JavascriptInterface
        public boolean isDefaultHome() {
            try {
                ResolveInfo r = a.getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY);
                return r != null && r.activityInfo != null && a.getPackageName().equals(r.activityInfo.packageName);
            } catch (Throwable e) { return false; }
        }

        /** يفتح اختيار الواجهة الأساسية */
        @JavascriptInterface
        public boolean makeDefaultHome() {
            try {
                if (Build.VERSION.SDK_INT >= 29) {
                    android.app.role.RoleManager rm = a.getSystemService(android.app.role.RoleManager.class);
                    if (rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME)) {
                        a.startActivityForResult(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME), 7311);
                        return true;
                    }
                }
            } catch (Throwable ignored) {}
            try { a.startActivity(new Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return true; } catch (Throwable ignored) {}
            try {
                Intent h = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
                a.startActivity(h.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return true;
            } catch (Throwable ignored) {}
            return false;
        }

        /** يقفل التطبيق اللي بالخلفية (يوقف عملياته عشان يخف الجهاز) */
        @JavascriptInterface
        public boolean close(String pkg) {
            try {
                ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
                am.killBackgroundProcesses(pkg);
                return true;
            } catch (Throwable e) { return false; }
        }

        String icon(Drawable dr) {
            try {
                int sz = 96;
                Bitmap bm = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(bm);
                dr.setBounds(0, 0, sz, sz);
                dr.draw(c);
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                bm.compress(Bitmap.CompressFormat.PNG, 90, o);
                return "data:image/png;base64," + Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
            } catch (Throwable e) { return ""; }
        }
    }
}
