package sa.abunawaf.shell;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** يحدد مكان الجوال من نظام أندرويد نفسه، عشان الطقس والصلاة يكونون لمكانك • برمجة أبو نواف */
class Loc {
    /** أكثر من كذا (متر) يعني المكان تقريبي مرة (من النت أو VPN)، فننتظر أدق منه */
    static final float ROUGH = 5000;
    static volatile Location got; static volatile boolean busy, failed;

    static boolean allowed(Context c) {
        return Build.VERSION.SDK_INT < 23 || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }
    static LocationManager lm(Context c) { return (LocationManager) c.getSystemService(Context.LOCATION_SERVICE); }
    static boolean on(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 28) return lm(c).isLocationEnabled();
            return lm(c).isProviderEnabled(LocationManager.GPS_PROVIDER) || lm(c).isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Throwable e) { return true; }
    }
    static void ask(Activity a) {
        if (Build.VERSION.SDK_INT >= 23) a.runOnUiThread(() -> a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 7741));
    }
    @SuppressWarnings("MissingPermission")
    static Location last(Context c) {
        Location b = null;
        try { for (String p : lm(c).getAllProviders()) try { Location l = lm(c).getLastKnownLocation(p); if (l != null && (b == null || l.getTime() > b.getTime())) b = l; } catch (Throwable ignored) {} } catch (Throwable ignored) {}
        return b;
    }
    /** يبدأ التحديد: آخر مكان معروف لو جديد، وإلا يسأل الجوال (بحد أقصى 20 ثانية) */
    @SuppressWarnings("MissingPermission")
    static void start(final Context c, boolean fresh) {
        if (busy) return;
        got = null; failed = false;
        if (!allowed(c) || !on(c)) { failed = true; return; }
        final Location l0 = last(c);
        if (!fresh && l0 != null && l0.getAccuracy() <= ROUGH && System.currentTimeMillis() - l0.getTime() < 10 * 60_000L) { got = l0; return; }
        busy = true;
        final Handler h = new Handler(Looper.getMainLooper());
        h.post(() -> {
            final List<LocationListener> ls = new ArrayList<>(); final LocationManager m = lm(c);
            final Runnable end = () -> { for (LocationListener x : ls) try { m.removeUpdates(x); } catch (Throwable ignored) {} ls.clear(); if (!busy) return; if (got == null) got = l0; failed = got == null; busy = false; };
            for (String p : new String[]{"fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER}) try {
                if (!m.getAllProviders().contains(p) || !m.isProviderEnabled(p)) continue;
                LocationListener x = new LocationListener() {
                    @Override public void onLocationChanged(Location l) { if (!busy || l == null) return; if (got == null || l.getAccuracy() < got.getAccuracy()) got = l; if (l.getAccuracy() <= ROUGH) end.run(); }
                    @Override public void onStatusChanged(String s, int i, Bundle b) {}
                    @Override public void onProviderEnabled(String s) {}
                    @Override public void onProviderDisabled(String s) {}
                };
                m.requestLocationUpdates(p, 0, 0, x, Looper.getMainLooper()); ls.add(x);
            } catch (Throwable ignored) {}
            if (ls.isEmpty()) end.run(); else h.postDelayed(end, 20_000);
        });
    }
    static String state(Context c) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", allowed(c)); o.put("on", on(c)); o.put("busy", busy); o.put("failed", failed);
            Location l = got; if (l != null) { o.put("lat", l.getLatitude()); o.put("lon", l.getLongitude()); }
        } catch (Exception ignored) {}
        return o.toString();
    }
}
