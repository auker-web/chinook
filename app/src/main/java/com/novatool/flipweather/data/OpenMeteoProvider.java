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

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public final class OpenMeteoProvider implements WeatherProvider {
    @Override public String id() { return "open_meteo"; }
    @Override public String displayName() { return "Open-Meteo"; }
    @Override public String detail() {
        return "Global · up to 16 days · 48-hour hourly";
    }

    @Override
    public ForecastBundle fetch(Place place) throws Exception {
        String url = String.format(Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f"
                        + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,"
                        + "wind_speed_10m,wind_direction_10m,wind_gusts_10m"
                        + "&hourly=temperature_2m,precipitation_probability,weather_code,wind_speed_10m"
                        + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,"
                        + "precipitation_sum,wind_speed_10m_max,sunrise,sunset"
                        + "&temperature_unit=fahrenheit&wind_speed_unit=mph&precipitation_unit=inch"
                        + "&timezone=auto&forecast_days=16",
                place.lat, place.lon);
        JSONObject root = new JSONObject(Http.getString(url));
        // timezone=auto: all times below are the PLACE's local wall clock; "timezone" names the zone.
        final String zoneId = root.optString("timezone", "");
        final TimeZone tz = PlaceZone.resolve(zoneId, place.lat, place.lon);
        JSONObject cur = root.getJSONObject("current");
        JSONObject daily = root.getJSONObject("daily");
        JSONObject hourly = root.getJSONObject("hourly");

        JSONArray dTimes = daily.getJSONArray("time");
        JSONArray dMax = daily.getJSONArray("temperature_2m_max");
        JSONArray dMin = daily.getJSONArray("temperature_2m_min");
        JSONArray dCode = daily.getJSONArray("weather_code");
        JSONArray dPrecipP = daily.getJSONArray("precipitation_probability_max");
        JSONArray dPrecip = daily.getJSONArray("precipitation_sum");
        JSONArray dWind = daily.getJSONArray("wind_speed_10m_max");
        JSONArray dSunr = daily.getJSONArray("sunrise");
        JSONArray dSuns = daily.getJSONArray("sunset");

        int code = Format.numInt(cur.opt("weather_code"));
        double wind = Format.num(cur.opt("wind_speed_10m"));
        double gust = Format.num(cur.opt("wind_gusts_10m"));
        if (gust == 0) gust = wind;

        String curRise = LocalTime.clock(dSunr.optString(0, ""));
        String curSet = LocalTime.clock(dSuns.optString(0, ""));
        if (!SunTimes.usable(curRise) || !SunTimes.usable(curSet)) {
            String[] computed = SunTimes.forDay(place.lat, place.lon, 0, tz);
            if (!SunTimes.usable(curRise)) curRise = computed[0];
            if (!SunTimes.usable(curSet)) curSet = computed[1];
        }
        CurrentWeather current = new CurrentWeather(
                Format.num(cur.opt("temperature_2m")),
                Format.num(cur.opt("apparent_temperature")),
                Format.numInt(cur.opt("relative_humidity_2m")),
                wind, gust,
                Format.windDir(Format.num(cur.opt("wind_direction_10m"))),
                Format.summary(code), code,
                Format.num(dMax.opt(0)), Format.num(dMin.opt(0)),
                curRise, curSet
        );

        ArrayList<DayForecast> days = new ArrayList<>();
        for (int i = 0; i < dTimes.length(); i++) {
            int wc = Format.numInt(dCode.opt(i));
            int precip = Format.numInt(dPrecipP.opt(i));
            double windMph = Format.num(dWind.opt(i));
            Solunar sol = Solunar.forDay(i, place.lat, wc, windMph, precip);
            String rise = LocalTime.clock(dSunr.optString(i, ""));
            String set = LocalTime.clock(dSuns.optString(i, ""));
            if (!SunTimes.usable(rise) || !SunTimes.usable(set)) {
                String[] computed = SunTimes.forDay(place.lat, place.lon, i, tz);
                if (!SunTimes.usable(rise)) rise = computed[0];
                if (!SunTimes.usable(set)) set = computed[1];
            }
            days.add(new DayForecast(
                    dayLabel(dTimes.getString(i), i),
                    Format.num(dMax.opt(i)), Format.num(dMin.opt(i)),
                    Format.summary(wc), wc, precip, Format.num(dPrecip.opt(i)), windMph,
                    sol.bestHunt, sol.bestFish, sol.hunt, sol.fish, sol.moon,
                    rise, set, dTimes.getString(i).substring(0, Math.min(10, dTimes.getString(i).length()))
            ));
        }

        JSONArray hTimes = hourly.getJSONArray("time");
        JSONArray hTemp = hourly.getJSONArray("temperature_2m");
        JSONArray hCode = hourly.getJSONArray("weather_code");
        JSONArray hPrecip = hourly.getJSONArray("precipitation_probability");
        JSONArray hWind = hourly.getJSONArray("wind_speed_10m");
        String nowIso = cur.optString("time", "");
        ArrayList<HourForecast> hours = new ArrayList<>();
        for (int i = 0; i < hTimes.length() && hours.size() < 48; i++) {
            String t = hTimes.getString(i);
            if (nowIso.length() > 0 && t.compareTo(nowIso) < 0) continue;
            int wc = Format.numInt(hCode.opt(i));
            hours.add(new HourForecast(
                    LocalTime.hourLabel(t), Format.num(hTemp.opt(i)), Format.summary(wc), wc,
                    Format.numInt(hPrecip.opt(i)), Format.num(hWind.opt(i)),
                    t.length() >= 10 ? t.substring(0, 10) : "", hourOf(t)
            ));
        }

        return new ForecastBundle(current, days, hours, new ArrayList<>(), displayName(), zoneId);
    }

    private static String dayLabel(String iso, int index) {
        if (index == 0) return "Today";
        try {
            return LocalTime.dayLabel(iso);
        } catch (Exception e) {
            return iso;
        }
    }

    /** "2026-12-01T07:00" to 7 (the place's local hour), or -1. */
    static int hourOf(String iso) {
        try { return Integer.parseInt(iso.substring(11, 13)); } catch (Exception e) { return -1; }
    }
}
