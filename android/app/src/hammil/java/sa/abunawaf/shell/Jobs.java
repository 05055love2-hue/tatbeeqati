package sa.abunawaf.shell;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** قائمة تحميلات المحرك: تنحفظ في الجهاز وتعرضها الصفحة • برمجة أبو نواف */
class Jobs {
    static class Job {
        String id = "", url = "", mode = "video", quality = "720", title = "", state = "queued", uri = "", mime = "", err = "", raw = "";
        volatile float progress = 0; volatile long eta = 0; long size = 0, t = System.currentTimeMillis();

        JSONObject json() throws Exception {
            return new JSONObject().put("id", id).put("url", url).put("mode", mode).put("quality", quality).put("title", title)
                    .put("state", state).put("uri", uri).put("mime", mime).put("err", err).put("raw", raw)
                    .put("progress", Math.round(progress)).put("eta", eta).put("size", size).put("t", t);
        }

        static Job from(JSONObject o) {
            Job j = new Job();
            j.id = o.optString("id"); j.url = o.optString("url"); j.mode = o.optString("mode"); j.quality = o.optString("quality");
            j.title = o.optString("title"); j.state = o.optString("state"); j.uri = o.optString("uri"); j.mime = o.optString("mime");
            j.err = o.optString("err"); j.raw = o.optString("raw"); j.progress = o.optInt("progress"); j.size = o.optLong("size"); j.t = o.optLong("t");
            return j;
        }

        boolean active() { return state.equals("queued") || state.equals("running"); }
    }

    private static final ArrayList<Job> list = new ArrayList<>();
    private static SharedPreferences sp;

    static synchronized void load(Context c) {
        if (sp != null) return;
        sp = c.getApplicationContext().getSharedPreferences("hammil", Context.MODE_PRIVATE);
        try {
            JSONArray a = new JSONArray(sp.getString("jobs", "[]"));
            for (int i = 0; i < a.length(); i++) {
                Job j = Job.from(a.getJSONObject(i));
                if (j.active()) { j.state = "error"; j.err = "انقطع التحميل، جرّب مرة ثانية"; }
                list.add(j);
            }
        } catch (Exception ignored) {}
    }

    static SharedPreferences prefs() { return sp; }

    static synchronized void add(Job j) {
        list.add(0, j);
        for (int i = list.size() - 1; i >= 0 && list.size() > 30; i--) if (!list.get(i).active()) list.remove(i);
        save();
    }

    static synchronized Job get(String id) { for (Job j : list) if (j.id.equals(id)) return j; return null; }
    static synchronized void remove(String id) { list.removeIf(j -> j.id.equals(id) && !j.active()); save(); }
    static synchronized void clearDone() { list.removeIf(j -> !j.active()); save(); }

    static synchronized String json() {
        JSONArray a = new JSONArray();
        for (Job j : list) try { a.put(j.json()); } catch (Exception ignored) {}
        return a.toString();
    }

    static synchronized void save() { if (sp != null) sp.edit().putString("jobs", json()).apply(); }
}
