package com.monadhif.app;

import android.os.Environment;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** سلة المحذوفات: الملف ينتقل لمجلد مخفي ٣٠ يوم قبل ما ينحذف نهائيًا — برمجة أبو نواف */
public class Trash {
    static final long KEEP = 30L * 24 * 3600 * 1000;

    static File root() { return Environment.getExternalStorageDirectory(); }
    static File dir() { return new File(root(), ".MonadhifTrash"); }
    static File idx() { return new File(dir(), "index.json"); }
    static File tmp() { File t = new File(dir(), "tmp"); t.mkdirs(); return t; }

    static boolean ready() {
        File d = dir();
        if (!d.isDirectory() && !d.mkdirs()) return false;
        try { new File(d, ".nomedia").createNewFile(); } catch (Exception ignored) {}
        return true;
    }

    static String read(File f) throws Exception {
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[16384]; int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            return o.toString("UTF-8");
        }
    }

    static boolean write(File f, byte[] b) {
        File t = new File(f.getPath() + ".new");
        try (FileOutputStream o = new FileOutputStream(t)) { o.write(b); o.getFD().sync(); }
        catch (Exception e) { t.delete(); return false; }
        return t.renameTo(f);
    }

    /** نقرأ السجل، ولو ضاع نرجّع الملفات اللي في المجلد لحالها */
    static synchronized JSONArray load() {
        JSONArray out = new JSONArray();
        Set<String> have = new HashSet<>();
        try {
            JSONArray a = new JSONArray(read(idx()));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                String id = o.getString("id");
                if (id.contains("/") || !new File(dir(), id).isFile()) continue;
                have.add(id); out.put(o);
            }
        } catch (Exception ignored) {}
        String[] l = dir().list();
        if (l != null) for (String id : l) {
            File f = new File(dir(), id);
            if (have.contains(id) || !f.isFile() || id.equals(".nomedia") || id.startsWith("index.json")) continue;
            int k = id.indexOf("__");
            try {
                long t = 0;
                try { t = Long.parseLong(id.substring(0, id.indexOf('_')), 36); } catch (Exception ignored) {}
                if (t <= 0) t = System.currentTimeMillis();
                out.put(new JSONObject().put("id", id).put("p", root() + "/Download/" + (k > 0 ? id.substring(k + 2) : id))
                    .put("s", f.length()).put("m", f.lastModified()).put("t", t).put("k", "files"));
            } catch (Exception ignored) {}
        }
        return out;
    }

    static boolean save(JSONArray a) {
        try { return write(idx(), a.toString().getBytes("UTF-8")); } catch (Exception e) { return false; }
    }

    static boolean inside(String p) {
        try { return new File(p).getCanonicalPath().startsWith(root().getCanonicalPath() + "/"); } catch (Exception e) { return false; }
    }

    /** نكتب السجل أول وبعدها ننقل، فلو انقفل التطبيق بالنص ما يضيع مكان أي ملف (السجل يتجاهل اللي ما انتقل) */
    static JSONObject plan(File f, String kind) {
        if (!f.isFile() || !inside(f.getPath())) return null;
        try {
            long now = System.currentTimeMillis();
            String n = f.getName();
            if (n.getBytes("UTF-8").length > 180) { String e = Engine.ext(n); n = "file" + (e.isEmpty() ? "" : "." + e); }
            String id = Long.toString(now, 36) + "_" + Integer.toString((int) (Math.random() * 1e9), 36) + "__" + n;
            return new JSONObject().put("id", id).put("p", f.getPath()).put("s", f.length()).put("m", f.lastModified()).put("t", now).put("k", kind);
        } catch (Exception e) { return null; }
    }

    static boolean move(JSONObject o) { return new File(o.optString("p")).renameTo(new File(dir(), o.optString("id"))); }

    static File free(File f) {
        if (!f.exists()) return f;
        String n = f.getName(); int d = n.lastIndexOf('.');
        String b = d > 0 ? n.substring(0, d) : n, e = d > 0 ? n.substring(d) : "";
        for (int i = 1; ; i++) { File x = new File(f.getParentFile(), b + " (" + i + ")" + e); if (!x.exists()) return x; }
    }

    static synchronized int restore(Set<String> ids, List<String> scan) {
        JSONArray a = load(), keep = new JSONArray(); int n = 0;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); String id = o.optString("id"); boolean ok = false;
            if (ids.contains(id) && inside(o.optString("p"))) {
                // أصل ملف مضغوط: يرجع مكان النسخة المضغوطة
                File zip = o.has("q") ? new File(o.optString("q")) : null;
                boolean swap = zip != null && zip.isFile() && zip.length() == o.optLong("z") && inside(zip.getPath());
                File to = swap && zip.getPath().equals(o.optString("p")) ? zip : free(new File(o.optString("p")));
                if (to.getParentFile() != null) to.getParentFile().mkdirs();
                ok = new File(dir(), id).renameTo(to);
                if (ok) { n++; scan.add(to.getPath()); if (swap && !zip.equals(to)) { zip.delete(); scan.add(zip.getPath()); } }
            }
            if (!ok) keep.put(o);
        }
        save(keep);
        return n;
    }

    /** ids = null يعني الكل. يرجع [الحجم, العدد] ويسجل التوفير */
    static synchronized long[] purge(android.content.Context c, Set<String> ids, boolean expiredOnly) {
        JSONArray a = load(), keep = new JSONArray(); long b = 0; int n = 0; long now = System.currentTimeMillis();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i); String id = o.optString("id");
            boolean del = expiredOnly ? now - o.optLong("t", now) > KEEP : ids == null || ids.contains(id);
            File f = new File(dir(), id); long s = f.length();
            if (del && f.delete()) { s = Math.max(0, s - o.optLong("z")); b += s; n++; Hist.add(c, o.optString("k", "files"), s, 1); } else keep.put(o);
        }
        if (n > 0) save(keep);
        return new long[]{b, n};
    }
}
