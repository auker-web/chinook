package com.novatool.flipweather.util;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

/**
 * Which time zone a place is in. Times for a place (sunrise, sunset, hourly labels) must be
 * shown in the PLACE's zone, never the phone's: a phone on Central time looking at Eureka, CA
 * must still show Pacific times.
 */
public final class PlaceZone {
    private PlaceZone() {}

    private static Set<String> known;

    /** True when id names a zone this phone knows (e.g. "America/Los_Angeles"). */
    public static synchronized boolean valid(String id) {
        if (id == null || id.length() == 0) return false;
        if (known == null) known = new HashSet<>(Arrays.asList(TimeZone.getAvailableIDs()));
        return known.contains(id);
    }

    /**
     * Zone for a place. Uses the id from the forecast source (NWS "timeZone", Open-Meteo
     * "timezone") when there is one. Otherwise falls back to an estimate from longitude.
     */
    public static TimeZone resolve(String zoneId, double lat, double lon) {
        return resolve(zoneId, lon, TimeZone.getDefault(), System.currentTimeMillis());
    }

    public static TimeZone resolve(String zoneId, double lon, TimeZone device, long when) {
        if (valid(zoneId)) return TimeZone.getTimeZone(zoneId);
        return estimate(lon, device, when);
    }

    /**
     * Fallback when no zone id is known (MET Norway, or very old caches): the phone's own zone
     * if its clock is within 45 minutes of the place's solar time, otherwise a fixed whole-hour
     * offset from longitude. Approximate (ignores daylight saving for the fixed offset).
     */
    public static TimeZone estimate(double lon, TimeZone device, long when) {
        double nominal = lon / 15.0;
        if (device != null) {
            double dev = device.getOffset(when) / 3600000.0;
            if (Math.abs(dev - nominal) <= 0.75) return device;
        }
        int hours = (int) Math.round(nominal);
        hours = Math.max(-12, Math.min(14, hours));
        String id = String.format(Locale.US, "GMT%s%02d:00", hours < 0 ? "-" : "+", Math.abs(hours));
        return TimeZone.getTimeZone(id);
    }
}
