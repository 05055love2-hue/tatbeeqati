package com.monadhif.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONArray;
import org.json.JSONObject;

/** خزنة الصور: كل ملف مشفّر (AES-256) ومفتاحه مقفول بالرقم السري — برمجة أبو نواف
 *  شكل الملف: MZV1 + iv(16) + مشفّر{ طول الوصف، الوصف، طول المصغّرة، المصغّرة، الملف } + hmac(32) */
public class Vault {
    static final byte[] MAGIC = {'M', 'Z', 'V', '1'};
    static final int ITER = 120000;
    static volatile byte[] enc, mac;
    static final SecureRandom rnd = new SecureRandom();

    static File dir() { return new File(Trash.root(), ".MonadhifVault"); }
    static File keyFile() { return new File(dir(), "key.json"); }
    static SharedPreferences sp(Context c) { return c.getSharedPreferences("vault", 0); }
    static boolean open() { return enc != null; }
    static void lock() { enc = null; mac = null; }

    static JSONObject key(Context c) {
        try { return new JSONObject(Trash.read(keyFile())); } catch (Exception ignored) {}
        try { String s = sp(c).getString("key", null); if (s != null) return new JSONObject(s); } catch (Exception ignored) {}
        return null;
    }

    static byte[] kdf(String pin, byte[] salt, int it) throws Exception {
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(new PBEKeySpec(pin.toCharArray(), salt, it, 256)).getEncoded();
    }

    static byte[] hmac(byte[] k, String s) throws Exception {
        Mac m = Mac.getInstance("HmacSHA256"); m.init(new SecretKeySpec(k, "HmacSHA256")); return m.doFinal(s.getBytes("UTF-8"));
    }

    static byte[] rand(int n) { byte[] b = new byte[n]; rnd.nextBytes(b); return b; }
    static String b64(byte[] b) { return Base64.encodeToString(b, Base64.NO_WRAP); }

    static boolean wrap(Context c, String pin, byte[] master) throws Exception {
        if (!dir().isDirectory() && !dir().mkdirs()) return false;
        try { new File(dir(), ".nomedia").createNewFile(); } catch (Exception ignored) {}
        byte[] salt = rand(16), iv = rand(12);
        Cipher g = Cipher.getInstance("AES/GCM/NoPadding");
        g.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(kdf(pin, salt, ITER), "AES"), new GCMParameterSpec(128, iv));
        String j = new JSONObject().put("v", 1).put("salt", b64(salt)).put("iv", b64(iv)).put("it", ITER).put("k", b64(g.doFinal(master))).toString();
        if (!Trash.write(keyFile(), j.getBytes("UTF-8"))) return false;
        return sp(c).edit().putString("key", j).putInt("bad", 0).putLong("until", 0).commit();
    }

    static byte[] unwrap(Context c, String pin) throws Exception {
        JSONObject o = key(c);
        if (o == null) return null;
        Cipher g = Cipher.getInstance("AES/GCM/NoPadding");
        g.init(Cipher.DECRYPT_MODE, new SecretKeySpec(kdf(pin, Base64.decode(o.getString("salt"), 0), o.getInt("it")), "AES"), new GCMParameterSpec(128, Base64.decode(o.getString("iv"), 0)));
        try { return g.doFinal(Base64.decode(o.getString("k"), 0)); } catch (javax.crypto.AEADBadTagException e) { return null; }
    }

    static void use(byte[] master) throws Exception { mac = hmac(master, "mac"); enc = hmac(master, "enc"); }

    static boolean create(Context c, String pin) throws Exception {
        if (key(c) != null || !pin.matches("\\d{4,8}")) return false;
        byte[] m = rand(32);
        if (!wrap(c, pin, m)) return false;
        use(m); return true;
    }

    /** صفر = انفتحت، -1 = الرقم غلط، أكبر من صفر = انتظر كذا ثانية */
    static synchronized int unlock(Context c, String pin, byte[][] out) throws Exception {
        SharedPreferences s = sp(c); long now = System.currentTimeMillis(), until = s.getLong("until", 0);
        if (until > now) return (int) Math.min(3600, (until - now) / 1000 + 1);
        byte[] m = unwrap(c, pin);
        if (m == null) {
            int bad = s.getInt("bad", 0) + 1; long w = bad < 5 ? 0 : Math.min(3600, 30L << Math.min(7, bad - 5));
            s.edit().putInt("bad", bad).putLong("until", w == 0 ? 0 : now + w * 1000).commit();
            return w == 0 ? -1 : (int) w;
        }
        s.edit().putInt("bad", 0).putLong("until", 0).apply();
        if (!keyFile().isFile()) { dir().mkdirs(); Trash.write(keyFile(), key(c).toString().getBytes("UTF-8")); }
        if (out != null) out[0] = m;
        use(m); return 0;
    }

    static int change(Context c, String old, String pin) throws Exception {
        if (!pin.matches("\\d{4,8}")) return -2;
        byte[][] m = new byte[1][];
        int r = unlock(c, old, m);
        return r != 0 ? r : wrap(c, pin, m[0]) ? 0 : -2;
    }

    static Cipher ctr(int mode, byte[] iv) throws Exception {
        Cipher x = Cipher.getInstance("AES/CTR/NoPadding"); x.init(mode, new SecretKeySpec(enc, "AES"), new IvParameterSpec(iv)); return x;
    }
    static Mac mac() throws Exception { Mac m = Mac.getInstance("HmacSHA256"); m.init(new SecretKeySpec(mac, "HmacSHA256")); return m; }
    static byte[] i4(int n) { return new byte[]{(byte) (n >> 24), (byte) (n >> 16), (byte) (n >> 8), (byte) n}; }

    static void full(InputStream in, byte[] b) throws IOException {
        int o = 0, n; while (o < b.length) { n = in.read(b, o, b.length - o); if (n < 0) throw new IOException("eof"); o += n; }
    }

    static void sink(OutputStream o, Cipher x, Mac m, byte[] b, int n) throws Exception {
        byte[] c = x.update(b, 0, n); if (c != null && c.length > 0) { o.write(c); m.update(c); }
    }

    /** يشفّر الملف، ويتأكد إنه يرجع مثل الأصل بالضبط، وبعدها بس يحذف الأصل */
    static boolean add(File f, byte[] thumb) {
        File t = null;
        try {
            byte[] iv = rand(16), id = rand(9);
            t = new File(dir(), "t" + System.nanoTime() + ".part");
            Cipher x = ctr(Cipher.ENCRYPT_MODE, iv); Mac m = mac(); m.update(iv);
            byte[] meta = new JSONObject().put("n", f.getName()).put("p", f.getPath()).put("s", f.length()).put("m", f.lastModified()).put("a", System.currentTimeMillis()).toString().getBytes("UTF-8");
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            try (FileOutputStream o = new FileOutputStream(t); InputStream in = new FileInputStream(f)) {
                o.write(MAGIC); o.write(iv);
                sink(o, x, m, i4(meta.length), 4); sink(o, x, m, meta, meta.length); sink(o, x, m, i4(thumb.length), 4); sink(o, x, m, thumb, thumb.length);
                byte[] b = new byte[131072]; int n;
                while ((n = in.read(b)) > 0) { d.update(b, 0, n); sink(o, x, m, b, n); }
                o.write(m.doFinal()); o.getFD().sync();
            }
            MessageDigest e = MessageDigest.getInstance("SHA-256");
            if (!check(t) || !body(t, null, e) || !Arrays.equals(d.digest(), e.digest())) { t.delete(); return false; }
            StringBuilder s = new StringBuilder(); for (byte b : id) s.append(String.format("%02x", b));
            File z = new File(dir(), s + ".mzv");
            if (!t.renameTo(z)) { t.delete(); return false; }
            if (!f.delete()) { z.delete(); return false; }
            return true;
        } catch (Throwable e) { android.util.Log.w("Monadhif", "vault", e); if (t != null) t.delete(); return false; }
    }

    static boolean check(File f) throws Exception {
        long left = f.length() - 4 - 32; if (left < 24) return false;
        Mac m = mac(); byte[] b = new byte[131072], h = new byte[4], want = new byte[32];
        try (InputStream in = new FileInputStream(f)) {
            full(in, h); if (!Arrays.equals(h, MAGIC)) return false;
            while (left > 0) { int n = in.read(b, 0, (int) Math.min(b.length, left)); if (n < 0) return false; m.update(b, 0, n); left -= n; }
            full(in, want);
        }
        return MessageDigest.isEqual(want, m.doFinal());
    }

    static class In extends InputStream {
        final InputStream in; final Cipher x; long left;
        In(File f) throws Exception {
            in = new BufferedInputStream(new FileInputStream(f), 131072); byte[] h = new byte[4], iv = new byte[16];
            full(in, h); full(in, iv); left = f.length() - 4 - 16 - 32; x = ctr(Cipher.DECRYPT_MODE, iv);
        }
        @Override public int read() throws IOException { byte[] b = new byte[1]; return read(b, 0, 1) < 0 ? -1 : b[0] & 255; }
        @Override public int read(byte[] b, int o, int l) throws IOException {
            if (left <= 0) return -1; if (l == 0) return 0;
            int n = in.read(b, o, (int) Math.min(l, left)); if (n < 0) return -1; left -= n;
            try { x.update(b, o, n, b, o); } catch (Exception e) { throw new IOException(e); }
            return n;
        }
        byte[] part(int max) throws IOException {
            byte[] q = new byte[4]; full(this, q); int n = (q[0] & 255) << 24 | (q[1] & 255) << 16 | (q[2] & 255) << 8 | q[3] & 255;
            if (n < 0 || n > max) throw new IOException("bad"); byte[] b = new byte[n]; full(this, b); return b;
        }
        @Override public void close() throws IOException { in.close(); }
    }

    static JSONObject meta(File f, boolean thumb) throws Exception {
        try (In in = new In(f)) {
            JSONObject o = new JSONObject(new String(in.part(65536), "UTF-8")).put("id", f.getName());
            if (thumb) { byte[] t = in.part(1 << 20); o.put("t", t.length == 0 ? "" : "data:image/jpeg;base64," + b64(t)); }
            return o;
        }
    }

    static boolean body(File f, OutputStream o, MessageDigest d) throws Exception {
        try (In in = new In(f)) {
            in.part(65536); in.part(1 << 20); byte[] b = new byte[131072]; int n;
            while ((n = in.read(b, 0, b.length)) > 0) { if (o != null) o.write(b, 0, n); if (d != null) d.update(b, 0, n); }
            return in.left == 0;
        }
    }

    static File file(String id) { return id.matches("[0-9a-f]{18}\\.mzv") ? new File(dir(), id) : null; }

    static JSONArray list() {
        JSONArray a = new JSONArray(); File[] l = dir().listFiles();
        if (l != null) for (File f : l) if (file(f.getName()) != null) try { a.put(meta(f, true)); } catch (Throwable ignored) {}
        return a;
    }

    static boolean decrypt(File f, File to) {
        try {
            if (!check(f)) return false;
            try (FileOutputStream o = new FileOutputStream(to)) { if (!body(f, o, null)) { to.delete(); return false; } o.getFD().sync(); }
            return true;
        } catch (Throwable e) { to.delete(); return false; }
    }

    /** يرجّع الملف لمكانه الأصلي */
    static File restore(String id) {
        File f = file(id); if (f == null || !f.isFile()) return null;
        try {
            JSONObject o = meta(f, false); String p = o.getString("p");
            File to = Trash.free(new File(Trash.inside(p) ? p : Trash.root() + "/Pictures/" + new File(o.getString("n")).getName()));
            to.getParentFile().mkdirs();
            Trash.ready(); File t = new File(Trash.tmp(), "v" + System.nanoTime());
            if (!decrypt(f, t) || t.length() != o.getLong("s") || !t.renameTo(to)) { t.delete(); return null; }
            to.setLastModified(o.getLong("m")); f.delete(); return to;
        } catch (Throwable e) { return null; }
    }
}
