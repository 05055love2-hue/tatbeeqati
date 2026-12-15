package sa.abunawaf.shell;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONObject;

/** أدوات شريطي المشتركة: الإعدادات والأزرار • برمجة أبو نواف */
public class Sh {
    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("sh", Context.MODE_PRIVATE);
    }

    /** الإعدادات اللي تحفظها الواجهة */
    static JSONObject cfg(Context c) {
        try { return new JSONObject(sp(c).getString("cfg", "{}")); } catch (Exception e) { return new JSONObject(); }
    }

    static boolean on(Context c, String key, boolean def) {
        return cfg(c).optBoolean(key, def);
    }

    /* ---------- الصوت ---------- */
    static int vol(Context c) {
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            int mx = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            return mx <= 0 ? 0 : Math.round(am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100f / mx);
        } catch (Throwable e) { return 0; }
    }

    static void setVol(Context c, int p) {
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            int mx = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            am.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(mx * Math.max(0, Math.min(100, p)) / 100f), 0);
        } catch (Throwable ignored) {}
    }

    /* ---------- الإضاءة ---------- */
    static boolean canBright(Context c) {
        return Build.VERSION.SDK_INT < 23 || Settings.System.canWrite(c);
    }

    static int bright(Context c) {
        try {
            int v = Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS);
            return Math.round(v * 100f / 255f);
        } catch (Throwable e) { return 50; }
    }

    static boolean setBright(Context c, int p) {
        if (!canBright(c)) return false;
        try {
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(5, Math.min(255, Math.round(p * 255f / 100f))));
            return true;
        } catch (Throwable e) { return false; }
    }

    /* ---------- الواي فاي والبلوتوث ---------- */
    static boolean wifiOn(Context c) {
        try { return ((WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE)).isWifiEnabled(); }
        catch (Throwable e) { return false; }
    }

    /** يرجع true إذا قدر يغيّره بنفسه، false إذا لازم نفتح الإعدادات */
    @SuppressWarnings("deprecation")
    static boolean toggleWifi(Context c) {
        try {
            WifiManager w = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            return w.setWifiEnabled(!w.isWifiEnabled());
        } catch (Throwable e) { return false; }
    }

    static boolean btOn() {
        try { BluetoothAdapter b = BluetoothAdapter.getDefaultAdapter(); return b != null && b.isEnabled(); }
        catch (Throwable e) { return false; }
    }

    @SuppressWarnings({"deprecation", "MissingPermission"})
    static boolean toggleBt() {
        try {
            BluetoothAdapter b = BluetoothAdapter.getDefaultAdapter();
            if (b == null) return false;
            return b.isEnabled() ? b.disable() : b.enable();
        } catch (Throwable e) { return false; }
    }

    /* ---------- فتح صفحة ---------- */
    static void open(Context c, String action) {
        try {
            c.startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable e) {
            try { c.startActivity(new Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Throwable ignored) {}
        }
    }

    static void openHotspot(Context c) {
        try {
            Intent i = new Intent();
            i.setClassName("com.android.settings", "com.android.settings.TetherSettings");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable e) { open(c, Settings.ACTION_WIRELESS_SETTINGS); }
    }
}
