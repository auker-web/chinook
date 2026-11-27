package com.novatool.flipweather.data;

import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.WeatherAlert;
import com.novatool.flipweather.util.Format;
import com.novatool.flipweather.util.Http;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AlertFetcher {
    private AlertFetcher() {}

    public static List<WeatherAlert> fetch(Place place) throws Exception {
        List<WeatherAlert> out = new ArrayList<>();
        out.addAll(fetchNws(place));
        WeatherAlert aq = fetchAirQuality(place);
        if (aq != null) out.add(aq);
        return out;
    }

    /** Alerts the user opted into (Menu → Options toggles). */
    public static List<WeatherAlert> enabledOnly(List<WeatherAlert> alerts) {
        List<WeatherAlert> out = new ArrayList<>();
        if (alerts == null) return out;
        for (WeatherAlert a : alerts) {
            if (a == null) continue;
            if (isAirQuality(a)) {
                if (Prefs.airQualityAlertsEnabled()) out.add(a);
            } else if (Prefs.severeAlertsEnabled()) {
                out.add(a);
            }
        }
        return out;
    }

    public static boolean isAirQuality(WeatherAlert a) {
        return a != null && "AIR QUALITY".equalsIgnoreCase(a.source);
    }

    private static List<WeatherAlert> fetchNws(Place place) {
        List<WeatherAlert> out = new ArrayList<>();
        try {
            String url = String.format(Locale.US,
                    "https://api.weather.gov/alerts/active?point=%.4f,%.4f&status=actual",
                    place.lat, place.lon);
            JSONObject root = new JSONObject(Http.getString(url));
            JSONArray features = root.optJSONArray("features");
            if (features == null) return out;
            for (int i = 0; i < features.length(); i++) {
                JSONObject f = features.getJSONObject(i);
                JSONObject p = f.optJSONObject("properties");
                if (p == null) continue;
                String id = p.optString("id", f.optString("id", "nws-" + i));
                out.add(new WeatherAlert(
                        id,
                        p.optString("event", "Weather Alert"),
                        p.optString("severity", "Unknown"),
                        p.optString("headline", p.optString("event", "Alert")),
                        p.optString("description", ""),
                        p.optString("instruction", ""),
                        "NWS"
                ));
            }
        } catch (Exception ignored) {}
        return out;
    }

    /** Only when US AQI is Unhealthy (151+) or worse. */
    private static WeatherAlert fetchAirQuality(Place place) {
        try {
            String url = String.format(Locale.US,
                    "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.4f&longitude=%.4f&current=us_aqi,pm2_5,pm10",
                    place.lat, place.lon);
            JSONObject root = new JSONObject(Http.getString(url));
            JSONObject current = root.optJSONObject("current");
            if (current == null) return null;
            int aqi = Format.numInt(current.opt("us_aqi"));
            if (aqi < 151) return null;
            String level = aqi >= 301 ? "Hazardous" : aqi >= 201 ? "Very Unhealthy" : "Unhealthy";
            double pm25 = Format.num(current.opt("pm2_5"));
            double pm10 = Format.num(current.opt("pm10"));
            return new WeatherAlert(
                    "aqi-" + aqi,
                    "Air Quality Alert",
                    level,
                    "Air Quality Alert — " + level + " (AQI " + aqi + ")",
                    String.format(Locale.US, "US AQI is %d (%s). PM2.5: %.1f µg/m³, PM10: %.1f µg/m³.",
                            aqi, level, pm25, pm10),
                    "Reduce prolonged outdoor exertion until air quality improves.",
                    "AIR QUALITY"
            );
        } catch (Exception e) {
            return null;
        }
    }
}
