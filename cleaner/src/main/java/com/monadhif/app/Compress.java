package com.monadhif.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ColorSpace;
import android.media.ExifInterface;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.effect.Presentation;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.DefaultEncoderFactory;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.ProgressHolder;
import androidx.media3.transformer.Transformer;
import androidx.media3.transformer.VideoEncoderSettings;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** ضغط الصور والمقاطع: ما نبدّل الملف إلا إذا الجديد سليم وأصغر فعلًا — برمجة أبو نواف */
public class Compress {
    static final int[] EDGE = {4096, 2560, 1600}, QUAL = {85, 82, 78};
    static final int[] SHORT = {1080, 720, 480}, RATE = {5000000, 2500000, 1200000};

    static final String[] TAGS = {
        ExifInterface.TAG_ORIENTATION, ExifInterface.TAG_DATETIME, ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_SUBSEC_TIME, ExifInterface.TAG_SUBSEC_TIME_ORIGINAL, "OffsetTime", "OffsetTimeOriginal", "OffsetTimeDigitized",
        ExifInterface.TAG_MAKE, ExifInterface.TAG_MODEL, ExifInterface.TAG_SOFTWARE, ExifInterface.TAG_ARTIST, ExifInterface.TAG_COPYRIGHT,
        ExifInterface.TAG_IMAGE_DESCRIPTION, ExifInterface.TAG_USER_COMMENT,
        ExifInterface.TAG_F_NUMBER, ExifInterface.TAG_EXPOSURE_TIME, "PhotographicSensitivity", ExifInterface.TAG_FOCAL_LENGTH, ExifInterface.TAG_FLASH, ExifInterface.TAG_WHITE_BALANCE,
        ExifInterface.TAG_GPS_LATITUDE, ExifInterface.TAG_GPS_LATITUDE_REF, ExifInterface.TAG_GPS_LONGITUDE, ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE, ExifInterface.TAG_GPS_ALTITUDE_REF, ExifInterface.TAG_GPS_DATESTAMP, ExifInterface.TAG_GPS_TIMESTAMP};

    /** الصورة المتحركة (Motion Photo) فيها مقطع مخفي، نتركها */
    static boolean motion(File f) {
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] b = new byte[131072]; int n = in.read(b);
            String s = new String(b, 0, Math.max(0, n), "ISO-8859-1");
            return s.contains("MotionPhoto") || s.contains("MicroVideo");
        } catch (Exception e) { return true; }
    }

    static File image(File f, int lv) throws Exception {
        if (motion(f)) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        int big = Math.max(o.outWidth, o.outHeight), max = EDGE[lv];
        if (big <= 0) return null;
        o.inJustDecodeBounds = false; o.inSampleSize = 1;
        while (big / (o.inSampleSize * 2) >= max) o.inSampleSize *= 2;
        if (Build.VERSION.SDK_INT >= 26) o.inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB);
        Bitmap b = BitmapFactory.decodeFile(f.getPath(), o);
        if (b == null) return null;
        int now = Math.max(b.getWidth(), b.getHeight());
        if (now > max) {
            Bitmap s = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * (float) max / now)), Math.max(1, Math.round(b.getHeight() * (float) max / now)), true);
            if (s != b) b.recycle();
            b = s;
        }
        int w = b.getWidth(), h = b.getHeight();
        File t = new File(Trash.tmp(), "c" + System.nanoTime() + ".jpg");
        try (FileOutputStream out = new FileOutputStream(t)) { b.compress(Bitmap.CompressFormat.JPEG, QUAL[lv], out); out.getFD().sync(); }
        b.recycle();
        ExifInterface a = new ExifInterface(f.getPath()), z = new ExifInterface(t.getPath());
        for (String k : TAGS) { String v = a.getAttribute(k); if (v != null) z.setAttribute(k, v); }
        z.saveAttributes();
        BitmapFactory.Options q = new BitmapFactory.Options(); q.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(t.getPath(), q);
        if (q.outWidth != w || q.outHeight != h || t.length() > f.length() * 0.8) { t.delete(); return null; }
        return t;
    }

    /** [عرض, ارتفاع, مدة ms] بعد الدوران */
    static long[] probe(String p) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(p);
            int w = Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)), h = Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
            long d = Long.parseLong(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            String o = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
            return "90".equals(o) || "270".equals(o) ? new long[]{h, w, d} : new long[]{w, h, d};
        } catch (Throwable e) { return null; }
        finally { try { r.release(); } catch (Throwable ignored) {} }
    }

    /** حجم المقطع المتوقع */
    static long estimate(long[] v, int lv) {
        long sh = Math.min(v[0], v[1]); int i = lv;
        while (i < 2 && sh < SHORT[i] * 0.9) i++;
        return (RATE[i] + 128000L) * v[2] / 8000;
    }

    static File video(MainActivity a, More m, File f, int lv, Engine.Progress pr) throws Exception {
        long[] v = probe(f.getPath());
        if (v == null || v[2] < 500 || estimate(v, lv) > f.length() * 0.85) return null;
        long sh = Math.min(v[0], v[1]); int i = lv;
        while (i < 2 && sh < SHORT[i] * 0.9) i++;
        final int rate = RATE[i];
        double k = Math.min(1.0, (double) SHORT[lv] / sh);
        final int W = (int) Math.round(v[0] * k / 2) * 2, H = (int) Math.round(v[1] * k / 2) * 2;
        final File t = new File(Trash.tmp(), "c" + System.nanoTime() + ".mp4");
        final CountDownLatch done = new CountDownLatch(1);
        final boolean[] ok = {false}; final Transformer[] tr = {null}; final int[] pct = {0};
        a.ui.post(() -> {
            try {
                tr[0] = new Transformer.Builder(a).setVideoMimeType(MimeTypes.VIDEO_H264).setMaxDelayBetweenMuxerSamplesMs(90000)
                    .setEncoderFactory(new DefaultEncoderFactory.Builder(a).setRequestedVideoEncoderSettings(new VideoEncoderSettings.Builder().setBitrate(rate).build()).build())
                    .addListener(new Transformer.Listener() {
                        @Override public void onCompleted(Composition c, ExportResult r) { ok[0] = true; done.countDown(); }
                        @Override public void onError(Composition c, ExportResult r, ExportException e) { android.util.Log.w("Monadhif", "video", e); done.countDown(); }
                    }).build();
                EditedMediaItem e = new EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(f)))
                    .setEffects(new Effects(Collections.emptyList(), Collections.singletonList(Presentation.createForWidthAndHeight(W, H, Presentation.LAYOUT_SCALE_TO_FIT)))).build();
                tr[0].start(e, t.getPath());
            } catch (Throwable e) { android.util.Log.w("Monadhif", "video", e); done.countDown(); }
        });
        while (!done.await(400, TimeUnit.MILLISECONDS)) {
            if (m.stop) { a.ui.post(() -> { try { tr[0].cancel(); } catch (Throwable ignored) {} done.countDown(); }); done.await(5, TimeUnit.SECONDS); ok[0] = false; break; }
            a.ui.post(() -> { try { ProgressHolder h = new ProgressHolder(); if (tr[0] != null && tr[0].getProgress(h) == Transformer.PROGRESS_STATE_AVAILABLE) pct[0] = h.progress; } catch (Throwable ignored) {} });
            pr.on("", pct[0]);
        }
        long[] n = ok[0] ? probe(t.getPath()) : null;
        if (n == null || Math.abs(n[2] - v[2]) > Math.max(1000, v[2] / 50) || t.length() > f.length() * 0.85) { t.delete(); return null; }
        return t;
    }
}
