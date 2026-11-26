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
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** MET Norway Locationforecast 2.0 over HTTPS with User-Agent (required by api.met.no). */
public final class MetNoProvider implements WeatherProvider {
    @Override public String id() { return "met_no"; }
    @Override public String displayName() { return "MET Norway"; }
    @Override public String detail() {
        return "Nordic & Arctic high-res · ~9 days global · 48-hour hourly";
    }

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

        LinkedHashMap<String, double[]> byDay = new LinkedHashMap<>(); // high, low, wind, code
        LinkedHashMap<String, String> daySymbol = new LinkedHashMap<>();
        for (int i = 0; i < series.length(); i++) {
            JSONObject row = series.getJSONObject(i);
            String time = row.getString("time");
            String day = time.length() >= 10 ? time.substring(0, 10) : time;
            JSONObject data = row.getJSONObject("data");
            JSONObject d = data.getJSONObject("instant").getJSONObject("details");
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
            String sym = symbolOf(data);
            if (sym != null && !daySymbol.containsKey(day)) daySymbol.put(day, sym);
        }

        ArrayList<DayForecast> days = new ArrayList<>();
        int idx = 0;
        for (Map.Entry<String, double[]> e : byDay.entrySet()) {
            if (days.size() >= 14) break;
            double[] a = e.getValue();
            int wc = WeatherIcons.fromMetNoSymbol(daySymbol.get(e.getKey()));
            String summary = Format.summary(wc);
            Solunar sol = Solunar.forDay(idx, place.lat, wc, a[2], 20);
            String label = idx == 0 ? "Today" : dayLabel(e.getKey());
            String[] sun = SunTimes.forDay(place.lat, place.lon, idx);
            days.add(new DayForecast(label, a[0], a[1], summary, wc, 20, 0, a[2],
                    sol.bestHunt, sol.bestFish, sol.hunt, sol.fish, sol.moon,
                    sun[0], sun[1]));
            idx++;
        }

        ArrayList<HourForecast> hours = new ArrayList<>();
        for (int i = 0; i < series.length() && hours.size() < 48; i++) {
            JSONObject row = series.getJSONObject(i);
            JSONObject data = row.getJSONObject("data");
            JSONObject d = data.getJSONObject("instant").getJSONObject("details");
            double tF = Format.num(d.opt("air_temperature")) * 9 / 5 + 32;
            double w = Format.num(d.opt("wind_speed")) * 2.23694;
            int wc = WeatherIcons.fromMetNoSymbol(symbolOf(data));
            hours.add(new HourForecast(hourLabel(row.getString("time")), tF, Format.summary(wc), wc, 0, w));
        }

        int nowCode = hours.isEmpty() ? 3 : hours.get(0).weatherCode;
        String[] todaySun = SunTimes.forDay(place.lat, place.lon, 0);
        CurrentWeather current = new CurrentWeather(
                tempF, tempF, humidity, windMph, windMph, windDir, Format.summary(nowCode), nowCode,
                days.isEmpty() ? tempF : days.get(0).highF,
                days.isEmpty() ? tempF : days.get(0).lowF,
                todaySun[0], todaySun[1]
        );
        return new ForecastBundle(current, days, hours, new ArrayList<>(), displayName());
    }

    private static String symbolOf(JSONObject data) {
        try {
            if (data.has("next_1_hours")) {
                return data.getJSONObject("next_1_hours").getJSONObject("summary").optString("symbol_code", null);
            }
            if (data.has("next_6_hours")) {
                return data.getJSONObject("next_6_hours").getJSONObject("summary").optString("symbol_code", null);
            }
        } catch (Exception ignored) {}
        return null;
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
            return new SimpleDateFormat("EEE h a", Locale.US).format(d);
        } catch (Exception e) {
            try {
                SimpleDateFormat in2 = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
                Date d = in2.parse(iso.substring(0, Math.min(16, iso.length())));
                return new SimpleDateFormat("EEE h a", Locale.US).format(d);
            } catch (Exception e2) {
                return iso;
            }
        }
    }
}
