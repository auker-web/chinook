package com.novatool.flipweather.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Approximate local sunrise / sunset from lat/lon (NOAA-style solar formula).
 * Used when a forecast source does not supply sun times (NWS, MET Norway).
 */
public final class SunTimes {
    private SunTimes() {}

    /** Local sunrise/sunset strings for today + dayOffset (0 = today). */
    public static String[] forDay(double lat, double lon, int dayOffset) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_YEAR, dayOffset);
            int year = cal.get(Calendar.YEAR);
            int month = cal.get(Calendar.MONTH) + 1;
            int day = cal.get(Calendar.DAY_OF_MONTH);

            double jd = julianDate(year, month, day);
            double[] riseSet = riseSetJulian(jd, lat, lon);
            if (riseSet == null) {
                return new String[]{"—", "—"};
            }
            TimeZone tz = TimeZone.getDefault();
            return new String[]{
                    formatLocal(riseSet[0], tz),
                    formatLocal(riseSet[1], tz)
            };
        } catch (Exception e) {
            return new String[]{"—", "—"};
        }
    }

    public static String sunrise(double lat, double lon, int dayOffset) {
        return forDay(lat, lon, dayOffset)[0];
    }

    public static String sunset(double lat, double lon, int dayOffset) {
        return forDay(lat, lon, dayOffset)[1];
    }

    public static boolean usable(String s) {
        return s != null && s.length() > 0 && !"—".equals(s) && !"-".equals(s);
    }

    private static double julianDate(int year, int month, int day) {
        if (month <= 2) {
            year -= 1;
            month += 12;
        }
        int A = year / 100;
        int B = 2 - A + A / 4;
        return Math.floor(365.25 * (year + 4716))
                + Math.floor(30.6001 * (month + 1))
                + day + B - 1524.5;
    }

    /** Returns [sunriseJd, sunsetJd] or null if polar night/day. */
    private static double[] riseSetJulian(double jd, double latDeg, double lonDeg) {
        double n = jd - 2451545.0 + 0.0008;
        double Jstar = n - (lonDeg / 360.0);
        double M = Math.toRadians(mod360(357.5291 + 0.98560028 * Jstar));
        double C = 1.9148 * Math.sin(M) + 0.0200 * Math.sin(2 * M) + 0.0003 * Math.sin(3 * M);
        double lambda = Math.toRadians(mod360(Math.toDegrees(M) + C + 180.0 + 102.9372));
        double Jtransit = 2451545.0 + Jstar + 0.0053 * Math.sin(M) - 0.0069 * Math.sin(2 * lambda);
        double sinDec = Math.sin(lambda) * Math.sin(Math.toRadians(23.4397));
        double dec = Math.asin(sinDec);
        double lat = Math.toRadians(latDeg);
        double cosH = (Math.sin(Math.toRadians(-0.833)) - Math.sin(lat) * Math.sin(dec))
                / (Math.cos(lat) * Math.cos(dec));
        if (cosH < -1 || cosH > 1) return null; // midnight sun / polar night
        double H = Math.acos(cosH); // radians
        double Jrise = Jtransit - (H / (2 * Math.PI));
        double Jset = Jtransit + (H / (2 * Math.PI));
        return new double[]{Jrise, Jset};
    }

    private static String formatLocal(double julian, TimeZone tz) {
        // Julian day → Unix ms (JD 2440587.5 = 1970-01-01 00:00 UTC)
        long ms = Math.round((julian - 2440587.5) * 86400000.0);
        SimpleDateFormat fmt = new SimpleDateFormat("h:mm a", Locale.US);
        fmt.setTimeZone(tz);
        return fmt.format(new Date(ms));
    }

    private static double mod360(double x) {
        double r = x % 360.0;
        return r < 0 ? r + 360.0 : r;
    }
}
