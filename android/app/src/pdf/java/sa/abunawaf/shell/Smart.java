package sa.abunawaf.shell;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;
import com.googlecode.tesseract.android.TessBaseAPI;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** قراءة الكلام من الصور، والترجمة على الجوال نفسه • برمجة أبو نواف */
class Smart {
    /** "" = لسه يشتغل، وبعدها "ok:النص" أو "err" */
    static volatile String result = "";

    static void ocr(final Context c, final byte[] jpg) {
        result = "";
        new Thread(() -> {
            try {
                File dir = new File(c.getFilesDir(), "tessdata");
                dir.mkdirs();
                for (String l : new String[]{"ara", "eng"}) {
                    File f = new File(dir, l + ".traineddata");
                    if (f.length() > 0) continue;
                    File tmp = new File(dir, l + ".tmp");
                    try (InputStream in = c.getAssets().open("tessdata/" + l + ".traineddata"); OutputStream o = new FileOutputStream(tmp)) {
                        byte[] b = new byte[65536];
                        int n;
                        while ((n = in.read(b)) > 0) o.write(b, 0, n);
                    }
                    tmp.renameTo(f);
                }
                Bitmap bm = BitmapFactory.decodeByteArray(jpg, 0, jpg.length);
                TessBaseAPI t = new TessBaseAPI();
                if (!t.init(c.getFilesDir().getAbsolutePath(), "ara+eng")) throw new IllegalStateException();
                t.setImage(bm);
                String s = t.getUTF8Text();
                t.recycle();
                result = "ok:" + (s == null ? "" : s);
            } catch (Throwable e) { result = "err"; }
        }).start();
    }

    static void translate(final String text, boolean toEnglish) {
        result = "";
        try {
            final Translator tr = Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(toEnglish ? TranslateLanguage.ARABIC : TranslateLanguage.ENGLISH)
                    .setTargetLanguage(toEnglish ? TranslateLanguage.ENGLISH : TranslateLanguage.ARABIC)
                    .build());
            tr.downloadModelIfNeeded()
                    .onSuccessTask(v -> tr.translate(text))
                    .addOnSuccessListener(s -> { result = "ok:" + s; tr.close(); })
                    .addOnFailureListener(e -> { result = "err"; tr.close(); });
        } catch (Throwable e) { result = "err"; }
    }
}
