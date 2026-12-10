package com.novatool.flipweather.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.novatool.flipweather.model.DayForecast;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;

public class DailyForecastTextTest {
    private static DayForecast day(String date, double hi, double lo, String sum, int pop) {
        return new DayForecast("Today", hi, lo, sum, 0, pop, 0, 0, "", "", 0, 0, "", "", "", date);
    }

    @Test public void collapsedFahrenheit() {
        assertEquals("Today: 34°/21°, snow likely, 70%",
                DailyForecastText.collapsed(day("", 34, 21, "Snow Likely", 70), false, false));
    }

    @Test public void collapsedCelsiusAndSaved() {
        assertEquals("Today: 1°/-6°, sunny, 0% · saved forecast",
                DailyForecastText.collapsed(day("", 34, 21, "Sunny", 0), true, true));
    }

    @Test public void conditionIsShortened() {
        assertEquals("partly sunny", DailyForecastText.shortCondition("Partly Sunny then Slight Chance Rain"));
        assertEquals("rain", DailyForecastText.shortCondition("Rain and Snow"));
        assertEquals("", DailyForecastText.shortCondition(null));
    }

    @Test public void expandedListsAlerts() {
        assertEquals("X", DailyForecastText.expanded("X", Collections.<String>emptyList()));
        assertEquals("X\n\nActive alerts:\n• Winter Storm Warning\n• Wind Advisory",
                DailyForecastText.expanded("X", Arrays.asList("Winter Storm Warning", "Wind Advisory")));
    }

    @Test public void timeLabels() {
        assertEquals("7:00 AM", DailyForecastText.timeLabel(420));
        assertEquals("12:30 PM", DailyForecastText.timeLabel(12 * 60 + 30));
        assertEquals("12:00 AM", DailyForecastText.timeLabel(0));
        assertEquals("11:00 PM", DailyForecastText.timeLabel(23 * 60));
        assertEquals("7:00 AM", DailyForecastText.timeLabel(-5));
    }

    @Test public void nextTriggerTodayOrTomorrow() {
        TimeZone tz = TimeZone.getTimeZone("America/Chicago");
        Calendar c = Calendar.getInstance(tz);
        c.clear();
        c.set(2026, Calendar.DECEMBER, 10, 6, 0, 0);
        long six = c.getTimeInMillis();
        long t1 = DailyForecastText.nextTriggerMs(six, 420, tz);
        assertEquals(60 * 60_000L, t1 - six);
        c.set(2026, Calendar.DECEMBER, 10, 7, 0, 0);
        long seven = c.getTimeInMillis();
        long t2 = DailyForecastText.nextTriggerMs(seven, 420, tz);
        assertEquals(24 * 60 * 60_000L, t2 - seven);
    }

    @Test public void nextTriggerAcrossDstChange() {
        TimeZone tz = TimeZone.getTimeZone("America/Chicago");
        Calendar c = Calendar.getInstance(tz);
        c.clear();
        c.set(2027, Calendar.MARCH, 13, 8, 0, 0); // the day before spring forward
        long now = c.getTimeInMillis();
        long t = DailyForecastText.nextTriggerMs(now, 420, tz);
        Calendar r = Calendar.getInstance(tz);
        r.setTimeInMillis(t);
        assertEquals(14, r.get(Calendar.DAY_OF_MONTH));
        assertEquals(7, r.get(Calendar.HOUR_OF_DAY));
        assertEquals(0, r.get(Calendar.MINUTE));
    }

    @Test public void picksTodayByDate() {
        List<DayForecast> days = new ArrayList<>();
        days.add(day("2026-12-09", 1, 1, "a", 0));
        days.add(day("2026-12-10", 2, 2, "b", 0));
        assertEquals(1, DailyForecastText.pickToday(days, "2026-12-10"));
        assertEquals(0, DailyForecastText.pickToday(days, "2030-01-01"));
        assertEquals(0, DailyForecastText.pickToday(days, null));
        assertEquals(-1, DailyForecastText.pickToday(new ArrayList<DayForecast>(), "2026-12-10"));
    }

    @Test public void normalizeMinute() {
        assertEquals(420, DailyForecastText.normalizeMinute(420));
        assertEquals(DailyForecastText.DEFAULT_MINUTE, DailyForecastText.normalizeMinute(1440));
        assertTrue(DailyForecastText.FIRST_MINUTE < DailyForecastText.LAST_MINUTE);
    }
}
