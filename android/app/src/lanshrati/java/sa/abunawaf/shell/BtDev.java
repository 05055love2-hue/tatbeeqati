package sa.abunawaf.shell;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * لانشراتي: أجهزة البلوتوث الحقيقية (window.BTD) • برمجة أبو نواف
 * يقرأ حالة بلوتوث أندرويد والأجهزة المقترنة والمتصلة. ما يعرض شي ما يرجّعه النظام.
 */
class BtDev {
    // ملفات الصوت والمكالمات: 1 سماعة/مكالمات، 2 صوت، 11 صوت جاي من الجوال، 16 مكالمات جاية من الجوال
    private static final int[] PROFILES = {1, 2, 11, 16};
    private final Activity a;
    private final WebView w;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Map<Integer, BluetoothProfile> px = new LinkedHashMap<>();
    private boolean asked, proxied;
    private BroadcastReceiver rx;
    private static BtDev cur;

    static void attach(Activity a, WebView w) {
        BtDev d = new BtDev(a, w);
        w.addJavascriptInterface(d, "BTD");
        cur = d;
        d.listen();
    }

    /** الواجهة انقفلت: نشيل المستقبِل ونقفل اتصالات البلوتوث، عشان ما تتكرر ولا تمسك الواجهة القديمة بالذاكرة */
    static void close(Activity a) {
        BtDev d = cur;
        if (d == null || d.a != a) return;
        cur = null;
        d.ui.removeCallbacksAndMessages(null);
        try { if (d.rx != null) a.unregisterReceiver(d.rx); } catch (Throwable ignored) {}
        BluetoothAdapter ad = d.ad();
        // ناخذ نسخة أول: إغلاق الاتصال يشيله من القائمة بنفس اللحظة
        Map<Integer, BluetoothProfile> all;
        synchronized (d.px) { all = new LinkedHashMap<>(d.px); d.px.clear(); }
        if (ad != null) for (Map.Entry<Integer, BluetoothProfile> e : all.entrySet()) try { ad.closeProfileProxy(e.getKey(), e.getValue()); } catch (Throwable ignored) {}
    }

    private BtDev(Activity a, WebView w) { this.a = a; this.w = w; }

    private BluetoothAdapter ad() {
        try {
            BluetoothManager m = (BluetoothManager) a.getSystemService(Context.BLUETOOTH_SERVICE);
            if (m != null && m.getAdapter() != null) return m.getAdapter();
        } catch (Throwable ignored) {}
        try { return BluetoothAdapter.getDefaultAdapter(); } catch (Throwable e) { return null; }
    }

    /** أندرويد 12 وفوق يحتاج إذن «الأجهزة القريبة» عشان نقرأ أسماء الأجهزة */
    private boolean perm() {
        if (Build.VERSION.SDK_INT < 31) return true;
        return a.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    private void proxies() {
        if (proxied || !perm()) return;
        BluetoothAdapter ad = ad();
        if (ad == null || !ad.isEnabled()) return;
        proxied = true;
        for (final int p : PROFILES) {
            try {
                ad.getProfileProxy(a, new BluetoothProfile.ServiceListener() {
                    @Override public void onServiceConnected(int profile, BluetoothProfile proxy) { synchronized (px) { px.put(profile, proxy); } push(); }
                    @Override public void onServiceDisconnected(int profile) { synchronized (px) { px.remove(profile); } }
                }, p);
            } catch (Throwable ignored) {}
        }
    }

    private void listen() {
        try {
            IntentFilter f = new IntentFilter();
            f.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
            f.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
            f.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
            f.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
            f.addAction(BluetoothDevice.ACTION_NAME_CHANGED);
            f.addAction("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED");
            f.addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED");
            f.addAction("android.bluetooth.a2dp-sink.profile.action.CONNECTION_STATE_CHANGED");
            f.addAction("android.bluetooth.headsetclient.profile.action.CONNECTION_STATE_CHANGED");
            BroadcastReceiver r = rx = new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    if (BluetoothAdapter.ACTION_STATE_CHANGED.equals(i.getAction())) {
                        int s = i.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1);
                        if (s == BluetoothAdapter.STATE_OFF) { synchronized (px) { px.clear(); } proxied = false; }
                        if (s == BluetoothAdapter.STATE_ON) proxies();
                    }
                    push();
                }
            };
            if (Build.VERSION.SDK_INT >= 33) a.registerReceiver(r, f, Context.RECEIVER_EXPORTED);
            else a.registerReceiver(r, f);
        } catch (Throwable ignored) {}
        proxies();
    }

    /** نخبر الواجهة إن الحالة تغيّرت، وهي تقرأها من state() */
    private void push() {
        ui.postDelayed(new Runnable() { public void run() {
            try { w.evaluateJavascript("window.__btd&&__btd()", null); } catch (Throwable ignored) {}
        } }, 300);
    }

    private static String kind(BluetoothDevice d) {
        try {
            BluetoothClass c = d.getBluetoothClass();
            if (c == null) return "o";
            int m = c.getMajorDeviceClass();
            if (m == BluetoothClass.Device.Major.PHONE) return "p";
            if (m == BluetoothClass.Device.Major.AUDIO_VIDEO) return "a";
            if (m == BluetoothClass.Device.Major.COMPUTER) return "c";
        } catch (Throwable ignored) {}
        return "o";
    }

    @JavascriptInterface
    public String state() {
        JSONObject o = new JSONObject();
        try {
            BluetoothAdapter ad = ad();
            boolean okP = perm();
            o.put("sup", ad != null);
            o.put("perm", okP);
            o.put("api", Build.VERSION.SDK_INT);
            if (ad == null) return o.toString();
            boolean on = false;
            try { on = ad.isEnabled(); } catch (Throwable ignored) {}
            o.put("on", on);
            if (!on || !okP) return o.toString();
            proxies();
            try { o.put("name", ad.getName()); } catch (Throwable ignored) {}
            Map<String, JSONObject> m = new LinkedHashMap<>();
            // المتصل الحين (من ملفات الصوت والمكالمات)
            synchronized (px) {
                for (Map.Entry<Integer, BluetoothProfile> en : px.entrySet()) {
                    try {
                        for (BluetoothDevice d : en.getValue().getConnectedDevices()) {
                            JSONObject j = m.get(d.getAddress());
                            if (j == null) { j = dev(d); m.put(d.getAddress(), j); }
                            j.put("c", true);
                            JSONArray pr = j.optJSONArray("pr");
                            if (pr == null) { pr = new JSONArray(); j.put("pr", pr); }
                            int k = en.getKey();
                            pr.put(k == 1 || k == 16 ? "call" : "audio");
                        }
                    } catch (Throwable ignored) {}
                }
            }
            // المقترن (اللي اتصل قبل)
            try {
                Set<BluetoothDevice> b = ad.getBondedDevices();
                if (b != null) for (BluetoothDevice d : b) {
                    JSONObject j = m.get(d.getAddress());
                    if (j == null) { j = dev(d); m.put(d.getAddress(), j); }
                    j.put("b", true);
                }
            } catch (Throwable ignored) {}
            JSONArray arr = new JSONArray();
            for (JSONObject j : m.values()) { if (!j.has("c")) j.put("c", false); arr.put(j); }
            o.put("dev", arr);
        } catch (Throwable ignored) {}
        return o.toString();
    }

    private JSONObject dev(BluetoothDevice d) throws Exception {
        JSONObject j = new JSONObject();
        String n = null;
        try { n = d.getName(); } catch (Throwable ignored) {}
        j.put("n", n == null || n.trim().isEmpty() ? "جهاز بدون اسم" : n);
        j.put("a", d.getAddress());
        j.put("k", kind(d));
        return j;
    }

    /** يطلب إذن «الأجهزة القريبة» (أندرويد 12 وفوق) */
    @JavascriptInterface
    public void ask() {
        if (Build.VERSION.SDK_INT < 31 || perm()) return;
        ui.post(new Runnable() { public void run() {
            try { a.requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN}, 4472); } catch (Throwable ignored) {}
            asked = true;
        } });
    }

    @JavascriptInterface public boolean asked() { return asked; }

    /** صفحة التطبيق في الإعدادات (إذا المستخدم رفض الإذن قبل) */
    @JavascriptInterface
    public void appInfo() {
        ui.post(new Runnable() { public void run() {
            try { a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", a.getPackageName(), null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
            catch (Throwable e) { settings(); }
        } });
    }

    /** يطلب من النظام يشغّل البلوتوث (النظام يسأل المستخدم بنفسه) */
    @JavascriptInterface
    public void enable() {
        ui.post(new Runnable() { public void run() {
            try { a.startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)); }
            catch (Throwable e) { settings(); }
        } });
    }

    @JavascriptInterface
    public void settings() {
        ui.post(new Runnable() { public void run() {
            try { a.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
            catch (Throwable e) { try { a.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable ignored) {} }
        } });
    }

    /**
     * يحاول يوصل أو يفصل جهاز مقترن. أندرويد ما يعطي التطبيقات هالشي رسمياً،
     * فإذا رفض النظام نرجّع false والواجهة تفتح إعدادات البلوتوث بدالها.
     */
    @JavascriptInterface
    public boolean link(String addr, boolean connect) {
        if (!perm() || addr == null) return false;
        try {
            BluetoothAdapter ad = ad();
            if (ad == null || !ad.isEnabled()) return false;
            BluetoothDevice d = ad.getRemoteDevice(addr);
            boolean any = false;
            synchronized (px) {
                for (BluetoothProfile p : px.values()) {
                    try {
                        Method mt = p.getClass().getMethod(connect ? "connect" : "disconnect", BluetoothDevice.class);
                        Object r = mt.invoke(p, d);
                        if (Boolean.TRUE.equals(r)) any = true;
                    } catch (Throwable ignored) {}
                }
            }
            if (any) push();
            return any;
        } catch (Throwable e) {
            return false;
        }
    }
}
