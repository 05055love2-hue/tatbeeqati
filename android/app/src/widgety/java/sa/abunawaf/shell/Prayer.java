package sa.abunawaf.shell;

import android.content.Context;
import java.util.Calendar;
import java.util.TimeZone;

/** حساب مواقيت الصلاة بطريقة أم القرى (الفجر 18.5°، العشاء بعد المغرب بساعة ونص، وساعتين في رمضان) */
public class Prayer {
    static final String[] NAMES = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};

    static double rad(double d) { return d * Math.PI / 180; }
    static double deg(double r) { return r * 180 / Math.PI; }
    static double fix(double a, double b) { a = a - b * Math.floor(a / b); return a < 0 ? a + b : a; }

    /** مواقيت يوم معيّن بالملي ثانية: الفجر، الظهر، العصر، المغرب، العشاء */
    static long[] forDay(Context c, Calendar day) {
        double lat = Wg.lat(c), lng = Wg.lon(c);
        int y = day.get(Calendar.YEAR), m = day.get(Calendar.MONTH) + 1, d = day.get(Calendar.DAY_OF_MONTH);
        if (m <= 2) { y -= 1; m += 12; }
        double A = Math.floor(y / 100.0), B = 2 - A + Math.floor(A / 4);
        double jd = Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + B - 1524.5;
        jd -= lng / (15 * 24.0);

        Calendar mid = (Calendar) day.clone();
        mid.set(Calendar.HOUR_OF_DAY, 12); mid.set(Calendar.MINUTE, 0); mid.set(Calendar.SECOND, 0); mid.set(Calendar.MILLISECOND, 0);
        double tz = TimeZone.getDefault().getOffset(mid.getTimeInMillis()) / 3600000.0;

        double noon = midDay(jd, 12 / 24.0);
        double fajr = sunAngle(jd, 5 / 24.0, 18.5, lat, true);
        double sunrise = sunAngle(jd, 6 / 24.0, 0.833, lat, true);
        double dhuhr = midDay(jd, 12 / 24.0);
        double asr = asrTime(jd, 13 / 24.0, lat);
        double maghrib = sunAngle(jd, 18 / 24.0, 0.833, lat, false);
        boolean ramadan = false;
        int[] h = Wg.hijriOf(day);
        if (h != null && h[1] == 9) ramadan = true;
        double isha = maghrib + (ramadan ? 120 : 90) / 60.0;

        double adj = tz - lng / 15;
        double[] t = {fajr + adj, dhuhr + adj, asr + adj, maghrib + adj, isha + adj};
        t[1] += 1 / 60.0; // دقيقة احتياط بعد الزوال
        long[] r = new long[5];
        Calendar base = (Calendar) day.clone();
        base.set(Calendar.HOUR_OF_DAY, 0); base.set(Calendar.MINUTE, 0); base.set(Calendar.SECOND, 0); base.set(Calendar.MILLISECOND, 0);
        for (int i = 0; i < 5; i++) {
            double hrs = t[i];
            if (Double.isNaN(hrs)) hrs = 0;
            long mins = Math.round(hrs * 60); // تقريب لأقرب دقيقة
            r[i] = base.getTimeInMillis() + mins * 60_000L;
        }
        return r;
    }

    static double[] sunPos(double jd) {
        double D = jd - 2451545.0;
        double g = fix(357.529 + 0.98560028 * D, 360);
        double q = fix(280.459 + 0.98564736 * D, 360);
        double L = fix(q + 1.915 * Math.sin(rad(g)) + 0.020 * Math.sin(rad(2 * g)), 360);
        double e = 23.439 - 0.00000036 * D;
        double RA = deg(Math.atan2(Math.cos(rad(e)) * Math.sin(rad(L)), Math.cos(rad(L)))) / 15;
        double eqt = q / 15 - fix(RA, 24);
        double decl = deg(Math.asin(Math.sin(rad(e)) * Math.sin(rad(L))));
        return new double[]{decl, eqt};
    }

    static double midDay(double jd, double t) {
        double eqt = sunPos(jd + t)[1];
        return fix(12 - eqt, 24);
    }

    static double sunAngle(double jd, double t, double angle, double lat, boolean ccw) {
        double decl = sunPos(jd + t)[0];
        double noon = midDay(jd, t);
        double v = (-Math.sin(rad(angle)) - Math.sin(rad(decl)) * Math.sin(rad(lat))) / (Math.cos(rad(decl)) * Math.cos(rad(lat)));
        double T = deg(Math.acos(Math.max(-1, Math.min(1, v)))) / 15;
        return noon + (ccw ? -T : T);
    }

    static double asrTime(double jd, double t, double lat) {
        double decl = sunPos(jd + t)[0];
        double angle = -deg(Math.atan(1 / (1 + Math.tan(rad(Math.abs(lat - decl))))));
        return sunAngle(jd, t, angle, lat, false);
    }

    static long[] today(Context c) { return forDay(c, Calendar.getInstance()); }

    static long tomorrowFajr(Context c) {
        Calendar t = Calendar.getInstance(); t.add(Calendar.DAY_OF_MONTH, 1);
        return forDay(c, t)[0];
    }

    static String hm(long ms) {
        Calendar c = Calendar.getInstance(); c.setTimeInMillis(ms);
        int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
        return (h % 12 == 0 ? 12 : h % 12) + ":" + (m < 10 ? "0" : "") + m;
    }
}
