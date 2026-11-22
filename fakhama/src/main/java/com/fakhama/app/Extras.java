package com.fakhama.app;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.media.audiofx.Visualizer;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** المميزات الجديدة: أوامر صوتية، نطق، تشغيل تلقائي، موجات الصوت، ملاحظات صوتية، قطعة الفحص — برمجة أبو نواف */
public class Extras {
    static final int VOICE = 1002;
    static final int PERM_MIC = 9;
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    private final Activity act;
    private final WebView web;
    private TextToSpeech tts;
    private boolean ttsReady;
    private MediaRecorder rec;
    private File recFile;
    private Visualizer vis;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private BluetoothSocket sock;
    private InputStream in;
    private OutputStream out;
    volatile boolean ytPlaying;
    volatile String ytInfo = "";
    // بلوتوث الجديد (BLE) — قطع مثل KONNWEI بلوتوث 5.0
    private android.bluetooth.BluetoothGatt gatt;
    private android.bluetooth.BluetoothGattCharacteristic wCh;
    private final StringBuffer bleBuf = new StringBuffer();
    private volatile boolean bleReady;
    private final java.util.LinkedHashMap<String, String> found = new java.util.LinkedHashMap<>();
    private Object scanCb;

    Extras(Activity a, WebView w) {
        act = a; web = w;
        try {
            tts = new TextToSpeech(a.getApplicationContext(), st -> {
                if (st == TextToSpeech.SUCCESS) {
                    try {
                        int r = tts.setLanguage(new Locale("ar", "SA"));
                        if (r < 0) tts.setLanguage(new Locale("ar"));
                    } catch (Exception ignored) { }
                    ttsReady = true;
                }
            });
        } catch (Throwable ignored) { }
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("fakhama", Context.MODE_PRIVATE);
    }

    static File notesDir(Context c) {
        File d = new File(c.getFilesDir(), "notes");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private void js(final String code) {
        act.runOnUiThread(() -> { try { web.evaluateJavascript(code, null); } catch (Exception ignored) { } });
    }

    static String q(String s) {
        return JSONObject.quote(s == null ? "" : s);
    }

    private boolean hasMic() {
        return Build.VERSION.SDK_INT < 23 || act.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void askMic() {
        if (Build.VERSION.SDK_INT >= 23) act.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, PERM_MIC);
    }

    /** نتيجة الأوامر الصوتية ترجع من نافذة قوقل */
    void onResult(int code, int res, Intent data) {
        if (code != VOICE) return;
        String t = null;
        if (res == Activity.RESULT_OK && data != null) {
            java.util.ArrayList<String> l = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (l != null && !l.isEmpty()) t = l.get(0);
        }
        js("window.onVoice&&onVoice(" + (t == null ? "null" : q(t)) + ")");
    }

    void destroy() {
        try { if (tts != null) tts.shutdown(); } catch (Exception ignored) { }
        try { if (rec != null) rec.release(); } catch (Exception ignored) { }
        try { if (vis != null) vis.release(); } catch (Exception ignored) { }
        closeSock();
    }

    private void closeSock() {
        try { if (sock != null) sock.close(); } catch (Exception ignored) { }
        sock = null; in = null; out = null;
        bleReady = false; wCh = null;
        try { if (gatt != null) { gatt.disconnect(); gatt.close(); } } catch (Exception ignored) { }
        gatt = null;
    }

    static final int PERM_BT = 10;
    private boolean btPerms() {
        if (Build.VERSION.SDK_INT < 31) return true;
        if (act.checkSelfPermission("android.permission.BLUETOOTH_SCAN") == PackageManager.PERMISSION_GRANTED
                && act.checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == PackageManager.PERMISSION_GRANTED) return true;
        act.requestPermissions(new String[]{"android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_CONNECT"}, PERM_BT);
        return false;
    }

    /* ---------- يدوّر على القطع القريبة (البلوتوث العادي والجديد) ---------- */
    @JavascriptInterface
    public boolean obdScan() {
        if (!btPerms()) return false;
        final BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
        if (a == null || !a.isEnabled()) { js("window.onObdScan&&onObdScan(null," + q("شغّل البلوتوث أول") + ")"); return true; }
        found.clear();
        try {
            final android.bluetooth.le.BluetoothLeScanner sc = a.getBluetoothLeScanner();
            if (sc == null) throw new Exception();
            final android.bluetooth.le.ScanCallback cb = new android.bluetooth.le.ScanCallback() {
                @Override
                public void onScanResult(int t, android.bluetooth.le.ScanResult r) {
                    try {
                        BluetoothDevice d = r.getDevice();
                        String n = d.getName();
                        if (n == null && r.getScanRecord() != null) n = r.getScanRecord().getDeviceName();
                        if (n != null && !n.trim().isEmpty()) found.put(d.getAddress(), n);
                    } catch (Exception ignored) { }
                }
            };
            scanCb = cb;
            sc.startScan(cb);
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                try { sc.stopScan(cb); } catch (Exception ignored) { }
                JSONArray arr = new JSONArray();
                for (java.util.Map.Entry<String, String> e : found.entrySet()) {
                    try { JSONObject o = new JSONObject(); o.put("a", e.getKey()); o.put("n", e.getValue()); o.put("ble", true); arr.put(o); } catch (Exception ignored) { }
                }
                js("window.onObdScan&&onObdScan(" + arr + ")");
            }, 8000);
        } catch (Exception e) {
            js("window.onObdScan&&onObdScan([])");
        }
        return true;
    }

    private static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");

    /** اتصال بالبلوتوث الجديد: نلقى خانة الكتابة وخانة الرد بأي قطعة */
    private void connectBle(final BluetoothDevice d) {
        bleBuf.setLength(0);
        final String name = String.valueOf(d.getName());
        android.bluetooth.BluetoothGattCallback cb = new android.bluetooth.BluetoothGattCallback() {
            boolean done;
            @Override
            public void onConnectionStateChange(android.bluetooth.BluetoothGatt g, int st, int ns) {
                if (ns == android.bluetooth.BluetoothProfile.STATE_CONNECTED) {
                    try { g.discoverServices(); } catch (Exception ignored) { }
                } else if (ns == android.bluetooth.BluetoothProfile.STATE_DISCONNECTED) {
                    bleReady = false;
                    if (!done) { done = true; js("onObdConn(false," + q("ما قدرت أتصل بالقطعة. تأكد إن السيارة شغالة") + ")"); }
                    try { g.close(); } catch (Exception ignored) { }
                    if (gatt == g) gatt = null;
                }
            }
            @Override
            public void onServicesDiscovered(android.bluetooth.BluetoothGatt g, int st) {
                android.bluetooth.BluetoothGattCharacteristic w = null, n = null;
                for (android.bluetooth.BluetoothGattService sv : g.getServices()) {
                    String u = sv.getUuid().toString();
                    if (u.startsWith("00001800") || u.startsWith("00001801") || u.startsWith("0000180a")) continue;
                    android.bluetooth.BluetoothGattCharacteristic sw = null, sn = null;
                    for (android.bluetooth.BluetoothGattCharacteristic c : sv.getCharacteristics()) {
                        int p = c.getProperties();
                        if (sw == null && (p & (android.bluetooth.BluetoothGattCharacteristic.PROPERTY_WRITE | android.bluetooth.BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0) sw = c;
                        if (sn == null && (p & (android.bluetooth.BluetoothGattCharacteristic.PROPERTY_NOTIFY | android.bluetooth.BluetoothGattCharacteristic.PROPERTY_INDICATE)) != 0) sn = c;
                    }
                    if (sw != null && sn != null) { w = sw; n = sn; if (u.startsWith("0000fff0") || u.startsWith("0000ffe0") || u.startsWith("e7810a71")) break; }
                }
                if (w == null || n == null) {
                    done = true;
                    js("onObdConn(false," + q("القطعة اتصلت بس ما عرفت أكلمها") + ")");
                    try { g.disconnect(); } catch (Exception ignored) { }
                    return;
                }
                wCh = w;
                try {
                    g.setCharacteristicNotification(n, true);
                    android.bluetooth.BluetoothGattDescriptor ds = n.getDescriptor(CCCD);
                    if (ds != null) {
                        boolean ind = (n.getProperties() & android.bluetooth.BluetoothGattCharacteristic.PROPERTY_NOTIFY) == 0;
                        ds.setValue(ind ? android.bluetooth.BluetoothGattDescriptor.ENABLE_INDICATION_VALUE : android.bluetooth.BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                        if (g.writeDescriptor(ds)) return; // نكمل في onDescriptorWrite
                    }
                } catch (Exception ignored) { }
                ready();
            }
            @Override
            public void onDescriptorWrite(android.bluetooth.BluetoothGatt g, android.bluetooth.BluetoothGattDescriptor ds, int st) { ready(); }
            void ready() {
                if (done) return;
                done = true; bleReady = true;
                js("onObdConn(true," + q(name) + ")");
            }
            @Override
            public void onCharacteristicChanged(android.bluetooth.BluetoothGatt g, android.bluetooth.BluetoothGattCharacteristic c) {
                byte[] v = c.getValue();
                if (v != null) bleBuf.append(new String(v, java.nio.charset.StandardCharsets.ISO_8859_1));
            }
            @Override
            public void onCharacteristicChanged(android.bluetooth.BluetoothGatt g, android.bluetooth.BluetoothGattCharacteristic c, byte[] v) {
                if (v != null) bleBuf.append(new String(v, java.nio.charset.StandardCharsets.ISO_8859_1));
            }
        };
        act.runOnUiThread(() -> {
            try {
                gatt = Build.VERSION.SDK_INT >= 23 ? d.connectGatt(act, false, cb, BluetoothDevice.TRANSPORT_LE) : d.connectGatt(act, false, cb);
            } catch (SecurityException e) {
                js("onObdConn(false," + q("التطبيق يحتاج إذن البلوتوث") + ")");
            } catch (Exception e) {
                js("onObdConn(false," + q("ما قدرت أتصل بالقطعة") + ")");
            }
        });
    }

    private String bleSend(String cmd) throws Exception {
        if (gatt == null || wCh == null || !bleReady) throw new Exception("off");
        bleBuf.setLength(0);
        byte[] b = (cmd + "\r").getBytes();
        boolean nr = (wCh.getProperties() & android.bluetooth.BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0;
        wCh.setWriteType(nr ? android.bluetooth.BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE : android.bluetooth.BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        for (int i = 0; i < b.length; i += 20) {
            wCh.setValue(Arrays.copyOfRange(b, i, Math.min(b.length, i + 20)));
            boolean ok = false;
            for (int t = 0; t < 10 && !ok; t++) { ok = gatt.writeCharacteristic(wCh); if (!ok) Thread.sleep(30); }
            Thread.sleep(25);
        }
        long end = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < end) {
            int k = bleBuf.indexOf(">");
            if (k >= 0) return bleBuf.substring(0, k);
            Thread.sleep(15);
        }
        return bleBuf.toString();
    }

    /* ===================== الجسر ===================== */
    @JavascriptInterface
    public boolean listen() {
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA");
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "قل أمرك… مثل: افتح يوتيوب");
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            if (i.resolveActivity(act.getPackageManager()) == null) return false;
            act.startActivityForResult(i, VOICE);
            return true;
        } catch (Exception e) { return false; }
    }

    @JavascriptInterface
    public void speak(String text) {
        try {
            if (tts == null || !ttsReady) return;
            if (Build.VERSION.SDK_INT >= 21) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "m");
            else tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
        } catch (Exception ignored) { }
    }

    @JavascriptInterface
    public void setPref(String k, String v) {
        prefs(act).edit().putString(k, v).apply();
    }

    @JavascriptInterface
    public String getPref(String k) {
        return prefs(act).getString(k, "");
    }

    /** إذن «الظهور فوق التطبيقات» يخلي التشغيل التلقائي يشتغل في كل الشاشات */
    @JavascriptInterface
    public boolean canOverlay() {
        return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(act);
    }

    @JavascriptInterface
    public void openOverlay() {
        act.runOnUiThread(() -> {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + act.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                act.startActivity(i);
            } catch (Exception e) {
                try {
                    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + act.getPackageName()));
                    act.startActivity(i);
                } catch (Exception ignored) { }
            }
        });
    }

    @JavascriptInterface
    public boolean ytPlaying() { return ytPlaying; }

    /** اسم الأغنية اللي تشتغل في يوتيوب */
    @JavascriptInterface
    public String ytInfo() { return ytInfo; }

    /* ---------- موجات الصوت ---------- */
    @JavascriptInterface
    public boolean waveStart() {
        if (vis != null) return true;
        if (!hasMic()) { askMic(); return false; }
        try {
            Visualizer v = new Visualizer(0);
            v.setEnabled(false);
            int[] r = Visualizer.getCaptureSizeRange();
            v.setCaptureSize(Math.min(256, r[1]));
            v.setEnabled(true);
            vis = v;
            return true;
        } catch (Throwable e) {
            vis = null;
            return false;
        }
    }

    @JavascriptInterface
    public void waveStop() {
        try { if (vis != null) { vis.setEnabled(false); vis.release(); } } catch (Throwable ignored) { }
        vis = null;
    }

    /** يرجع ٢٤ رقم من ٠ إلى ١٠٠ — قوة الصوت في كل نطاق */
    @JavascriptInterface
    public String wave() {
        if (vis == null) return "";
        try {
            byte[] f = new byte[vis.getCaptureSize()];
            if (vis.getFft(f) != Visualizer.SUCCESS) return "";
            int n = 24, half = f.length / 2;
            StringBuilder sb = new StringBuilder();
            boolean any = false;
            for (int i = 0; i < n; i++) {
                // نطاقات تكبر مع الترددات العالية
                int a = 1 + (int) Math.floor(Math.pow((double) i / n, 1.7) * (half - 2));
                int b = 1 + (int) Math.floor(Math.pow((double) (i + 1) / n, 1.7) * (half - 2));
                if (b <= a) b = a + 1;
                double m = 0;
                for (int k = a; k < b && 2 * k + 1 < f.length; k++) {
                    double re = f[2 * k], im = f[2 * k + 1];
                    m = Math.max(m, Math.hypot(re, im));
                }
                int v = (int) Math.min(100, Math.log10(1 + m) * 48);
                if (v > 2) any = true;
                if (i > 0) sb.append(',');
                sb.append(v);
            }
            return any ? sb.toString() : "0";
        } catch (Throwable e) { return ""; }
    }

    /* ---------- الملاحظات الصوتية ---------- */
    @JavascriptInterface
    public boolean recStart() {
        if (!hasMic()) { askMic(); return false; }
        try {
            if (rec != null) { try { rec.release(); } catch (Exception ignored) { } }
            String name = "note-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new java.util.Date()) + ".m4a";
            recFile = new File(notesDir(act), name);
            MediaRecorder r = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(act) : new MediaRecorder();
            r.setAudioSource(MediaRecorder.AudioSource.MIC);
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            r.setAudioSamplingRate(44100);
            r.setAudioEncodingBitRate(96000);
            r.setOutputFile(recFile.getAbsolutePath());
            r.prepare();
            r.start();
            rec = r;
            return true;
        } catch (Exception e) {
            rec = null;
            return false;
        }
    }

    @JavascriptInterface
    public String recStop() {
        if (rec == null) return "";
        try { rec.stop(); } catch (Exception e) { try { if (recFile != null) recFile.delete(); } catch (Exception ignored) { } recFile = null; }
        try { rec.release(); } catch (Exception ignored) { }
        rec = null;
        return recFile == null ? "" : recFile.getName();
    }

    @JavascriptInterface
    public String notes() {
        JSONArray a = new JSONArray();
        File[] fs = notesDir(act).listFiles();
        if (fs != null) {
            Arrays.sort(fs, (x, y) -> Long.compare(y.lastModified(), x.lastModified()));
            for (File f : fs) {
                try {
                    JSONObject o = new JSONObject();
                    o.put("n", f.getName());
                    o.put("t", f.lastModified());
                    o.put("s", f.length());
                    a.put(o);
                } catch (Exception ignored) { }
            }
        }
        return a.toString();
    }

    @JavascriptInterface
    public boolean delNote(String name) {
        if (name == null || name.contains("/") || name.contains("..")) return false;
        return new File(notesDir(act), name).delete();
    }

    /* ---------- قطعة الفحص OBD2 ---------- */
    @JavascriptInterface
    public String obdPaired() {
        JSONArray arr = new JSONArray();
        try {
            BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
            if (a == null) return "[]";
            for (BluetoothDevice d : a.getBondedDevices()) {
                JSONObject o = new JSONObject();
                o.put("n", d.getName());
                o.put("a", d.getAddress());
                arr.put(o);
            }
        } catch (Exception ignored) { }
        return arr.toString();
    }

    @JavascriptInterface
    public void obdConnect(final String addr) {
        io.execute(() -> {
            closeSock();
            try {
                BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
                if (a == null) { js("onObdConn(false," + q("الجهاز ما فيه بلوتوث") + ")"); return; }
                if (!a.isEnabled()) { js("onObdConn(false," + q("شغّل البلوتوث أول") + ")"); return; }
                boolean wantBle = addr.startsWith("ble:");
                BluetoothDevice d = a.getRemoteDevice(wantBle ? addr.substring(4) : addr);
                try { a.cancelDiscovery(); } catch (Exception ignored) { }
                int type = 0;
                try { type = d.getType(); } catch (Exception ignored) { }
                if (wantBle || type == BluetoothDevice.DEVICE_TYPE_LE) { connectBle(d); return; }
                BluetoothSocket s = null;
                for (int t = 0; t < 3 && s == null; t++) {
                    try {
                        BluetoothSocket c = t == 0 ? d.createRfcommSocketToServiceRecord(SPP)
                                : t == 1 ? d.createInsecureRfcommSocketToServiceRecord(SPP)
                                : (BluetoothSocket) d.getClass().getMethod("createRfcommSocket", int.class).invoke(d, 1);
                        c.connect();
                        s = c;
                    } catch (Exception ignored) { }
                }
                if (s == null) {
                    // يمكن القطعة بلوتوث جديد (BLE) — نجرّبه
                    if (type == BluetoothDevice.DEVICE_TYPE_DUAL || type == BluetoothDevice.DEVICE_TYPE_UNKNOWN) { connectBle(d); return; }
                    js("onObdConn(false," + q("ما قدرت أتصل بالقطعة. تأكد إن السيارة شغالة") + ")"); return;
                }
                sock = s; in = s.getInputStream(); out = s.getOutputStream();
                js("onObdConn(true," + q(String.valueOf(d.getName())) + ")");
            } catch (SecurityException e) {
                js("onObdConn(false," + q("التطبيق يحتاج إذن البلوتوث") + ")");
            } catch (Exception e) {
                js("onObdConn(false," + q("ما قدرت أتصل بالقطعة") + ")");
            }
        });
    }

    @JavascriptInterface
    public void obdSend(final int id, final String cmd) {
        io.execute(() -> {
            String res = "";
            try {
                if (gatt != null) { js("onObdResp(" + id + "," + q(bleSend(cmd)) + ")"); return; }
                if (out == null) throw new Exception("off");
                while (in.available() > 0) in.read();
                out.write((cmd + "\r").getBytes());
                out.flush();
                StringBuilder sb = new StringBuilder();
                long end = System.currentTimeMillis() + 5000;
                while (System.currentTimeMillis() < end) {
                    if (in.available() > 0) {
                        int c = in.read();
                        if (c == '>') break;
                        if (c >= 0) sb.append((char) c);
                    } else Thread.sleep(10);
                }
                res = sb.toString();
            } catch (Exception e) {
                res = "ERR";
            }
            js("onObdResp(" + id + "," + q(res) + ")");
        });
    }

    @JavascriptInterface
    public void obdOff() {
        io.execute(this::closeSock);
    }
}
