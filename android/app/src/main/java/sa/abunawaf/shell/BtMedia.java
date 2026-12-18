package sa.abunawaf.shell;

import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.KeyEvent;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONObject;

import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * مشغّل البلوتوث في لانشراتي • برمجة أبو نواف
 * - يعرف إذا الجوال شبك بلوتوث ويقول للواجهة (window.onBt)
 * - يقرأ اسم الأغنية والفنان من مشغّل البلوتوث (بعد ما يفعّل المستخدم الإذن مرة وحدة)
 * - يتحكم بالتشغيل والإيقاف والتالي والسابق
 */
public class BtMedia {
    private static final String TRACK = "android.bluetooth.avrcp-controller.profile.action.TRACK_EVENT";
    private static final String META = "android.bluetooth.avrcp-controller.profile.extra.METADATA";
    private static final String A2DP_SINK = "android.bluetooth.a2dp-sink.profile.action.CONNECTION_STATE_CHANGED";
    private static final String AVRCP_CT = "android.bluetooth.avrcp-controller.profile.action.CONNECTION_STATE_CHANGED";
    // شاشات hzbhd / Autochips: بلوتوثها منفصل عن أندرويد، ويرسل اسم الأغنية بهالرسائل
    private static final String AC = "com.autochips.bluetooth.avrcpct.";
    private static final String AC_MEDIA = AC + "AvrcpCtPlayerUtility.action.ACTION_MEDIA_DATA_UPDATE";
    private static final String AC_PLAY = AC + "AvrcpCtPlayerUtility.action.ACTION_PLAYBACK_DATA_UPDATE";
    private static final String HZ_SONG = "bt_song.title.change.action";
    private static final String HZ_BTAUDIO = "com.hzbhd.intent.action.btaudio";
    private static final String A2DP_OLD = "android.bluetooth.a2dp.action.SINK_STATE_CHANGED";
    private static final String[] WATCH = {
            AC_MEDIA, AC_PLAY,
            AC + "BluetoothAvrcpCtService.action.ACTION_BTMUSIC_INTERACTIVE",
            AC + "BluetoothAvrcpCtService.action.ACTION_BTMUSIC_ACTION_MANAGE",
            AC + "BluetoothAvrcpCtService.action.PASSTHROUGH_COMMAND_CNF",
            AC + "BluetoothAvrcpCtService.action.GET_ELEMENT_ATTRIBUTES",
            AC + "BluetoothAvrcpCtService.action.GET_PLAYER_STATUS",
            "com.autochips.bluetooth.action.BT_UP",
            "autochips.intent.action.CONTROL_A2DP", "autochips.intent.action.CONTROL_DATA",
            "com.hzbhd.android.MCU_KEY_IND_ACTION", "com.hzbhd.intent.action.sourcechange",
            "com.hzbhd.action.autoplaymedia", "ACTION_BTMUSIC_ACTION_MANAGE", "ACTION_BTMUSIC_INTERACTIVE",
            "com.android.music.metachanged", "com.android.music.playstatechanged",
            // رسائل لقيناها في برامج شاشة hzbhd نفسها (من فحص شاشة المستخدم): اسم أغنية البلوتوث وحالته
            HZ_SONG, HZ_BTAUDIO, A2DP_OLD
    };
    private final java.util.LinkedList<String> log = new java.util.LinkedList<>();
    private volatile long acSeen = 0;
    private volatile int acPlay = -1;

    private void logIntent(Intent i) {
        StringBuilder sb = new StringBuilder();
        String a = i.getAction();
        sb.append(new java.text.SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new java.util.Date())).append(' ')
          .append(a == null ? "?" : a.replace(AC, "AC.")).append(" {");
        try {
            android.os.Bundle e = i.getExtras();
            if (e != null) for (String k : e.keySet()) {
                Object v = e.get(k);
                String vs = String.valueOf(v);
                if (v instanceof int[]) vs = java.util.Arrays.toString((int[]) v);
                if (v instanceof byte[]) vs = "bytes" + ((byte[]) v).length;
                sb.append(k.replace(AC, "AC.")).append('=').append(vs.length() > 80 ? vs.substring(0, 80) : vs).append("; ");
            }
        } catch (Exception ignored) {}
        sb.append('}');
        synchronized (log) { log.add(sb.toString()); while (log.size() > 60) log.removeFirst(); }
    }

    private static String extra(Intent i, String suffix) {
        try {
            android.os.Bundle e = i.getExtras();
            if (e != null) for (String k : e.keySet()) if (k.endsWith(suffix)) { Object v = e.get(k); return v == null ? "" : String.valueOf(v); }
        } catch (Exception ignored) {}
        return null;
    }

    /** نفس extra بس يجرّب أكثر من اسم، وبدون فرق بين الحروف الكبيرة والصغيرة (شاشات hzbhd تسمّيها بأشكال مختلفة) */
    private static String extraAny(Intent i, String... names) {
        try {
            android.os.Bundle e = i.getExtras();
            if (e == null) return null;
            for (String n : names) {
                String nl = n.toLowerCase(Locale.ROOT);
                for (String k : e.keySet()) {
                    String kl = k.toLowerCase(Locale.ROOT);
                    if (kl.equals(nl) || kl.endsWith("." + nl) || kl.endsWith("_" + nl)) {
                        Object v = e.get(k);
                        if (v instanceof byte[]) v = new String((byte[]) v, java.nio.charset.StandardCharsets.UTF_8).trim();
                        if (v != null && !String.valueOf(v).isEmpty()) return String.valueOf(v);
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    /** أول نص في الرسالة (لرسالة اسم الأغنية لو ما عرفنا اسم الخانة) */
    private static String firstText(Intent i) {
        try {
            android.os.Bundle e = i.getExtras();
            if (e != null) for (String k : e.keySet()) {
                Object v = e.get(k);
                if (v instanceof CharSequence && v.toString().trim().length() > 0) return v.toString().trim();
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void onBtJs(int st) { ui.post(() -> web.evaluateJavascript("window.onBt&&window.onBt(" + st + ")", null)); }

    private final Activity act;
    private final WebView web;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private BroadcastReceiver rx;
    private volatile String avT = "", avA = "";
    private volatile String btPkg = "";

    /** الواجهة تقول لنا وش برنامج البلوتوث اللي اختاره المستخدم */
    @JavascriptInterface public void setBtPkg(String p) { btPkg = p == null ? "" : p.split("/")[0]; }


    BtMedia(Activity a, WebView w) { act = a; web = w; }

    void attach() {
        web.addJavascriptInterface(this, "BTM");
        startWorker();
        rx = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                String a = i.getAction();
                if (a == null) return;
                for (String w : WATCH) if (w.equals(a)) {
                    logIntent(i);
                    // شاشات hzbhd القديمة: رسالة حالة البلوتوث (2 أو 4 = شابك، 0 = فاصل)
                    if (A2DP_OLD.equals(a)) {
                        int ss = i.getIntExtra("android.bluetooth.a2dp.extra.SINK_STATE", i.getIntExtra(BluetoothProfile.EXTRA_STATE, -1));
                        boolean was = System.currentTimeMillis() - acSeen < 15 * 60 * 1000;
                        if (ss == 0) { acSeen = 0; acPlay = -1; avT = ""; avA = ""; onBtJs(10); }
                        else if (ss == 2 || ss == 4) { acSeen = System.currentTimeMillis(); if (ss == 4) acPlay = 1; if (!was) onBtJs(11); }
                        return;
                    }
                    acSeen = System.currentTimeMillis();
                    String t = extra(i, "MEDIA_TITLE"), ar = extra(i, "MEDIA_ARTIST");
                    if (t == null) t = extra(i, "track");
                    if (ar == null) ar = extra(i, "artist");
                    // أسماء ثانية تستخدمها شاشات hzbhd
                    if (t == null) t = extraAny(i, "SONG_TITLE", "SongTitle", "ID3_TITLE", "ID3_SONG", "title", "song", "currentSong", "current_song");
                    if (ar == null) ar = extraAny(i, "ARTIST_NAME", "artistName", "ID3_ARTIST", "artist_name");
                    if (t == null && HZ_SONG.equals(a)) t = firstText(i);
                    if (t != null && ph(t)) { phSeen = true; t = null; }
                    if (t != null) { avT = t; avA = ar == null || ph(ar) ? "" : ar; }
                    String ps = extra(i, "PLAYBACK_STATUS");
                    if (ps == null) ps = extra(i, "PLAY_STATUS");
                    if (ps == null) ps = extraAny(i, "PLAYSTATE", "PLAY_STATE", "A2DP_PLAY_STATE", "isPlaying", "playing");
                    if (ps != null) {
                        String pv = ps.trim();
                        if (pv.equalsIgnoreCase("true")) acPlay = 1;
                        else if (pv.equalsIgnoreCase("false")) acPlay = 0;
                        else try { acPlay = Integer.parseInt(pv); } catch (Exception ignored) {}
                    }
                    return;
                }
                if (TRACK.equals(a)) {
                    try {
                        Object md = i.getParcelableExtra(META);
                        if (md instanceof MediaMetadata) {
                            MediaMetadata m = (MediaMetadata) md;
                            String tt = s(m.getString(MediaMetadata.METADATA_KEY_TITLE)), aa = s(m.getString(MediaMetadata.METADATA_KEY_ARTIST));
                            if (ph(tt)) phSeen = true;
                            else { avT = tt; avA = ph(aa) ? "" : aa; }
                        }
                    } catch (Exception ignored) {}
                    return;
                }
                int st = -1;
                if (BluetoothDevice.ACTION_ACL_CONNECTED.equals(a)) st = 1;
                else if (BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(a)) st = 0;
                else {
                    int s2 = i.getIntExtra(BluetoothProfile.EXTRA_STATE, -1);
                    if (s2 == BluetoothProfile.STATE_CONNECTED) st = 1;
                    else if (s2 == BluetoothProfile.STATE_DISCONNECTED) st = 0;
                    if (st >= 0) st += A2DP_SINK.equals(a) ? 10 : 20;
                }
                if (st < 0) return;
                final int fs = st;
                ui.post(() -> web.evaluateJavascript("window.onBt&&window.onBt(" + fs + ")", null));
            }
        };
        IntentFilter f = new IntentFilter();
        f.addAction(BluetoothDevice.ACTION_ACL_CONNECTED);
        f.addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED);
        f.addAction(A2DP_SINK);
        f.addAction(AVRCP_CT);
        f.addAction(TRACK);
        for (String w : WATCH) f.addAction(w);
        try {
            if (Build.VERSION.SDK_INT >= 33) act.registerReceiver(rx, f, Context.RECEIVER_EXPORTED);
            else act.registerReceiver(rx, f);
        } catch (Exception ignored) {}
    }

    void destroy() { alive = false; try { act.unregisterReceiver(rx); } catch (Exception ignored) {} }

    /* ===== القراءة في الخلفية =====
       قبل: الواجهة كانت تسأل المشغّل كل ثانية ونص، وكل سؤال يوقّف الشاشة لين يجي الرد
       (ومعه صورة المقطع كاملة). على الشاشات البطيئة هذا اللي كان يعلّق اللمس.
       الحين خيط في الخلفية يقرا ويحفظ، والواجهة تاخذ آخر قراءة على طول بدون ما تنتظر */
    private volatile boolean alive = true;
    private volatile String infoCache = null, ytCache = null, ytCachePkg = "";
    private volatile long infoAsk = 0, ytAsk = 0;
    private Thread worker;

    private void startWorker() {
        if (worker != null) return;
        worker = new Thread(() -> {
            while (alive) {
                try {
                    long now = System.currentTimeMillis();
                    if (now - infoAsk < 8000) infoCache = infoNow();
                    String yp = ytCachePkg;
                    if (now - ytAsk < 8000 && !yp.isEmpty()) { String r = ytInfoNow(yp); if (yp.equals(ytCachePkg)) ytCache = r; }
                } catch (Throwable ignored) {}
                try { Thread.sleep(1200); } catch (InterruptedException e) { break; }
            }
        }, "btm-poll");
        worker.setDaemon(true);
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
    }

    private static String s(String v) { return v == null ? "" : v; }

    /** بعض الجوالات والشاشات ترسل كلمة بدل اسم الأغنية (مثل Not Provided): نعتبرها فاضية وندوّر الاسم من مكان ثاني */
    static boolean ph(String v) {
        if (v == null) return true;
        String x = v.trim().toLowerCase(Locale.ROOT);
        return x.isEmpty() || x.equals("not provided") || x.equals("unknown") || x.equals("<unknown>") || x.equals("unknown title")
            || x.equals("unknown artist") || x.equals("no title") || x.equals("null") || x.equals("untitled") || x.equals("未知")
            || x.equals("غير معروف") || x.equals("بدون عنوان");
    }
    private volatile boolean phSeen = false, phSent = false;

    private static boolean isBt(String p) { return p != null && p.toLowerCase(Locale.ROOT).matches(".*(bt|bluetooth|blue).*"); }

    private boolean granted() {
        String e = Settings.Secure.getString(act.getContentResolver(), "enabled_notification_listeners");
        return e != null && e.contains(act.getPackageName());
    }

    private static boolean playing(MediaController c) {
        PlaybackState ps = c.getPlaybackState();
        return ps != null && ps.getState() == PlaybackState.STATE_PLAYING;
    }

    /** نختار المشغّل الأنسب: البلوتوث أول، وبعدين اللي شغّال الحين */
    private MediaController pick() {
        if (Build.VERSION.SDK_INT < 21 || !granted()) return null;
        try {
            MediaSessionManager m = (MediaSessionManager) act.getSystemService(Context.MEDIA_SESSION_SERVICE);
            List<MediaController> l = m.getActiveSessions(new ComponentName(act.getPackageName(), "sa.abunawaf.shell.BtListener"));
            MediaController best = null;
            int bs = -1;
            for (MediaController c : l) {
                if (act.getPackageName().equals(c.getPackageName())) continue;
                String cp = c.getPackageName();
                // اللي شغّال الحين أولًا (يوتيوب أو بلوتوث)، بعدها برنامج البلوتوث
                int sc = (playing(c) ? 8 : 0) + (cp.equals(btPkg) ? 4 : 0) + (isBt(cp) ? 2 : 0) + (c.getMetadata() != null ? 1 : 0);
                if (sc > bs) { bs = sc; best = c; }
            }
            return best;
        } catch (Exception e) {
            return null;
        }
    }

    @JavascriptInterface
    public String info() {
        infoAsk = System.currentTimeMillis();
        String c = infoCache;
        if (c != null) return c;
        return infoCache = infoNow();
    }

    private String infoNow() {
        JSONObject o = new JSONObject();
        try {
            o.put("perm", granted());
            o.put("con", connected());
            MediaController c = pick();
            String t = ph(avT) ? "" : avT, a = ph(avA) ? "" : avA;
            if (c != null) {
                o.put("pkg", c.getPackageName());
                o.put("bt", isBt(c.getPackageName()));
                o.put("p", playing(c));
                MediaMetadata m = c.getMetadata();
                if (m != null) {
                    String t2 = s(m.getString(MediaMetadata.METADATA_KEY_TITLE));
                    String a2 = s(m.getString(MediaMetadata.METADATA_KEY_ARTIST));
                    if (!ph(t2)) { t = t2; a = ph(a2) ? "" : a2; }
                    else if (!t2.isEmpty()) phSeen = true;
                }
            }
            // المشغّل المختار ما عطى اسم؟ نشوف باقي مشغّلات البلوتوث، يمكن واحد منها فيه الاسم الصحيح
            if (t.isEmpty() && Build.VERSION.SDK_INT >= 21 && granted()) {
                try {
                    MediaSessionManager mm = (MediaSessionManager) act.getSystemService(Context.MEDIA_SESSION_SERVICE);
                    for (MediaController c2 : mm.getActiveSessions(new ComponentName(act.getPackageName(), "sa.abunawaf.shell.BtListener"))) {
                        String cp = c2.getPackageName();
                        if (act.getPackageName().equals(cp) || !(cp.equals(btPkg) || isBt(cp))) continue;
                        MediaMetadata m3 = c2.getMetadata();
                        if (m3 == null) continue;
                        String t3 = s(m3.getString(MediaMetadata.METADATA_KEY_TITLE)), a3 = s(m3.getString(MediaMetadata.METADATA_KEY_ARTIST));
                        if (!ph(t3)) { t = t3; a = ph(a3) ? "" : a3; break; }
                    }
                } catch (Exception ignored) {}
            }
            // ما فيه اسم من المشغّل؟ ناخذه من إشعار برنامج البلوتوث (بعض الشاشات كذا)
            if (t.isEmpty()) {
                synchronized (BtListener.LAST) {
                    for (Map.Entry<String, String[]> en : BtListener.LAST.entrySet()) {
                        String p = en.getKey();
                        if ((p.equals(btPkg) || isBt(p)) && !ph(en.getValue()[0])) { t = en.getValue()[0]; a = ph(en.getValue()[1]) ? "" : en.getValue()[1]; o.put("npkg", p); }
                    }
                }
            }
            boolean music = false;
            try { music = ((AudioManager) act.getSystemService(Context.AUDIO_SERVICE)).isMusicActive(); } catch (Exception ignored) {}
            o.put("music", music);
            if (!o.has("p")) o.put("p", music);
            boolean ac = System.currentTimeMillis() - acSeen < 15 * 60 * 1000;
            if (ac) { o.put("con", true); if (acPlay >= 0 && c == null) o.put("p", acPlay == 1); }
            if (!t.isEmpty() || (c != null && (isBt(c.getPackageName()) || c.getPackageName().equals(btPkg)))) o.put("con", true);
            o.put("t", t);
            o.put("a", a);
            if (phSeen) o.put("ph", true);
            if (phSeen && t.isEmpty() && !phSent) sendPh();
        } catch (Exception ignored) {}
        return o.toString();
    }

    @JavascriptInterface
    public void ctl(String cmd) {
        MediaController c = pick();
        if (c != null) {
            try {
                MediaController.TransportControls tc = c.getTransportControls();
                switch (cmd) {
                    case "next": tc.skipToNext(); return;
                    case "prev": tc.skipToPrevious(); return;
                    case "play": tc.play(); return;
                    default: if (playing(c)) tc.pause(); else tc.play(); return;
                }
            } catch (Exception ignored) {}
        }
        int code = "next".equals(cmd) ? KeyEvent.KEYCODE_MEDIA_NEXT : "prev".equals(cmd) ? KeyEvent.KEYCODE_MEDIA_PREVIOUS
                : "play".equals(cmd) ? KeyEvent.KEYCODE_MEDIA_PLAY : KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
        try {
            AudioManager am = (AudioManager) act.getSystemService(Context.AUDIO_SERVICE);
            long t = SystemClock.uptimeMillis();
            am.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0));
            am.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0));
        } catch (Exception ignored) {}
        // بعض الشاشات: نرسل زر الوسائط لبرنامج البلوتوث نفسه
        if (!btPkg.isEmpty()) {
            for (int act2 : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP}) {
                try {
                    Intent i = new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(btPkg);
                    i.putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(act2, code));
                    act.sendBroadcast(i);
                } catch (Exception ignored) {}
            }
        }
        // وأوامر مخصّصة لقيناها في برنامج البلوتوث (من الفحص)
        String[] cust = custom.get(cmd);
        if (cust != null) for (String a : cust) { try { act.sendBroadcast(new Intent(a)); } catch (Exception ignored) {} }
    }

    /* ===== اليوتيوب المعدّل: صورة المقطع واسمه والتحكم فيه ===== */

    /** مشغّل تطبيق معيّن بالاسم (مو أي مشغّل شغّال) */
    private MediaController of(String pkg) {
        if (pkg == null || pkg.isEmpty() || Build.VERSION.SDK_INT < 21 || !granted()) return null;
        pkg = pkg.split("/")[0];
        try {
            MediaSessionManager m = (MediaSessionManager) act.getSystemService(Context.MEDIA_SESSION_SERVICE);
            for (MediaController c : m.getActiveSessions(new ComponentName(act.getPackageName(), "sa.abunawaf.shell.BtListener")))
                if (pkg.equals(c.getPackageName())) return c;
        } catch (Exception ignored) {}
        return null;
    }

    /** وين وصل المقطع الحين (بالملّي ثانية) */
    private static long pos(PlaybackState ps) {
        if (ps == null) return -1;
        long p = ps.getPosition();
        if (p < 0) return -1;
        if (ps.getState() == PlaybackState.STATE_PLAYING && ps.getLastPositionUpdateTime() > 0)
            p += (long) ((SystemClock.elapsedRealtime() - ps.getLastPositionUpdateTime()) * (ps.getPlaybackSpeed() == 0 ? 1 : ps.getPlaybackSpeed()));
        return p;
    }

    private static android.graphics.Bitmap artOf(MediaMetadata m) {
        if (m == null) return null;
        for (String k : new String[]{MediaMetadata.METADATA_KEY_ART, MediaMetadata.METADATA_KEY_ALBUM_ART, MediaMetadata.METADATA_KEY_DISPLAY_ICON}) {
            try { android.graphics.Bitmap b = m.getBitmap(k); if (b != null) return b; } catch (Exception ignored) {}
        }
        return null;
    }

    /** وين نلقى صورة المقطع: صورة في المشغّل، أو رابطها، أو صورة الإشعار، أو من رقم المقطع. يرجّع Bitmap أو نص (رابط) */
    private static Object artAny(MediaController c) {
        MediaMetadata m = c.getMetadata();
        android.graphics.Bitmap b = artOf(m);
        if (b != null) return b;
        if (m != null) for (String k : new String[]{MediaMetadata.METADATA_KEY_ART_URI, MediaMetadata.METADATA_KEY_ALBUM_ART_URI, MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI}) {
            try { String u = m.getString(k); if (u != null && !u.isEmpty()) return u; } catch (Exception ignored) {}
        }
        // صورة الإشعار: بعض اليوتيوبات المعدّلة تحط فيها شعار التطبيق بدل صورة المقطع، فنقبلها بس إذا كبيرة
        android.graphics.Bitmap ic = BtListener.icon(c.getPackageName());
        if (ic != null && Math.min(ic.getWidth(), ic.getHeight()) > 160) return ic;
        if (m != null) {
            String id = s(m.getString(MediaMetadata.METADATA_KEY_MEDIA_ID));
            java.util.regex.Matcher x = java.util.regex.Pattern.compile("(?:v=|youtu\\.be/|^)([A-Za-z0-9_-]{11})(?:$|[&?#])").matcher(id);
            if (x.find()) return "https://i.ytimg.com/vi/" + x.group(1) + "/mqdefault.jpg";
            // ما فيه صورة ولا رقم مقطع: ندور المقطع باسمه في يوتيوب ونجيب صورته
            String q = s(m.getString(MediaMetadata.METADATA_KEY_TITLE));
            if (!q.isEmpty()) {
                String a = s(m.getString(MediaMetadata.METADATA_KEY_ARTIST));
                String u = thumbByTitle(a.isEmpty() ? q : q + " " + a);
                if (u != null) return u;
            }
        }
        return null;
    }

    /** اسم المقطع -> رابط صورته (أو "" إذا ما لقينا). في الذاكرة بس */
    private static final java.util.Map<String, String> THUMBS = new java.util.LinkedHashMap<>();
    private static final java.util.Set<String> LOOKING = new java.util.HashSet<>();

    private static String thumbByTitle(final String q) {
        synchronized (THUMBS) {
            if (THUMBS.containsKey(q)) { String u = THUMBS.get(q); return u.isEmpty() ? null : u; }
            if (LOOKING.contains(q)) return null;
            LOOKING.add(q);
        }
        new Thread(() -> {
            String u = "";
            java.net.HttpURLConnection h = null;
            try {
                h = (java.net.HttpURLConnection) new java.net.URL("https://www.youtube.com/results?search_query=" + java.net.URLEncoder.encode(q, "UTF-8")).openConnection();
                h.setConnectTimeout(8000);
                h.setReadTimeout(10000);
                h.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Safari/537.36");
                h.setRequestProperty("Accept-Language", "ar,en;q=0.8");
                java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(h.getInputStream(), "UTF-8"));
                java.util.regex.Pattern p = java.util.regex.Pattern.compile("\"videoId\":\"([A-Za-z0-9_-]{11})\"");
                char[] buf = new char[16384];
                StringBuilder sb = new StringBuilder();
                int n, total = 0;
                while ((n = r.read(buf)) > 0 && total < 3_000_000) {
                    sb.append(buf, 0, n);
                    total += n;
                    java.util.regex.Matcher mm = p.matcher(sb);
                    if (mm.find()) { u = "https://i.ytimg.com/vi/" + mm.group(1) + "/mqdefault.jpg"; break; }
                    if (sb.length() > 40000) sb.delete(0, sb.length() - 200);
                }
                r.close();
            } catch (Exception ignored) {
            } finally { if (h != null) h.disconnect(); }
            // إذا فشل البحث (ما فيه نت مثلاً) ننتظر شوي ونخليه يحاول مرة ثانية
            if (u.isEmpty()) try { Thread.sleep(20000); } catch (InterruptedException ignored) {}
            synchronized (THUMBS) {
                LOOKING.remove(q);
                if (!u.isEmpty()) THUMBS.put(q, u);
                while (THUMBS.size() > 40) THUMBS.remove(THUMBS.keySet().iterator().next());
            }
        }).start();
        return null;
    }

    private static String artKeyOf(MediaController c, Object a) {
        MediaMetadata m = c.getMetadata();
        String t = m == null ? "" : s(m.getString(MediaMetadata.METADATA_KEY_TITLE));
        // بصمة ثابتة للصورة (قبل كانت تتغير كل مرة، فالواجهة تعيد رسم الصورة كل ثانية ونص)
        if (a instanceof android.graphics.Bitmap) {
            android.graphics.Bitmap b = (android.graphics.Bitmap) a;
            int w = b.getWidth(), h = b.getHeight(), px = 0;
            try { for (int i = 1; i <= 4; i++) px = px * 31 + b.getPixel(w * i / 5, h * i / 5); } catch (Throwable ignored) {}
            return w + "x" + h + ":" + px + ":" + t.hashCode();
        }
        return a == null ? "" : a + ":" + t.hashCode();
    }

    /** معلومات مقطع تطبيق اليوتيوب: الاسم والقناة وشغّال ولا لا والمدة، و ak يتغيّر إذا تغيّرت الصورة */
    @JavascriptInterface
    public String ytInfo(String pkg) {
        ytAsk = System.currentTimeMillis();
        String p = pkg == null ? "" : pkg;
        String c = ytCache;
        if (c != null && p.equals(ytCachePkg)) return c;
        ytCachePkg = p;
        return ytCache = ytInfoNow(p);
    }

    private String ytInfoNow(String pkg) {
        JSONObject o = new JSONObject();
        try {
            o.put("perm", granted());
            MediaController c = of(pkg);
            o.put("has", c != null);
            if (c != null) {
                o.put("p", playing(c));
                PlaybackState ps = c.getPlaybackState();
                o.put("pos", pos(ps));
                MediaMetadata m = c.getMetadata();
                if (m != null) {
                    o.put("t", s(m.getString(MediaMetadata.METADATA_KEY_TITLE)));
                    String a = s(m.getString(MediaMetadata.METADATA_KEY_ARTIST));
                    if (a.isEmpty()) a = s(m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST));
                    o.put("a", a);
                    o.put("dur", m.getLong(MediaMetadata.METADATA_KEY_DURATION));
                }
                o.put("ak", artKeyOf(c, artAny(c)));
            }
        } catch (Exception ignored) {}
        return o.toString();
    }

    private String artKey = "", artData = "";

    /** صورة المقطع كـ data:image/jpeg عشان تنعرض في المربع */
    @JavascriptInterface
    public String ytArt(String pkg) {
        try {
            MediaController c = of(pkg);
            if (c == null) return "";
            Object a = artAny(c);
            if (a == null) return "";
            String k = artKeyOf(c, a);
            synchronized (this) { if (k.equals(artKey)) return artData; }
            android.graphics.Bitmap b = null;
            if (a instanceof String) {
                String u = (String) a;
                if (u.startsWith("http")) { synchronized (this) { artKey = k; artData = u; } return u; }
                // content:// أو ملف: نقراه ونحوله صورة
                try (java.io.InputStream in = act.getContentResolver().openInputStream(android.net.Uri.parse(u))) { b = android.graphics.BitmapFactory.decodeStream(in); } catch (Exception ignored) {}
                if (b == null) return "";
            } else b = (android.graphics.Bitmap) a;
            int w = b.getWidth(), h = b.getHeight(), mx = 480;
            if (w > mx || h > mx) {
                float r = Math.min(mx / (float) w, mx / (float) h);
                b = android.graphics.Bitmap.createScaledBitmap(b, Math.max(1, (int) (w * r)), Math.max(1, (int) (h * r)), true);
            }
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out);
            String d = "data:image/jpeg;base64," + android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP);
            synchronized (this) { artKey = k; artData = d; }
            return d;
        } catch (Exception e) {
            return "";
        }
    }

    /** تحكّم بتطبيق اليوتيوب: pp تشغيل/إيقاف، next/prev، وأرقام = تقديم أو ترجيع بالملّي ثانية */
    @JavascriptInterface
    public boolean ytCtl(String pkg, String cmd) {
        MediaController c = of(pkg);
        if (c == null) return false;
        try {
            MediaController.TransportControls tc = c.getTransportControls();
            switch (cmd) {
                case "pp": if (playing(c)) tc.pause(); else tc.play(); return true;
                case "play": tc.play(); return true;
                case "pause": tc.pause(); return true;
                case "next": tc.skipToNext(); return true;
                case "prev": tc.skipToPrevious(); return true;
                default:
                    long d = Long.parseLong(cmd);
                    PlaybackState ps = c.getPlaybackState();
                    long p = pos(ps);
                    boolean canSeek = ps != null && (ps.getActions() & PlaybackState.ACTION_SEEK_TO) != 0;
                    if (p >= 0 && (canSeek || ps.getActions() == 0)) {
                        long n = Math.max(0, p + d);
                        MediaMetadata m = c.getMetadata();
                        long dur = m == null ? 0 : m.getLong(MediaMetadata.METADATA_KEY_DURATION);
                        if (dur > 0) n = Math.min(n, Math.max(0, dur - 1000));
                        tc.seekTo(n);
                    } else if (d > 0) tc.fastForward();
                    else tc.rewind();
                    return true;
            }
        } catch (Exception e) {
            return false;
        }
    }

    private final Map<String, String[]> custom = new java.util.HashMap<>();
    /** الواجهة تعطينا أوامر خاصة بالشاشة: cmd = "pp" أو "next" أو "prev"، والأوامر مفصولة بفاصلة */
    @JavascriptInterface public void setCustom(String cmd, String actions) { custom.put(cmd, actions == null || actions.isEmpty() ? null : actions.split(",")); }

    /** يفحص برنامج البلوتوث (وبرامج الشركة) ويرسل أسماء الأوامر لموقع أبو نواف عشان نعرف كيف نتحكم فيه */
    @JavascriptInterface
    public void scan(final String dev, final String pkgHint) {
        new Thread(() -> {
            int sent = 0;
            StringBuilder ev = new StringBuilder("EVENTS\n");
            synchronized (log) { for (String x : log) ev.append(x).append('\n'); }
            ev.append("title=").append(avT).append(" artist=").append(avA).append(" play=").append(acPlay);
            if (post(dev, "events", ev.toString())) sent++;
            try {
                android.content.pm.PackageManager pm = act.getPackageManager();
                String main = (pkgHint == null || pkgHint.isEmpty()) ? btPkg : pkgHint.split("/")[0];
                String vendor = main.contains(".") ? main.substring(0, main.lastIndexOf('.')) : main;
                java.util.List<String> pk = new java.util.ArrayList<>();
                for (android.content.pm.ApplicationInfo ai : pm.getInstalledApplications(0)) {
                    String p = ai.packageName;
                    if (p.equals(main) || p.startsWith(vendor + ".") || isBt(p)) pk.add(p);
                }
                if (!pk.contains(main) && !main.isEmpty()) pk.add(0, main);
                for (String p : pk) {
                    StringBuilder sb = new StringBuilder();
                    try {
                        android.content.pm.PackageInfo pi = pm.getPackageInfo(p, android.content.pm.PackageManager.GET_RECEIVERS | android.content.pm.PackageManager.GET_SERVICES | android.content.pm.PackageManager.GET_ACTIVITIES);
                        sb.append("PKG ").append(p).append(" v").append(pi.versionName).append('\n');
                        if (pi.receivers != null) for (android.content.pm.ActivityInfo r : pi.receivers) sb.append("R ").append(r.name).append(r.exported ? " +" : "").append('\n');
                        if (pi.services != null) for (android.content.pm.ServiceInfo r : pi.services) sb.append("S ").append(r.name).append(r.exported ? " +" : "").append('\n');
                        if (pi.activities != null) for (android.content.pm.ActivityInfo r : pi.activities) sb.append("A ").append(r.name).append(r.exported ? " +" : "").append('\n');
                        java.util.zip.ZipFile z = new java.util.zip.ZipFile(pi.applicationInfo.sourceDir);
                        java.util.Set<String> seen = new java.util.LinkedHashSet<>();
                        java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries();
                        boolean deep = p.equals(main) || p.startsWith(vendor + ".");
                        while (en.hasMoreElements()) {
                            java.util.zip.ZipEntry e = en.nextElement();
                            String n = e.getName();
                            boolean man = n.equals("AndroidManifest.xml"), dex = n.endsWith(".dex");
                            if (!man && !(dex && deep)) continue;
                            byte[] buf = readAll(z.getInputStream(e), 40 << 20);
                            if (man) {
                                // نصوص المانيفست (UTF-16)
                                StringBuilder w = new StringBuilder();
                                for (int i = 0; i + 1 < buf.length; i += 2) {
                                    int ch = (buf[i] & 0xff) | ((buf[i + 1] & 0xff) << 8);
                                    if (ch >= 0x20 && ch < 0x7f) w.append((char) ch);
                                    else { if (w.length() >= 6 && w.indexOf(".") > 0) seen.add("M " + w); w.setLength(0); }
                                }
                            } else {
                                StringBuilder w = new StringBuilder();
                                for (byte bb : buf) {
                                    int ch = bb & 0xff;
                                    if (ch >= 0x20 && ch < 0x7f) w.append((char) ch);
                                    else {
                                        String x = w.toString();
                                        if (x.length() >= 8 && x.length() <= 140 && x.indexOf(' ') < 0 && x.matches("(?i).*(action|play|pause|next|prev|music|id3|title|artist|song|track|a2dp|avrcp|media|connect|key_?event|broadcast|bt_).*")
                                                && x.matches("[A-Za-z0-9_.$/:-]+") && !x.startsWith("Landroid") && !x.startsWith("Ljava") && !x.startsWith("Lkotlin")) seen.add("D " + x);
                                        w.setLength(0);
                                    }
                                }
                            }
                        }
                        z.close();
                        int k = 0;
                        for (String x : seen) { sb.append(x).append('\n'); if (++k > 1500) break; }
                    } catch (Throwable t) { sb.append("ERR ").append(t).append('\n'); }
                    // نقسّمها قطع صغيرة
                    String all = sb.toString();
                    for (int i = 0, part = 0; i < all.length(); i += 80000, part++) {
                        if (post(dev, p + "#" + part, all.substring(i, Math.min(all.length(), i + 80000)))) sent++;
                    }
                }
            } catch (Throwable ignored) {}
            final int fs = sent;
            ui.post(() -> web.evaluateJavascript("window.onScan&&window.onScan(" + fs + ")", null));
        }).start();
    }

    private static byte[] readAll(java.io.InputStream in, int max) throws java.io.IOException {
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[65536];
        int n;
        while ((n = in.read(b)) > 0 && o.size() < max) o.write(b, 0, n);
        in.close();
        return o.toByteArray();
    }

    private static boolean post(String dev, String part, String text) {
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL("https://tatbeeqati-app.pages.dev/api/diag").openConnection();
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            JSONObject o = new JSONObject();
            o.put("dev", dev);
            o.put("part", part);
            o.put("text", text);
            c.getOutputStream().write(o.toString().getBytes("UTF-8"));
            int code = c.getResponseCode();
            c.disconnect();
            return code == 200;
        } catch (Exception e) {
            return false;
        }
    }

    /** مرة وحدة بس: لو الشاشة ما عطت اسم الأغنية، نرسل وش يشوف لانشراتي من البلوتوث (أسماء البرامج والعناوين بس) عشان نعرف من وين ناخذ الاسم */
    private void sendPh() {
        phSent = true;
        final String dev = act instanceof MainActivity ? ((MainActivity) act).myDevId() : "UNKNOWNDEV";
        new Thread(() -> {
            String d;
            try { d = debug(); } catch (Throwable e) { d = "debug-err " + e; }
            StringBuilder sb = new StringBuilder(d);
            sb.append("\nكل الرسائل:\n");
            synchronized (log) { for (String x : log) sb.append(x).append('\n'); }
            post(dev, "bt-title", sb.toString());
        }, "btm-ph").start();
    }

    /** يفتح صفحة الإذن عشان لانشراتي يقدر يقرأ اسم الأغنية */
    @JavascriptInterface
    public void perm() {
        ui.post(() -> {
            try {
                act.startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception e) {
                try { act.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception ignored) {}
            }
        });
    }

    /** يرجّع لانشراتي قدّام بعد ما نفتح برنامج البلوتوث لحظة عشان يشغّل الصوت */
    @JavascriptInterface
    public void front() {
        ui.post(() -> {
            try {
                act.startActivity(new Intent(act, act.getClass()).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception ignored) {}
        });
    }

    /** تشخيص: وش يشوف لانشراتي من البلوتوث والمشغّلات (عشان نعرف طريقة شاشتك) */
    @JavascriptInterface
    public String debug() {
        StringBuilder sb = new StringBuilder();
        sb.append("الإذن: ").append(granted() ? "مفعّل" : "مو مفعّل").append('\n');
        try {
            BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
            sb.append("بلوتوث أندرويد: ").append(ad == null ? "ما فيه" : (ad.isEnabled() ? "شغّال" : "مطفي")).append('\n');
            if (ad != null) for (int p : new int[]{1, 2, 11, 12, 16}) {
                try { sb.append("  ملف ").append(p).append(": ").append(ad.getProfileConnectionState(p)).append('\n'); } catch (Exception ignored) {}
            }
        } catch (Exception e) { sb.append("بلوتوث: خطأ\n"); }
        try {
            if (granted()) {
                MediaSessionManager m = (MediaSessionManager) act.getSystemService(Context.MEDIA_SESSION_SERVICE);
                List<MediaController> l = m.getActiveSessions(new ComponentName(act.getPackageName(), "sa.abunawaf.shell.BtListener"));
                sb.append("المشغّلات: ").append(l.size()).append('\n');
                for (MediaController c : l) {
                    MediaMetadata md = c.getMetadata();
                    Object a = artAny(c);
                    sb.append("  ").append(c.getPackageName()).append(playing(c) ? " ▶ " : " ⏸ ")
                      .append(md == null ? "" : s(md.getString(MediaMetadata.METADATA_KEY_TITLE)))
                      .append(" | صورة: ").append(a == null ? "ما فيه" : a instanceof String ? (String) a : "موجودة").append('\n');
                }
            }
        } catch (Exception e) { sb.append("المشغّلات: خطأ\n"); }
        synchronized (BtListener.LAST) {
            sb.append("الإشعارات: ").append(BtListener.LAST.size()).append('\n');
            for (Map.Entry<String, String[]> en : BtListener.LAST.entrySet())
                sb.append("  ").append(en.getKey()).append(": ").append(en.getValue()[0]).append('\n');
        }
        sb.append("برنامج البلوتوث المختار: ").append(btPkg.isEmpty() ? "—" : btPkg).append('\n');
        sb.append("آخر اسم من البلوتوث: ").append(avT.isEmpty() ? "—" : avT).append('\n');
        sb.append("رسائل الشاشة: ");
        synchronized (log) {
            sb.append(log.size()).append('\n');
            int k = 0;
            for (java.util.Iterator<String> it = log.descendingIterator(); it.hasNext() && k < 8; k++) sb.append("  ").append(it.next()).append('\n');
        }
        return sb.toString();
    }

    /** هل فيه جوال شابك بلوتوث للصوت؟ */
    @JavascriptInterface
    public boolean connected() {
        try {
            BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
            if (ad == null || !ad.isEnabled()) return false;
            for (int p : new int[]{11, 12, 16, BluetoothProfile.A2DP, BluetoothProfile.HEADSET}) {
                try { if (ad.getProfileConnectionState(p) == BluetoothProfile.STATE_CONNECTED) return true; } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
        return false;
    }
}
