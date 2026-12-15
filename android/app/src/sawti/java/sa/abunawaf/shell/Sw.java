package sa.abunawaf.shell;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;

import org.json.JSONArray;
import org.json.JSONObject;

/** أدوات مشتركة لصوتي: الإعدادات ومستوى الصوت • برمجة أبو نواف */
public class Sw {
    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("sw", Context.MODE_PRIVATE);
    }

    /** الإعدادات اللي تحفظها الواجهة (الشكل والمميزات) */
    static JSONObject cfg(Context c) {
        try { return new JSONObject(sp(c).getString("cfg", "{}")); } catch (Exception e) { return new JSONObject(); }
    }

    /** هل الميزة شغالة؟ */
    static boolean on(Context c, String key) {
        JSONObject f = cfg(c).optJSONObject("f");
        return f != null && f.optBoolean(key, false);
    }

    static int pct(AudioManager am, int stream) {
        try {
            int mx = am.getStreamMaxVolume(stream);
            return mx <= 0 ? 0 : Math.round(am.getStreamVolume(stream) * 100f / mx);
        } catch (Exception e) { return 0; }
    }

    static void setPct(AudioManager am, int stream, int p) {
        try {
            int mx = am.getStreamMaxVolume(stream);
            am.setStreamVolume(stream, Math.round(mx * Math.max(0, Math.min(100, p)) / 100f), 0);
        } catch (Exception ignored) {}
    }

    static int streamOf(String s) {
        if ("ring".equals(s)) return AudioManager.STREAM_RING;
        if ("alarm".equals(s)) return AudioManager.STREAM_ALARM;
        if ("notif".equals(s)) return AudioManager.STREAM_NOTIFICATION;
        if ("call".equals(s)) return AudioManager.STREAM_VOICE_CALL;
        return AudioManager.STREAM_MUSIC;
    }

    /** سجل الإشعارات: آخر 150 إشعار، الأحدث أول */
    static synchronized void addHistory(Context c, JSONObject o) {
        try {
            JSONArray a = new JSONArray(sp(c).getString("hist", "[]"));
            JSONArray n = new JSONArray();
            n.put(o);
            for (int i = 0; i < a.length() && i < 149; i++) n.put(a.get(i));
            sp(c).edit().putString("hist", n.toString()).apply();
        } catch (Exception ignored) {}
    }

    static boolean has(JSONArray a, String v) {
        if (a == null) return false;
        for (int i = 0; i < a.length(); i++) if (v.equals(a.optString(i))) return true;
        return false;
    }
}
