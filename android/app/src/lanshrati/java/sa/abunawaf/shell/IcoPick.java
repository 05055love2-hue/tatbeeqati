package sa.abunawaf.shell;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

import org.json.JSONObject;

/** يفتح مستعرض الملفات عشان السايق يختار ملف أيقونات مضغوط أو مجلد، ويضيفه • برمجة أبو نواف */
public class IcoPick extends Activity {
    private boolean tree, asked;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        tree = getIntent().getBooleanExtra("tree", false);
        asked = b != null;
        if (asked) return;
        Intent[] l = tree ? new Intent[]{new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)}
            : new Intent[]{new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")};
        for (Intent i : l) try { startActivityForResult(i, 1); return; } catch (Throwable ignored) {}
        end("{\"err\":\"nopick\"}");
    }

    @Override protected void onActivityResult(int q, int res, Intent d) {
        final Uri u = res == RESULT_OK && d != null ? d.getData() : null;
        if (u == null) { end("{\"err\":\"cancel\"}"); return; }
        TextView t = new TextView(this); t.setText("لحظة، أضيف الأيقونات…"); t.setTextColor(-1); t.setTextSize(20); t.setGravity(Gravity.CENTER); t.setBackgroundColor(0xE60A1020); setContentView(t);
        new Thread(new Runnable() { public void run() {
            final JSONObject o = IconSet.add(getApplicationContext(), u, tree);
            runOnUiThread(new Runnable() { public void run() { end(o == null ? "{\"err\":\"empty\"}" : o.toString()); } });
        } }).start();
    }

    @Override public void onBackPressed() { /* نكمّل الإضافة */ }

    private void end(String j) { Icons.picked(j); finish(); overridePendingTransition(0, 0); }
}
