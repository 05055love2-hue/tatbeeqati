package com.mushaghli.app;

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
        return c.getSharedPreferences("mushaghli", Context.MODE_PRIVATE);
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
                BluetoothDevice d = a.getRemoteDevice(addr);
                try { a.cancelDiscovery(); } catch (Exception ignored) { }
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
                if (s == null) { js("onObdConn(false," + q("ما قدرت أتصل بالقطعة. تأكد إن السيارة شغالة") + ")"); return; }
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
