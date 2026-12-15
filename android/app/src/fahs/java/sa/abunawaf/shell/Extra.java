package sa.abunawaf.shell;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.BluetoothSocket;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * جسر فحص سيارتي: يتكلم مع قطعة OBD (ELM327 مثل KONNWEI MAXOBD) والصفحة تستخدمه من window.Obd.
 * يدعم البلوتوث العادي (SPP) والبلوتوث منخفض الطاقة (BLE) اللي تستخدمه أغلب القطع الجديدة.
 * الأحداث ترجع للصفحة عن طريق obdEvent({...}).
 */
@SuppressLint("MissingPermission")
public class Extra {
    static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    public static void attach(final Activity a, final WebView w) {
        w.addJavascriptInterface(new Js(a, w), "Obd");
    }

    static class Js {
        final Activity a;
        final WebView w;
        // البلوتوث العادي
        volatile BluetoothSocket sock;
        volatile InputStream in;
        volatile OutputStream out;
        // BLE
        volatile BluetoothGatt gatt;
        volatile BluetoothGattCharacteristic wch;
        volatile CountDownLatch wLatch;
        // الردود اللي توصل من القطعة (من أي نوع اتصال)
        final StringBuilder rx = new StringBuilder();
        volatile boolean polling;
        volatile int session;
        volatile String state = "off";
        final Object io = new Object();
        final Set<String> unsupported = new HashSet<>();
        Thread poller;
        ScanCallback scanCb;
        final Handler ui = new Handler(Looper.getMainLooper());

        Js(Activity a, WebView w) { this.a = a; this.w = w; }

        void emit(final JSONObject o) {
            // نرسل القراءات للانشراتي كمان، عشان تطلع في مربع فحص سيارتي في واجهة السيارة
            try {
                String t = o.optString("type");
                if ("live".equals(t) || "codes".equals(t) || "state".equals(t)) {
                    Intent b = new Intent("sa.abunawaf.OBD").setPackage("sa.abunawaf.lanshrati").putExtra("j", o.toString());
                    a.sendBroadcast(b);
                }
            } catch (Exception ignored) {}
            final String js = "window.obdEvent&&obdEvent(" + o + ")";
            a.runOnUiThread(new Runnable() { public void run() { try { w.evaluateJavascript(js, null); } catch (Exception ignored) {} } });
        }

        void status(String s, String msg) {
            state = s;
            try { emit(new JSONObject().put("type", "state").put("state", s).put("msg", msg == null ? "" : msg)); } catch (Exception ignored) {}
        }

        void log(String m) {
            try { emit(new JSONObject().put("type", "log").put("msg", m)); } catch (Exception ignored) {}
        }

        boolean perm(String p) { return a.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

        boolean hasPerm() {
            if (Build.VERSION.SDK_INT < 31) return true;
            return perm(Manifest.permission.BLUETOOTH_CONNECT);
        }

        boolean canScan() {
            if (Build.VERSION.SDK_INT >= 31) return perm(Manifest.permission.BLUETOOTH_SCAN) && perm(Manifest.permission.BLUETOOTH_CONNECT);
            return perm(Manifest.permission.ACCESS_FINE_LOCATION);
        }

        @JavascriptInterface
        public String state() { return state; }

        @JavascriptInterface
        public boolean hasPermission() { return hasPerm() && canScan(); }

        @JavascriptInterface
        public void askPermission() {
            final String[] p = Build.VERSION.SDK_INT >= 31
                    ? new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.ACCESS_FINE_LOCATION}
                    : new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
            a.runOnUiThread(new Runnable() { public void run() { a.requestPermissions(p, 7301); } });
        }

        @JavascriptInterface
        public boolean btOn() {
            BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
            return ad != null && ad.isEnabled();
        }

        @JavascriptInterface
        public void openBtSettings() {
            try { a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)); } catch (Exception ignored) {}
        }

        static String kind(BluetoothDevice d) {
            try {
                int t = d.getType();
                return t == BluetoothDevice.DEVICE_TYPE_LE ? "ble" : t == BluetoothDevice.DEVICE_TYPE_DUAL ? "dual" : t == BluetoothDevice.DEVICE_TYPE_CLASSIC ? "classic" : "?";
            } catch (Exception e) { return "?"; }
        }

        /** القطع المقترنة بالجوال: [{n:الاسم, a:العنوان, k:النوع}] */
        @JavascriptInterface
        public String devices() {
            JSONArray r = new JSONArray();
            try {
                if (!hasPerm()) return r.toString();
                BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
                if (ad == null) return r.toString();
                for (BluetoothDevice d : ad.getBondedDevices()) {
                    String n = d.getName() == null ? d.getAddress() : d.getName();
                    r.put(new JSONObject().put("n", n).put("a", d.getAddress()).put("k", kind(d)));
                }
            } catch (Exception ignored) {}
            return r.toString();
        }

        /** يدوّر على القطع القريبة (BLE) لمدة 12 ثانية، وكل قطعة يلقاها ترجع حدث found */
        @JavascriptInterface
        public void scan() {
            a.runOnUiThread(new Runnable() { public void run() {
                try {
                    BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
                    if (ad == null || !ad.isEnabled()) { log("البلوتوث طافي"); return; }
                    final BluetoothLeScanner sc = ad.getBluetoothLeScanner();
                    if (sc == null) { log("الجوال ما يدعم البحث"); return; }
                    stopScan();
                    final Set<String> seen = new HashSet<>();
                    scanCb = new ScanCallback() {
                        @Override public void onScanResult(int t, ScanResult r) {
                            try {
                                BluetoothDevice d = r.getDevice();
                                String n = d.getName();
                                if (n == null && r.getScanRecord() != null) n = r.getScanRecord().getDeviceName();
                                if (n == null || !seen.add(d.getAddress())) return;
                                emit(new JSONObject().put("type", "found").put("n", n).put("a", d.getAddress()).put("k", "ble").put("rssi", r.getRssi()));
                            } catch (Exception ignored) {}
                        }
                        @Override public void onScanFailed(int code) { log("فشل البحث (" + code + ")"); emitScan(false); }
                    };
                    ScanSettings st = new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build();
                    sc.startScan(null, st, scanCb);
                    // القطع اللي بالبلوتوث العادي (مثل ELM327 الزرقاء) ما تطلع في البحث الحديث، فندوّر عليها كمان
                    if (classicCb == null) {
                        classicCb = new BroadcastReceiver() {
                            @Override public void onReceive(Context ctx, Intent it) {
                                try {
                                    BluetoothDevice d = it.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                                    if (d == null) return;
                                    String n = d.getName();
                                    if (n == null) n = it.getStringExtra(BluetoothDevice.EXTRA_NAME);
                                    if (n == null || !seen.add(d.getAddress())) return;
                                    emit(new JSONObject().put("type", "found").put("n", n).put("a", d.getAddress()).put("k", kind(d))
                                            .put("rssi", it.getShortExtra(BluetoothDevice.EXTRA_RSSI, (short) 0)));
                                } catch (Exception ignored) {}
                            }
                        };
                        regRx(classicCb, new IntentFilter(BluetoothDevice.ACTION_FOUND));
                    }
                    try { ad.startDiscovery(); } catch (Exception ignored) {}
                    emitScan(true);
                    log("أدوّر على القطع القريبة…");
                    ui.postDelayed(new Runnable() { public void run() { stopScan(); } }, 12000);
                } catch (Exception e) { log("ما قدرت أدوّر: " + e.getMessage()); emitScan(false); }
            }});
        }

        void emitScan(boolean on) {
            try { emit(new JSONObject().put("type", "scan").put("on", on)); } catch (Exception ignored) {}
        }

        BroadcastReceiver classicCb;

        void regRx(BroadcastReceiver r, IntentFilter f) {
            if (Build.VERSION.SDK_INT >= 33) a.registerReceiver(r, f, Context.RECEIVER_EXPORTED);
            else a.registerReceiver(r, f);
        }

        void unregRx(BroadcastReceiver r) { try { a.unregisterReceiver(r); } catch (Exception ignored) {} }

        /** يقرن القطعة بالجوال إذا ما كانت مقترنة، ويكتب الرمز المعتاد للقطع (1234 ثم 0000) لحاله */
        void pairIfNeeded(final BluetoothDevice d) {
            try {
                if (d.getBondState() == BluetoothDevice.BOND_BONDED) return;
                log("القطعة مو مقترنة بالجوال، أقترن فيها…");
                final CountDownLatch done = new CountDownLatch(1);
                final String[] pins = {"1234", "0000"};
                final int[] tries = {0};
                BroadcastReceiver r = new BroadcastReceiver() {
                    @Override public void onReceive(Context ctx, Intent it) {
                        try {
                            BluetoothDevice x = it.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                            if (x == null || !x.getAddress().equals(d.getAddress())) return;
                            if (BluetoothDevice.ACTION_PAIRING_REQUEST.equals(it.getAction())) {
                                String p = pins[Math.min(tries[0]++, pins.length - 1)];
                                try { x.setPin(p.getBytes("US-ASCII")); } catch (Exception ignored) {}
                            } else {
                                int st = it.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, -1);
                                if (st == BluetoothDevice.BOND_BONDED || st == BluetoothDevice.BOND_NONE) done.countDown();
                            }
                        } catch (Exception ignored) {}
                    }
                };
                IntentFilter f = new IntentFilter(BluetoothDevice.ACTION_PAIRING_REQUEST);
                f.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
                f.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY - 1);
                regRx(r, f);
                try {
                    if (d.createBond()) done.await(25, TimeUnit.SECONDS);
                } finally { unregRx(r); }
                log(d.getBondState() == BluetoothDevice.BOND_BONDED ? "اقترنت بالقطعة ✓" : "ما تم الاقتران، إذا طلب منك الجوال رمز اكتب 1234");
            } catch (Exception e) { log("ما قدرت أقترن: " + e.getMessage()); }
        }

        @JavascriptInterface
        public void stopScan() {
            try {
                if (classicCb != null) {
                    unregRx(classicCb); classicCb = null;
                    BluetoothAdapter ad0 = BluetoothAdapter.getDefaultAdapter();
                    if (ad0 != null) ad0.cancelDiscovery();
                    emitScan(false);
                }
            } catch (Exception ignored) {}
            try {
                if (scanCb != null) {
                    BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
                    if (ad != null && ad.getBluetoothLeScanner() != null) ad.getBluetoothLeScanner().stopScan(scanCb);
                    scanCb = null;
                    emitScan(false);
                }
            } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void connect(final String addr) {
            disconnect();
            stopScan();
            final int my = ++session;
            status("connecting", "أتصل بالقطعة…");
            new Thread(new Runnable() { public void run() {
                try {
                    BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
                    if (ad == null) throw new Exception("الجوال ما فيه بلوتوث");
                    ad.cancelDiscovery();
                    BluetoothDevice d = ad.getRemoteDevice(addr);
                    String k = kind(d);
                    log("القطعة: " + (d.getName() == null ? addr : d.getName()) + " · النوع: " + ("ble".equals(k) ? "بلوتوث حديث" : "classic".equals(k) ? "بلوتوث عادي" : "dual".equals(k) ? "عادي وحديث" : "غير معروف"));
                    // نجرّب كل طريقة اتصال، ونتأكد إن القطعة ترد فعلًا قبل ما نعتمدها
                    String[] order = "ble".equals(k) ? new String[]{"ble"} : "classic".equals(k) ? new String[]{"classic"} : new String[]{"classic", "ble"};
                    boolean ok = false;
                    for (String mode : order) {
                        if (ok || session != my) break;
                        String nm = "ble".equals(mode) ? "البلوتوث الحديث" : "البلوتوث العادي";
                        try {
                            status("connecting", "أجرّب " + nm + "…");
                            curDev = d; curMode = mode;
                            if ("ble".equals(mode)) connectBle(d); else connectClassic(d);
                            status("init", "اتصلت، أتأكد إن القطعة ترد…");
                            // قطع MAXOBD تطفي نفسها إذا انرسل لها أمر إعادة التشغيل (ATZ): ترد مرة وبعدها تسكت.
                            // عشان كذا ما نرسله أبدًا، ونرجّع الإعدادات الأصلية بأمر ATD اللي ما يطفيها
                            boolean alive = handshake();
                            if (!alive && session == my) {
                                log("القطعة سكتت، أفصل وأرجع أتصل فيها…");
                                closeQuiet();
                                synchronized (rx) { rx.setLength(0); }
                                try { Thread.sleep(3000); } catch (Exception ignored) {}
                                if ("ble".equals(mode)) connectBle(d); else connectClassic(d);
                                alive = handshake();
                            }
                            if (!alive) throw new Exception("القطعة ردّت مرة وحدة وبعدها سكتت");
                            ok = true;
                            log("القطعة ترد عن طريق " + nm + " ✓");
                        } catch (Exception e) {
                            log(nm + " ما نفع: " + e.getMessage());
                            closeQuiet();
                            synchronized (rx) { rx.setLength(0); }
                            try { Thread.sleep(600); } catch (Exception ignored) {}
                        }
                    }
                    if (session != my) return;
                    if (!ok) throw new Exception("ما قبلت القطعة الاتصال. سكّر تطبيق MAXOBD نهائيًا (القطعة تقبل جهاز واحد بس) وجرّب مرة ثانية");
                    status("init", "أجهّز القطعة وأكلّم كمبيوتر السيارة…");
                    for (String c : new String[]{"ATE0", "ATL0", "ATS0", "ATH0", "ATAT1", "ATST96"}) {
                        if (session != my) return;
                        log(c + " ← " + oneLine(setup(c)));
                    }
                    // نجرّب البحث التلقائي، وإذا ما نفع نجرّب كل لغات السيارات وحدة وحدة
                    String[][] protos = {
                            {"0", "بحث تلقائي", "15000"}, {"6", "CAN 11bit 500k", "5000"}, {"8", "CAN 11bit 250k", "5000"},
                            {"7", "CAN 29bit 500k", "5000"}, {"9", "CAN 29bit 250k", "5000"}, {"3", "ISO 9141", "9000"},
                            {"5", "KWP سريع", "9000"}, {"4", "KWP بطيء", "9000"}, {"1", "J1850 PWM", "5000"}, {"2", "J1850 VPW", "5000"}};
                    boolean car = false;
                    int silent = 0;
                    for (String[] p : protos) {
                        if (session != my) return;
                        status("init", "أكلّم كمبيوتر السيارة (" + p[1] + ")…");
                        String sp = cmdRetry("ATSP" + p[0], 2500);
                        log("ATSP" + p[0] + " ← " + oneLine(sp));
                        if (sp.trim().isEmpty() && cmd("ATI", 2000).trim().isEmpty()) {
                            if (++silent >= 3) throw new Exception("القطعة سكتت وما عادت ترد. افصل القطعة من السيارة ورجّعها، وتأكد إن تطبيق MAXOBD مسكّر، وجرّب مرة ثانية");
                            reopen();
                            cmdRetry("ATSP" + p[0], 2500);
                        }
                        String r = cmd("0100", Long.parseLong(p[2]));
                        log("رد كمبيوتر السيارة (" + p[1] + "): " + oneLine(r));
                        if (r.replace(" ", "").contains("4100")) {
                            car = true;
                            log("السيارة ردّت ✓ (" + p[1] + ")");
                            break;
                        }
                        if (r.trim().isEmpty()) {
                            // القطعة سكتت: نصحّيها ونتأكد إنها لسا حيّة
                            String w = cmdRetry("ATI", 2500);
                            log("أتأكد إن القطعة حيّة: " + oneLine(w));
                            if (w.trim().isEmpty()) {
                                if (++silent >= 3) throw new Exception("القطعة سكتت وما عادت ترد. افصل القطعة من السيارة ورجّعها، وتأكد إن تطبيق MAXOBD مسكّر، وجرّب مرة ثانية");
                                reopen();
                            }
                        }
                    }
                    if (!car) throw new Exception("القطعة شغّالة بس السيارة ما ردّت. شغّل السيارة (أو حط السويتش على ON) وجرّب مرة ثانية");
                    a.getSharedPreferences("obd", 0).edit().putString("last", addr).apply();
                    status("on", "متصل");
                    readCodes();
                    startPolling();
                } catch (Exception e) {
                    if (session != my) return;
                    closeQuiet();
                    status("off", e.getMessage() == null ? "ما قدرت أتصل بالقطعة" : e.getMessage());
                }
            }}).start();
        }

        /** يتأكد إن القطعة ترد. ما نرسل ATZ ولا ATD: الاثنين يطفّون قطع MAXOBD (ترد OK وبعدها تسكت) */
        boolean handshake() throws Exception {
            cmd("", 800); // ينظّف أي بقايا في القطعة
            String i = cmdRetry("ATI", 3000);
            log("رد القطعة على السؤال عن نوعها: " + oneLine(i));
            return !i.trim().isEmpty();
        }

        volatile BluetoothDevice curDev;
        volatile String curMode;
        // أوامر سكتت القطعة بعدها: ما نرسلها مرة ثانية
        final Set<String> skip = new HashSet<>();

        /** يفصل ويرجع يتصل بنفس القطعة */
        void reopen() throws Exception {
            log("القطعة سكتت، أفصل وأرجع أتصل فيها…");
            closeQuiet();
            synchronized (rx) { rx.setLength(0); }
            try { Thread.sleep(3000); } catch (Exception ignored) {}
            if ("ble".equals(curMode)) connectBle(curDev); else connectClassic(curDev);
            cmd("", 800);
            if (cmdRetry("ATI", 3000).trim().isEmpty())
                throw new Exception("القطعة سكتت وما عادت ترد. افصل القطعة من السيارة ورجّعها، وتأكد إن تطبيق MAXOBD مسكّر، وجرّب مرة ثانية");
            log("رجعت القطعة ترد ✓");
        }

        /** أمر تجهيز: إذا القطعة سكتت بعده نرجع نتصل ونتخطاه بدل ما يوقف كل شي */
        String setup(String c) throws Exception {
            if (skip.contains(c)) return "(تخطيته)";
            String r = cmdRetry(c, 2500);
            if (!r.trim().isEmpty()) return r;
            if (!cmd("ATI", 2000).trim().isEmpty()) return r; // القطعة حيّة بس ما تعرف هذا الأمر
            skip.add(c);
            reopen();
            return "(القطعة سكتت بعده، رجعت اتصلت وتخطيته)";
        }

        static String oneLine(String s) {
            s = s.replace("\r", " ").replace("\n", " ").replace("NO DATA", "ما فيه بيانات").replace("UNABLE TO CONNECT", "ما قدرت توصل للسيارة").replace("CAN ERROR", "خطأ في خط السيارة").replace("BUS INIT: ...ERROR", "خطأ في خط السيارة").trim();
            return s.isEmpty() ? "(ما فيه رد)" : (s.length() > 60 ? s.substring(0, 60) + "…" : s);
        }

        void connectClassic(BluetoothDevice d) throws Exception {
            log("أجرّب البلوتوث العادي…");
            BluetoothSocket s = null;
            // بعض الجوالات (مثل شاومي) ترفض تقترن بالقطع الزرقاء، فنتصل فيها أول بدون اقتران
            if (d.getBondState() != BluetoothDevice.BOND_BONDED) {
                log("أتصل بالقطعة بدون اقتران…");
                try {
                    s = d.createInsecureRfcommSocketToServiceRecord(SPP);
                    s.connect();
                } catch (Exception e0) {
                    try { if (s != null) s.close(); } catch (Exception ignored) {}
                    s = null;
                    try {
                        s = (BluetoothSocket) d.getClass().getMethod("createInsecureRfcommSocket", int.class).invoke(d, 1);
                        s.connect();
                    } catch (Exception e00) {
                        try { if (s != null) s.close(); } catch (Exception ignored) {}
                        s = null;
                        log("ما نفع بدون اقتران، أجرّب الاقتران…");
                        pairIfNeeded(d);
                    }
                }
            }
            if (s == null) try {
                s = d.createRfcommSocketToServiceRecord(SPP);
                s.connect();
            } catch (Exception e1) {
                try {
                    s = d.createInsecureRfcommSocketToServiceRecord(SPP);
                    s.connect();
                } catch (Exception e2) {
                    s = (BluetoothSocket) d.getClass().getMethod("createRfcommSocket", int.class).invoke(d, 1);
                    s.connect();
                }
            }
            sock = s; in = s.getInputStream(); out = s.getOutputStream();
            final InputStream is = in;
            Thread rd = new Thread(new Runnable() { public void run() {
                byte[] buf = new byte[256];
                try {
                    while (true) {
                        int n = is.read(buf);
                        if (n < 0) break;
                        synchronized (rx) { rx.append(new String(buf, 0, n, "ISO-8859-1")); rx.notifyAll(); }
                    }
                } catch (Exception ignored) {}
                if (in == is) { boolean was = polling; polling = false; closeQuiet(); if (was) status("off", "انقطع الاتصال بالقطعة"); }
            }});
            rd.setDaemon(true);
            rd.start();
            log("اتصلت بالبلوتوث العادي");
        }

        void connectBle(BluetoothDevice d) throws Exception {
            log("أجرّب البلوتوث الحديث…");
            final CountDownLatch conn = new CountDownLatch(1), disc = new CountDownLatch(1), desc = new CountDownLatch(1);
            final boolean[] connected = {false};
            BluetoothGattCallback cb = new BluetoothGattCallback() {
                @Override public void onConnectionStateChange(BluetoothGatt g, int st, int ns) {
                    if (ns == BluetoothProfile.STATE_CONNECTED) { connected[0] = true; conn.countDown(); }
                    else if (ns == BluetoothProfile.STATE_DISCONNECTED) {
                        conn.countDown(); disc.countDown(); desc.countDown();
                        if (gatt == g && polling) { polling = false; closeQuiet(); status("off", "انقطع الاتصال بالقطعة"); }
                    }
                }
                @Override public void onServicesDiscovered(BluetoothGatt g, int st) { disc.countDown(); }
                @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor de, int st) { desc.countDown(); }
                @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int st) {
                    CountDownLatch l = wLatch; if (l != null) l.countDown();
                }
                @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) {
                    byte[] v = c.getValue();
                    if (v == null) return;
                    try { synchronized (rx) { rx.append(new String(v, "ISO-8859-1")); rx.notifyAll(); } } catch (Exception ignored) {}
                }
            };
            BluetoothGatt g = d.connectGatt(a, false, cb, BluetoothDevice.TRANSPORT_LE);
            gatt = g;
            if (!conn.await(15, TimeUnit.SECONDS) || !connected[0]) throw new Exception("القطعة ما ردّت على البلوتوث الحديث");
            try { g.requestMtu(185); Thread.sleep(400); } catch (Exception ignored) {}
            if (!g.discoverServices() || !disc.await(10, TimeUnit.SECONDS)) throw new Exception("ما قدرت أقرا خدمات القطعة");
            // نختار خدمة فيها خاصية نكتب فيها وخاصية تبلّغنا بالرد
            BluetoothGattCharacteristic wc = null, nc = null;
            String[] pref = {"fff0", "ffe0", "18f0", "e7810a71", "ffb0", "fee7", "49535343"};
            for (int pass = 0; pass < 2 && (wc == null || nc == null); pass++) {
                for (BluetoothGattService sv : g.getServices()) {
                    String su = sv.getUuid().toString().toLowerCase();
                    if (su.startsWith("00001800") || su.startsWith("00001801") || su.startsWith("0000180a") || su.startsWith("0000180f")) continue;
                    boolean preferred = false;
                    for (String p : pref) if (su.startsWith(p) || su.startsWith("0000" + p)) preferred = true;
                    if (pass == 0 && !preferred) continue;
                    BluetoothGattCharacteristic w0 = null, n0 = null;
                    for (BluetoothGattCharacteristic c : sv.getCharacteristics()) {
                        int p = c.getProperties();
                        if (n0 == null && (p & (BluetoothGattCharacteristic.PROPERTY_NOTIFY | BluetoothGattCharacteristic.PROPERTY_INDICATE)) != 0) n0 = c;
                        if (w0 == null && (p & (BluetoothGattCharacteristic.PROPERTY_WRITE | BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0) w0 = c;
                    }
                    if (w0 != null && n0 != null) { wc = w0; nc = n0; log("لقيت قناة الفحص في القطعة"); break; }
                }
            }
            if (wc == null || nc == null) {
                StringBuilder sb = new StringBuilder();
                for (BluetoothGattService sv : g.getServices()) sb.append(sv.getUuid().toString(), 0, 8).append(' ');
                throw new Exception("ما لقيت قناة الفحص في القطعة (" + sb.toString().trim() + ")");
            }
            g.setCharacteristicNotification(nc, true);
            BluetoothGattDescriptor de = nc.getDescriptor(CCCD);
            if (de != null) {
                boolean ind = (nc.getProperties() & BluetoothGattCharacteristic.PROPERTY_NOTIFY) == 0;
                de.setValue(ind ? BluetoothGattDescriptor.ENABLE_INDICATION_VALUE : BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                g.writeDescriptor(de);
                desc.await(5, TimeUnit.SECONDS);
            }
            wch = wc;
            log("اتصلت بالبلوتوث الحديث");
        }

        @JavascriptInterface
        public String lastDevice() { return a.getSharedPreferences("obd", 0).getString("last", ""); }

        @JavascriptInterface
        public void disconnect() {
            session++;
            polling = false;
            closeQuiet();
            if (!"off".equals(state)) status("off", "انفصلت القطعة");
        }

        void closeQuiet() {
            try { if (sock != null) sock.close(); } catch (Exception ignored) {}
            sock = null; in = null; out = null;
            try { if (gatt != null) { gatt.disconnect(); gatt.close(); } } catch (Exception ignored) {}
            gatt = null; wch = null;
        }

        void send(byte[] b) throws Exception {
            if (out != null) { out.write(b); out.flush(); return; }
            BluetoothGatt g = gatt; BluetoothGattCharacteristic c = wch;
            if (g == null || c == null) throw new Exception("القطعة مو متصلة");
            boolean noResp = (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_WRITE) == 0;
            c.setWriteType(noResp ? BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE : BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            for (int i = 0; i < b.length; i += 20) {
                byte[] part = java.util.Arrays.copyOfRange(b, i, Math.min(b.length, i + 20));
                c.setValue(part);
                CountDownLatch l = new CountDownLatch(1);
                wLatch = l;
                boolean ok = false;
                for (int t = 0; t < 5 && !ok; t++) { ok = g.writeCharacteristic(c); if (!ok) Thread.sleep(60); }
                if (!ok) throw new Exception("ما قدرت أرسل للقطعة");
                l.await(noResp ? 100 : 1500, TimeUnit.MILLISECONDS);
            }
        }

        /** يرسل أمر للقطعة ويرجع الرد لين تطلع علامة > */
        String cmd(String c, long timeout) throws Exception {
            synchronized (io) {
                if (out == null && wch == null) throw new Exception("القطعة مو متصلة");
                // بعض القطع الرخيصة تحتاج لحظة بين أمر وأمر وإلا تضيّع الأمر الثاني
                try { Thread.sleep(80); } catch (Exception ignored) {}
                synchronized (rx) { rx.setLength(0); }
                send((c + "\r").getBytes("US-ASCII"));
                long end = System.currentTimeMillis() + timeout;
                String res = "";
                synchronized (rx) {
                    while (true) {
                        int i = rx.indexOf(">");
                        if (i >= 0) { res = rx.substring(0, i); rx.delete(0, i + 1); break; }
                        long left = end - System.currentTimeMillis();
                        if (left <= 0) { res = rx.toString(); rx.setLength(0); break; }
                        rx.wait(Math.min(left, 200));
                    }
                }
                if (out == null && wch == null) throw new Exception("انقطع الاتصال");
                res = res.replace("SEARCHING...", "").replace("\u0000", "").trim();
                // إذا القطعة لسا تكرر الأمر قبل الرد نشيله عشان ما يخرّب قراءة الأعطال
                if (!c.isEmpty() && res.startsWith(c)) res = res.substring(c.length()).trim();
                return res;
            }
        }

        /** يرسل الأمر، وإذا القطعة ما ردّت يصحّيها بسطر فاضي ويعيده مرة ثانية */
        String cmdRetry(String c, long timeout) throws Exception {
            String r = cmd(c, timeout);
            if (!r.trim().isEmpty()) return r;
            cmd("", 1200);
            try { Thread.sleep(300); } catch (Exception ignored) {}
            return cmd(c, timeout);
        }

        /** يرجع بايتات الرد بعد 41 PID، أو null إذا ما فيه بيانات */
        int[] pid(String p) throws Exception {
            if (unsupported.contains(p)) return null;
            String r = cmd("01" + p, 2500).replace(" ", "").replace("\r", "\n");
            String want = "41" + p;
            for (String ln : r.split("\n")) {
                ln = ln.trim();
                if (ln.matches("^[0-9A-F]:.*")) ln = ln.substring(2);
                int i = ln.indexOf(want);
                if (i < 0) continue;
                String h = ln.substring(i + 4);
                int[] b = new int[h.length() / 2];
                for (int k = 0; k < b.length; k++) b[k] = Integer.parseInt(h.substring(k * 2, k * 2 + 2), 16);
                return b;
            }
            if (r.contains("NODATA") || r.contains("?")) unsupported.add(p);
            return null;
        }

        void startPolling() {
            polling = true;
            poller = new Thread(new Runnable() { public void run() {
                int fails = 0;
                while (polling) {
                    try {
                        JSONObject o = new JSONObject().put("type", "live");
                        int[] b;
                        if ((b = pid("0C")) != null && b.length >= 2) o.put("rpm", ((b[0] << 8) + b[1]) / 4.0);
                        if ((b = pid("0D")) != null && b.length >= 1) o.put("speed", b[0]);
                        if ((b = pid("05")) != null && b.length >= 1) o.put("temp", b[0] - 40);
                        if ((b = pid("42")) != null && b.length >= 2) o.put("volt", ((b[0] << 8) + b[1]) / 1000.0);
                        else {
                            String v = cmd("ATRV", 1500).replaceAll("[^0-9.]", "");
                            try { if (!v.isEmpty()) o.put("volt", Double.parseDouble(v)); } catch (Exception ignored) {}
                        }
                        if ((b = pid("04")) != null && b.length >= 1) o.put("load", b[0] * 100 / 255.0);
                        if ((b = pid("10")) != null && b.length >= 2) o.put("maf", ((b[0] << 8) + b[1]) / 100.0);
                        if ((b = pid("0F")) != null && b.length >= 1) o.put("iat", b[0] - 40);
                        if ((b = pid("11")) != null && b.length >= 1) o.put("throttle", b[0] * 100 / 255.0);
                        if ((b = pid("2F")) != null && b.length >= 1) o.put("fuel", b[0] * 100 / 255.0);
                        if ((b = pid("14")) != null && b.length >= 1) o.put("o2", b[0] / 200.0);
                        if ((b = pid("31")) != null && b.length >= 2) o.put("distClear", (b[0] << 8) + b[1]);
                        if ((b = pid("1F")) != null && b.length >= 2) o.put("runSec", (b[0] << 8) + b[1]);
                        emit(o);
                        fails = 0;
                        Thread.sleep(300);
                    } catch (Exception e) {
                        if (!polling) break;
                        if (++fails >= 3) { polling = false; closeQuiet(); status("off", "انقطع الاتصال بالقطعة"); break; }
                        try { Thread.sleep(800); } catch (Exception ignored) {}
                    }
                }
            }});
            poller.start();
        }

        /** يقرا الأعطال المسجلة (03) ويرسلها للصفحة */
        @JavascriptInterface
        public void readCodes() {
            new Thread(new Runnable() { public void run() {
                try {
                    String r = cmd("03", 6000).replace(" ", "");
                    JSONArray codes = new JSONArray();
                    StringBuilder all = new StringBuilder();
                    boolean can = false;
                    for (String ln : r.replace("\r", "\n").split("\n")) {
                        ln = ln.trim();
                        if (ln.isEmpty() || ln.matches("^[0-9A-F]{3}$")) continue; // طول الرسالة في CAN
                        if (ln.matches("^[0-9A-F]:.*")) { ln = ln.substring(2); can = true; }
                        int i = ln.indexOf("43");
                        if (i == 0) { ln = ln.substring(2); if (ln.length() % 4 == 2) { can = true; ln = ln.substring(2); } }
                        all.append(ln.replaceAll("[^0-9A-F]", ""));
                    }
                    String h = all.toString();
                    Set<String> seen = new HashSet<>();
                    for (int k = 0; k + 4 <= h.length(); k += 4) {
                        String q = h.substring(k, k + 4);
                        if (q.equals("0000")) continue;
                        int first = Integer.parseInt(q.substring(0, 1), 16);
                        String code = "PCBU".charAt(first >> 2) + Integer.toString(first & 3) + q.substring(1);
                        if (seen.add(code)) codes.put(code);
                    }
                    emit(new JSONObject().put("type", "codes").put("codes", codes).put("can", can));
                } catch (Exception e) {
                    try { emit(new JSONObject().put("type", "error").put("msg", "ما قدرت أقرا الأعطال")); } catch (Exception ignored) {}
                }
            }}).start();
        }

        /** يمسح الأعطال (04) */
        @JavascriptInterface
        public void clearCodes() {
            new Thread(new Runnable() { public void run() {
                try {
                    String r = cmd("04", 6000).replace(" ", "");
                    boolean ok = r.contains("44");
                    emit(new JSONObject().put("type", "cleared").put("ok", ok));
                    if (ok) readCodes();
                } catch (Exception e) {
                    try { emit(new JSONObject().put("type", "cleared").put("ok", false)); } catch (Exception ignored) {}
                }
            }}).start();
        }

        /** رقم الهيكل (0902) */
        @JavascriptInterface
        public void readVin() {
            new Thread(new Runnable() { public void run() {
                try {
                    String r = cmd("0902", 6000).replace(" ", "");
                    StringBuilder hex = new StringBuilder();
                    for (String ln : r.replace("\r", "\n").split("\n")) {
                        ln = ln.trim();
                        if (ln.matches("^[0-9A-F]:.*")) ln = ln.substring(2);
                        if (ln.startsWith("4902")) ln = ln.substring(6);
                        hex.append(ln.replaceAll("[^0-9A-F]", ""));
                    }
                    StringBuilder v = new StringBuilder();
                    String hs = hex.toString();
                    for (int k = 0; k + 2 <= hs.length(); k += 2) {
                        int c = Integer.parseInt(hs.substring(k, k + 2), 16);
                        if ((c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z')) v.append((char) c);
                    }
                    String vin = v.length() > 17 ? v.substring(v.length() - 17) : v.toString();
                    if (vin.length() == 17) emit(new JSONObject().put("type", "vin").put("vin", vin));
                } catch (Exception ignored) {}
            }}).start();
        }
    }
}
