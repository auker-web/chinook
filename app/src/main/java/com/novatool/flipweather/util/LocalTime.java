package com.novatool.flipweather.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Time labels for a place. Forecast sources send either the place's LOCAL wall clock
 * ("2026-12-01T07:12", Open-Meteo) or an instant with a UTC offset (NWS) or in UTC (MET Norway).
 * Local strings are re-formatted as-is, never converted through the phone's time zone.
 */
public final class LocalTime {
    private LocalTime() {}

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    /** "yyyy-MM-dd'T'HH:mm..." local wall clock to e.g. "Tue 5 AM", or fallback if unparsable. */
    public static String hourLabel(String isoLocal) {
        try {
            return reformat(isoLocal, "EEE h a");
        } catch (Exception e) {
            return isoLocal != null && isoLocal.length() > 5
                    ? isoLocal.substring(isoLocal.length() - 5) : String.valueOf(isoLocal);
        }
    }

    /** Local wall clock to "7:12 AM"; "—" if unparsable. */
    public static String clock(String isoLocal) {
        try {
            return reformat(isoLocal, "h:mm a");
        } catch (Exception e) {
            return "—";
        }
    }

    /** "yyyy-MM-dd" to "Tue 12/1". */
    public static String dayLabel(String isoDate) throws Exception {
        return reformat(isoDate.substring(0, 10), "yyyy-MM-dd", "EEE M/d");
    }

    private static String reformat(String iso, String outPattern) throws Exception {
        return reformat(iso.substring(0, 16), "yyyy-MM-dd'T'HH:mm", outPattern);
    }

    private static String reformat(String s, String inPattern, String outPattern) throws Exception {
        SimpleDateFormat in = new SimpleDateFormat(inPattern, Locale.US);
        in.setTimeZone(UTC);
        Date d = in.parse(s);
        SimpleDateFormat out = new SimpleDateFormat(outPattern, Locale.US);
        out.setTimeZone(UTC);
        return out.format(d);
    }

    /** An instant in UTC ("2026-12-01T13:00:00Z") shown on the wall clock of zone tz, as a label. */
    public static String hourLabelFromUtc(String isoUtc, TimeZone tz) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
            in.setTimeZone(UTC);
            Date d = in.parse(isoUtc.substring(0, 16));
            SimpleDateFormat out = new SimpleDateFormat("EEE h a", Locale.US);
            out.setTimeZone(tz);
            return out.format(d);
        } catch (Exception e) {
            return isoUtc;
        }
    }

    /** Local calendar date ("yyyy-MM-dd") in zone tz of a UTC instant. */
    public static String localDate(String isoUtc, TimeZone tz) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
            in.setTimeZone(UTC);
            Date d = in.parse(isoUtc.substring(0, 16));
            SimpleDateFormat out = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            out.setTimeZone(tz);
            return out.format(d);
        } catch (Exception e) {
            return isoUtc.length() >= 10 ? isoUtc.substring(0, 10) : isoUtc;
        }
    }

    /** Local hour of day (0-23) in zone tz of a UTC instant, or -1. */
    public static int localHour(String isoUtc, TimeZone tz) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
            in.setTimeZone(UTC);
            Date d = in.parse(isoUtc.substring(0, 16));
            SimpleDateFormat out = new SimpleDateFormat("H", Locale.US);
            out.setTimeZone(tz);
            return Integer.parseInt(out.format(d));
        } catch (Exception e) {
            return -1;
        }
    }
}
