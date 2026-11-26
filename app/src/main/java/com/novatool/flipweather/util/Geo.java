package com.novatool.flipweather.util;

import com.novatool.flipweather.model.Place;

/** Rough geographic helpers for provider coverage tips. */
public final class Geo {
    private Geo() {}

    /**
     * Approximate U.S. coverage for NWS api.weather.gov:
     * CONUS, Alaska, Hawaii, Puerto Rico, and nearby territories.
     * Not a legal boundary — used only to suggest Open-Meteo outside this box.
     */
    public static boolean likelyNwsCoverage(double lat, double lon) {
        // Puerto Rico / Virgin Islands
        if (lat >= 17.5 && lat <= 19.5 && lon >= -68.0 && lon <= -64.0) return true;
        // Hawaii
        if (lat >= 18.5 && lat <= 22.5 && lon >= -161.0 && lon <= -154.0) return true;
        // Alaska
        if (lat >= 51.0 && lat <= 72.0 && lon >= -180.0 && lon <= -129.0) return true;
        // CONUS + nearby
        if (lat >= 24.0 && lat <= 49.5 && lon >= -125.0 && lon <= -66.0) return true;
        return false;
    }

    public static boolean likelyNwsCoverage(Place place) {
        return place != null && likelyNwsCoverage(place.lat, place.lon);
    }

    public static String placeKey(Place place) {
        if (place == null) return "";
        return String.format(java.util.Locale.US, "%.3f,%.3f", place.lat, place.lon);
    }
}
