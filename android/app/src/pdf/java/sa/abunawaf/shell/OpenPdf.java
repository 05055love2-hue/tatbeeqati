package sa.abunawaf.shell;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** يستقبل ملف PDF من الواتساب أو مدير الملفات • برمجة أبو نواف */
public class OpenPdf extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        Uri u = in.getData();
        if (u == null) u = in.getParcelableExtra(Intent.EXTRA_STREAM);
        if (u == null || !"content".equals(u.getScheme())) { finish(); return; }
        final Uri uri = u;
        new Thread(() -> {
            boolean ok = false;
            String name = "ملف.pdf";
            try {
                try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                    if (c != null && c.moveToFirst() && c.getString(0) != null) name = c.getString(0);
                } catch (Exception ignored) {}
                File tmp = new File(getCacheDir(), "incoming.tmp");
                try (InputStream i = getContentResolver().openInputStream(uri); OutputStream o = new FileOutputStream(tmp)) {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = i.read(buf)) > 0) o.write(buf, 0, n);
                }
                ok = tmp.renameTo(new File(getCacheDir(), "incoming.pdf"));
                if (ok) getSharedPreferences("pdf", MODE_PRIVATE).edit().putString("incoming", name).apply();
            } catch (Exception ignored) {}
            final boolean done = ok;
            runOnUiThread(() -> {
                if (done) startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                else Toast.makeText(this, "ما قدرت أفتح الملف", Toast.LENGTH_LONG).show();
                finish();
            });
        }).start();
    }
}
