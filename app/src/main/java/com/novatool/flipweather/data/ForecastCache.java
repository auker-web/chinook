package com.novatool.flipweather.data;

import com.novatool.flipweather.model.CurrentWeather;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.HourForecast;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.WeatherAlert;
import com.novatool.flipweather.util.CacheRepair;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * Persists the last successful forecast so Home can open offline.
 * On a successful network fetch the previous cache is replaced entirely.
 */
public final class ForecastCache {
    private ForecastCache() {}

    public static String keyFor(Place place, String providerId) {
        if (place == null) return "";
        return String.format(java.util.Locale.US, "%.4f,%.4f|%s", place.lat, place.lon, providerId);
    }

    public static ForecastBundle load(Place place) {
        if (place == null) return null;
        String want = keyFor(place, Prefs.providerId());
        String have = Prefs.forecastCacheKey();
        if (have.length() == 0 || !have.equals(want)) return null;
        String json = Prefs.forecastCacheJson();
        if (json == null || json.length() == 0) return null;
        try {
            return fromJson(new JSONObject(json), place, Prefs.forecastCacheAt());
        } catch (Exception e) {
            return null;
        }
    }

    public static long ageMs() {
        long at = Prefs.forecastCacheAt();
        if (at <= 0) return Long.MAX_VALUE;
        return System.currentTimeMillis() - at;
    }

    /** Replace any previous cache with this bundle in one atomic prefs write. */
    public static void save(Place place, ForecastBundle bundle) {
        if (place == null || bundle == null) return;
        try {
            String json = toJson(bundle).toString();
            Prefs.writeForecastCache(keyFor(place, Prefs.providerId()), json, System.currentTimeMillis());
        } catch (Exception ignored) {}
    }

    public static void clear() {
        Prefs.setForecastCacheJson("");
        Prefs.setForecastCacheKey("");
        Prefs.setForecastCacheAt(0L);
    }

    private static JSONObject toJson(ForecastBundle b) throws Exception {
        JSONObject root = new JSONObject();
        root.put("providerName", b.providerName);
        root.put("zoneId", b.zoneId);
        root.put("current", currentJson(b.current));
        JSONArray days = new JSONArray();
        for (DayForecast d : b.days) days.put(dayJson(d));
        root.put("days", days);
        JSONArray hours = new JSONArray();
        for (HourForecast h : b.hours) hours.put(hourJson(h));
        root.put("hours", hours);
        JSONArray alerts = new JSONArray();
        for (WeatherAlert a : b.alerts) alerts.put(alertJson(a));
        root.put("alerts", alerts);
        return root;
    }

    /** Reads a saved forecast; one saved before 1.0.40 (no "zoneId") is repaired, not dropped. */
    public static ForecastBundle fromJson(JSONObject root, Place place, long savedAtMs) throws Exception {
        ForecastBundle b = parse(root);
        if (!root.has("zoneId") && place != null) {
            b = CacheRepair.repair(b, place.lat, place.lon, savedAtMs, TimeZone.getDefault());
        }
        return b;
    }

    private static ForecastBundle parse(JSONObject root) throws Exception {
        CurrentWeather cur = currentFrom(root.getJSONObject("current"));
        List<DayForecast> days = new ArrayList<>();
        JSONArray dj = root.optJSONArray("days");
        if (dj != null) {
            for (int i = 0; i < dj.length(); i++) days.add(dayFrom(dj.getJSONObject(i)));
        }
        List<HourForecast> hours = new ArrayList<>();
        JSONArray hj = root.optJSONArray("hours");
        if (hj != null) {
            for (int i = 0; i < hj.length(); i++) hours.add(hourFrom(hj.getJSONObject(i)));
        }
        List<WeatherAlert> alerts = new ArrayList<>();
        JSONArray aj = root.optJSONArray("alerts");
        if (aj != null) {
            for (int i = 0; i < aj.length(); i++) alerts.add(alertFrom(aj.getJSONObject(i)));
        }
        return new ForecastBundle(cur, days, hours, alerts, root.optString("providerName", "Cached"), root.optString("zoneId", ""));
    }

    private static JSONObject currentJson(CurrentWeather c) throws Exception {
        JSONObject o = new JSONObject();
        o.put("tempF", c.tempF);
        o.put("feelsF", c.feelsF);
        o.put("humidity", c.humidity);
        o.put("windMph", c.windMph);
        o.put("gustMph", c.gustMph);
        o.put("windDir", c.windDir);
        o.put("summary", c.summary);
        o.put("weatherCode", c.weatherCode);
        o.put("highF", c.highF);
        o.put("lowF", c.lowF);
        o.put("sunrise", c.sunrise);
        o.put("sunset", c.sunset);
        return o;
    }

    private static CurrentWeather currentFrom(JSONObject o) {
        return new CurrentWeather(
                o.optDouble("tempF"), o.optDouble("feelsF"), o.optInt("humidity"),
                o.optDouble("windMph"), o.optDouble("gustMph"),
                o.optString("windDir", ""), o.optString("summary", ""),
                o.optInt("weatherCode"), o.optDouble("highF"), o.optDouble("lowF"),
                o.optString("sunrise", ""), o.optString("sunset", ""));
    }

    private static JSONObject dayJson(DayForecast d) throws Exception {
        JSONObject o = new JSONObject();
        o.put("label", d.label);
        o.put("highF", d.highF);
        o.put("lowF", d.lowF);
        o.put("summary", d.summary);
        o.put("weatherCode", d.weatherCode);
        o.put("precipChance", d.precipChance);
        o.put("precipIn", d.precipIn);
        o.put("windMph", d.windMph);
        o.put("bestHunt", d.bestHunt);
        o.put("bestFish", d.bestFish);
        o.put("huntScore", d.huntScore);
        o.put("fishScore", d.fishScore);
        o.put("moon", d.moon);
        o.put("sunrise", d.sunrise);
        o.put("sunset", d.sunset);
        o.put("date", d.date);
        return o;
    }

    private static DayForecast dayFrom(JSONObject o) {
        return new DayForecast(
                o.optString("label", ""), o.optDouble("highF"), o.optDouble("lowF"),
                o.optString("summary", ""), o.optInt("weatherCode"),
                o.optInt("precipChance"), o.optDouble("precipIn"), o.optDouble("windMph"),
                o.optString("bestHunt", ""), o.optString("bestFish", ""),
                o.optInt("huntScore"), o.optInt("fishScore"), o.optString("moon", ""),
                o.optString("sunrise", ""), o.optString("sunset", ""), o.optString("date", ""));
    }

    private static JSONObject hourJson(HourForecast h) throws Exception {
        JSONObject o = new JSONObject();
        o.put("label", h.label);
        o.put("tempF", h.tempF);
        o.put("summary", h.summary);
        o.put("weatherCode", h.weatherCode);
        o.put("precipChance", h.precipChance);
        o.put("windMph", h.windMph);
        o.put("date", h.date);
        o.put("hour", h.hour);
        return o;
    }

    private static HourForecast hourFrom(JSONObject o) {
        return new HourForecast(
                o.optString("label", ""), o.optDouble("tempF"), o.optString("summary", ""),
                o.optInt("weatherCode"), o.optInt("precipChance"), o.optDouble("windMph"),
                o.optString("date", ""), o.optInt("hour", -1));
    }

    private static JSONObject alertJson(WeatherAlert a) throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", a.id);
        o.put("event", a.event);
        o.put("severity", a.severity);
        o.put("headline", a.headline);
        o.put("description", a.description);
        o.put("instruction", a.instruction);
        o.put("source", a.source);
        o.put("expiresAt", a.expiresAtMillis);
        return o;
    }

    private static WeatherAlert alertFrom(JSONObject o) {
        return new WeatherAlert(
                o.optString("id", ""), o.optString("event", ""), o.optString("severity", ""),
                o.optString("headline", ""), o.optString("description", ""),
                o.optString("instruction", ""), o.optString("source", ""),
                o.optLong("expiresAt", 0L));
    }
}
