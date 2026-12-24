package sa.abunawaf.shell;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.Inflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** مجموعات الأيقونات اللي يضيفها السايق من عنده: ملف مضغوط أو مجلد صور. تنحفظ في شاشته هو بس • برمجة أبو نواف */
final class IconSet {
    static final int MAX = 1500, MAX_BYTES = 8 << 20;

    static File root(Context c) { return new File(c.getFilesDir(), "iconsets"); }
    static File dir(Context c, String id) { return new File(root(c), id.replaceAll("[^0-9]", "")); }

    // ---------- الإضافة ----------
    private static final class Item { String names; int size; boolean dark; int file; String show; }
    private final Context c; private final File out; private final Map<String, Item> items = new HashMap<>(); private int files = 0, seen = 0;
    private IconSet(Context c, File out) { this.c = c; this.out = out; }

    /** يرجع {id, n} أو null إذا ما لقى صور */
    static JSONObject add(Context c, Uri u, boolean tree) {
        String id = String.valueOf(System.currentTimeMillis()); File d = dir(c, id);
        try {
            if (!d.mkdirs()) return null;
            IconSet s = new IconSet(c, d); String name;
            if (tree) { String doc = DocumentsContract.getTreeDocumentId(u); name = doc.substring(Math.max(doc.lastIndexOf('/'), doc.lastIndexOf(':')) + 1); s.walk(u, doc, "", 0); }
            else {
                name = title(c, u);
                try (InputStream i = new BufferedInputStream(c.getContentResolver().openInputStream(u))) {
                    i.mark(8); int a = i.read(), b = i.read(); i.reset();
                    if (a == 'P' && b == 'K') s.zip(i, "", 0); else s.image(name, read(i));
                }
                name = name.replaceFirst("(?i)\\.zip$", "");
            }
            if (s.items.isEmpty()) { drop(d); return null; }
            JSONArray l = new JSONArray(); Set<String> keep = new LinkedHashSet<>();
            List<Item> all = new ArrayList<>(s.items.values());
            java.util.Collections.sort(all, new java.util.Comparator<Item>() { public int compare(Item x, Item y) { return x.show.compareToIgnoreCase(y.show); } });
            for (Item i : all) { l.put(new JSONObject().put("f", i.file).put("k", i.names).put("n", i.show).put("d", i.dark)); keep.add(i.file + ".png"); }
            File[] fs = d.listFiles(); if (fs != null) for (File f : fs) if (!keep.contains(f.getName())) f.delete();
            save(new File(d, "index.json"), new JSONObject().put("n", name.isEmpty() ? "أيقوناتي" : name).put("l", l).toString().getBytes("UTF-8"));
            return new JSONObject().put("id", id).put("n", all.size());
        } catch (Throwable e) { drop(d); return null; }
    }

    static void drop(File d) { File[] l = d.listFiles(); if (l != null) for (File f : l) f.delete(); d.delete(); }
    static void save(File f, byte[] b) throws Exception { try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); } }

    private static String title(Context c, Uri u) {
        try (Cursor q = c.getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) { if (q != null && q.moveToFirst()) return q.getString(0); } catch (Throwable ignored) {}
        return "";
    }

    private static byte[] read(InputStream i) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n;
        while ((n = i.read(b)) > 0) { o.write(b, 0, n); if (o.size() > MAX_BYTES) return null; }
        return o.toByteArray();
    }

    private static boolean pic(String n) { return n.matches("(?i).*\\.(png|webp|jpe?g)") && !n.contains("__MACOSX") && !n.substring(n.lastIndexOf('/') + 1).startsWith("."); }

    private void zip(InputStream in, String base, int depth) throws Exception {
        // أسماء عربية أو غريبة داخل الملف ما توقف القراءة
        ZipInputStream z = new ZipInputStream(in, Charset.forName("ISO-8859-1"));
        for (ZipEntry e; files < MAX && ++seen < 20000 && (e = z.getNextEntry()) != null; ) {
            if (e.isDirectory()) continue;
            String n = new String(e.getName().getBytes("ISO-8859-1"), "UTF-8");
            if (pic(n)) image(base + n, read(z));
            else if (depth < 2 && n.toLowerCase(Locale.ROOT).endsWith(".zip") && !n.contains("__MACOSX")) zip(new java.io.FilterInputStream(z) { @Override public void close() {} }, base, depth + 1);
        }
    }

    private void walk(Uri tree, String doc, String path, int depth) {
        if (depth > 6) return;
        List<String[]> dirs = new ArrayList<>();
        try (Cursor q = c.getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, doc),
                new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE}, null, null, null)) {
            while (q != null && q.moveToNext() && files < MAX && ++seen < 20000) {
                String id = q.getString(0), n = path + q.getString(1);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(q.getString(2))) { dirs.add(new String[]{id, n + "/"}); continue; }
                boolean zip = n.toLowerCase(Locale.ROOT).endsWith(".zip"); if (!zip && !pic(n)) continue;
                try (InputStream i = c.getContentResolver().openInputStream(DocumentsContract.buildDocumentUriUsingTree(tree, id))) {
                    if (zip) zip(new BufferedInputStream(i), path, 1); else image(n, read(i));
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        for (String[] d : dirs) walk(tree, d[0], d[1], depth + 1);
    }

    private void image(String path, byte[] b) {
        if (b == null || b.length < 60 || files >= MAX) return;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeByteArray(b, 0, b.length, o);
            boolean apple = b.length > 40 && b[12] == 'C' && b[13] == 'g' && b[14] == 'B' && b[15] == 'I';
            int w = apple ? ByteBuffer.wrap(b, 28 + (ByteBuffer.wrap(b, 8, 4).getInt() - 4) + 4, 4).getInt() : o.outWidth;
            int h = apple ? 0 : o.outHeight;
            if (w < 40 || w > 4096 || (!apple && (h < 40 || h > 4096 || w > h * 1.4f || h > w * 1.4f))) return; // مو أيقونة
            Set<String> k = names(path); if (k.isEmpty()) return;
            String low = path.toLowerCase(Locale.ROOT); boolean dark = low.contains("dark") || low.contains("tinted");
            String key = k.iterator().next() + (dark ? "|d" : ""); Item old = items.get(key);
            if (old != null && old.size >= w) return;
            Bitmap m;
            if (apple) m = apple(b); else { o = new BitmapFactory.Options(); o.inSampleSize = Math.max(1, Integer.highestOneBit(Math.max(1, w / 288))); m = BitmapFactory.decodeByteArray(b, 0, b.length, o); }
            Bitmap f = m == null ? null : Icons.fitAny(m); if (f == null) return;
            Item i = new Item(); i.size = w; i.dark = dark; i.file = files++; i.names = join(k); i.show = show(path);
            ByteArrayOutputStream p = new ByteArrayOutputStream(); f.compress(Bitmap.CompressFormat.PNG, 100, p); save(new File(out, i.file + ".png"), p.toByteArray());
            items.put(key, i);
        } catch (Throwable ignored) {}
    }

    /** صور الآيفون الأصلية مضغوطة بطريقة خاصة ما يقراها أندرويد، فنفكها بأنفسنا */
    static Bitmap apple(byte[] b) throws Exception {
        int p = 8, w = 0, h = 0; ByteArrayOutputStream z = new ByteArrayOutputStream();
        while (p + 8 <= b.length) {
            int n = ByteBuffer.wrap(b, p, 4).getInt(); String t = new String(b, p + 4, 4, "US-ASCII"); int d = p + 8; if (n < 0 || d + n > b.length) break;
            if (t.equals("IHDR")) { w = ByteBuffer.wrap(b, d, 4).getInt(); h = ByteBuffer.wrap(b, d + 4, 4).getInt(); if (b[d + 8] != 8 || b[d + 9] != 6 || b[d + 12] != 0) return null; }
            else if (t.equals("IDAT")) z.write(b, d, n); else if (t.equals("IEND")) break;
            p = d + n + 4;
        }
        if (w < 1 || h < 1 || w > 4096 || h > 4096) return null;
        int row = w * 4 + 1; byte[] r = new byte[row * h]; Inflater f = new Inflater(true); f.setInput(z.toByteArray());
        try { for (int o = 0, n; o < r.length && ((n = f.inflate(r, o, r.length - o)) > 0 || !f.finished() && !f.needsInput()); ) o += n; } finally { f.end(); }
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) {
            int s = y * row, ft = r[s];
            for (int i = 1; i < row; i++) {
                int A = i > 4 ? r[s + i - 4] & 255 : 0, B = y > 0 ? r[s + i - row] & 255 : 0, C = i > 4 && y > 0 ? r[s + i - row - 4] & 255 : 0, v = 0;
                if (ft == 1) v = A; else if (ft == 2) v = B; else if (ft == 3) v = (A + B) / 2;
                else if (ft == 4) { int q = A + B - C, a = Math.abs(q - A), e = Math.abs(q - B), g = Math.abs(q - C); v = a <= e && a <= g ? A : e <= g ? B : C; }
                r[s + i] += v;
            }
            for (int x = 0; x < w; x++) {
                int i = s + 1 + x * 4, a = r[i + 3] & 255; if (a == 0) continue;
                px[y * w + x] = a << 24 | Math.min(255, (r[i + 2] & 255) * 255 / a) << 16 | Math.min(255, (r[i + 1] & 255) * 255 / a) << 8 | Math.min(255, (r[i] & 255) * 255 / a);
            }
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
    }

    // ---------- الأسماء ----------
    static String norm(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[أإآ]", "ا").replace('ة', 'ه').replaceAll("[^\\p{L}\\p{N}]", ""); }
    private static String clean(String s) {
        return s.replaceFirst("(?i)\\.(png|webp|jpe?g|app|icon|bundle|appiconset)$", "").replaceAll("(?i)@[23]x|~ipad|~iphone|\\d+(\\.\\d+)?x\\d+(\\.\\d+)?|[-_ ]?\\(\\d+\\)|[-_ ]\\d+$", "")
            .replaceAll("(?i)app[-_ ]?icon|(?<![a-z])(icon|logo|large|small|dark|light|tinted|clear|default|any|ios|copy|image)(?![a-z])", "").replaceAll("^[-_ .]+|[-_ .]+$", "");
    }
    /** كل الأسماء الممكنة للصورة: اسم الملف، وآخر كلمة لو كان مثل com.apple.camera، واسم المجلد لو الملف اسمه AppIcon */
    private static Set<String> names(String path) {
        Set<String> k = new LinkedHashSet<>(); String[] ps = path.split("/");
        for (int i = ps.length - 1; i >= 0 && k.isEmpty(); i--) {
            String n = clean(ps[i]); String a = norm(n); if (a.length() < 1 || a.matches("\\d+")) continue;
            k.add(a);
            if (n.matches("(?i)[a-z0-9_-]+(\\.[a-z0-9_-]+){2,}")) k.add(norm(n.substring(n.lastIndexOf('.') + 1)));
        }
        return k;
    }
    private static String show(String path) {
        String[] ps = path.split("/");
        for (int i = ps.length - 1; i >= 0; i--) { String n = clean(ps[i]); if (!norm(n).isEmpty() && !norm(n).matches("\\d+")) return n; }
        return path;
    }
    private static String join(Set<String> s) { StringBuilder b = new StringBuilder("|"); for (String x : s) b.append(x).append('|'); return b.toString(); }

    private static final String[][] KINDS = {
        {"phone", "phone", "mobilephone", "dialer", "calls", "الهاتف"}, {"msg", "messages", "message", "mobilesms", "sms", "imessage", "الرسائل"}, {"cam", "camera", "الكاميرا"},
        {"cal", "calendar", "mobilecal", "التقويم"}, {"clock", "clock", "mobiletimer", "الساعه"}, {"calc", "calculator", "الحاسبه"}, {"cont", "contacts", "mobileaddressbook", "addressbook", "people"},
        {"photos", "photos", "mobileslideshow", "gallery", "الصور"}, {"files", "files", "documentsapp", "filemanager", "الملفات"}, {"set", "settings", "preferences", "الاعدادات"},
        {"maps", "maps", "applemaps", "googlemaps", "الخرائط"}, {"mail", "mail", "mobilemail", "email", "gmail"}, {"store", "appstore", "playstore", "googleplay"}, {"music", "music", "applemusic", "الموسيقي", "الموسيقى"},
        {"note", "notes", "mobilenotes", "keep"}, {"web", "safari", "mobilesafari", "browser"}, {"rec", "voicememos", "recorder"}, {"video", "videos", "tv", "appletv", "video"}, {"radio", "radio", "fm"}, {"bt", "bluetooth"},
        {"wx", "weather", "الطقس"}, {"home", "home", "applehome"},
    };
    private static final String[][] APPS = {
        {"com.whatsapp", "whatsapp", "netwhatsappwhatsapp"}, {"com.whatsapp.w4b", "whatsappbusiness", "whatsapp"}, {"com.google.android.youtube", "youtube"}, {"com.google.android.apps.youtube.music", "youtubemusic"},
        {"com.snapchat.android", "snapchat", "picaboo"}, {"com.zhiliaoapp.musically", "tiktok", "musically"}, {"com.ss.android.ugc.trill", "tiktok"}, {"com.instagram.android", "instagram", "burbn"},
        {"com.twitter.android", "x", "twitter", "tweetie2"}, {"org.telegram.messenger", "telegram", "telegraph"}, {"com.facebook.katana", "facebook"}, {"com.facebook.orca", "messenger"},
        {"com.spotify.music", "spotify", "client"}, {"com.waze", "waze", "iphone"}, {"com.netflix.mediaclient", "netflix"}, {"com.google.android.gm", "gmail"}, {"com.android.chrome", "chrome", "googlechrome"},
        {"com.google.android.googlequicksearchbox", "google", "googlemobile"}, {"com.google.android.apps.maps", "googlemaps"}, {"com.google.android.apps.photos", "googlephotos"}, {"com.anghami", "anghami"}, {"com.google.android.apps.docs", "googledrive", "drive"},
    };

    static JSONObject index(Context c, String id) {
        try { return new JSONObject(Icons.text(new File(dir(c, id), "index.json"))); } catch (Throwable e) { return null; }
    }

    /** الصورة المناسبة للتطبيق: اسمه الخاص أول، ثم وظيفته. -1 إذا ما فيه */
    static int match(JSONArray l, String pkg, String label, String kind) {
        List<String> want = new ArrayList<>();
        for (String[] a : APPS) if (a[0].equals(pkg)) want.addAll(Arrays.asList(a).subList(1, a.length));
        want.add(norm(pkg)); if (!norm(label).isEmpty()) want.add(norm(label));
        if (kind != null) for (String[] k : KINDS) if (k[0].equals(kind)) want.addAll(Arrays.asList(k).subList(1, k.length));
        String[] seg = pkg.split("\\."); String s = norm(seg[seg.length - 1]);
        if (s.length() > 3 && !s.matches("android|app|main|mobile|launcher|client|activity|music|video|player")) want.add(s);
        for (String w : want) for (int d = 0; d < 2; d++) for (int i = 0; i < l.length(); i++) {
            JSONObject o = l.optJSONObject(i);
            if (o != null && o.optBoolean("d") == (d == 1) && o.optString("k").contains("|" + w + "|")) return o.optInt("f", -1);
        }
        return -1;
    }
}
