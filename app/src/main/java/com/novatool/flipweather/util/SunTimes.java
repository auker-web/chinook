package com.novatool.flipweather.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Approximate local sunrise / sunset from lat/lon.
 * NOAA solar calculator form (good to ~1 minute for mid-latitudes).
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
            double dayOfYear = cal.get(Calendar.DAY_OF_YEAR);

            // Approximate timezone from longitude, then refine with device TZ offset
            TimeZone tz = TimeZone.getDefault();
            double tzHours = tz.getOffset(cal.getTimeInMillis()) / 3600000.0;

            double[] hours = riseSetLocalHours(lat, lon, year, dayOfYear, tzHours);
            if (hours == null) return new String[]{"—", "—"};

            return new String[]{
                    formatHour(cal, hours[0], tz),
                    formatHour(cal, hours[1], tz)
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

    /**
     * @return [sunriseLocalHour, sunsetLocalHour] on a 0–24 clock, or null
     */
    private static double[] riseSetLocalHours(double lat, double lon, int year,
                                              double dayOfYear, double tzHours) {
        // Two passes (sunrise ~6h, sunset ~18h) per NOAA spreadsheet
        double rise = solarEvent(lat, lon, year, dayOfYear, tzHours, true);
        double set = solarEvent(lat, lon, year, dayOfYear, tzHours, false);
        if (Double.isNaN(rise) || Double.isNaN(set)) return null;
        return new double[]{rise, set};
    }

    private static double solarEvent(double lat, double lon, int year, double dayOfYear,
                                     double tzHours, boolean sunrise) {
        double lngHour = lon / 15.0;
        double t = sunrise
                ? dayOfYear + ((6.0 - lngHour) / 24.0)
                : dayOfYear + ((18.0 - lngHour) / 24.0);

        double M = (0.9856 * t) - 3.289;
        double L = mod360(M + (1.916 * Math.sin(Math.toRadians(M)))
                + (0.020 * Math.sin(Math.toRadians(2 * M))) + 282.634);

        double RA = Math.toDegrees(Math.atan(0.91764 * Math.tan(Math.toRadians(L))));
        RA = mod360(RA);
        double Lquadrant = Math.floor(L / 90.0) * 90.0;
        double RAquadrant = Math.floor(RA / 90.0) * 90.0;
        RA = (RA + (Lquadrant - RAquadrant)) / 15.0;

        double sinDec = 0.39782 * Math.sin(Math.toRadians(L));
        double cosDec = Math.cos(Math.asin(sinDec));

        double zenith = 90.833; // official sunrise/set with refraction
        double cosH = (Math.cos(Math.toRadians(zenith))
                - (sinDec * Math.sin(Math.toRadians(lat))))
                / (cosDec * Math.cos(Math.toRadians(lat)));
        if (cosH > 1.0 || cosH < -1.0) return Double.NaN;

        double H = sunrise
                ? 360.0 - Math.toDegrees(Math.acos(cosH))
                : Math.toDegrees(Math.acos(cosH));
        H = H / 15.0;

        double T = H + RA - (0.06571 * t) - 6.622;
        double UT = mod24(T - lngHour);
        return mod24(UT + tzHours);
    }

    private static String formatHour(Calendar day, double localHour, TimeZone tz) {
        int h = (int) Math.floor(localHour);
        int m = (int) Math.round((localHour - h) * 60.0);
        if (m >= 60) { m -= 60; h += 1; }
        h = ((h % 24) + 24) % 24;
        Calendar c = (Calendar) day.clone();
        c.setTimeZone(tz);
        c.set(Calendar.HOUR_OF_DAY, h);
        c.set(Calendar.MINUTE, m);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        SimpleDateFormat fmt = new SimpleDateFormat("h:mm a", Locale.US);
        fmt.setTimeZone(tz);
        return fmt.format(c.getTime());
    }

    private static double mod360(double x) {
        double r = x % 360.0;
        return r < 0 ? r + 360.0 : r;
    }

    private static double mod24(double x) {
        double r = x % 24.0;
        return r < 0 ? r + 24.0 : r;
    }
}
