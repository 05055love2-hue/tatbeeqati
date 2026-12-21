package sa.abunawaf.shell;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.SystemClock;

import java.util.Locale;

/**
 * بلوتوث شاشات FYT (معالج UIS7862 / UIS8581، برامج الشاشة com.syu.ms و com.syu.bt، وبلوتوثها نوع Blink) • برمجة أبو نواف
 *
 * في هالشاشات الجوال يشبك على قطعة بلوتوث منفصلة، فأندرويد ما يشوف الأغنية ولا فيه مشغّل (MediaSession).
 * برنامج الشاشة com.syu.ms فيه خدمة (com.syu.ms.toolkit) يكلّمها برنامج البلوتوث نفسه، بدون أي إذن:
 *   IRemoteToolkit.getRemoteModule(2) = وحدة البلوتوث
 *   IRemoteModule.register(callback, code, now) = يرسل لنا كل تغيير في المعلومة رقم code
 *   IRemoteModule.cmd(code, ...) = أمر (0 السابق، 1 التالي، 2 تشغيل/إيقاف)
 * المعلومات: 0 اسم الأغنية، 1 الفنان، 26 الألبوم، 2 المدة، 28 وين وصل، 13 الحالة (1 شغّال)، 34 صوت البلوتوث (0 فاصل)، 9 حالة الجوال.
 * أرقام الأوامر الداخلية (transaction) نقراها من كود برنامج الشاشة نفسه إذا قدرنا، وإلا نستخدم المعروفة.
 *
 * ما يشتغل إلا إذا الشاشة فيها com.syu.ms. في باقي الشاشات (مثل hzbhd) ما يسوي أي شي.
 * والتقرير ما يطلع من الشاشة إلا لما صاحبها يضغط «أرسل الفحص»، والأرقام والأسماء (غير اسم الأغنية) تنخفى.
 */
final class FytBt implements ServiceConnection {
    static final String MS = "com.syu.ms", BT = "com.syu.bt";
    private static final String D_TOOLKIT = "com.syu.ipc.IRemoteToolkit";
    private static final String D_MODULE = "com.syu.ipc.IRemoteModule";
    private static final String D_CALLBACK = "com.syu.ipc.IModuleCallback";
    private static final int M_BT = 2;
    static final int U_TITLE = 0, U_ARTIST = 1, U_TOTAL = 2, U_PHONE = 9, U_STATE = 13, U_ALBUM = 26, U_TIME = 28, U_A2DP = 34;
    /** نسمع المعلومات من 0 إلى 60: المعروفة نستخدمها، والباقي بس نسجّل شكله في الفحص عشان نعرف وش ترسل الشاشة */
    private static final int MAX_CODE = 60;

    // أرقام الأوامر الداخلية (تتعدّل من كود الشاشة لو لقيناها)
    private int txModule = 1, txCmd = 1, txReg = 3, txUnreg = 4, txUpdate = 1;
    private String txFrom = "المعروفة";

    volatile String title = "", artist = "", album = "";
    volatile long durMs = -1, posMs = -1;
    volatile int playState = -1, a2dp = -1, phone = -1;
    volatile long titleAt = 0, lastAt = 0;
    volatile int got = 0;
    volatile String state = "ما بدأ";

    private final Context ctx;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Callback cb = new Callback();
    private volatile IBinder tk, mod;
    private boolean bound, closed;
    /** آخر شكل لكل معلومة (للفحص بس) */
    private final java.util.TreeMap<Integer, String> seen = new java.util.TreeMap<>();

    private FytBt(Context c) { ctx = c.getApplicationContext(); }

    /** هل الشاشة FYT؟ (فيها برنامج com.syu.ms) */
    static boolean present(Context c) {
        try { c.getPackageManager().getPackageInfo(MS, 0); return true; } catch (Throwable e) { return false; }
    }

    /** يبدأ لو الشاشة FYT، وإلا يرجّع null */
    static FytBt start(Context c) {
        if (!present(c)) return null;
        FytBt f = new FytBt(c);
        try { f.readTx(); f.bind(); } catch (Throwable e) { f.state = "خطأ " + e; }
        return f;
    }

    /** نقرأ أرقام الأوامر الداخلية من كود برنامج البلوتوث أو برنامج الشاشة، عشان ما نعتمد على تخمين */
    private void readTx() {
        for (String p : new String[]{BT, MS}) {
            try {
                ClassLoader cl = ctx.createPackageContext(p, Context.CONTEXT_INCLUDE_CODE | Context.CONTEXT_IGNORE_SECURITY).getClassLoader();
                Class<?> sm = Class.forName(D_MODULE + "$Stub", false, cl);
                int c = fld(sm, "TRANSACTION_cmd"), r = fld(sm, "TRANSACTION_register"), u = fld(sm, "TRANSACTION_unregister");
                if (c <= 0 || r <= 0) continue;
                txCmd = c; txReg = r; if (u > 0) txUnreg = u;
                try { int m = fld(Class.forName(D_TOOLKIT + "$Stub", false, cl), "TRANSACTION_getRemoteModule"); if (m > 0) txModule = m; } catch (Throwable ignored) {}
                try { int m = fld(Class.forName(D_CALLBACK + "$Stub", false, cl), "TRANSACTION_update"); if (m > 0) txUpdate = m; } catch (Throwable ignored) {}
                txFrom = "من كود " + p;
                return;
            } catch (Throwable ignored) {}
        }
    }

    private static int fld(Class<?> c, String n) {
        try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); return f.getInt(null); } catch (Throwable e) { return -1; }
    }

    private final IBinder.DeathRecipient death = new IBinder.DeathRecipient() {
        public void binderDied() {
            state = "برنامج الشاشة رجع اشتغل من جديد";
            ui.postDelayed(new Runnable() { public void run() { if (!closed) { unbind(); bind(); } } }, 3000);
        }
    };

    private void bind() {
        boolean ok = false;
        try {
            Intent i = new Intent("com.syu.ms.toolkit");
            i.setPackage(MS);
            ok = ctx.bindService(i, this, Context.BIND_AUTO_CREATE);
        } catch (Throwable ignored) {}
        if (!ok) {
            try { ctx.unbindService(this); } catch (Throwable ignored) {}
            try {
                Intent e = new Intent();
                e.setComponent(new ComponentName(MS, "app.ToolkitService"));
                ok = ctx.bindService(e, this, Context.BIND_AUTO_CREATE);
            } catch (Throwable ignored) {}
        }
        bound = ok;
        state = ok ? "يتصل" : "ما قدر يتصل بخدمة الشاشة";
    }

    private void unbind() {
        IBinder m = mod, t = tk;
        mod = tk = null;
        if (m != null) for (int c = 0; c <= MAX_CODE; c++) reg(m, false, c);
        if (t != null) try { t.unlinkToDeath(death, 0); } catch (Throwable ignored) {}
        if (bound) { try { ctx.unbindService(this); } catch (Throwable ignored) {} bound = false; }
    }

    void close() { closed = true; ui.removeCallbacksAndMessages(null); unbind(); state = "مقفول"; }

    @Override public void onServiceConnected(ComponentName name, IBinder service) {
        try { service.linkToDeath(death, 0); } catch (Throwable ignored) {}
        IBinder m = module(service);
        tk = service; mod = m;
        if (m != null) for (int c = 0; c <= MAX_CODE; c++) reg(m, true, c);
        state = m != null ? "متصل" : "خدمة الشاشة ما ردّت";
    }

    @Override public void onServiceDisconnected(ComponentName name) { tk = mod = null; state = "انفصل"; }

    private IBinder module(IBinder t) {
        Parcel d = Parcel.obtain(), r = Parcel.obtain();
        try {
            d.writeInterfaceToken(D_TOOLKIT);
            d.writeInt(M_BT);
            t.transact(txModule, d, r, 0);
            r.readException();
            return r.readStrongBinder();
        } catch (Throwable e) {
            state = "خطأ " + e;
            return null;
        } finally { d.recycle(); r.recycle(); }
    }

    private void reg(IBinder m, boolean on, int code) {
        Parcel d = Parcel.obtain();
        try {
            d.writeInterfaceToken(D_MODULE);
            d.writeStrongBinder(cb);
            d.writeInt(code);
            if (on) d.writeInt(1);
            m.transact(on ? txReg : txUnreg, d, null, IBinder.FLAG_ONEWAY);
        } catch (Throwable ignored) {
        } finally { d.recycle(); }
    }

    /** هل وصلنا شي من الشاشة؟ */
    boolean live() { return mod != null && got > 0; }

    /** فيه أغنية من الجوال على بلوتوث الشاشة؟
     *  بعض شاشات FYT (مثل شاشة jź) ترسل معلومة صوت البلوتوث (34) = 0 دايم حتى والأغنية شغّالة، فما نعتمد عليها.
     *  الشاشة نفسها تمسح الاسم (ترسل null) لما الجوال يفصل، فالاسم لحاله يكفي */
    boolean hasSong() { return mod != null && title != null && title.trim().length() > 0; }

    /** حالات الجوال اللي معناها شابك (2 شابك، و 3 و 4 و 5 و 7 غالبًا مكالمات) */
    private boolean phoneOn() { return phone == 2 || phone == 3 || phone == 4 || phone == 5 || phone == 7; }

    /** الجوال شابك؟ (صوت البلوتوث، أو حالة الجوال، أو جت أغنية) */
    boolean connected() { return mod != null && (a2dp == 2 || phoneOn() || hasSong()); }

    /** متصلين بخدمة الشاشة (نقدر نرسل أوامر) */
    boolean bound() { return mod != null; }

    /** أوامر التشغيل: next / prev / play / pause / غيرها = تشغيل وإيقاف. يرجّع false لو ما فيه اتصال */
    boolean ctl(String cmd) {
        IBinder m = mod;
        if (m == null) return false;
        int code;
        if ("next".equals(cmd)) code = 1;
        else if ("prev".equals(cmd)) code = 0;
        else if ("play".equals(cmd)) { if (playState == 1) return true; code = 2; }
        else if ("pause".equals(cmd)) { if (playState == 0) return true; code = 2; }
        else code = 2;
        Parcel d = Parcel.obtain();
        try {
            d.writeInterfaceToken(D_MODULE);
            d.writeInt(code);
            d.writeIntArray(null);
            d.writeFloatArray(null);
            d.writeStringArray(null);
            m.transact(txCmd, d, null, IBinder.FLAG_ONEWAY);
            log("زر " + cmd + " -> أمر " + code);
            return true;
        } catch (Throwable e) {
            log("زر " + cmd + " خطأ " + e);
            return false;
        } finally { d.recycle(); }
    }

    private void onUpdate(int code, int[] ints, String[] strs) {
        String s = strs != null && strs.length > 0 ? strs[0] : null;
        boolean hasI = ints != null && ints.length > 0;
        int v = hasI ? ints[0] : Integer.MIN_VALUE;
        switch (code) {
            case U_TITLE: title = s == null ? "" : s.trim(); titleAt = System.currentTimeMillis(); break;
            case U_ARTIST: artist = s == null ? "" : s.trim(); break;
            case U_ALBUM: album = s == null ? "" : s.trim(); break;
            case U_TOTAL: if (hasI) durMs = v; break;
            case U_TIME: if (hasI) posMs = v; break;
            case U_STATE: if (hasI) playState = v; break;
            case U_PHONE: if (hasI) phone = v; break;
            case U_A2DP:
                // نمسح الاسم بس لو صوت البلوتوث كان شابك وفصل (بعض الشاشات ترسل 0 دايم)
                if (hasI) { int was = a2dp; a2dp = v; if (v == 0 && was == 2) { title = artist = album = ""; posMs = durMs = -1; playState = 0; } }
                break;
            default: break;
        }
        got++;
        lastAt = SystemClock.elapsedRealtime();
        // للفحص: شكل المعلومة بس (الأرقام والأسماء تنخفى، غير اسم الأغنية والفنان والألبوم)
        StringBuilder sh = new StringBuilder();
        if (hasI) sh.append("أرقام ").append(ints.length == 1 ? String.valueOf(v) : java.util.Arrays.toString(ints.length > 6 ? java.util.Arrays.copyOf(ints, 6) : ints));
        if (strs != null && strs.length > 0) {
            if (sh.length() > 0) sh.append(" · ");
            sh.append("نصوص ").append(strs.length).append(": ");
            for (int k = 0; k < Math.min(strs.length, 3); k++) {
                String x = strs[k];
                boolean open = code == U_TITLE || code == U_ARTIST || code == U_ALBUM;
                sh.append(k > 0 ? " | " : "").append(x == null ? "null" : open ? cut(x) : shape(x));
            }
        }
        String tm = new java.text.SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new java.util.Date());
        synchronized (seen) { seen.put(code, tm + " " + sh); }
        // سجل آخر التغييرات (بدون الوقت 28 اللي يتكرر كل ثانية)، عشان نشوف وش صار وقت التشغيل مو بس آخر شي
        if (code != U_TIME) { String line = tm + " " + code + ": " + sh; synchronized (hist) { hist.add(line); while (hist.size() > 60) hist.removeFirst(); } }
        if (code == U_TITLE && s != null && s.trim().length() > 0) lastTitle = tm + " " + cut(s.trim());
    }

    private final java.util.LinkedList<String> hist = new java.util.LinkedList<>();
    private volatile String lastTitle = "";

    private static String cut(String x) { return x.length() > 60 ? x.substring(0, 60) + "…" : x; }

    /** شكل النص بدون محتواه: كم خانة وكم منها أرقام */
    static String shape(String x) {
        int dg = 0, ar = 0, en = 0;
        for (int k = 0; k < x.length(); k++) {
            char ch = x.charAt(k);
            if (Character.isDigit(ch)) dg++;
            else if (ch >= 0x600 && ch <= 0x6ff) ar++;
            else if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')) en++;
        }
        return x.isEmpty() ? "فاضي" : "[" + x.length() + " خانة: أرقام " + dg + "، عربي " + ar + "، إنجليزي " + en + (x.indexOf(':') >= 0 ? "، فيه :" : "") + (x.startsWith("+") ? "، يبدأ بـ +" : "") + "]";
    }

    private final java.util.LinkedList<String> logs = new java.util.LinkedList<>();
    private void log(String x) {
        synchronized (logs) { logs.add(new java.text.SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new java.util.Date()) + " " + x); while (logs.size() > 20) logs.removeFirst(); }
    }

    /** نص الفحص: حالة الاتصال وكل معلومة وصلت وشكلها */
    String report() {
        StringBuilder sb = new StringBuilder();
        sb.append("===== شاشة FYT (com.syu.ms) =====\n");
        sb.append("الاتصال: ").append(state).append(" · أرقام الأوامر ").append(txFrom)
          .append(" (").append(txModule).append('/').append(txCmd).append('/').append(txReg).append('/').append(txUnreg).append('/').append(txUpdate).append(")\n");
        sb.append("وصلنا ").append(got).append(" رسالة").append(lastAt > 0 ? "، آخرها قبل " + ((SystemClock.elapsedRealtime() - lastAt) / 1000) + " ثانية" : "").append('\n');
        sb.append("الأغنية: ").append(title.isEmpty() ? "—" : cut(title)).append(" · الفنان: ").append(artist.isEmpty() ? "—" : cut(artist))
          .append(" · الحالة ").append(playState).append(" · صوت البلوتوث ").append(a2dp).append(" · الجوال ").append(phone)
          .append(" · ").append(posMs / 1000).append('/').append(durMs / 1000).append(" ث\n");
        sb.append("آخر اسم أغنية وصل: ").append(lastTitle.isEmpty() ? "ما وصل ولا اسم" : lastTitle).append('\n');
        synchronized (seen) { for (java.util.Map.Entry<Integer, String> e : seen.entrySet()) sb.append("  ").append(e.getKey()).append(": ").append(e.getValue()).append('\n'); }
        sb.append("آخر التغييرات:\n");
        synchronized (hist) { for (String x : hist) sb.append("  ").append(x).append('\n'); }
        synchronized (logs) { for (String x : logs) sb.append("  ").append(x).append('\n'); }
        try {
            android.content.pm.PackageInfo pi = ctx.getPackageManager().getPackageInfo(BT, android.content.pm.PackageManager.GET_ACTIVITIES);
            sb.append("برنامج البلوتوث ").append(BT).append(" v").append(pi.versionName).append('\n');
            if (pi.activities != null) for (android.content.pm.ActivityInfo a : pi.activities) if (a.exported) sb.append("  صفحة ").append(a.name).append('\n');
        } catch (Throwable e) { sb.append("برنامج ").append(BT).append(": ما لقيته\n"); }
        return sb.toString();
    }

    /** يفتح صفحة موسيقى البلوتوث في برنامج البلوتوث (بدل صفحة الاتصال). يرجّع false لو ما لقاها */
    boolean openMusic() {
        try {
            android.content.pm.PackageInfo pi = ctx.getPackageManager().getPackageInfo(BT, android.content.pm.PackageManager.GET_ACTIVITIES);
            if (pi.activities == null) return false;
            String best = null;
            int bs = 0;
            for (android.content.pm.ActivityInfo a : pi.activities) {
                if (!a.exported) continue;
                String n = a.name.toLowerCase(Locale.ROOT);
                int sc = n.matches(".*(btav|bt_av|btmusic|bt_music|a2dp).*") ? 3 : n.matches(".*(music|\\.av[a-z]*|avact|actav).*") ? 2 : 0;
                if (n.matches(".*(phone|call|dial|contact|book|record|pair|set).*")) sc = 0;
                if (sc > bs) { bs = sc; best = a.name; }
            }
            if (best == null) return false;
            Intent i = new Intent().setComponent(new ComponentName(BT, best)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            log("فتحت صفحة " + best);
            return true;
        } catch (Throwable e) { log("فتح صفحة الموسيقى خطأ " + e); return false; }
    }

    private final class Callback extends Binder {
        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
            if (code == INTERFACE_TRANSACTION) { if (reply != null) reply.writeString(D_CALLBACK); return true; }
            if (code == txUpdate) {
                try {
                    data.enforceInterface(D_CALLBACK);
                    int c = data.readInt();
                    int[] ints = data.createIntArray();
                    data.createFloatArray();
                    String[] strs = data.createStringArray();
                    onUpdate(c, ints, strs);
                } catch (Throwable ignored) {}
                return true;
            }
            try { return super.onTransact(code, data, reply, flags); } catch (Throwable e) { return false; }
        }
    }
}
