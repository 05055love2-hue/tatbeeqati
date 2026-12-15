package sa.abunawaf.shell;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;

/** تصوير ورقة بكاميرا الجوال (بدون ما يطلب التطبيق إذن الكاميرا) • برمجة أبو نواف */
public class Cam extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) return;
        try {
            File f = new File(getCacheDir(), "shot.jpg");
            f.delete();
            Uri u = FileProvider.getUriForFile(this, getPackageName() + ".files", f);
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, u);
            i.setClipData(ClipData.newRawUri("", u));
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(i, 1);
        } catch (Exception e) {
            Toast.makeText(this, "ما لقيت كاميرا", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent d) {
        if (res == RESULT_OK) getSharedPreferences("pdf", MODE_PRIVATE).edit().putBoolean("shot", true).apply();
        finish();
    }
}
