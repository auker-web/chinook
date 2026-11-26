package com.novatool.flipweather.util;

import com.novatool.flipweather.model.Place;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Calendar-day historical high/low near a place via Open-Meteo ERA5 archive.
 * <p>
 * These are reanalysis grid extremes (roughly since 1985), not official NWS
 * station records. Labeled honestly in the UI.
 */
public final class RecordTemps {
    /** First year of the batch we request — ERA5 coverage is solid here. */
    public static final int FROM_YEAR = 1985;

    private static final ConcurrentHashMap<String, Result> MEM = new ConcurrentHashMap<>();

    private RecordTemps() {}

    public static final class Result {
        public final double highF, lowF;
        public final int highYear, lowYear;
        public final int fromYear, toYear;

        public Result(double highF, int highYear, double lowF, int lowYear, int fromYear, int toYear) {
            this.highF = highF;
            this.highYear = highYear;
            this.lowF = lowF;
            this.lowYear = lowYear;
            this.fromYear = fromYear;
            this.toYear = toYear;
        }
    }

    /** Lookup for today + {@code dayOffset} calendar days (0 = today). */
    public static Result forDay(Place place, int dayOffset) {
        if (place == null) return null;
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, Math.max(0, dayOffset));
        int month = cal.get(Calendar.MONTH) + 1;
        int day = cal.get(Calendar.DAY_OF_MONTH);
        return forCalendarDay(place.lat, place.lon, month, day);
    }

    /**
     * Historical high/low for one calendar day (month 1–12, day 1–31) near lat/lon.
     * Returns null on network/parse failure — callers omit the section.
     */
    public static Result forCalendarDay(double lat, double lon, int month, int day) {
        if (month < 1 || month > 12 || day < 1 || day > 31) return null;
        String key = cacheKey(lat, lon, month, day);
        Result hit = MEM.get(key);
        if (hit != null) return hit;
        try {
            Result r = fetch(lat, lon, month, day);
            if (r != null) MEM.put(key, r);
            return r;
        } catch (Exception e) {
            return null;
        }
    }

    /** Warm the in-memory cache (safe to call from {@link Http#IO}). */
    public static void prefetch(Place place, int dayOffset) {
        forDay(place, dayOffset);
    }

    private static Result fetch(double lat, double lon, int month, int day) throws Exception {
        int toYear = Calendar.getInstance().get(Calendar.YEAR) - 1;
        if (toYear < FROM_YEAR) return null;

        String md = String.format(Locale.US, "%02d-%02d", month, day);
        StringBuilder lats = new StringBuilder();
        StringBuilder lons = new StringBuilder();
        StringBuilder starts = new StringBuilder();
        int n = 0;
        for (int y = FROM_YEAR; y <= toYear; y++) {
            if (n > 0) {
                lats.append(',');
                lons.append(',');
                starts.append(',');
            }
            lats.append(String.format(Locale.US, "%.4f", lat));
            lons.append(String.format(Locale.US, "%.4f", lon));
            starts.append(y).append('-').append(md);
            n++;
        }

        String url = "https://archive-api.open-meteo.com/v1/archive"
                + "?latitude=" + lats
                + "&longitude=" + lons
                + "&start_date=" + starts
                + "&end_date=" + starts
                + "&daily=temperature_2m_max,temperature_2m_min"
                + "&temperature_unit=fahrenheit&timezone=auto";

        String body = Http.getString(url).trim();
        if (body.length() == 0) return null;

        double bestHigh = Double.NEGATIVE_INFINITY;
        double bestLow = Double.POSITIVE_INFINITY;
        int highYear = 0;
        int lowYear = 0;
        int samples = 0;

        if (body.charAt(0) == '[') {
            JSONArray arr = new JSONArray(body);
            for (int i = 0; i < arr.length(); i++) {
                Sample s = sampleOf(arr.getJSONObject(i));
                if (s == null) continue;
                samples++;
                if (s.maxF > bestHigh) {
                    bestHigh = s.maxF;
                    highYear = s.year;
                }
                if (s.minF < bestLow) {
                    bestLow = s.minF;
                    lowYear = s.year;
                }
            }
        } else {
            Sample s = sampleOf(new JSONObject(body));
            if (s != null) {
                samples = 1;
                bestHigh = s.maxF;
                bestLow = s.minF;
                highYear = s.year;
                lowYear = s.year;
            }
        }

        if (samples < 5 || highYear == 0 || lowYear == 0) return null;
        return new Result(bestHigh, highYear, bestLow, lowYear, FROM_YEAR, toYear);
    }

    private static final class Sample {
        final double maxF, minF;
        final int year;

        Sample(double maxF, double minF, int year) {
            this.maxF = maxF;
            this.minF = minF;
            this.year = year;
        }
    }

    private static Sample sampleOf(JSONObject root) {
        if (root == null) return null;
        JSONObject daily = root.optJSONObject("daily");
        if (daily == null) return null;
        JSONArray times = daily.optJSONArray("time");
        JSONArray maxes = daily.optJSONArray("temperature_2m_max");
        JSONArray mins = daily.optJSONArray("temperature_2m_min");
        if (times == null || maxes == null || mins == null || times.length() == 0) return null;
        Object maxObj = maxes.opt(0);
        Object minObj = mins.opt(0);
        if (maxObj == null || minObj == null || maxObj == JSONObject.NULL || minObj == JSONObject.NULL) {
            return null;
        }
        double maxF = Format.num(maxObj);
        double minF = Format.num(minObj);
        String time = times.optString(0, "");
        if (time.length() < 4) return null;
        int year;
        try {
            year = Integer.parseInt(time.substring(0, 4));
        } catch (Exception e) {
            return null;
        }
        return new Sample(maxF, minF, year);
    }

    private static String cacheKey(double lat, double lon, int month, int day) {
        return String.format(Locale.US, "%.2f|%.2f|%02d-%02d", lat, lon, month, day);
    }
}
