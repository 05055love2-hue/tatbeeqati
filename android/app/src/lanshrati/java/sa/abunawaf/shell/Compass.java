package sa.abunawaf.shell;

import android.Manifest;
import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Surface;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import org.json.JSONObject;

import java.util.Locale;

/**
 * لانشراتي: بوصلة حقيقية من حساس الشاشة (window.CMP)، والقراءات توصل لـ window.__cmp(درجة، دقة، مصدر)
 * الدقة: 0 تحتاج معايرة … 3 ممتازة، و-1 ما ندري. المصدر: rv (حساس الدوران) أو mag (مغناطيس + تسارع)
 * • برمجة أبو نواف
 */
class Compass implements SensorEventListener, Application.ActivityLifecycleCallbacks {
    private final Activity a;
    private final WebView w;
    private final SensorManager sm;
    private final Sensor rv, acc, mag;
    private boolean want, on;
    private int accuracy = -1;
    private final float[] grav = new float[3], geo = new float[3];
    private boolean hasGrav, hasGeo;
    private final float[] rm = new float[9], rm2 = new float[9], o = new float[3];
    private float decl;
    private long declAt;
    private double last = -999;
    private long lastSent;

    static void attach(Activity a, WebView w) {
        Compass c = new Compass(a, w);
        a.getApplication().registerActivityLifecycleCallbacks(c);
        w.addJavascriptInterface(c.new Js(), "CMP");
    }

    private Compass(Activity a, WebView w) {
        this.a = a; this.w = w;
        sm = (SensorManager) a.getSystemService(Context.SENSOR_SERVICE);
        rv = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        acc = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        mag = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
    }

    /** البوصلة تحتاج مغناطيس. حساس الدوران بدون مغناطيس ما يعرف الشمال */
    private boolean usable() { return mag != null && (rv != null || acc != null); }

    private void start() {
        if (on || !want || !usable()) return;
        try {
            on = true;
            hasGrav = hasGeo = false;
            if (rv != null) sm.registerListener(this, rv, SensorManager.SENSOR_DELAY_UI);
            // نسجّل المغناطيس دايم: عشان نعرف دقته (هل يحتاج معايرة)، ولو ما فيه حساس دوران نحسب منه
            sm.registerListener(this, mag, SensorManager.SENSOR_DELAY_UI);
            if (rv == null && acc != null) sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_UI);
        } catch (Throwable e) { on = false; }
    }

    private void stop() {
        if (!on) return;
        on = false;
        try { sm.unregisterListener(this); } catch (Throwable ignored) {}
    }

    /** الفرق بين الشمال المغناطيسي والحقيقي، من آخر موقع معروف (بدون تشغيل GPS زيادة) */
    private void updateDecl() {
        long now = SystemClock.elapsedRealtime();
        if (declAt != 0 && now - declAt < 10 * 60 * 1000) return;
        declAt = now;
        try {
            if (Build.VERSION.SDK_INT >= 23 && a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
                    && a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
            LocationManager lm = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
            Location best = null;
            for (String p : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
            if (best == null) return;
            decl = new GeomagneticField((float) best.getLatitude(), (float) best.getLongitude(),
                    (float) best.getAltitude(), System.currentTimeMillis()).getDeclination();
        } catch (Throwable ignored) {}
    }

    @Override public void onSensorChanged(SensorEvent e) {
        try {
            int t = e.sensor.getType();
            if (t == Sensor.TYPE_MAGNETIC_FIELD) {
                System.arraycopy(e.values, 0, geo, 0, 3); hasGeo = true;
                if (rv != null) return;
            } else if (t == Sensor.TYPE_ACCELEROMETER) {
                System.arraycopy(e.values, 0, grav, 0, 3); hasGrav = true;
            }
            boolean ok;
            String src;
            if (t == Sensor.TYPE_ROTATION_VECTOR) {
                SensorManager.getRotationMatrixFromVector(rm, e.values);
                ok = true; src = "rv";
            } else {
                ok = hasGrav && hasGeo && SensorManager.getRotationMatrix(rm, null, grav, geo);
                src = "mag";
            }
            if (!ok) return;
            // الشاشة واقفة (مثل شاشة السيارة): الاتجاه هو اللي يطالعه ظهر الشاشة = قدّام السيارة
            // الشاشة منسدحة: الاتجاه هو اللي يطالعه أعلى الشاشة
            boolean upright = Math.abs(rm[8]) < 0.7f;
            int rot = Surface.ROTATION_0;
            try { rot = a.getWindowManager().getDefaultDisplay().getRotation(); } catch (Throwable ignored) {}
            int x, y;
            if (upright) {
                switch (rot) {
                    case Surface.ROTATION_90: x = SensorManager.AXIS_Z; y = SensorManager.AXIS_MINUS_X; break;
                    case Surface.ROTATION_180: x = SensorManager.AXIS_MINUS_X; y = SensorManager.AXIS_MINUS_Z; break;
                    case Surface.ROTATION_270: x = SensorManager.AXIS_MINUS_Z; y = SensorManager.AXIS_X; break;
                    default: x = SensorManager.AXIS_X; y = SensorManager.AXIS_Z;
                }
            } else {
                switch (rot) {
                    case Surface.ROTATION_90: x = SensorManager.AXIS_Y; y = SensorManager.AXIS_MINUS_X; break;
                    case Surface.ROTATION_180: x = SensorManager.AXIS_MINUS_X; y = SensorManager.AXIS_MINUS_Y; break;
                    case Surface.ROTATION_270: x = SensorManager.AXIS_MINUS_Y; y = SensorManager.AXIS_X; break;
                    default: x = SensorManager.AXIS_X; y = SensorManager.AXIS_Y;
                }
            }
            SensorManager.remapCoordinateSystem(rm, x, y, rm2);
            SensorManager.getOrientation(rm2, o);
            updateDecl();
            double deg = Math.toDegrees(o[0]) + decl;
            deg = ((deg % 360) + 360) % 360;
            long now = SystemClock.elapsedRealtime();
            double diff = Math.abs(((deg - last + 540) % 360) - 180);
            if (diff < 0.8 && now - lastSent < 1000) return;
            if (now - lastSent < 60) return;
            last = deg; lastSent = now;
            final String js = String.format(Locale.US, "window.__cmp&&__cmp(%.1f,%d,'%s')", deg, accuracy, src);
            w.post(new Runnable() { public void run() {
                try { w.evaluateJavascript(js, null); } catch (Throwable ignored) {}
            } });
        } catch (Throwable ignored) {}
    }

    @Override public void onAccuracyChanged(Sensor s, int v) {
        // دقة المغناطيس هي اللي تقول هل البوصلة تحتاج معايرة
        if (s != null && s.getType() == Sensor.TYPE_MAGNETIC_FIELD) accuracy = v;
    }

    class Js {
        /** وش الحساسات اللي في الشاشة */
        @JavascriptInterface public String has() {
            try {
                JSONObject j = new JSONObject();
                j.put("ok", usable());
                j.put("rv", rv != null);
                j.put("mag", mag != null);
                j.put("acc", acc != null);
                j.put("a", accuracy);
                return j.toString();
            } catch (Throwable e) { return "{\"ok\":false}"; }
        }
        @JavascriptInterface public boolean start() {
            want = true;
            a.runOnUiThread(new Runnable() { public void run() { Compass.this.start(); } });
            return usable();
        }
        @JavascriptInterface public void stop() {
            want = false;
            a.runOnUiThread(new Runnable() { public void run() { Compass.this.stop(); } });
        }
    }

    @Override public void onActivityResumed(Activity x) { if (x == a) start(); }
    @Override public void onActivityPaused(Activity x) { if (x == a) stop(); }
    @Override public void onActivityDestroyed(Activity x) {
        if (x == a) { stop(); a.getApplication().unregisterActivityLifecycleCallbacks(this); }
    }
    @Override public void onActivityCreated(Activity x, Bundle b) {}
    @Override public void onActivityStarted(Activity x) {}
    @Override public void onActivityStopped(Activity x) {}
    @Override public void onActivitySaveInstanceState(Activity x, Bundle b) {}
}
