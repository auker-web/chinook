package com.novatool.flipweather.data;

import com.novatool.flipweather.model.CurrentWeather;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.HourForecast;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.util.Format;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.LocalTime;
import com.novatool.flipweather.util.PlaceZone;
import com.novatool.flipweather.util.Solunar;
import com.novatool.flipweather.util.SunTimes;
import com.novatool.flipweather.util.WeatherIcons;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** U.S. NWS api.weather.gov — HTTPS + User-Agent required. */
public final class NwsProvider implements WeatherProvider {
    @Override public String id() { return "nws"; }
    @Override public String displayName() { return "National Weather Service"; }
    @Override public String detail() {
        return "Default · Official U.S. · ~7 days · 48-hour hourly";
    }

    @Override
    public ForecastBundle fetch(Place place) throws Exception {
        String pointsUrl = String.format(Locale.US,
                "https://api.weather.gov/points/%.4f,%.4f", place.lat, place.lon);
        JSONObject points = new JSONObject(Http.getString(pointsUrl));
        JSONObject props = points.getJSONObject("properties");
        String forecastUrl = props.getString("forecast");
        String hourlyUrl = props.getString("forecastHourly");
        // The place's own zone (e.g. America/Los_Angeles), NOT the phone's.
        final String zoneId = props.optString("timeZone", "");
        final TimeZone tz = PlaceZone.resolve(zoneId, place.lat, place.lon);
        requireHttps(forecastUrl);
        requireHttps(hourlyUrl);

        JSONArray periods = new JSONObject(Http.getString(forecastUrl))
                .getJSONObject("properties").getJSONArray("periods");
        JSONArray hPeriods = new JSONObject(Http.getString(hourlyUrl))
                .getJSONObject("properties").getJSONArray("periods");

        ArrayList<HourForecast> hours = new ArrayList<>();
        for (int h = 0; h < hPeriods.length() && hours.size() < 48; h++) {
            JSONObject p = hPeriods.getJSONObject(h);
            String hs = p.optString("shortForecast", "");
            String st = p.optString("startTime", "");
            hours.add(new HourForecast(LocalTime.hourLabel(st),
                    toF(p), hs, WeatherIcons.fromText(hs), precip(p), wind(p),
                    dateOf(st), hourOf(st)));
        }

        ArrayList<DayForecast> days = new ArrayList<>();
        int i = 0;
        while (i < periods.length() && days.size() < 14) {
            JSONObject p = periods.getJSONObject(i);
            double high = toF(p);
            double low = high;
            String label = p.optString("name", "Day");
            boolean isDay = p.optBoolean("isDaytime", true);
            if (isDay && i + 1 < periods.length()
                    && !periods.getJSONObject(i + 1).optBoolean("isDaytime", true)) {
                double nt = toF(periods.getJSONObject(i + 1));
                high = Math.max(high, nt);
                low = Math.min(low, nt);
                i += 2;
            } else {
                // A night period with no daytime period before it ("Tonight" in the evening):
                // its temperature is the low. Today's high comes from the hourly forecast for
                // the same date (the daytime period itself is no longer listed).
                if (!isDay) {
                    high = highFromHours(hours, dateOf(p.optString("startTime", "")), low);
                }
                i++;
            }
            String lowLabel = label.toLowerCase(Locale.US);
            if (lowLabel.contains("today") || lowLabel.contains("afternoon")) label = "Today";
            double windMph = wind(p);
            int precip = precip(p);
            String summary = p.optString("shortForecast", "Weather");
            int wc = WeatherIcons.fromText(summary);
            int dayIdx = days.size();
            Solunar sol = Solunar.forDay(dayIdx, place.lat, wc, windMph, precip);
            String[] sun = SunTimes.forDay(place.lat, place.lon, dayIdx, tz);
            days.add(new DayForecast(label, high, low, summary,
                    wc, precip, 0, windMph, sol.bestHunt, sol.bestFish, sol.hunt, sol.fish, sol.moon,
                    sun[0], sun[1], dateOf(p.optString("startTime", ""))));
        }

        JSONObject now = hPeriods.length() > 0 ? hPeriods.getJSONObject(0) : new JSONObject();
        double nowTemp = toF(now);
        String nowSummary = now.optString("shortForecast", "Weather");
        int nowCode = WeatherIcons.fromText(nowSummary);
        String[] todaySun = SunTimes.forDay(place.lat, place.lon, 0, tz);
        CurrentWeather current = new CurrentWeather(
                nowTemp, nowTemp,
                now.optJSONObject("relativeHumidity") != null
                        ? now.getJSONObject("relativeHumidity").optInt("value", 0) : 0,
                wind(now), wind(now), now.optString("windDirection", ""),
                nowSummary, nowCode,
                days.isEmpty() ? nowTemp : days.get(0).highF,
                days.isEmpty() ? nowTemp : days.get(0).lowF,
                todaySun[0], todaySun[1]
        );

        return new ForecastBundle(current, days, hours, new ArrayList<>(), displayName(), zoneId);
    }

    /**
     * High for a day whose only listed period is the night: the warmest hourly temperature on
     * {@code date}, but never below {@code low}. Falls back to {@code low} when no hours match.
     */
    static double highFromHours(List<HourForecast> hours, String date, double low) {
        double high = low;
        if (hours == null || date == null || date.length() == 0) return high;
        for (HourForecast h : hours) {
            if (h != null && date.equals(h.date) && !Double.isNaN(h.tempF)) high = Math.max(high, h.tempF);
        }
        return high;
    }

    private static void requireHttps(String url) throws Exception {
        if (url == null || !url.startsWith("https://")) throw new Exception("NWS returned non-HTTPS URL");
    }

    private static double toF(JSONObject p) {
        double t = Format.num(p.opt("temperature"));
        if ("C".equalsIgnoreCase(p.optString("temperatureUnit", "F"))) return t * 9 / 5 + 32;
        return t;
    }

    private static double wind(JSONObject p) {
        String s = p.optString("windSpeed", "0");
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) digits.append(c);
            else if (digits.length() > 0) break;
        }
        try { return Double.parseDouble(digits.toString()); } catch (Exception e) { return 0; }
    }

    private static int precip(JSONObject p) {
        JSONObject pop = p.optJSONObject("probabilityOfPrecipitation");
        return pop == null ? 0 : pop.optInt("value", 0);
    }

    /** "2026-12-01T06:00:00-08:00" to "2026-12-01" (the place's own local date). */
    static String dateOf(String iso) {
        return iso != null && iso.length() >= 10 ? iso.substring(0, 10) : "";
    }

    /** "2026-12-01T06:00:00-08:00" to 6 (local hour), or -1. */
    static int hourOf(String iso) {
        try { return Integer.parseInt(iso.substring(11, 13)); } catch (Exception e) { return -1; }
    }
}
