package com.mohsen.almusalli;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Calendar;
import java.util.TimeZone;

public final class OfflinePrayerCalculator {
    private static final String PREFS = "prayer_alarms";
    private static final double DEFAULT_LAT = 21.3891;
    private static final double DEFAULT_LON = 39.8579;

    public static void saveLocation(Context context, double lat, double lon, int method) {
        if (!Double.isFinite(lat) || !Double.isFinite(lon) ||
            lat < -90 || lat > 90 || lon < -180 || lon > 180) return;
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong("__LAT__", Double.doubleToRawLongBits(lat))
            .putLong("__LON__", Double.doubleToRawLongBits(lon))
            .putInt("__METHOD__", method).apply();
    }

    public static long nextPrayerTimeMillis(Context context, String prayer, long dateMillis) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        double lat = Double.longBitsToDouble(p.getLong("__LAT__", Double.doubleToRawLongBits(DEFAULT_LAT)));
        double lon = Double.longBitsToDouble(p.getLong("__LON__", Double.doubleToRawLongBits(DEFAULT_LON)));
        int method = p.getInt("__METHOD__", 4);
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(dateMillis);
        day.set(Calendar.HOUR_OF_DAY, 12);
        day.set(Calendar.MINUTE, 0);
        day.set(Calendar.SECOND, 0);
        day.set(Calendar.MILLISECOND, 0);
        double jd = day.getTimeInMillis() / 86400000.0 + 2440587.5;
        double t = (jd - 2451545.0) / 36525.0;
        double rad = Math.PI / 180.0, deg = 180.0 / Math.PI;
        double l0 = norm(280.46646 + t * (36000.76983 + 0.0003032 * t));
        double m = (357.52911 + t * (35999.05029 - 0.0001537 * t)) * rad;
        double e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t);
        double c = Math.sin(m) * (1.914602 - t * (0.004817 + 0.000014 * t))
            + Math.sin(2*m) * (0.019993 - 0.000101*t) + Math.sin(3*m)*0.000289;
        double omega = (125.04 - 1934.136*t)*rad;
        double lambda = (l0+c-0.00569-0.00478*Math.sin(omega))*rad;
        double eps0 = 23 + (26 + (21.448-t*(46.815+t*(0.00059-t*0.001813)))/60)/60;
        double eps = (eps0 + 0.00256*Math.cos(omega))*rad;
        double decl = Math.asin(Math.sin(eps)*Math.sin(lambda));
        double y = Math.pow(Math.tan(eps/2),2), l = l0*rad;
        double eq = 4*deg*(y*Math.sin(2*l)-2*e*Math.sin(m)
            +4*e*y*Math.sin(m)*Math.cos(2*l)-0.5*y*y*Math.sin(4*l)-1.25*e*e*Math.sin(2*m));
        double timezone = TimeZone.getDefault().getOffset(day.getTimeInMillis()) / 3600000.0;
        double solarNoon = 12 + timezone - lon/15.0 - eq/60.0;
        double fajrAngle = method == 3 ? 18.0 : (method == 5 ? 19.5 : 18.5);
        double ishaAngle = method == 3 ? 17.0 : 17.5;
        double sunset = solarNoon + hourAngle(-0.833, lat, decl);
        double fajr = solarNoon - hourAngle(-fajrAngle, lat, decl);
        double asrAltitude = Math.atan(1.0/(1.0+Math.tan(Math.abs(lat*rad-decl))))*deg;
        double asr = solarNoon + hourAngle(asrAltitude, lat, decl);
        boolean ramadan = false;
        try {
            android.icu.util.IslamicCalendar hijri = new android.icu.util.IslamicCalendar(day.getTimeZone());
            hijri.setTimeInMillis(day.getTimeInMillis());
            ramadan = hijri.get(android.icu.util.Calendar.MONTH) == 8;
        } catch (Throwable ignored) {}
        double isha = method == 4 ? sunset + (ramadan ? 2.0 : 1.5) : solarNoon + hourAngle(-ishaAngle, lat, decl);
        double minutes;
        switch (prayer) {
            case "الفجر": minutes = fajr*60; break;
            case "الظهر": minutes = (solarNoon+1.0/60.0)*60; break;
            case "العصر": minutes = asr*60; break;
            case "المغرب": minutes = sunset*60; break;
            case "العشاء": minutes = isha*60; break;
            default: return dateMillis;
        }
        Calendar target = Calendar.getInstance();
        target.setTimeInMillis(dateMillis);
        target.set(Calendar.HOUR_OF_DAY, 0);
        target.set(Calendar.MINUTE, 0);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);
        return target.getTimeInMillis() + Math.round(minutes * 60000.0);
    }

    private static double hourAngle(double altitude, double latitude, double declination) {
        double r = Math.PI/180.0, p = latitude*r;
        double v = (Math.sin(altitude*r)-Math.sin(p)*Math.sin(declination)) /
            (Math.cos(p)*Math.cos(declination));
        v = Math.max(-1.0, Math.min(1.0, v));
        return Math.acos(v)*180.0/Math.PI/15.0;
    }

    private static double norm(double value) {
        value %= 360.0;
        return value < 0 ? value + 360.0 : value;
    }

    private OfflinePrayerCalculator() {}
}