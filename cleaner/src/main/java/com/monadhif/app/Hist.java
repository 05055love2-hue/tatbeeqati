package com.monadhif.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** سجل التوفير: كم فضّينا كل شهر، ومن وين — برمجة أبو نواف */
public class Hist {
    static volatile String kind = "junk";

    static String month(long t) { return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date(t)); }

    static synchronized void add(Context c, String k, long bytes, int n) {
        if (bytes <= 0 && n <= 0) return;
        SharedPreferences sp = c.getSharedPreferences("nz", 0);
        SharedPreferences.Editor e = sp.edit().putLong("freed", sp.getLong("freed", 0) + Math.max(0, bytes));
        try {
            JSONObject h = new JSONObject(sp.getString("hist", "{}"));
            String m = month(System.currentTimeMillis());
            JSONObject o = h.optJSONObject(m);
            if (o == null) o = new JSONObject();
            o.put("b", o.optLong("b") + bytes).put("n", o.optInt("n") + n);
            JSONObject by = o.optJSONObject("k");
            if (by == null) by = new JSONObject();
            by.put(k, by.optLong(k) + bytes);
            o.put("k", by);
            h.put(m, o);
            e.putString("hist", h.toString());
        } catch (Exception ignored) {}
        e.apply();
    }

    static JSONObject of(Context c, String m) {
        try { return new JSONObject(c.getSharedPreferences("nz", 0).getString("hist", "{}")).optJSONObject(m); }
        catch (Exception e) { return null; }
    }

    /** آخر ٦ شهور، الأقدم أول */
    static JSONObject report(Context c) throws Exception {
        JSONArray a = new JSONArray();
        Calendar k = Calendar.getInstance();
        k.set(Calendar.DAY_OF_MONTH, 1);
        k.add(Calendar.MONTH, -5);
        for (int i = 0; i < 6; i++) {
            String m = month(k.getTimeInMillis());
            JSONObject o = of(c, m);
            a.put(new JSONObject().put("m", m).put("b", o == null ? 0 : o.optLong("b")).put("n", o == null ? 0 : o.optInt("n"))
                .put("k", o == null || o.optJSONObject("k") == null ? new JSONObject() : o.optJSONObject("k")));
            k.add(Calendar.MONTH, 1);
        }
        return new JSONObject().put("months", a).put("total", c.getSharedPreferences("nz", 0).getLong("freed", 0));
    }
}
