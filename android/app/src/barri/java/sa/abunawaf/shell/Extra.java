package sa.abunawaf.shell;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentLinkedQueue;

/** جسر برّي (window.BR): تسجيل وتشغيل الصوت لغرفة الرحلة، وتنبيهات المطر والاستغاثة بالخلفية • برمجة أبو نواف */
public class Extra {
    public static void attach(Activity a, WebView w) {
        w.addJavascriptInterface(new Js(a), "BR");
        if (Build.VERSION.SDK_INT >= 23 && ContextCompat.checkSelfPermission(a, "android.permission.ACCESS_FINE_LOCATION") != PackageManager.PERMISSION_GRANTED)
            ActivityCompat.requestPermissions(a, new String[]{"android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"}, 78);
        Br.schedule(a.getApplicationContext());
    }

    static class Js {
        final Activity a;
        MediaRecorder rec; File recFile; MediaPlayer player;
        // الصوت المباشر: نسجل قطع قصيرة ورا بعض وتنرسل وهو يتكلم
        final Handler h = new Handler(Looper.getMainLooper());
        final ConcurrentLinkedQueue<String> chunks = new ConcurrentLinkedQueue<>();
        volatile boolean live = false; int segN = 0;
        final Runnable rotate = new Runnable() {
            @Override public void run() {
                if (!live) return;
                synchronized (Js.this) { finishSeg(); beginSeg(); }
                h.postDelayed(this, 1300);
            }
        };
        // تشغيل القطع الجاية ورا بعض بدون تقطيع
        final ArrayDeque<String> playQ = new ArrayDeque<>(); volatile boolean busy = false; int playN = 0;
        Js(Activity a) {
            this.a = a;
        }

        boolean beginSeg() {
            try {
                recFile = new File(a.getCacheDir(), "br_seg" + (segN++ % 6) + ".m4a");
                rec = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(a) : new MediaRecorder();
                rec.setAudioSource(MediaRecorder.AudioSource.MIC);
                rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                rec.setAudioChannels(1); rec.setAudioSamplingRate(16000); rec.setAudioEncodingBitRate(24000);
                rec.setOutputFile(recFile.getAbsolutePath()); rec.prepare(); rec.start();
                return true;
            } catch (Exception e) { stopQuiet(); return false; }
        }

        void finishSeg() {
            if (rec == null) return;
            stopQuiet();
            String b = readB64(recFile);
            if (!b.isEmpty()) chunks.add(b);
        }

        String readB64(File f) {
            try {
                byte[] b = new byte[(int) f.length()];
                FileInputStream in = new FileInputStream(f); int off = 0, r;
                while (off < b.length && (r = in.read(b, off, b.length - off)) > 0) off += r;
                in.close();
                return b.length < 300 ? "" : Base64.encodeToString(b, Base64.NO_WRAP);
            } catch (Exception e) { return ""; }
        }

        @JavascriptInterface
        public synchronized boolean startLive() {
            if (!hasMic()) { askMic(); return false; }
            stopQuiet(); chunks.clear();
            if (!beginSeg()) return false;
            live = true; h.postDelayed(rotate, 1300);
            return true;
        }

        @JavascriptInterface
        public synchronized void stopLive() { live = false; h.removeCallbacks(rotate); finishSeg(); }

        @JavascriptInterface
        public String takeChunk() { String c = chunks.poll(); return c == null ? "" : c; }

        @JavascriptInterface
        public void enqueue(String b64) { synchronized (playQ) { playQ.add(b64); } a.runOnUiThread(() -> { if (!busy) playNext(); }); }

        @JavascriptInterface
        public boolean speaking() { return busy; }

        void playNext() {
            String b64; synchronized (playQ) { b64 = playQ.poll(); }
            if (b64 == null) { busy = false; return; }
            busy = true;
            try {
                File f = new File(a.getCacheDir(), "br_q" + (playN++ % 6) + ".m4a");
                FileOutputStream o = new FileOutputStream(f); o.write(Base64.decode(b64, Base64.DEFAULT)); o.close();
                MediaPlayer mp = new MediaPlayer(); mp.setDataSource(f.getAbsolutePath());
                mp.setOnCompletionListener(m -> { m.release(); playNext(); });
                mp.setOnErrorListener((m, w, x) -> { m.release(); playNext(); return true; });
                mp.prepare(); mp.start();
            } catch (Exception e) { playNext(); }
        }

        boolean has(String p) { return Build.VERSION.SDK_INT < 23 || ContextCompat.checkSelfPermission(a, p) == PackageManager.PERMISSION_GRANTED; }

        @JavascriptInterface
        public boolean hasMic() { return has("android.permission.RECORD_AUDIO"); }

        @JavascriptInterface
        public void askMic() { a.runOnUiThread(() -> ActivityCompat.requestPermissions(a, new String[]{"android.permission.RECORD_AUDIO"}, 79)); }

        @JavascriptInterface
        public synchronized boolean startRec() {
            if (!hasMic()) { askMic(); return false; }
            try {
                stopQuiet();
                recFile = new File(a.getCacheDir(), "br_rec.m4a");
                rec = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(a) : new MediaRecorder();
                rec.setAudioSource(MediaRecorder.AudioSource.MIC);
                rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                rec.setAudioChannels(1);
                rec.setAudioSamplingRate(16000);
                rec.setAudioEncodingBitRate(24000);
                rec.setMaxDuration(30000);
                rec.setOutputFile(recFile.getAbsolutePath());
                rec.prepare(); rec.start();
                return true;
            } catch (Exception e) { stopQuiet(); return false; }
        }

        void stopQuiet() { try { if (rec != null) { rec.stop(); } } catch (Exception ignored) {} try { if (rec != null) rec.release(); } catch (Exception ignored) {} rec = null; }

        @JavascriptInterface
        public synchronized String stopRec() {
            if (rec == null) return "";
            stopQuiet();
            try {
                byte[] b = new byte[(int) recFile.length()];
                FileInputStream in = new FileInputStream(recFile); int off = 0, r;
                while (off < b.length && (r = in.read(b, off, b.length - off)) > 0) off += r;
                in.close();
                return b.length < 300 ? "" : Base64.encodeToString(b, Base64.NO_WRAP);
            } catch (Exception e) { return ""; }
        }

        @JavascriptInterface
        public void play(String b64) {
            a.runOnUiThread(() -> {
                try {
                    if (player != null) { player.release(); player = null; }
                    File f = new File(a.getCacheDir(), "br_play.m4a");
                    FileOutputStream o = new FileOutputStream(f); o.write(Base64.decode(b64, Base64.DEFAULT)); o.close();
                    player = new MediaPlayer(); player.setDataSource(f.getAbsolutePath()); player.prepare(); player.start();
                } catch (Exception ignored) {}
            });
        }

        // تنبيه المطر والسيول عند مكان محدد
        @JavascriptInterface
        public void setAlert(boolean on, double lat, double lon) {
            Br.sp(a).edit().putBoolean("alert", on).putFloat("lat", (float) lat).putFloat("lon", (float) lon).apply();
            if (on && Build.VERSION.SDK_INT >= 33 && !has("android.permission.POST_NOTIFICATIONS"))
                a.runOnUiThread(() -> ActivityCompat.requestPermissions(a, new String[]{"android.permission.POST_NOTIFICATIONS"}, 77));
            if (on) Br.checkSoon(a.getApplicationContext());
        }

        @JavascriptInterface
        public boolean alertOn() { return Br.sp(a).getBoolean("alert", false); }

        // غرفة الرحلة: عشان توصلك الاستغاثة حتى والتطبيق مقفل
        @JavascriptInterface
        public void setRoom(String code, String dev, long lastId) {
            Br.sp(a).edit().putString("room", code == null ? "" : code).putString("dev", dev == null ? "" : dev).putLong("sosId", lastId).apply();
            if (code != null && !code.isEmpty() && Build.VERSION.SDK_INT >= 33 && !has("android.permission.POST_NOTIFICATIONS"))
                a.runOnUiThread(() -> ActivityCompat.requestPermissions(a, new String[]{"android.permission.POST_NOTIFICATIONS"}, 77));
        }

        @JavascriptInterface
        public void notify(String title, String text) { Br.notify(a.getApplicationContext(), 700, title, text); }
    }
}
