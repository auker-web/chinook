package com.novatool.flipweather.util;

import com.novatool.flipweather.model.CurrentWeather;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.HourForecast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Repairs a forecast saved by 1.0.39 or older so it can still be shown (for example by an
 * offline phone on its first launch after updating) with times in the PLACE's time zone.
 *
 * Older versions wrote sunrise/sunset and hour labels in the PHONE's zone and did not save the
 * place's zone. For National Weather Service and MET Norway forecasts we therefore:
 *  - take the place zone from a longitude-based estimate (see {@link PlaceZone#estimate}),
 *  - recompute sunrise/sunset in that zone, and
 *  - move each hour label by the difference between the place zone and the phone zone.
 * Open-Meteo forecasts were already in the place's local time, so only the zone is filled in.
 * The next successful refresh replaces all of this with exact data.
 */
public final class CacheRepair {
    private CacheRepair() {}

    private static final Pattern HOUR_LABEL =
            Pattern.compile("^(Sun|Mon|Tue|Wed|Thu|Fri|Sat) (\\d{1,2}) (AM|PM)$");
    private static final String[] DAYS = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};

    public static ForecastBundle repair(ForecastBundle old, double lat, double lon,
                                        long savedAtMs, TimeZone device) {
        TimeZone place = PlaceZone.estimate(lon, device, savedAtMs);
        boolean placeLocalAlready = old.providerName != null && old.providerName.startsWith("Open-Meteo");
        if (placeLocalAlready) {
            return new ForecastBundle(old.current, old.days, old.hours, old.alerts,
                    old.providerName, place.getID());
        }

        int shiftHours = (int) Math.round(
                (place.getOffset(savedAtMs) - device.getOffset(savedAtMs)) / 3600000.0);

        List<DayForecast> days = new ArrayList<>();
        for (int i = 0; i < old.days.size(); i++) {
            DayForecast d = old.days.get(i);
            String[] sun = SunTimes.forDay(lat, lon, i, place, savedAtMs);
            days.add(new DayForecast(d.label, d.highF, d.lowF, d.summary, d.weatherCode,
                    d.precipChance, d.precipIn, d.windMph, d.bestHunt, d.bestFish, d.huntScore,
                    d.fishScore, d.moon, sun[0], sun[1], d.date));
        }
        CurrentWeather c = old.current;
        CurrentWeather current = c;
        if (c != null) {
            String[] sun = SunTimes.forDay(lat, lon, 0, place, savedAtMs);
            current = new CurrentWeather(c.tempF, c.feelsF, c.humidity, c.windMph, c.gustMph,
                    c.windDir, c.summary, c.weatherCode, c.highF, c.lowF, sun[0], sun[1]);
        }
        List<HourForecast> hours = new ArrayList<>();
        for (HourForecast h : old.hours) {
            hours.add(new HourForecast(shiftLabel(h.label, shiftHours), h.tempF, h.summary,
                    h.weatherCode, h.precipChance, h.windMph, h.date, h.hour));
        }
        return new ForecastBundle(current, days, hours, old.alerts, old.providerName, place.getID());
    }

    /** "Tue 4 PM" moved by deltaHours (may cross midnight and change the weekday). */
    static String shiftLabel(String label, int deltaHours) {
        if (label == null || deltaHours == 0) return label;
        Matcher m = HOUR_LABEL.matcher(label);
        if (!m.matches()) return label;
        int day = 0;
        for (int i = 0; i < DAYS.length; i++) if (DAYS[i].equals(m.group(1))) day = i;
        int h = Integer.parseInt(m.group(2)) % 12;
        if ("PM".equals(m.group(3))) h += 12;
        int total = day * 24 + h + deltaHours;
        total = ((total % 168) + 168) % 168;
        int nd = total / 24, nh = total % 24;
        int h12 = nh % 12 == 0 ? 12 : nh % 12;
        return String.format(Locale.US, "%s %d %s", DAYS[nd], h12, nh < 12 ? "AM" : "PM");
    }
}
