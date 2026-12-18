package sa.abunawaf.shell;

import android.Manifest;
import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.webkit.WebView;
import android.widget.Toast;

import java.util.Locale;

/** لانشراتي: السرعة من GPS الشاشة مباشرة (تستقبلها gps.js) • برمجة أبو نواف */
class Gps implements LocationListener, Application.ActivityLifecycleCallbacks {
    private final Activity a;
    private final WebView w;
    private boolean on, asked, warned;

    static void attach(Activity a, WebView w) {
        a.getApplication().registerActivityLifecycleCallbacks(new Gps(a, w));
    }

    private Gps(Activity a, WebView w) { this.a = a; this.w = w; }

    private void start() {
        if (on) return;
        try {
            // الدقيق هو اللي يشغّل GPS، التقريبي ما يعطي سرعة
            if (Build.VERSION.SDK_INT >= 23 && a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                if (!asked) {
                    asked = true;
                    a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 4471);
                }
                return;
            }
            LocationManager lm = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
            if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER) && !warned) {
                warned = true;
                Toast.makeText(a, "عشان تشتغل السرعة: شغّل الموقع (GPS) من إعدادات الشاشة", Toast.LENGTH_LONG).show();
            }
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this, Looper.getMainLooper());
            on = true;
        } catch (Throwable ignored) {}
    }

    private void stop() {
        if (!on) return;
        on = false;
        try { ((LocationManager) a.getSystemService(Context.LOCATION_SERVICE)).removeUpdates(this); } catch (Throwable ignored) {}
    }

    @Override public void onLocationChanged(Location l) {
        // الخامس: اتجاه السيارة من GPS (للخريطة والبوصلة وهي ماشية)
        String js = String.format(Locale.US, "window.__gps&&__gps(%f,%f,%f,%s,%s)", l.getLatitude(), l.getLongitude(),
                l.hasAccuracy() ? l.getAccuracy() : 50f, l.hasSpeed() ? String.format(Locale.US, "%f", l.getSpeed()) : "null",
                l.hasBearing() ? String.format(Locale.US, "%f", l.getBearing()) : "null");
        try { w.evaluateJavascript(js, null); } catch (Throwable ignored) {}
    }

    @Override public void onStatusChanged(String p, int s, Bundle b) {}
    @Override public void onProviderEnabled(String p) {}
    @Override public void onProviderDisabled(String p) {}

    @Override public void onActivityResumed(Activity x) { if (x == a) start(); }
    @Override public void onActivityStopped(Activity x) { if (x == a) stop(); }
    @Override public void onActivityDestroyed(Activity x) {
        if (x == a) { stop(); a.getApplication().unregisterActivityLifecycleCallbacks(this); }
    }
    @Override public void onActivityCreated(Activity x, Bundle b) {}
    @Override public void onActivityStarted(Activity x) {}
    @Override public void onActivityPaused(Activity x) {}
    @Override public void onActivitySaveInstanceState(Activity x, Bundle b) {}
}
