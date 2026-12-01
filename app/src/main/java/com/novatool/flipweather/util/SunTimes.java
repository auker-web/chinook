package com.novatool.flipweather.util;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Approximate local sunrise / sunset from lat/lon.
 * NOAA solar calculator form (good to ~1 minute for mid-latitudes).
 * Used when a forecast source does not supply sun times (NWS, MET Norway).
 */
public final class SunTimes {
    private SunTimes() {}

    /** Sunrise/sunset for today + dayOffset in the PLACE's zone; see {@link PlaceZone}. */
    public static String[] forDay(double lat, double lon, int dayOffset, TimeZone tz) {
        return forDay(lat, lon, dayOffset, tz, System.currentTimeMillis());
    }

    /** Same, for an explicit "now" (used by tests). */
    public static String[] forDay(double lat, double lon, int dayOffset, TimeZone tz, long nowMillis) {
        try {
            Calendar cal = Calendar.getInstance(tz);
            cal.setTimeInMillis(nowMillis);
            cal.add(Calendar.DAY_OF_YEAR, dayOffset);
            int year = cal.get(Calendar.YEAR);
            double dayOfYear = cal.get(Calendar.DAY_OF_YEAR);
            cal.set(Calendar.HOUR_OF_DAY, 12);
            double tzHours = tz.getOffset(cal.getTimeInMillis()) / 3600000.0;

            double[] hours = riseSetLocalHours(lat, lon, year, dayOfYear, tzHours);
            if (hours == null) return new String[]{"—", "—"};
            return new String[]{clock(hours[0]), clock(hours[1])};
        } catch (Exception e) {
            return new String[]{"—", "—"};
        }
    }

    /** Estimated zone (no forecast zone id known). Prefer the 4-argument form. */
    public static String[] forDay(double lat, double lon, int dayOffset) {
        return forDay(lat, lon, dayOffset, PlaceZone.estimate(lon, TimeZone.getDefault(),
                System.currentTimeMillis()));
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

    /** Hours on a 0-24 clock to "7:12 AM" (rounded to the nearest minute). */
    static String clock(double localHour) {
        int total = (int) Math.round(localHour * 60.0);
        total = ((total % 1440) + 1440) % 1440;
        int h24 = total / 60, m = total % 60;
        int h12 = h24 % 12 == 0 ? 12 : h24 % 12;
        return h12 + ":" + (m < 10 ? "0" : "") + m + (h24 < 12 ? " AM" : " PM");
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
