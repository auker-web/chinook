package com.novatool.flipweather.util;

import java.util.Locale;

/**
 * Pure text for the "Status bar temperature" notification: the few characters drawn as the
 * status-bar icon, and the shade title. No Android classes, so it is unit tested.
 */
public final class StatusTempText {
    private StatusTempText() {}

    /** Shown when there is no temperature to draw. */
    public static final String NO_DATA = "--";

    /** Whole-number temperature in the chosen unit, or null when unknown (NaN / infinite). */
    public static Long whole(double tempF, boolean celsius) {
        if (Double.isNaN(tempF) || Double.isInfinite(tempF)) return null;
        double v = celsius ? (tempF - 32) * 5 / 9.0 : tempF;
        return Math.round(v);
    }

    /**
     * Characters for the status-bar icon. One or two digits keep a degree sign ("29°", "7°");
     * three digits and negatives drop it so the number stays as large as possible
     * ("102", "-5", "-40"). Unknown gives "--".
     */
    public static String iconText(double tempF, boolean celsius) {
        Long w = whole(tempF, celsius);
        if (w == null) return NO_DATA;
        long v = w;
        String digits = String.valueOf(v);
        if (v >= 0 && v <= 99) return digits + "°";
        return digits;
    }

    /** Shade title, e.g. "29°F Clear · Nekoosa, WI". Missing parts are left out. */
    public static String title(double tempF, boolean celsius, String summary, String placeLabel) {
        Long w = whole(tempF, celsius);
        StringBuilder sb = new StringBuilder();
        sb.append(w == null ? NO_DATA : String.valueOf(w)).append(celsius ? "°C" : "°F");
        if (summary != null && summary.trim().length() > 0) sb.append(' ').append(summary.trim());
        if (placeLabel != null && placeLabel.trim().length() > 0) sb.append(" · ").append(placeLabel.trim());
        return sb.toString();
    }

    /** Menu label for an interval, e.g. "30 min". */
    public static String intervalLabel(int minutes) {
        return String.format(Locale.US, "%d min", minutes);
    }
}
