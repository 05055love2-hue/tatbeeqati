package sa.abunawaf.shell;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;

import androidx.core.content.FileProvider;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission;
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

/** أدوات ملفاتي PDF: الكاميرا، الحفظ، المشاركة • برمجة أبو نواف */
public class Extra {
    private final Activity act;

    private Extra(Activity a) { act = a; }

    public static void attach(Activity a, WebView w) {
        w.addJavascriptInterface(new Extra(a), "PdfApp");
        // الكاميرا الحية داخل التطبيق: نسمح بها لصفحتنا بس، ونخلي اختيار الملفات مثل ما هو
        if (Build.VERSION.SDK_INT < 26) return;
        final WebChromeClient old = w.getWebChromeClient();
        w.setWebChromeClient(new WebChromeClient() {
            @Override public void onPermissionRequest(PermissionRequest r) {
                if ("appassets.androidplatform.net".equals(r.getOrigin().getHost()))
                    r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                else r.deny();
            }
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                return old.onShowFileChooser(v, cb, p);
            }
        });
    }

    /** true إذا إذن الكاميرا موجود، وإلا يطلبه */
    @JavascriptInterface public boolean askCamera() {
        if (Build.VERSION.SDK_INT < 23 || act.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) return true;
        act.runOnUiThread(() -> act.requestPermissions(new String[]{Manifest.permission.CAMERA}, 41));
        return false;
    }

    private SharedPreferences sp() { return act.getSharedPreferences("pdf", Activity.MODE_PRIVATE); }

    private static String b64(File f) {
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            return Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
        } catch (Throwable e) { return ""; }
    }

    /** اسم الملف اللي وصل من «فتح بواسطة» أو فاضي */
    @JavascriptInterface public String incomingName() { return sp().getString("incoming", ""); }

    @JavascriptInterface public String incomingData() {
        sp().edit().remove("incoming").apply();
        File f = new File(act.getCacheDir(), "incoming.pdf");
        String s = b64(f);
        f.delete();
        return s;
    }

    @JavascriptInterface public void camera() {
        sp().edit().remove("shot").apply();
        act.runOnUiThread(() -> act.startActivity(new Intent(act, Cam.class)));
    }

    @JavascriptInterface public String takeShot() {
        if (!sp().getBoolean("shot", false)) return "";
        sp().edit().remove("shot").apply();
        File f = new File(act.getCacheDir(), "shot.jpg");
        String s = b64(f);
        f.delete();
        return s;
    }

    private static String clean(String n) {
        n = n.replaceAll("[\\\\/:*?\"<>|\\n]", " ").trim();
        if (n.isEmpty()) n = "ملف";
        return n.toLowerCase().endsWith(".pdf") ? n : n + ".pdf";
    }

    /** يحفظ في التنزيلات ويرجع وصف المكان، أو فاضي لو فشل */
    @JavascriptInterface public String save(String data, String name) {
        try {
            byte[] bytes = Base64.decode(data, Base64.DEFAULT);
            name = clean(name);
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf");
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri u = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                try (OutputStream o = act.getContentResolver().openOutputStream(u)) { o.write(bytes); }
                return "التنزيلات";
            }
            File f = new File(act.getExternalFilesDir(null), name);
            try (OutputStream o = new FileOutputStream(f)) { o.write(bytes); }
            return "ملفات التطبيق";
        } catch (Throwable e) { return ""; }
    }

    @JavascriptInterface public boolean share(String data, String name) {
        try {
            File dir = new File(act.getCacheDir(), "out");
            dir.mkdirs();
            File[] old = dir.listFiles();
            if (old != null) for (File x : old) x.delete();
            File f = new File(dir, clean(name));
            try (OutputStream o = new FileOutputStream(f)) { o.write(Base64.decode(data, Base64.DEFAULT)); }
            Uri u = FileProvider.getUriForFile(act, act.getPackageName() + ".files", f);
            Intent i = new Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, u);
            i.setClipData(ClipData.newRawUri("", u));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent c = Intent.createChooser(i, "مشاركة الملف");
            act.runOnUiThread(() -> act.startActivity(c));
            return true;
        } catch (Throwable e) { return false; }
    }

    /* ===== فك القفل والرقم السري (PDFBox) ===== */
    private byte[] secure(byte[] in, String open, String lock) throws Exception {
        PDFBoxResourceLoader.init(act.getApplicationContext());
        try (PDDocument d = PDDocument.load(in, open == null ? "" : open)) {
            if (lock == null) d.setAllSecurityToBeRemoved(true);
            else {
                StandardProtectionPolicy p = new StandardProtectionPolicy(lock, lock, new AccessPermission());
                p.setEncryptionKeyLength(128);
                p.setPreferAES(true);
                d.protect(p);
            }
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            d.save(o);
            return o.toByteArray();
        }
    }

    @JavascriptInterface public String unlock(String data, String password) {
        try { return Base64.encodeToString(secure(Base64.decode(data, Base64.DEFAULT), password, null), Base64.NO_WRAP); }
        catch (Throwable e) { return ""; }
    }

    @JavascriptInterface public String lock(String data, String newPassword) {
        try { return Base64.encodeToString(secure(Base64.decode(data, Base64.DEFAULT), "", newPassword), Base64.NO_WRAP); }
        catch (Throwable e) { return ""; }
    }

    /* ===== القراءة بالصوت ===== */
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private String waiting = null;

    @JavascriptInterface public synchronized void speak(String text) {
        if (tts == null) {
            waiting = text;
            tts = new TextToSpeech(act.getApplicationContext(), st -> {
                ttsReady = st == TextToSpeech.SUCCESS;
                if (ttsReady && waiting != null) say(waiting);
                waiting = null;
            });
        } else if (ttsReady) say(text);
        else waiting = text;
    }

    private void say(String text) {
        tts.stop();
        tts.setLanguage(text.matches("(?s).*[\\u0600-\\u06FF\\uFB50-\\uFEFF].*") ? new Locale("ar") : Locale.US);
        for (int i = 0, k = 0; i < text.length(); k++) {
            int end = Math.min(text.length(), i + 3000);
            tts.speak(text.substring(i, end), k == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, "p" + k);
            i = end;
        }
    }

    @JavascriptInterface public synchronized void hush() { waiting = null; if (tts != null) tts.stop(); }

    /** يحفظ صورة صفحة في الصور */
    @JavascriptInterface public boolean saveImage(String data, String name) {
        try {
            byte[] bytes = Base64.decode(data, Base64.DEFAULT);
            name = name.replaceAll("[\\\\/:*?\"<>|\\n]", " ").trim() + ".jpg";
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ملفاتي PDF");
                Uri u = act.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                try (OutputStream o = act.getContentResolver().openOutputStream(u)) { o.write(bytes); }
            } else {
                try (OutputStream o = new FileOutputStream(new File(act.getExternalFilesDir(Environment.DIRECTORY_PICTURES), name))) { o.write(bytes); }
            }
            return true;
        } catch (Throwable e) { return false; }
    }

    /* ===== قراءة الصور والترجمة ===== */
    @JavascriptInterface public void ocr(String data) { Smart.ocr(act.getApplicationContext(), Base64.decode(data, Base64.DEFAULT)); }

    @JavascriptInterface public void translate(String text, boolean toEnglish) { Smart.translate(text, toEnglish); }

    @JavascriptInterface public String result() { return Smart.result; }

    /* ===== قفل التطبيق ===== */
    @JavascriptInterface public void auth() {
        sp().edit().remove("auth").apply();
        act.runOnUiThread(() -> act.startActivity(new Intent(act, Lock.class)));
    }

    @JavascriptInterface public String authResult() { return sp().getString("auth", ""); }

    /** يحفظ أي ملف في التنزيلات (مثل Word) */
    @JavascriptInterface public String saveFile(String data, String name, String mime) {
        try {
            byte[] bytes = Base64.decode(data, Base64.DEFAULT);
            name = name.replaceAll("[\\\\/:*?\"<>|\\n]", " ").trim();
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri u = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                try (OutputStream o = act.getContentResolver().openOutputStream(u)) { o.write(bytes); }
                return "التنزيلات";
            }
            try (OutputStream o = new FileOutputStream(new File(act.getExternalFilesDir(null), name))) { o.write(bytes); }
            return "ملفات التطبيق";
        } catch (Throwable e) { return ""; }
    }
}
