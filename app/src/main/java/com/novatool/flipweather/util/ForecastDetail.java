package com.novatool.flipweather.util;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.CurrentWeather;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.HourForecast;
import com.novatool.flipweather.model.Place;

import java.util.ArrayList;
import java.util.List;

/** Builds longer plain-text forecasts for detail dialogs. */
public final class ForecastDetail {
    private ForecastDetail() {}

    public static String forCurrent(CurrentWeather cur, Place place, String providerName) {
        return forCurrent(cur, place, providerName, null);
    }

    public static String forCurrent(CurrentWeather cur, Place place, String providerName,
                                    RecordTemps.Result records) {
        return forCurrent(cur, place, providerName, records, null);
    }

    public static String forCurrent(CurrentWeather cur, Place place, String providerName,
                                    RecordTemps.Result records, List<HourForecast> hours) {
        if (cur == null) return "No current conditions available.";
        boolean c = Prefs.celsius();
        String u = c ? "°C" : "°F";
        StringBuilder sb = new StringBuilder();
        if (place != null && place.label != null && place.label.length() > 0) {
            sb.append(place.label).append('\n');
        }
        sb.append("Right now\n");
        sb.append(WeatherIcons.glyph(cur.weatherCode)).append(' ')
                .append(nullToEmpty(cur.summary)).append("\n\n");
        sb.append(narrative(cur.weatherCode)).append("\n\n");

        sb.append("Temperature: ").append(Format.temp(cur.tempF, c)).append(u).append('\n');
        sb.append("Feels like: ").append(Format.temp(cur.feelsF, c)).append(u).append('\n');
        sb.append("Humidity: ").append(cur.humidity).append("%\n");
        sb.append("Wind: ").append(nullToEmpty(cur.windDir)).append(' ')
                .append(Math.round(cur.windMph)).append(" mph");
        if (cur.gustMph > cur.windMph + 1) {
            sb.append(" (gusts to ").append(Math.round(cur.gustMph)).append(" mph)");
        }
        sb.append("\n\n");

        sb.append("Today's range\n");
        sb.append("High ").append(Format.temp(cur.highF, c)).append(u);
        sb.append("  ·  Low ").append(Format.temp(cur.lowF, c)).append(u).append('\n');
        appendRecords(sb, records, c, u);
        String[] sun = resolveSun(cur.sunrise, cur.sunset, place, 0);
        sb.append("Sunrise ").append(sun[0]);
        sb.append("  ·  Sunset ").append(sun[1]).append("\n\n");

        sb.append(windAdvice(cur.windMph)).append('\n');
        sb.append(currentClothing(cur, hours, c)).append('\n');
        sb.append(feelsAdvice(cur.tempF, cur.feelsF)).append('\n');
        if (providerName != null && providerName.length() > 0) {
            sb.append("\nSource: ").append(providerName);
        }
        return sb.toString();
    }

    private static String feelsAdvice(double tempF, double feelsF) {
        double delta = feelsF - tempF;
        if (delta <= -8) return "It feels much colder than the air temperature — dress warmer than the number suggests.";
        if (delta <= -3) return "It feels a bit colder than the thermometer reading.";
        if (delta >= 8) return "It feels much warmer/muggier than the air temperature.";
        if (delta >= 3) return "It feels a bit warmer than the thermometer reading.";
        return "The “feels like” temperature is close to the actual reading.";
    }

    private static String nullToEmpty(String s) { return s == null ? "" : s; }

    public static String forDay(DayForecast d, Place place) {
        return forDay(d, place, dayOffsetHint(d.label), null);
    }

    public static String forDay(DayForecast d, Place place, int dayOffset, RecordTemps.Result records) {
        return forDay(d, place, dayOffset, records, null);
    }

    public static String forDay(DayForecast d, Place place, int dayOffset, RecordTemps.Result records,
                                List<HourForecast> hours) {
        boolean c = Prefs.celsius();
        String u = c ? "°C" : "°F";
        int offset = dayOffset >= 0 ? dayOffset : dayOffsetHint(d.label);
        StringBuilder sb = new StringBuilder();
        if (place != null && place.label != null && place.label.length() > 0) {
            sb.append(place.label).append('\n');
        }
        sb.append(d.label).append('\n');
        sb.append(WeatherIcons.glyph(d.weatherCode)).append(' ').append(d.summary).append("\n\n");
        sb.append(narrative(d.weatherCode)).append("\n\n");
        sb.append("High ").append(Format.temp(d.highF, c)).append(u);
        sb.append("  ·  Low ").append(Format.temp(d.lowF, c)).append(u).append('\n');
        appendRecords(sb, records, c, u);
        String[] sun = resolveSun(d.sunrise, d.sunset, place, offset);
        sb.append("Sunrise ").append(sun[0]);
        sb.append("  ·  Sunset ").append(sun[1]).append('\n');
        sb.append("Precipitation chance: ").append(d.precipChance).append('%');
        if (d.precipIn >= 0.01) {
            sb.append(" (").append(String.format(java.util.Locale.US, "%.2f", d.precipIn))
                    .append(" in expected)");
        }
        sb.append('\n');
        sb.append("Wind: about ").append(Math.round(d.windMph)).append(" mph\n\n");
        sb.append(precipAdvice(d.precipChance)).append('\n');
        sb.append(windAdvice(d.windMph)).append('\n');
        sb.append(dayClothing(d, hours, c));
        return sb.toString();
    }

    private static void appendRecords(StringBuilder sb, RecordTemps.Result rec, boolean c, String u) {
        if (rec == null) return;
        sb.append("Record high ").append(Format.temp(rec.highF, c)).append(u)
                .append(" (").append(rec.highYear).append(")\n");
        sb.append("Record low ").append(Format.temp(rec.lowF, c)).append(u)
                .append(" (").append(rec.lowYear).append(")\n");
        sb.append("Approximate historical extremes near your place.\n");
    }

    public static String forHour(HourForecast h, Place place) {
        boolean c = Prefs.celsius();
        String u = c ? "°C" : "°F";
        StringBuilder sb = new StringBuilder();
        if (place != null && place.label != null && place.label.length() > 0) {
            sb.append(place.label).append('\n');
        }
        sb.append(h.label).append('\n');
        sb.append(WeatherIcons.glyph(h.weatherCode)).append(' ').append(h.summary).append("\n\n");
        sb.append(narrative(h.weatherCode)).append("\n\n");
        sb.append("Temperature: ").append(Format.temp(h.tempF, c)).append(u).append('\n');
        sb.append("Precipitation chance: ").append(h.precipChance).append("%\n");
        sb.append("Wind: about ").append(Math.round(h.windMph)).append(" mph\n\n");
        sb.append(precipAdvice(h.precipChance)).append('\n');
        sb.append(windAdvice(h.windMph));
        return sb.toString();
    }

    public static String forHunt(DayForecast d, Place place) {
        boolean c = Prefs.celsius();
        String u = c ? "°C" : "°F";
        String rating = Solunar.rating(d.huntScore);
        StringBuilder sb = new StringBuilder();
        if (place != null && place.label != null && place.label.length() > 0) {
            sb.append(place.label).append('\n');
        }
        sb.append(d.label).append("  ·  Moon ").append(d.moon).append('\n');
        sb.append(WeatherIcons.moodEmoji(d.huntScore)).append(' ')
                .append(WeatherIcons.glyph(d.weatherCode)).append(' ')
                .append(d.summary).append("\n\n");
        sb.append("Overall outdoors chance: ").append(rating)
                .append(" (").append(Solunar.mark(d.huntScore)).append(")\n\n");
        sb.append("HUNT\n");
        sb.append("Rating: ").append(rating).append('\n');
        sb.append("Best windows: ").append(d.bestHunt).append('\n');
        sb.append(huntAdvice(d.huntScore)).append("\n\n");
        sb.append("FISH\n");
        sb.append("Rating: ").append(rating).append('\n');
        sb.append("Best windows: ").append(d.bestFish).append('\n');
        sb.append(fishAdvice(d.fishScore)).append("\n\n");
        sb.append("WEATHER\n");
        sb.append(narrative(d.weatherCode)).append('\n');
        sb.append("High ").append(Format.temp(d.highF, c)).append(u);
        sb.append("  ·  Low ").append(Format.temp(d.lowF, c)).append(u).append('\n');
        String[] sun = resolveSun(d.sunrise, d.sunset, place, dayOffsetHint(d.label));
        sb.append("Sunrise ").append(sun[0]);
        sb.append("  ·  Sunset ").append(sun[1]).append('\n');
        sb.append("Rain chance ").append(d.precipChance).append("%");
        if (d.precipIn >= 0.01) {
            sb.append(", ~").append(String.format(java.util.Locale.US, "%.2f", d.precipIn)).append(" in");
        }
        sb.append('\n');
        sb.append("Wind ~").append(Math.round(d.windMph)).append(" mph\n");
        sb.append("Moon phase: ").append(d.moon).append('\n');
        sb.append("\nGuidance only — check local regs and conditions.");
        return sb.toString();
    }

    private static String[] resolveSun(String rise, String set, Place place, int dayOffset) {
        String r = rise;
        String s = set;
        if ((!SunTimes.usable(r) || !SunTimes.usable(s)) && place != null) {
            String[] computed = SunTimes.forDay(place.lat, place.lon, Math.max(0, dayOffset));
            if (!SunTimes.usable(r)) r = computed[0];
            if (!SunTimes.usable(s)) s = computed[1];
        }
        if (!SunTimes.usable(r)) r = "—";
        if (!SunTimes.usable(s)) s = "—";
        return new String[]{r, s};
    }

    /** Rough day index from label when cache predates stored sunrise fields. */
    private static int dayOffsetHint(String label) {
        if (label == null) return 0;
        String l = label.toLowerCase(java.util.Locale.US);
        if (l.contains("today") || l.contains("this afternoon") || l.contains("overnight")) return 0;
        if (l.contains("tomorrow")) return 1;
        return 0;
    }

    private static String narrative(int code) {
        if (code == 0) return "Skies look clear. Expect strong sun when overhead and good visibility.";
        if (code == 1) return "Mostly clear with only thin cloud at times. Pleasant for being outdoors.";
        if (code == 2) return "A mix of sun and cloud. Periods of brighter breaks between cloudier spells.";
        if (code == 3) return "Cloud cover looks solid. Light will stay muted and the day may feel cooler.";
        if (code == 45 || code == 48) return "Fog or low cloud may cut visibility, especially early. Allow extra time if traveling.";
        if (code >= 51 && code <= 57) return "Light drizzle is likely. Surfaces may be slick; a light rain jacket is smart.";
        if (code == 61 || code == 63) return "Rain is in the forecast. Plan indoor options or bring solid rain gear.";
        if (code == 65) return "Heavy rain is possible. Flooded spots and poor visibility are concerns—limit travel if you can.";
        if (code == 66 || code == 67) return "Freezing rain risk. Ice can form on roads and walkways—use extreme caution.";
        if (code >= 71 && code <= 77) return "Snow is expected. Travel may slow; dress warm and watch for slick surfaces.";
        if (code >= 80 && code <= 82) return "Showers on and off. Dry spells are possible between bursts of rain.";
        if (code >= 85 && code <= 86) return "Snow showers may come in bursts. Visibility can drop quickly when they hit.";
        if (code >= 95) return "Thunderstorms possible. Seek sturdy shelter if storms approach; avoid open ridges and water.";
        return "Conditions look changeable. Check again closer to your plans.";
    }

    private static String precipAdvice(int chance) {
        if (chance >= 70) return "High chance of wet weather — pack rain protection.";
        if (chance >= 40) return "A decent chance of precip — keep a jacket handy.";
        if (chance >= 20) return "Only a slight chance of precip.";
        return "Precip looks unlikely.";
    }

    private static String windAdvice(double mph) {
        if (mph >= 25) return "Windy: gusty conditions may make outdoor tasks harder.";
        if (mph >= 15) return "A noticeable breeze — secure loose items outdoors.";
        if (mph >= 8) return "A light breeze.";
        return "Winds look light.";
    }

    /** Clothing line for the "Right now" popup (uses the rest of today's hours when known). */
    static String currentClothing(CurrentWeather cur, List<HourForecast> hours, boolean c) {
        ClothingAdvice.Input in = new ClothingAdvice.Input();
        in.highF = cur.highF; in.lowF = cur.lowF; in.celsius = c;
        in.fromNow = true;
        String today = hours != null && !hours.isEmpty() ? hours.get(0).date : "";
        in.trend = trendFor(hours, today);
        in.windChillF = ClothingAdvice.windChillF(cur.tempF, cur.windMph);
        in.heatIndexF = ClothingAdvice.heatIndexF(cur.tempF, cur.humidity);
        in.icy = cur.tempF <= 34 && ClothingAdvice.wetCode(cur.weatherCode);
        // Frostbite check uses today's coldest value too, so a mild afternoon does not hide it.
        return ClothingAdvice.advise(in);
    }

    /** Clothing line for a day card. */
    static String dayClothing(DayForecast d, List<HourForecast> hours, boolean c) {
        ClothingAdvice.Input in = new ClothingAdvice.Input();
        in.highF = d.highF; in.lowF = d.lowF; in.celsius = c;
        in.trend = trendFor(hours, d.date);
        in.windChillF = ClothingAdvice.windChillF(d.lowF, d.windMph);
        in.icy = d.lowF <= 34 && (d.precipChance >= 30 || ClothingAdvice.wetCode(d.weatherCode));
        return ClothingAdvice.advise(in);
    }

    /** Trend from the hourly entries on one local date; NONE when no date or no hourly data. */
    static ClothingAdvice.Trend trendFor(List<HourForecast> hours, String date) {
        if (hours == null || date == null || date.length() == 0) return ClothingAdvice.Trend.NONE;
        List<Double> temps = new ArrayList<>();
        List<Integer> hrs = new ArrayList<>();
        for (HourForecast h : hours) {
            if (date.equals(h.date) && h.hour >= 0) {
                temps.add(h.tempF);
                hrs.add(h.hour);
            }
        }
        return ClothingAdvice.Trend.from(temps, hrs);
    }

    private static String huntAdvice(int score) {
        if (score >= 3) return "Excellent day for hunting activity if legal seasons and safety allow.";
        if (score == 2) return "Good conditions overall—focus on the listed best windows.";
        if (score == 1) return "Fair only. Weather or moon timing may cut into success—keep expectations modest.";
        return "Poor outlook. Consider waiting for a better day if you can.";
    }

    private static String fishAdvice(int score) {
        if (score >= 3) return "Excellent fishing outlook for the listed windows.";
        if (score == 2) return "Good fishing potential, especially near the best times shown.";
        if (score == 1) return "Fair fishing—try slower presentations and the milder parts of the day.";
        return "Tough fishing day likely. Pressure changes or wind/rain may shut things down.";
    }
}
