package com.monadhif.app;

import android.Manifest;
import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaScannerConnection;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.storage.StorageManager;
import android.provider.MediaStore;
import android.util.LruCache;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** جسر المميزات الجديدة: السلة، المتشابهة، الضغط، الخزنة، الصلاحيات، البطارية، التقرير — برمجة أبو نواف */
public class More {
    final MainActivity a;
    volatile boolean stop = false, busy = false;
    More(MainActivity a) { this.a = a; }

    SharedPreferences sp() { return a.getSharedPreferences("nz", 0); }
    void cb(String f, String args) { a.js("window." + f + "&&" + f + "(" + args + ")"); }
    void bg(Runnable r) { new Thread(r).start(); }
    void scan(List<String> l) { if (!l.isEmpty()) try { MediaScannerConnection.scanFile(a, l.toArray(new String[0]), null, null); } catch (Exception ignored) {} }
    void awake(boolean on) { a.ui.post(() -> { if (on) a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }); }
    void secure(boolean on) { a.ui.post(() -> { if (on) a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); else a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE); }); }
    static Set<String> set(String json) throws Exception { Set<String> s = new HashSet<>(); JSONArray j = new JSONArray(json); for (int i = 0; i < j.length(); i++) s.add(j.getString(i)); return s; }

    /** تنظيف بقايا أي ضغط أو عرض انقطع، وتفضية السلة من القديم */
    void start() {
        DailyJob.schedule(a);
        bg(() -> {
            wipeView();
            if (!a.hasFiles()) return;
            File[] t = new File(Trash.dir(), "tmp").listFiles(); if (t != null) for (File f : t) f.delete();
            File[] v = Vault.dir().listFiles(); if (v != null) for (File f : v) if (f.getName().endsWith(".part")) f.delete();
            if (Trash.dir().isDirectory()) Trash.purge(a, null, true);
        });
    }

    // ===== الصور المصغرة: https://nz.local/t?p=المسار =====
    static final LruCache<String, byte[]> TH = new LruCache<String, byte[]>(8 << 20) { @Override protected int sizeOf(String k, byte[] v) { return v.length + 1; } };

    static byte[] thumb(String p, int size) {
        try {
            Bitmap b;
            if (Engine.cat(Engine.ext(p)).equals("videos")) b = ThumbnailUtils.createVideoThumbnail(p, MediaStore.Images.Thumbnails.MINI_KIND);
            else {
                BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeFile(p, o);
                int s = 1; while (Math.min(o.outWidth, o.outHeight) / (s * 2) >= size) s *= 2;
                o.inJustDecodeBounds = false; o.inSampleSize = s; b = BitmapFactory.decodeFile(p, o);
                int r = 0;
                try { int e = new android.media.ExifInterface(p).getAttributeInt("Orientation", 1); r = e == 6 ? 90 : e == 3 ? 180 : e == 8 ? 270 : 0; } catch (Throwable ignored) {}
                if (b != null && r != 0) { android.graphics.Matrix m = new android.graphics.Matrix(); m.postRotate(r); b = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true); }
            }
            if (b == null) return new byte[0];
            b = ThumbnailUtils.extractThumbnail(b, size, size);
            ByteArrayOutputStream o = new ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 78, o);
            return o.toByteArray();
        } catch (Throwable e) { return new byte[0]; }
    }

    static WebResourceResponse intercept(Uri u) {
        if (!"nz.local".equals(u.getHost())) return null;
        String p = u.getQueryParameter("p"); byte[] b = new byte[0];
        if (p != null && Trash.inside(p)) {
            String k = p + new File(p).lastModified(); byte[] h = TH.get(k);
            if (h == null) { h = thumb(p, 220); TH.put(k, h); }
            b = h;
        }
        return new WebResourceResponse("image/jpeg", null, new ByteArrayInputStream(b));
    }

    @JavascriptInterface public void mark(String kind) { Hist.kind = kind; }
    @JavascriptInterface public void cancel() { stop = true; }

    // ===== السلة =====
    @JavascriptInterface
    public String trash() {
        try { return new JSONObject().put("dir", Trash.dir().getPath()).put("now", System.currentTimeMillis()).put("list", Trash.load()).toString(); } catch (Exception e) { return "{\"list\":[]}"; }
    }

    @JavascriptInterface
    public void trashPut(String json, String kind) {
        bg(() -> {
            long b = 0; int n = 0; Set<String> gone = new HashSet<>(); JSONArray fail = new JSONArray(); List<String> media = new ArrayList<>();
            try {
                JSONArray l = new JSONArray(json);
                synchronized (Trash.class) {
                    JSONArray idx = Trash.load();
                    for (int i = 0; i < l.length(); i++) {
                        File f = new File(l.getString(i)); long s = f.length();
                        if (Trash.put(f, idx, kind)) { b += s; n++; gone.add(f.getPath()); media.add(f.getPath()); } else fail.put(f.getPath());
                        if (i % 50 == 49) Trash.save(idx);
                        if (i % 20 == 0) cb("onDelProg", "" + i * 100 / Math.max(1, l.length()));
                    }
                    Trash.save(idx);
                }
            } catch (Exception ignored) {}
            if (a.eng != null) a.eng.forget(gone);
            scan(media);
            cb("onTrashed", b + "," + n + "," + fail);
        });
    }

    @JavascriptInterface
    public void trashRestore(String ids) {
        bg(() -> { int n = 0; List<String> l = new ArrayList<>(); try { n = Trash.restore(set(ids), l); } catch (Exception ignored) {} scan(l); cb("onRestored", "" + n); });
    }

    @JavascriptInterface
    public void trashPurge(String ids) {
        bg(() -> {
            long[] r = {0, 0};
            try { r = Trash.purge(a, ids.equals("all") ? null : set(ids), false); } catch (Exception ignored) {}
            sp().edit().putLong("lastClean", System.currentTimeMillis()).putLong("lastFreed", r[0]).apply(); CleanWidget.updateAll(a);
            cb("onPurged", r[0] + "," + r[1]);
        });
    }

    // ===== المتشابهة =====
    @JavascriptInterface
    public void similar() {
        final Engine e = a.eng; if (e == null || busy) return; busy = true; stop = false; awake(true);
        bg(() -> {
            String r = "[]";
            try { JSONArray j = Similar.find(a, new ArrayList<>(e.all), (t, p) -> cb("onDupProg", "" + p), this); r = j == null ? "null" : j.toString(); }
            catch (Throwable t) { android.util.Log.w("Monadhif", "similar", t); }
            busy = false; awake(false); cb("onSimilar", r);
        });
    }

    // ===== الضغط =====
    Set<String> done() { return new HashSet<>(Arrays.asList(sp().getString("cmp", "").split("\n"))); }

    @JavascriptInterface
    public void cmpList(String type) {
        final Engine e = a.eng; if (e == null) return;
        bg(() -> {
            JSONArray out = new JSONArray(); long left = 0;
            try {
                Set<String> d = done(); List<Engine.F> l = new ArrayList<>(); boolean v = type.equals("v");
                for (Engine.F f : new ArrayList<>(e.all)) {
                    String x = Engine.ext(f.p);
                    if (d.contains(f.p + "|" + f.s)) continue;
                    if (v ? f.s >= 8L << 20 && (x.equals("mp4") || x.equals("mov") || x.equals("3gp") || x.equals("mkv") || x.equals("webm")) : f.s >= 1L << 20 && (x.equals("jpg") || x.equals("jpeg"))) l.add(f);
                }
                Collections.sort(l, (x, y) -> Long.compare(y.s, x.s));
                int max = v ? 150 : 2000;
                for (int i = 0; i < l.size() && i < max; i++) {
                    Engine.F f = l.get(i); JSONObject o = f.json();
                    if (v) {
                        long[] q = Compress.probe(f.p); if (q == null) continue;
                        o.put("w", q[0]).put("h", q[1]).put("d", q[2]).put("e", new JSONArray().put(Compress.estimate(q, 0)).put(Compress.estimate(q, 1)).put(Compress.estimate(q, 2)));
                    }
                    out.put(o);
                }
            } catch (Throwable ignored) {}
            cb("onCmpList", MainActivity.q(type) + "," + out);
        });
    }

    @JavascriptInterface
    public void compress(String json, String type, int level, boolean keep) {
        final Engine e = a.eng; if (e == null || busy) return; busy = true; stop = false; awake(true);
        bg(() -> {
            long before = 0, after = 0; int ok = 0, skip = 0; List<String> media = new ArrayList<>(); String err = "";
            try {
                JSONArray l = new JSONArray(json); int n = l.length(), lv = Math.max(0, Math.min(2, level)); Trash.ready();
                for (int i = 0; i < n && !stop; i++) {
                    final int k = i; File f = new File(l.getString(i));
                    cb("onCmp", i + "," + n + ",0");
                    if (!f.isFile() || !Trash.inside(f.getPath())) { skip++; continue; }
                    long s = f.length(), m = f.lastModified();
                    if (Trash.root().getUsableSpace() < s + (50L << 20)) { err = "space"; break; }
                    File t = null;
                    try { t = type.equals("v") ? Compress.video(a, this, f, lv, (x, p) -> cb("onCmp", k + "," + n + "," + p)) : Compress.image(f, lv); } catch (Throwable x) { android.util.Log.w("Monadhif", "compress", x); }
                    if (t == null) { if (!stop) skip++; continue; }
                    // الأصل ما يتحرك إلا بعد ما نتأكد إن الجديد سليم، ولو ما قدرنا نبدّله يرجع مكانه
                    File out = f; if (type.equals("v") && !f.getName().toLowerCase().endsWith(".mp4")) out = Trash.free(new File(f.getParentFile(), f.getName().replaceAll("\\.[^.]+$", "") + ".mp4"));
                    File hold = new File(Trash.tmp(), "o" + System.nanoTime());
                    if (!f.renameTo(hold)) { t.delete(); skip++; continue; }
                    if (!t.renameTo(out)) { hold.renameTo(f); t.delete(); skip++; continue; }
                    out.setLastModified(m); long z = out.length();
                    if (keep) park(hold, f.getPath(), s, m, out.getPath(), z); else { hold.delete(); Hist.add(a, "compress", s - z, 1); }
                    before += s; after += z; ok++; media.add(f.getPath()); if (out != f) media.add(out.getPath());
                    e.forget(Collections.singleton(f.getPath())); e.all.add(new Engine.F(out.getPath(), z, m));
                    String d = sp().getString("cmp", ""); if (d.length() > 400000) d = d.substring(200000);
                    sp().edit().putString("cmp", d + "\n" + out.getPath() + "|" + z).apply();
                }
            } catch (Throwable ignored) {}
            scan(media); busy = false; awake(false); CleanWidget.updateAll(a);
            cb("onCmpDone", before + "," + after + "," + ok + "," + skip + "," + MainActivity.q(stop ? "stop" : err));
        });
    }

    /** الأصل يروح للسلة باسمه ومكانه الأول */
    static void park(File hold, String p, long s, long m, String q, long z) {
        synchronized (Trash.class) {
            try {
                JSONArray idx = Trash.load(); String x = Engine.ext(p);
                String id = Long.toString(System.currentTimeMillis(), 36) + "_" + Integer.toString((int) (Math.random() * 1e9), 36) + "__original" + (x.isEmpty() ? "" : "." + x);
                if (hold.renameTo(new File(Trash.dir(), id))) { idx.put(new JSONObject().put("id", id).put("p", p).put("s", s).put("m", m).put("t", System.currentTimeMillis()).put("k", "compress").put("q", q).put("z", z)); Trash.save(idx); }
            } catch (Exception ignored) {}
        }
    }

    // ===== الخزنة =====
    @JavascriptInterface
    public String vaultState() {
        try { return new JSONObject().put("made", Vault.key(a) != null).put("open", Vault.open()).put("wait", Math.max(0, (Vault.sp(a).getLong("until", 0) - System.currentTimeMillis()) / 1000)).toString(); } catch (Exception e) { return "{}"; }
    }
    @JavascriptInterface
    public void vaultMake(String pin) { bg(() -> { boolean r = false; try { r = Vault.create(a, pin); } catch (Throwable t) { android.util.Log.w("Monadhif", "vault", t); } if (r) secure(true); cb("onVault", r ? "0" : "-2"); }); }
    @JavascriptInterface
    public void vaultOpen(String pin) { bg(() -> { int r = -2; try { r = Vault.unlock(a, pin, null); } catch (Throwable t) { android.util.Log.w("Monadhif", "vault", t); } if (r == 0) secure(true); cb("onVault", "" + r); }); }
    @JavascriptInterface
    public void vaultChange(String old, String pin) { bg(() -> { int r = -2; try { r = Vault.change(a, old, pin); } catch (Throwable ignored) {} cb("onVaultPin", "" + r); }); }
    @JavascriptInterface
    public void vaultLock() { lockVault(); }

    void wipeView() { File[] l = new File(a.getCacheDir(), "v").listFiles(); if (l != null) for (File f : l) f.delete(); }
    void lockVault() { if (!Vault.open() || busyVault) return; Vault.lock(); wipeView(); secure(false); cb("onVaultLocked", ""); }
    volatile boolean busyVault = false;

    @JavascriptInterface
    public void vaultList() { bg(() -> cb("onVaultList", (Vault.open() ? Vault.list() : new JSONArray()).toString())); }

    @JavascriptInterface
    public void vaultAdd(String json) {
        if (!Vault.open() || busyVault) return; busyVault = true; awake(true);
        bg(() -> {
            int n = 0, bad = 0; Set<String> gone = new HashSet<>();
            try {
                JSONArray l = new JSONArray(json);
                for (int i = 0; i < l.length(); i++) {
                    cb("onDelProg", "" + i * 100 / l.length()); File f = new File(l.getString(i));
                    if (f.isFile() && Trash.inside(f.getPath()) && Trash.root().getUsableSpace() > f.length() + (30L << 20) && Vault.add(f, thumb(f.getPath(), 220))) { n++; gone.add(f.getPath()); } else bad++;
                }
            } catch (Throwable ignored) {}
            if (a.eng != null) a.eng.forget(gone);
            scan(new ArrayList<>(gone)); busyVault = false; awake(false); cb("onVaultAdded", n + "," + bad);
            if (!a.shown) lockVault();
        });
    }

    @JavascriptInterface
    public void vaultView(String id) {
        bg(() -> {
            String r = "";
            try {
                File f = Vault.file(id); File d = new File(a.getCacheDir(), "v"); d.mkdirs(); wipeView();
                String x = Engine.ext(Vault.meta(f, false).getString("n")); File t = new File(d, System.nanoTime() + "." + x);
                if (Vault.decrypt(f, t)) r = "file://" + t.getPath();
            } catch (Throwable ignored) {}
            cb("onVaultView", MainActivity.q(r));
        });
    }
    @JavascriptInterface public void vaultViewEnd() { wipeView(); }

    @JavascriptInterface
    public void vaultOut(String ids, boolean delete) {
        if (!Vault.open() || busyVault) return; busyVault = true;
        bg(() -> {
            int n = 0; List<String> l = new ArrayList<>();
            try { for (String id : set(ids)) { if (delete) { File f = Vault.file(id); if (f != null && f.delete()) n++; } else { File f = Vault.restore(id); if (f != null) { n++; l.add(f.getPath()); } } } } catch (Throwable ignored) {}
            scan(l); busyVault = false; cb("onVaultOut", n + "," + delete); if (!a.shown) lockVault();
        });
    }

    // ===== مين يقدر يفتح الكاميرا والمايك والموقع =====
    @JavascriptInterface
    public void perms() {
        bg(() -> {
            JSONArray out = new JSONArray(); PackageManager pm = a.getPackageManager();
            try {
                for (PackageInfo p : pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)) {
                    ApplicationInfo ai = p.applicationInfo; if (ai == null || p.requestedPermissions == null || p.packageName.equals(a.getPackageName())) continue;
                    boolean cam = false, mic = false, loc = false, back = false;
                    for (int i = 0; i < p.requestedPermissions.length; i++) {
                        if ((p.requestedPermissionsFlags[i] & PackageInfo.REQUESTED_PERMISSION_GRANTED) == 0) continue;
                        String q = p.requestedPermissions[i];
                        if (q.equals(Manifest.permission.CAMERA)) cam = true;
                        else if (q.equals(Manifest.permission.RECORD_AUDIO)) mic = true;
                        else if (q.equals(Manifest.permission.ACCESS_FINE_LOCATION) || q.equals(Manifest.permission.ACCESS_COARSE_LOCATION)) loc = true;
                        else if (q.equals("android.permission.ACCESS_BACKGROUND_LOCATION")) back = true;
                    }
                    if (Build.VERSION.SDK_INT < 29) back = false;
                    if (!cam && !mic && !loc) continue;
                    boolean sys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                    if (sys && pm.getLaunchIntentForPackage(p.packageName) == null) continue;
                    out.put(new JSONObject().put("pkg", p.packageName).put("n", String.valueOf(pm.getApplicationLabel(ai))).put("icon", MainActivity.iconB64(pm.getApplicationIcon(ai)))
                        .put("cam", cam).put("mic", mic).put("loc", loc).put("back", loc && back).put("sys", sys));
                }
            } catch (Throwable ignored) {}
            cb("onPerms", out.toString());
        });
    }

    // ===== البطارية =====
    @JavascriptInterface
    public String battery() {
        try {
            Intent b = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); BatteryManager bm = (BatteryManager) a.getSystemService(Context.BATTERY_SERVICE);
            int lv = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / Math.max(1, b.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
            JSONObject o = new JSONObject().put("lv", lv).put("temp", b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10.0).put("volt", b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0))
                .put("status", b.getIntExtra(BatteryManager.EXTRA_STATUS, 0)).put("plug", b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)).put("health", b.getIntExtra(BatteryManager.EXTRA_HEALTH, 0))
                .put("tech", b.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)).put("cycles", Build.VERSION.SDK_INT >= 34 ? b.getIntExtra("android.os.extra.CYCLE_COUNT", 0) : 0);
            return o.toString();
        } catch (Exception e) { return "{}"; }
    }
    @JavascriptInterface
    public void batterySettings() { a.ui.post(() -> { try { a.startActivity(new Intent(Intent.ACTION_POWER_USAGE_SUMMARY)); } catch (Exception ignored) {} }); }

    // ===== التقرير والتنبيهات =====
    @JavascriptInterface
    public String report() { try { return Hist.report(a).toString(); } catch (Exception e) { return "{\"months\":[],\"total\":0}"; } }
    @JavascriptInterface
    public boolean opt(String k) { return sp().getBoolean(k.equals("full") ? "fullAlert" : "monthRep", true); }
    @JavascriptInterface
    public void setOpt(String k, boolean v) { sp().edit().putBoolean(k.equals("full") ? "fullAlert" : "monthRep", v).apply(); }

    /** حجم كل التطبيقات وبياناتها (يحتاج إذن بيانات الاستخدام) */
    @JavascriptInterface
    public double appsBytes() {
        if (Build.VERSION.SDK_INT < 26 || !a.hasUsage()) return -1;
        try {
            StorageStats s = ((StorageStatsManager) a.getSystemService(Context.STORAGE_STATS_SERVICE)).queryStatsForUser(StorageManager.UUID_DEFAULT, android.os.Process.myUserHandle());
            return s.getAppBytes() + s.getDataBytes();
        } catch (Throwable e) { return -1; }
    }
}
