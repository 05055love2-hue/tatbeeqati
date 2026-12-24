package sa.abunawaf.shell;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.IBinder;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.webkit.MimeTypeMap;

import androidx.core.content.FileProvider;

import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** ينزّل في الخلفية حتى لو طلعت من التطبيق، ويحفظ في الصور • برمجة أبو نواف */
public class DlService extends Service {
    private static final int NID = 7;
    private static final String RUN = "dl_run", DONE = "dl_done";
    private static final ExecutorService pool = Executors.newSingleThreadExecutor();
    private static boolean ready = false;
    private static int active = 0;
    private PowerManager.WakeLock wake;

    /** يجهّز المحرك (أول مرة ياخذ ثواني) */
    static synchronized void init(Context c) throws Exception {
        if (ready) return;
        YoutubeDL.getInstance().init(c);
        FFmpeg.getInstance().init(c);
        ready = true;
    }

    static String updateEngine(Context c) {
        try {
            init(c);
            YoutubeDL.getInstance().updateYoutubeDL(c, YoutubeDL.UpdateChannel._STABLE);
            Jobs.prefs().edit().putLong("upd", System.currentTimeMillis()).apply();
            return "المحرك على آخر نسخة ✅";
        } catch (Throwable e) { return "ما قدرت أحدّث المحرك، تأكد من الإنترنت"; }
    }

    static void cancel(String id) {
        Jobs.Job j = Jobs.get(id);
        if (j == null || !j.active()) return;
        j.state = "canceled";
        Jobs.save();
        new Thread(() -> { try { YoutubeDL.getInstance().destroyProcessById(id); } catch (Throwable ignored) {} }).start();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        Jobs.load(this);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(RUN, "التحميل الحالي", NotificationManager.IMPORTANCE_LOW));
            nm.createNotificationChannel(new NotificationChannel(DONE, "اكتمل التحميل", NotificationManager.IMPORTANCE_DEFAULT));
        }
    }

    @Override
    public int onStartCommand(Intent i, int flags, int startId) {
        front("جاري التجهيز…", 0);
        String url = i == null ? null : i.getStringExtra("url");
        if (url == null) { synchronized (DlService.class) { if (active == 0) stopAll(); } return START_NOT_STICKY; }
        Jobs.Job j = new Jobs.Job();
        j.id = java.util.UUID.randomUUID().toString().substring(0, 12);
        j.url = url;
        if (i.getStringExtra("mode") != null) j.mode = i.getStringExtra("mode");
        if (i.getStringExtra("quality") != null) j.quality = i.getStringExtra("quality");
        if (i.getStringExtra("title") != null) j.title = i.getStringExtra("title");
        Jobs.add(j);
        synchronized (DlService.class) { active++; }
        pool.execute(() -> {
            try { run(j); } finally {
                synchronized (DlService.class) { if (--active <= 0) { active = 0; stopAll(); } }
            }
        });
        return START_NOT_STICKY;
    }

    private void stopAll() {
        if (wake != null && wake.isHeld()) wake.release();
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE); else stopForeground(true);
        stopSelf();
    }

    private Notification.Builder note(String ch) {
        return Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, ch) : new Notification.Builder(this);
    }

    private void front(String text, int pct) {
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = note(RUN).setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle("حمّل").setContentText(text)
                .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(open).setProgress(100, pct, pct <= 0).build();
        if (Build.VERSION.SDK_INT >= 29) startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        else startForeground(NID, n);
        if (wake == null) wake = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hammil:dl");
        wake.setReferenceCounted(false);
        wake.acquire(30 * 60_000L);
    }

    private void run(Jobs.Job j) {
        if (!j.state.equals("queued")) return;
        j.state = "running";
        Jobs.save();
        File dir = new File(getCacheDir(), "dl/" + j.id);
        try {
            wipe(dir);
            dir.mkdirs();
            File f = j.mode.equals("file") || j.mode.equals("image") ? plain(j, dir) : engine(j, dir);
            if (j.state.equals("canceled")) return;
            front("حفظ في الجهاز…", 100);
            save(j, f);
            j.progress = 100;
            j.state = "done";
            doneNote(j);
        } catch (Throwable e) {
            if (!j.state.equals("canceled")) {
                String m = String.valueOf(e.getMessage());
                j.err = friendly(m);
                j.raw = m.length() > 1200 ? m.substring(m.length() - 1200) : m;
                j.state = "error";
            }
        } finally { wipe(dir); Jobs.save(); }
    }

    private File engine(Jobs.Job j, File dir) throws Exception {
        front("جاري التجهيز…", 0);
        init(getApplicationContext());
        // نحدّث المحرك مرة في اليوم لأن المواقع تتغير باستمرار
        if (System.currentTimeMillis() - Jobs.prefs().getLong("upd", 0) > 24 * 3600_000L) updateEngine(getApplicationContext());
        if (j.state.equals("canceled")) throw new Exception("canceled");
        YoutubeDLRequest r = new YoutubeDLRequest(j.url);
        r.addOption("--no-playlist");
        r.addOption("--playlist-items", "1");
        r.addOption("--no-mtime");
        r.addOption("-o", dir.getAbsolutePath() + "/%(title).80B.%(ext)s");
        if (j.mode.equals("audio")) {
            r.addOption("-f", "ba[ext=m4a]/ba/b");
            r.addOption("-x");
            r.addOption("--audio-format", "mp3");
            r.addOption("--audio-quality", "0");
        } else {
            String h = j.quality.matches("\\d+") ? "[height<=" + j.quality + "]" : "";
            r.addOption("-f", "bv*" + h + "[ext=mp4][vcodec^=avc]+ba[ext=m4a]/b" + h + "[ext=mp4]/bv*" + h + "+ba/b" + h + "/bv*+ba/b");
            r.addOption("--merge-output-format", "mp4");
        }
        final Pattern dest = Pattern.compile("Destination: .*/([^/]+)$");
        final long[] last = {0};
        YoutubeDL.getInstance().execute(r, j.id, false, (p, eta, line) -> {
            if (j.title.isEmpty()) {
                Matcher m = dest.matcher(line);
                if (m.find()) j.title = m.group(1).replaceAll("(\\.f[\\w-]+)?\\.\\w+$", "");
            }
            tick(j, p, eta, last);
            return kotlin.Unit.INSTANCE;
        });
        File best = null;
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs)
            if (f.isFile() && !f.getName().endsWith(".part") && !f.getName().endsWith(".ytdl") && (best == null || f.length() > best.length())) best = f;
        if (best == null) throw new Exception("ما نزل أي ملف");
        return best;
    }

    private void tick(Jobs.Job j, float p, long eta, long[] last) {
        long now = System.currentTimeMillis();
        if (now - last[0] < 500 || !j.state.equals("running")) return;
        last[0] = now;
        j.progress = Math.max(0, Math.min(100, p));
        j.eta = eta;
        front((j.title.isEmpty() ? "جاري التحميل" : j.title) + " • " + (int) j.progress + "%", (int) j.progress);
    }

    /** رابط مباشر (مثل مقطع سناب العام) */
    private File plain(Jobs.Job j, File dir) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(j.url).openConnection();
        try {
            c.setConnectTimeout(20000);
            c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
            if (c.getResponseCode() != 200) throw new Exception("HTTP Error " + c.getResponseCode());
            String type = String.valueOf(c.getContentType()).split(";")[0].trim();
            if (!type.startsWith("video/") && !type.startsWith("image/") && !type.startsWith("audio/")) type = j.mode.equals("image") ? "image/jpeg" : "video/mp4";
            String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(type);
            String name = j.title.replaceAll("[\\\\/:*?\"<>|#%\\n\\r]", " ").trim();
            File f = new File(dir, (name.isEmpty() ? "حمّل-" + j.t : name) + "." + (ext == null ? "mp4" : ext));
            long total = c.getContentLength(), done = 0;
            long[] last = {0};
            try (InputStream in = c.getInputStream(); OutputStream o = new FileOutputStream(f)) {
                byte[] b = new byte[65536];
                int n;
                while ((n = in.read(b)) > 0) {
                    if (j.state.equals("canceled")) throw new Exception("canceled");
                    o.write(b, 0, n);
                    done += n;
                    if (total > 0) tick(j, done * 100f / total, 0, last);
                }
            }
            if (done == 0 || (total > 0 && done < total)) throw new Exception("network");
            return f;
        } finally { c.disconnect(); }
    }

    private static String friendly(String m) {
        String s = m.toLowerCase();
        if (s.contains("not a bot")) return "يوتيوب رفض التحميل من شبكتك الحين. جرّب بعد شوي أو غيّر الشبكة";
        if (s.contains("unsupported url")) return "هذا الرابط ما فيه مقطع أقدر أحمّله";
        if (s.contains("private") || s.contains("login") || s.contains("log in") || s.contains("sign in")) return "المقطع خاص أو يحتاج تسجيل دخول";
        if (s.contains("resolve host") || s.contains("network") || s.contains("timed out") || s.contains("name resolution")) return "تأكد من الإنترنت وجرّب مرة ثانية";
        if (s.contains("http error 404") || s.contains("video unavailable")) return "المقطع محذوف أو الرابط غلط";
        if (s.contains("http error 403") || s.contains("http error 429")) return "الموقع رفض التحميل الحين. جرّب بعد شوي أو غيّر الشبكة";
        if (s.contains("no space")) return "ما فيه مساحة كافية في الجوال";
        return "ما قدرت أحمّله. اضغط «حدّث المحرك» وجرّب مرة ثانية";
    }

    /** الفيديو والصور في DCIM/حمّل (تطلع في الصور) والصوت في Music/حمّل */
    private void save(Jobs.Job j, File f) throws Exception {
        String ext = f.getName().substring(f.getName().lastIndexOf('.') + 1).toLowerCase();
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        if (mime == null) mime = j.mode.equals("audio") ? "audio/mpeg" : "video/mp4";
        boolean audio = mime.startsWith("audio/"), image = mime.startsWith("image/");
        String folder = audio ? Environment.DIRECTORY_MUSIC : Environment.DIRECTORY_DCIM;
        if (Build.VERSION.SDK_INT >= 29) {
            String vol = MediaStore.VOLUME_EXTERNAL_PRIMARY;
            Uri col = audio ? MediaStore.Audio.Media.getContentUri(vol) : image ? MediaStore.Images.Media.getContentUri(vol) : MediaStore.Video.Media.getContentUri(vol);
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, f.getName());
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, folder + "/حمّل");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri u = getContentResolver().insert(col, v);
            if (u == null) throw new Exception("ما قدرت أحفظ الملف");
            try (OutputStream o = getContentResolver().openOutputStream(u)) { copy(f, o); }
            catch (Exception e) { getContentResolver().delete(u, null, null); throw e; }
            v.clear();
            v.put(MediaStore.MediaColumns.IS_PENDING, 0);
            getContentResolver().update(u, v, null, null);
            j.uri = u.toString();
        } else {
            File d = new File(Environment.getExternalStoragePublicDirectory(folder), "حمّل");
            d.mkdirs();
            File out = new File(d, f.getName());
            for (int k = 2; out.exists(); k++) out = new File(d, f.getName().replaceFirst("(\\.\\w+)$", " (" + k + ")$1"));
            try (OutputStream o = new FileOutputStream(out)) { copy(f, o); }
            MediaScannerConnection.scanFile(this, new String[]{out.getAbsolutePath()}, new String[]{mime}, null);
            j.uri = FileProvider.getUriForFile(this, getPackageName() + ".files", out).toString();
        }
        j.mime = mime;
        j.size = f.length();
        if (j.title.isEmpty()) j.title = f.getName().substring(0, f.getName().lastIndexOf('.'));
    }

    private static void copy(File f, OutputStream o) throws Exception {
        try (InputStream in = new FileInputStream(f)) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); }
    }

    private static void wipe(File d) {
        File[] fs = d.listFiles();
        if (fs != null) for (File f : fs) wipe(f);
        d.delete();
    }

    private void doneNote(Jobs.Job j) {
        try {
            Intent v = new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(j.uri), j.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(this, j.id.hashCode(), v, PendingIntent.FLAG_IMMUTABLE);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(j.id.hashCode(), note(DONE)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("✅ اكتمل التحميل").setContentText(j.title)
                    .setAutoCancel(true).setContentIntent(pi).build());
        } catch (Exception ignored) {}
    }
}
