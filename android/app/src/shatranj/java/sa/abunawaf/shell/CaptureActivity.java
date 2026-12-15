package sa.abunawaf.shell;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;

/** شاشة شفافة: تطلب إذن مشاركة الشاشة وتعطيه للفقاعة */
public class CaptureActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            MediaProjectionManager m = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(m.createScreenCaptureIntent(), 5);
        } catch (Exception e) {
            Bubble.js("onLinkState(false,'جوالك ما يدعم مشاركة الشاشة')");
            finish();
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (res == RESULT_OK && data != null) {
            Intent i = new Intent(this, BubbleService.class).setAction("proj").putExtra("code", res).putExtra("data", data);
            try {
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            } catch (Exception e) {
                Bubble.js("onLinkState(false," + org.json.JSONObject.quote("ما قدرت أبدأ الربط: " + e.getMessage()) + ")");
            }
        } else {
            Bubble.js("onLinkState(false,'ما سمحت بمشاركة الشاشة، فالربط ما اشتغل')");
        }
        finish();
        overridePendingTransition(0, 0);
    }
}
