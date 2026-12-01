package com.novatool.flipweather.util;

import static org.junit.Assert.*;

import com.novatool.flipweather.model.CurrentWeather;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.HourForecast;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class ForecastDetailTest {
    private static List<HourForecast> day(String date, int fromHour, int toHour, double startF, double stepF) {
        List<HourForecast> l = new ArrayList<>();
        for (int h = fromHour; h <= toHour; h++) {
            l.add(new HourForecast("x", startF + (h - fromHour) * stepF, "", 3, 0, 5, date, h));
        }
        return l;
    }

    private static DayForecast dayCard(String date, double hi, double lo) {
        return new DayForecast("Today", hi, lo, "Cloudy", 3, 10, 0, 5, "", "", 1, 1, "", "7:00 AM",
                "4:40 PM", date);
    }

    @Test public void dayClothingUsesHourlyOrderForThatDateOnly() {
        List<HourForecast> hours = day("2026-12-01", 10, 23, 60, -1.5);      // cooling all day
        hours.addAll(day("2026-12-02", 0, 23, 30, 2));                      // next day warming
        String today = ForecastDetail.dayClothing(dayCard("2026-12-01", 60, 40), hours, false);
        assertTrue(today, today.startsWith("Turning colder after 10 AM"));
        String tomorrow = ForecastDetail.dayClothing(dayCard("2026-12-02", 76, 30), hours, false);
        assertFalse(tomorrow, tomorrow.contains("Turning colder"));
        assertTrue(tomorrow, tomorrow.contains("shed"));
    }

    @Test public void legacyOrMissingHourlyDataFallsBackToNeutralWording() {
        String s = ForecastDetail.dayClothing(dayCard("", 70, 40), null, false);
        assertEquals("Temps run from 40°F to 70°F, so dress in layers you can add or remove.", s);
        List<HourForecast> unknown = new ArrayList<>();
        for (int i = 0; i < 12; i++) unknown.add(new HourForecast("Tue 4 PM", 50 + i, "", 3, 0, 5));
        assertEquals(s, ForecastDetail.dayClothing(dayCard("2026-12-01", 70, 40), unknown, false));
    }

    @Test public void currentPopupFrostbiteAndIce() {
        CurrentWeather cur = new CurrentWeather(2, 2, 70, 20, 25, "NW", "Snow", 73, 8, -4, "7:00 AM", "4:40 PM");
        String s = ForecastDetail.currentClothing(cur, null, false);
        assertTrue(s, s.contains("bare skin can freeze"));
        CurrentWeather icy = new CurrentWeather(30, 30, 90, 2, 3, "N", "Freezing rain", 66, 34, 28, "7:00 AM", "4:40 PM");
        assertTrue(ForecastDetail.currentClothing(icy, null, false).contains("icy"));
    }

    @Test public void currentPopupHeatIndexUsesHumidity() {
        CurrentWeather cur = new CurrentWeather(96, 96, 60, 5, 8, "S", "Sunny", 0, 97, 75, "6:00 AM", "8:30 PM");
        String s = ForecastDetail.currentClothing(cur, null, false);
        assertTrue(s, s.contains("Heat index"));
    }

    @Test public void soundsLikeTheOldBugIsGone() {
        String s = ForecastDetail.dayClothing(dayCard("", 47, 47), null, false);
        assertEquals("Temperatures stay steady around 47°F, so wear a jacket or warm sweater.", s);
        assertFalse(s.contains("swing from 47°F"));
    }
}
