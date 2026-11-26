package com.novatool.flipweather.data;

import com.novatool.flipweather.model.CurrentWeather;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.HourForecast;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.util.Format;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.Solunar;
import com.novatool.flipweather.util.SunTimes;
import com.novatool.flipweather.util.WeatherIcons;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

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
        requireHttps(forecastUrl);
        requireHttps(hourlyUrl);

        JSONArray periods = new JSONObject(Http.getString(forecastUrl))
                .getJSONObject("properties").getJSONArray("periods");
        JSONArray hPeriods = new JSONObject(Http.getString(hourlyUrl))
                .getJSONObject("properties").getJSONArray("periods");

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
            String[] sun = SunTimes.forDay(place.lat, place.lon, dayIdx);
            days.add(new DayForecast(label, high, low, summary,
                    wc, precip, 0, windMph, sol.bestHunt, sol.bestFish, sol.hunt, sol.fish, sol.moon,
                    sun[0], sun[1]));
        }

        JSONObject now = hPeriods.length() > 0 ? hPeriods.getJSONObject(0) : new JSONObject();
        double nowTemp = toF(now);
        String nowSummary = now.optString("shortForecast", "Weather");
        int nowCode = WeatherIcons.fromText(nowSummary);
        String[] todaySun = SunTimes.forDay(place.lat, place.lon, 0);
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

        ArrayList<HourForecast> hours = new ArrayList<>();
        for (int h = 0; h < hPeriods.length() && hours.size() < 48; h++) {
            JSONObject p = hPeriods.getJSONObject(h);
            String hs = p.optString("shortForecast", "");
            hours.add(new HourForecast(hourLabel(p.optString("startTime", "")),
                    toF(p), hs, WeatherIcons.fromText(hs), precip(p), wind(p)));
        }
        return new ForecastBundle(current, days, hours, new ArrayList<>(), displayName());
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

    private static String hourLabel(String iso) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);
            Date d = in.parse(iso);
            return new SimpleDateFormat("EEE h a", Locale.US).format(d);
        } catch (Exception e) {
            return iso.length() > 5 ? iso.substring(iso.length() - 5) : iso;
        }
    }
}
