package fake.chess;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** تطبيق شطرنج وهمي للتجربة: كل مربع فيه وصف «e2 white pawn» مثل التطبيقات اللي تدعم إمكانية الوصول */
public class Main extends Activity {
    final String[] b = new String[64]; // 0 = a1
    final TextView[] v = new TextView[64];
    static final String[] N = {"pawn","knight","bishop","rook","queen","king"};

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        String back = "rnbqkbnr";
        for (int f = 0; f < 8; f++) {
            b[f] = "white " + name(back.charAt(f)); b[8 + f] = "white pawn";
            b[48 + f] = "black pawn"; b[56 + f] = "black " + name(back.charAt(f));
        }
        int w = getResources().getDisplayMetrics().widthPixels / 8;
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setGravity(Gravity.BOTTOM);
        GridLayout g = new GridLayout(this); g.setColumnCount(8);
        for (int r = 7; r >= 0; r--) for (int f = 0; f < 8; f++) {
            int i = r * 8 + f;
            TextView t = new TextView(this);
            t.setBackgroundColor(((r + f) % 2 == 1) ? Color.rgb(238,238,210) : Color.rgb(118,150,86));
            t.setGravity(Gravity.CENTER); t.setTextSize(10);
            v[i] = t; g.addView(t, new GridLayout.LayoutParams(new android.view.ViewGroup.LayoutParams(w, w)));
        }
        root.addView(g);
        setContentView(root);
        paint();
        IntentFilter fl = new IntentFilter("fake.MOVE");
        BroadcastReceiver rc = new BroadcastReceiver() { public void onReceive(Context c, Intent i) { move(i.getStringExtra("m")); } };
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(rc, fl, Context.RECEIVER_EXPORTED); else registerReceiver(rc, fl);
    }

    static String name(char c) { return N["pnbrqk".indexOf(c)]; }
    static int sq(String s) { return (s.charAt(1) - '1') * 8 + (s.charAt(0) - 'a'); }

    void move(String m) {
        if (m == null || m.length() < 4) return;
        android.util.Log.d("FAKE", "move " + m);
        int a = sq(m.substring(0, 2)), z = sq(m.substring(2, 4));
        b[z] = b[a]; b[a] = null; paint();
    }

    void paint() {
        for (int i = 0; i < 64; i++) {
            String n = "" + (char) ('a' + i % 8) + (char) ('1' + i / 8);
            v[i].setText(b[i] == null ? "" : (b[i].startsWith("white") ? "W" : "B") + b[i].charAt(6));
            v[i].setContentDescription(b[i] == null ? n : n + " " + b[i]);
        }
    }
}
