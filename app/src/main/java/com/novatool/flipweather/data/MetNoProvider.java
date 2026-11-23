package com.novatool.flipweather.data;

import com.novatool.flipweather.model.CurrentWeather;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.HourForecast;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.util.Format;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.Solunar;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** MET Norway Locationforecast 2.0 over HTTPS with User-Agent (required by api.met.no). */
public final class MetNoProvider implements WeatherProvider {
    @Override public String id() { return "met_no"; }
    @Override public String displayName() { return "MET Norway"; }
    @Override public String detail() { return "Norwegian Meteorological Institute (HTTPS)"; }

    @Override
    public ForecastBundle fetch(Place place) throws Exception {
        String url = String.format(Locale.US,
                "https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=%.4f&lon=%.4f",
                place.lat, place.lon);
        JSONObject root = new JSONObject(Http.getString(url));
        JSONArray series = root.getJSONObject("properties").getJSONArray("timeseries");
        if (series.length() == 0) throw new Exception("Empty MET Norway series");

        JSONObject first = series.getJSONObject(0).getJSONObject("data").getJSONObject("instant").getJSONObject("details");
        double tempC = Format.num(first.opt("air_temperature"));
        double tempF = tempC * 9 / 5 + 32;
        double windMph = Format.num(first.opt("wind_speed")) * 2.23694;
        int humidity = (int) Math.round(Format.num(first.opt("relative_humidity")));
        String windDir = Format.windDir(Format.num(first.opt("wind_from_direction")));

        LinkedHashMap<String, double[]> byDay = new LinkedHashMap<>(); // high, low, wind
        for (int i = 0; i < series.length(); i++) {
            JSONObject row = series.getJSONObject(i);
            String time = row.getString("time");
            String day = time.length() >= 10 ? time.substring(0, 10) : time;
            JSONObject d = row.getJSONObject("data").getJSONObject("instant").getJSONObject("details");
            double tF = Format.num(d.opt("air_temperature")) * 9 / 5 + 32;
            double w = Format.num(d.opt("wind_speed")) * 2.23694;
            double[] a = byDay.get(day);
            if (a == null) {
                byDay.put(day, new double[]{tF, tF, w});
            } else {
                a[0] = Math.max(a[0], tF);
                a[1] = Math.min(a[1], tF);
                a[2] = Math.max(a[2], w);
            }
        }

        ArrayList<DayForecast> days = new ArrayList<>();
        int idx = 0;
        for (Map.Entry<String, double[]> e : byDay.entrySet()) {
            if (days.size() >= 10) break;
            double[] a = e.getValue();
            Solunar sol = Solunar.forDay(idx, place.lat, 3, a[2], 20);
            String label = idx == 0 ? "Today" : dayLabel(e.getKey());
            days.add(new DayForecast(label, a[0], a[1], "Forecast", 3, 20, 0, a[2],
                    sol.bestHunt, sol.bestFish, sol.hunt, sol.fish, sol.moon));
            idx++;
        }

        ArrayList<HourForecast> hours = new ArrayList<>();
        for (int i = 0; i < series.length() && hours.size() < 24; i++) {
            JSONObject row = series.getJSONObject(i);
            JSONObject d = row.getJSONObject("data").getJSONObject("instant").getJSONObject("details");
            double tF = Format.num(d.opt("air_temperature")) * 9 / 5 + 32;
            double w = Format.num(d.opt("wind_speed")) * 2.23694;
            hours.add(new HourForecast(hourLabel(row.getString("time")), tF, "Forecast", 3, 0, w));
        }

        CurrentWeather current = new CurrentWeather(
                tempF, tempF, humidity, windMph, windMph, windDir, "Current", 3,
                days.isEmpty() ? tempF : days.get(0).highF,
                days.isEmpty() ? tempF : days.get(0).lowF,
                "—", "—"
        );
        return new ForecastBundle(current, days, hours, new ArrayList<>(), displayName());
    }

    private static String dayLabel(String iso) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso);
            return new SimpleDateFormat("EEE M/d", Locale.US).format(d);
        } catch (Exception e) {
            return iso;
        }
    }

    private static String hourLabel(String iso) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            in.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            Date d = in.parse(iso.length() >= 20 ? iso.substring(0, 20) : iso);
            return new SimpleDateFormat("h a", Locale.US).format(d);
        } catch (Exception e) {
            try {
                SimpleDateFormat in2 = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
                Date d = in2.parse(iso.substring(0, Math.min(16, iso.length())));
                return new SimpleDateFormat("h a", Locale.US).format(d);
            } catch (Exception e2) {
                return iso;
            }
        }
    }
}
