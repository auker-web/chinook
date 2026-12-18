package com.novatool.flipweather.data;

import static org.junit.Assert.assertEquals;

import com.novatool.flipweather.model.HourForecast;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class NwsNightHighTest {
    private static HourForecast hour(String date, int h, double t) {
        return new HourForecast("h", t, "", 0, 0, 0, date, h);
    }

    @Test public void tonightHighComesFromTodaysHourlyTemps() {
        List<HourForecast> hours = new ArrayList<>();
        // Evening hours left today, then tomorrow (warmer) which must not count.
        hours.add(hour("2026-12-18", 19, 21));
        hours.add(hour("2026-12-18", 20, 26));
        hours.add(hour("2026-12-18", 23, 18));
        hours.add(hour("2026-12-19", 14, 37));
        double low = 16;
        double high = NwsProvider.highFromHours(hours, "2026-12-18", low);
        assertEquals(26, high, 0.001);
        assertEquals(true, high != low);
    }

    @Test public void highNeverBelowLow() {
        List<HourForecast> hours = new ArrayList<>();
        hours.add(hour("2026-12-18", 22, 10));
        assertEquals(16, NwsProvider.highFromHours(hours, "2026-12-18", 16), 0.001);
    }

    @Test public void noMatchingHoursKeepsLow() {
        assertEquals(16, NwsProvider.highFromHours(new ArrayList<HourForecast>(), "2026-12-18", 16), 0.001);
        assertEquals(16, NwsProvider.highFromHours(null, "2026-12-18", 16), 0.001);
    }
}
