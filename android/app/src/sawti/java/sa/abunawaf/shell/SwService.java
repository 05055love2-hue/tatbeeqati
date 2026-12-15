package sa.abunawaf.shell;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.database.ContentObserver;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

/**
 * قلب صوتي: يلقط أزرار الصوت ويطلع لوحة الصوت بالشكل المختار،
 * ويطلع الإشعارات بأشكالها، ويشغّل المميزات التلقائية • برمجة أبو نواف
 */
public class SwService extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
    static SwService me;

    AudioManager am;
    WindowManager wm;
    final Handler h = new Handler(Looper.getMainLooper());

    private WebView panel;
    private boolean panelReady = false;
    private String pending = null;
    private int token = 0;

    private View edge;
    private String fg = "";
    private final Set<String> imes = new HashSet<>();
    private ToneGenerator tone;
    private SensorManager sm;
    private SensorEventListener sens;
    private ContentObserver lockObs;
    private Object devCb;
    private long devCbAt = 0;
    private long lastShake = 0, flipSince = 0, earWarnAt = 0, lockToastAt = 0;
    private int shakeCount = 0, ringerBeforeFlip = -1;
    private boolean flipped = false;

    @Override
    protected void onServiceConnected() {
        me = this;
        am = (AudioManager) getSystemService(AUDIO_SERVICE);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        try {
            InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            for (InputMethodInfo i : im.getEnabledInputMethodList()) imes.add(i.getPackageName());
        } catch (Throwable ignored) {}
        Sw.sp(this).registerOnSharedPreferenceChangeListener(this);
        apply();
        ensurePanel();
        h.postDelayed(tick, 4000);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String k) {
        if ("cfg".equals(k)) h.post(this::apply);
    }

    /** يشغّل أو يطفي المميزات حسب الإعدادات */
    void apply() {
        try {
            setEdge(Sw.on(this, "edge"));
            setSensors(Sw.on(this, "shake"), Sw.on(this, "flip"));
            setLock(Sw.on(this, "lock"));
            setHeadset(Sw.on(this, "headset") || Sw.on(this, "ear"));
        } catch (Throwable ignored) {}
    }

    /* ================= أزرار الصوت ================= */
    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (k != KeyEvent.KEYCODE_VOLUME_UP && k != KeyEvent.KEYCODE_VOLUME_DOWN) return false;
        if (am == null || Sw.cfg(this).optBoolean("off", false)) return false;
        int mode = am.getMode();
        // وقت المكالمة والرنين نخلي الجوال يتصرف بنفسه
        if (mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION || mode == AudioManager.MODE_RINGTONE) return false;
        if (e.getAction() == KeyEvent.ACTION_DOWN) step(k == KeyEvent.KEYCODE_VOLUME_UP ? 1 : -1);
        return true;
    }

    int stream() {
        if (Sw.cfg(this).optBoolean("mediaKeys", true)) return AudioManager.STREAM_MUSIC;
        return am.isMusicActive() ? AudioManager.STREAM_MUSIC : AudioManager.STREAM_RING;
    }

    void step(int dir) {
        int s = stream();
        if (s == AudioManager.STREAM_MUSIC && Sw.on(this, "lock")) {
            long now = System.currentTimeMillis();
            if (now - lockToastAt > 3000) { lockToastAt = now; toast("🔒 الصوت مقفل، تقدر تفكه من صوتي"); }
            showVol(s, Sw.pct(am, s));
            return;
        }
        try {
            am.adjustStreamVolume(s, dir > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 0);
        } catch (Exception ex) {
            try {
                int v = am.getStreamVolume(s) + dir;
                am.setStreamVolume(s, Math.max(1, Math.min(am.getStreamMaxVolume(s), v)), 0);
            } catch (Exception ignored) {}
        }
        afterChange(s);
    }

    void afterChange(int s) {
        int p = Sw.pct(am, s);
        if (s == AudioManager.STREAM_MUSIC) {
            if (Sw.on(this, "perApp") && fg.length() > 0) savePerApp(fg, p);
            if (headsetOn()) {
                Sw.sp(this).edit().putInt("hsLv", p).apply();
                long now = System.currentTimeMillis();
                if (Sw.on(this, "ear") && p >= 85 && now - earWarnAt > 10 * 60_000L) {
                    earWarnAt = now;
                    toast("👂 انتبه لأذنك: الصوت عالي في السماعة");
                }
            }
        }
        if (Sw.on(this, "keySound")) beep();
        showVol(s, p);
    }

    void beep() {
        try {
            if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_SYSTEM, 60);
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 60);
        } catch (Throwable ignored) {}
    }

    /* ================= اللوحة فوق الشاشة ================= */
    void ensurePanel() {
        if (panel != null || wm == null) return;
        try {
            panel = new WebView(this);
            panel.setBackgroundColor(Color.TRANSPARENT);
            WebSettings ws = panel.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setAllowFileAccess(true);
            panel.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView v, String u) {
                    panelReady = true;
                    if (pending != null) { v.evaluateJavascript(pending, null); pending = null; }
                }
            });
            panel.loadUrl("file:///android_asset/panel.html");
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.START;
            panel.setVisibility(View.GONE);
            wm.addView(panel, lp);
        } catch (Throwable t) {
            panel = null;
        }
    }

    void showPanel(String js, int ms) {
        ensurePanel();
        if (panel == null) return;
        panel.setVisibility(View.VISIBLE);
        if (panelReady) panel.evaluateJavascript(js, null); else pending = js;
        final int t = ++token;
        h.postDelayed(() -> {
            if (t != token || panel == null) return;
            panel.evaluateJavascript("window.hideAll&&hideAll()", null);
            h.postDelayed(() -> { if (t == token && panel != null) panel.setVisibility(View.GONE); }, 450);
        }, ms);
    }

    void showVol(int s, int p) {
        JSONObject c = Sw.cfg(this);
        String js = "window.vol&&vol(" + JSONObject.quote(c.optString("vs", "glass")) + "," + p + ","
                + (s == AudioManager.STREAM_MUSIC ? 1 : 0) + ","
                + Sw.pct(am, AudioManager.STREAM_MUSIC) + "," + Sw.pct(am, AudioManager.STREAM_RING) + ","
                + Sw.pct(am, AudioManager.STREAM_ALARM) + "," + Sw.on(this, "color") + "," + Sw.on(this, "anim")
                + "," + Sw.on(this, "multi") + ")";
        showPanel(js, 2200);
    }

    void showNotif(String app, String pkg, String title, String text) {
        JSONObject c = Sw.cfg(this);
        String js = "window.notif&&notif(" + JSONObject.quote(c.optString("ns", "island")) + "," + JSONObject.quote(app) + ","
                + JSONObject.quote(pkg) + "," + JSONObject.quote(title) + "," + JSONObject.quote(text) + ","
                + Sw.on(this, "nColor") + ")";
        showPanel(js, 4200);
    }

    /* ================= شريط طرف الشاشة ================= */
    void setEdge(boolean on) {
        if (on && edge == null && wm != null) {
            final float d = getResources().getDisplayMetrics().density;
            edge = new View(this);
            edge.setBackgroundColor(0x3316C7B3);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    (int) (14 * d), (int) (getResources().getDisplayMetrics().heightPixels * 0.4f),
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
            edge.setOnTouchListener(new View.OnTouchListener() {
                float y0;
                @Override
                public boolean onTouch(View v, MotionEvent ev) {
                    if (ev.getAction() == MotionEvent.ACTION_DOWN) y0 = ev.getRawY();
                    else if (ev.getAction() == MotionEvent.ACTION_MOVE) {
                        float dy = ev.getRawY() - y0;
                        if (Math.abs(dy) > 22 * d) { step(dy < 0 ? 1 : -1); y0 = ev.getRawY(); }
                    }
                    return true;
                }
            });
            try { wm.addView(edge, lp); } catch (Throwable t) { edge = null; }
        } else if (!on && edge != null) {
            try { wm.removeView(edge); } catch (Throwable ignored) {}
            edge = null;
        }
    }

    /* ================= صوت لكل تطبيق ================= */
    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null || e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || e.getPackageName() == null) return;
        String p = e.getPackageName().toString();
        if (p.equals(fg) || p.equals(getPackageName()) || p.equals("com.android.systemui") || imes.contains(p)) return;
        String prev = fg;
        fg = p;
        if (Sw.on(this, "perApp")) switchApp(prev, p);
    }

    JSONObject perApp() {
        try { return new JSONObject(Sw.sp(this).getString("pa", "{}")); } catch (Exception e) { return new JSONObject(); }
    }

    void savePerApp(String pkg, int p) {
        try {
            JSONObject m = perApp();
            m.put(pkg, p);
            Sw.sp(this).edit().putString("pa", m.toString()).apply();
        } catch (Exception ignored) {}
    }

    void switchApp(String prev, String p) {
        JSONObject m = perApp();
        int cur = Sw.pct(am, AudioManager.STREAM_MUSIC);
        if (m.has(p)) {
            if (!m.has(prev)) Sw.sp(this).edit().putInt("baseLv", cur).apply();
            Sw.setPct(am, AudioManager.STREAM_MUSIC, m.optInt(p));
        } else if (m.has(prev)) {
            int b = Sw.sp(this).getInt("baseLv", -1);
            if (b >= 0) Sw.setPct(am, AudioManager.STREAM_MUSIC, b);
        }
    }

    /* ================= وقت النوم ================= */
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            try { sleepCheck(); } catch (Throwable ignored) {}
            h.postDelayed(this, 30_000);
        }
    };

    static int mins(String s) {
        try { String[] a = s.split(":"); return Integer.parseInt(a[0]) * 60 + Integer.parseInt(a[1]); } catch (Exception e) { return 0; }
    }

    void sleepCheck() {
        SharedPreferences sp = Sw.sp(this);
        String was = sp.getString("sleepSt", "out");
        boolean in = false;
        if (Sw.on(this, "sleep")) {
            JSONObject c = Sw.cfg(this);
            int a = mins(c.optString("sleepFrom", "23:00")), b = mins(c.optString("sleepTo", "06:00"));
            Calendar k = Calendar.getInstance();
            int n = k.get(Calendar.HOUR_OF_DAY) * 60 + k.get(Calendar.MINUTE);
            in = a <= b ? (n >= a && n < b) : (n >= a || n < b);
        }
        if (in && !"in".equals(was)) {
            sp.edit().putString("sleepSt", "in").putInt("ringBefore", am.getRingerMode()).apply();
            setRinger(AudioManager.RINGER_MODE_SILENT);
            toast("🌙 وقت النوم: صار الجوال صامت");
        } else if (!in && "in".equals(was)) {
            int r = sp.getInt("ringBefore", AudioManager.RINGER_MODE_NORMAL);
            sp.edit().putString("sleepSt", "out").apply();
            setRinger(r);
            toast("☀️ صباح الخير: رجع صوت الجوال");
        }
    }

    void setRinger(int mode) {
        try { am.setRingerMode(mode); }
        catch (Throwable t) {
            if (mode == AudioManager.RINGER_MODE_SILENT) {
                try { am.setRingerMode(AudioManager.RINGER_MODE_VIBRATE); } catch (Throwable ignored) {}
            }
        }
    }

    /* ================= هز الجوال / قلبه ================= */
    void setSensors(final boolean shake, final boolean flip) {
        if (sm == null) sm = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sm == null) return;
        if (sens != null) { sm.unregisterListener(sens); sens = null; }
        if (!shake && !flip) return;
        Sensor acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (acc == null) return;
        sens = new SensorEventListener() {
            @Override
            public void onSensorChanged(SensorEvent ev) {
                float x = ev.values[0], y = ev.values[1], z = ev.values[2];
                long now = System.currentTimeMillis();
                if (shake) {
                    double g = Math.sqrt(x * x + y * y + z * z);
                    if (g > 24 && now - lastShake > 200) {
                        shakeCount = now - lastShake < 900 ? shakeCount + 1 : 1;
                        lastShake = now;
                        if (shakeCount >= 3) { shakeCount = 0; toggleSilent(); }
                    }
                }
                if (flip) {
                    if (z < -8.5f) {
                        if (flipSince == 0) flipSince = now;
                        else if (!flipped && now - flipSince > 1500) {
                            flipped = true;
                            ringerBeforeFlip = am.getRingerMode();
                            setRinger(AudioManager.RINGER_MODE_SILENT);
                            toast("🤫 صامت لأن الجوال مقلوب");
                        }
                    } else {
                        flipSince = 0;
                        if (flipped) {
                            flipped = false;
                            if (ringerBeforeFlip >= 0) setRinger(ringerBeforeFlip);
                        }
                    }
                }
            }

            @Override
            public void onAccuracyChanged(Sensor s, int a) {}
        };
        sm.registerListener(sens, acc, SensorManager.SENSOR_DELAY_UI);
    }

    void toggleSilent() {
        if (am.getRingerMode() == AudioManager.RINGER_MODE_NORMAL) {
            setRinger(AudioManager.RINGER_MODE_VIBRATE);
            toast("📳 صار الجوال صامت");
        } else {
            setRinger(AudioManager.RINGER_MODE_NORMAL);
            toast("🔔 رجع صوت الجوال");
        }
    }

    /* ================= قفل الصوت ================= */
    void setLock(boolean on) {
        if (on && lockObs == null) {
            Sw.sp(this).edit().putInt("lockLv", Sw.pct(am, AudioManager.STREAM_MUSIC)).apply();
            lockObs = new ContentObserver(h) {
                @Override
                public void onChange(boolean self) {
                    if (!Sw.on(SwService.this, "lock")) return;
                    int want = Sw.sp(SwService.this).getInt("lockLv", -1);
                    if (want >= 0 && Math.abs(Sw.pct(am, AudioManager.STREAM_MUSIC) - want) > 4)
                        Sw.setPct(am, AudioManager.STREAM_MUSIC, want);
                }
            };
            try { getContentResolver().registerContentObserver(Settings.System.CONTENT_URI, true, lockObs); } catch (Throwable ignored) {}
        } else if (!on && lockObs != null) {
            try { getContentResolver().unregisterContentObserver(lockObs); } catch (Throwable ignored) {}
            lockObs = null;
        }
    }

    /* ================= السماعة ================= */
    static boolean isHs(AudioDeviceInfo i) {
        int t = i.getType();
        return i.isSink() && (t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_WIRED_HEADSET
                || t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || t == AudioDeviceInfo.TYPE_USB_HEADSET);
    }

    boolean headsetOn() {
        try {
            if (Build.VERSION.SDK_INT < 23) return am.isWiredHeadsetOn() || am.isBluetoothA2dpOn();
            for (AudioDeviceInfo i : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) if (isHs(i)) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    void setHeadset(boolean on) {
        if (Build.VERSION.SDK_INT < 23) return;
        if (on && devCb == null) {
            AudioDeviceCallback cb = new AudioDeviceCallback() {
                @Override
                public void onAudioDevicesAdded(AudioDeviceInfo[] ds) {
                    if (System.currentTimeMillis() - devCbAt < 1500 || !Sw.on(SwService.this, "headset")) return;
                    for (AudioDeviceInfo i : ds) {
                        if (!isHs(i)) continue;
                        final int lv = Sw.sp(SwService.this).getInt("hsLv", -1);
                        if (lv >= 0) h.postDelayed(() -> {
                            Sw.setPct(am, AudioManager.STREAM_MUSIC, lv);
                            showVol(AudioManager.STREAM_MUSIC, lv);
                        }, 800);
                        break;
                    }
                }
            };
            devCbAt = System.currentTimeMillis();
            am.registerAudioDeviceCallback(cb, h);
            devCb = cb;
        } else if (!on && devCb != null) {
            try { am.unregisterAudioDeviceCallback((AudioDeviceCallback) devCb); } catch (Throwable ignored) {}
            devCb = null;
        }
    }

    void toast(final String m) {
        h.post(() -> Toast.makeText(getApplicationContext(), m, Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        me = null;
        try { Sw.sp(this).unregisterOnSharedPreferenceChangeListener(this); } catch (Throwable ignored) {}
        h.removeCallbacksAndMessages(null);
        setEdge(false);
        setSensors(false, false);
        setLock(false);
        setHeadset(false);
        if (panel != null) { try { wm.removeView(panel); panel.destroy(); } catch (Throwable ignored) {} panel = null; }
        if (tone != null) { tone.release(); tone = null; }
        super.onDestroy();
    }
}
