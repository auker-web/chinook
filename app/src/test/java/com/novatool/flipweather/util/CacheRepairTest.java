package com.novatool.flipweather.util;

import static org.junit.Assert.*;

import com.novatool.flipweather.model.CurrentWeather;
import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.HourForecast;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/** A forecast saved by 1.0.39 on a Central-time phone must still show, with Pacific times. */
public class CacheRepairTest {
    private static final double LAT = 40.80, LON = -124.16;       // Eureka, CA
    private static final TimeZone CHICAGO = TimeZone.getTimeZone("America/Chicago");

    private static long savedAt() {
        Calendar c = Calendar.getInstance(CHICAGO);
        c.clear();
        c.set(2026, Calendar.DECEMBER, 1, 12, 0, 0);
        return c.getTimeInMillis();
    }

    private static ForecastBundle legacy(String provider) {
        // What 1.0.39 saved: sun times and hour labels all in the phone's (Central) zone.
        CurrentWeather cur = new CurrentWeather(47, 47, 80, 5, 8, "NW", "Cloudy", 3, 50, 41,
                "9:21 AM", "6:50 PM");
        List<DayForecast> days = new ArrayList<>();
        days.add(new DayForecast("Today", 50, 41, "Cloudy", 3, 20, 0, 5, "", "", 5, 5, "",
                "9:21 AM", "6:50 PM"));
        days.add(new DayForecast("Wednesday", 52, 40, "Rain", 61, 70, 0, 8, "", "", 5, 5, "",
                "9:22 AM", "6:50 PM"));
        List<HourForecast> hours = new ArrayList<>();
        hours.add(new HourForecast("Tue 4 PM", 49, "Cloudy", 3, 10, 5));
        hours.add(new HourForecast("Tue 11 PM", 44, "Cloudy", 3, 10, 5));
        hours.add(new HourForecast("Wed 1 AM", 43, "Cloudy", 3, 10, 5));
        hours.add(new HourForecast("Wed 12 PM", 51, "Cloudy", 3, 10, 5));
        return new ForecastBundle(cur, days, hours, new ArrayList<>(), provider);   // no zoneId
    }

    private static int minutes(String clock) {
        String[] p = clock.split("[: ]");
        int h = Integer.parseInt(p[0]) % 12;
        if (p[2].equals("PM")) h += 12;
        return h * 60 + Integer.parseInt(p[1]);
    }

    @Test public void oldNwsForecastIsKeptNotDropped() {
        ForecastBundle b = CacheRepair.repair(legacy("National Weather Service"), LAT, LON,
                savedAt(), CHICAGO);
        assertEquals(2, b.days.size());
        assertEquals(4, b.hours.size());
        assertEquals(47.0, b.current.tempF, 0.001);
        assertEquals("National Weather Service", b.providerName);
        assertTrue(PlaceZone.valid(b.zoneId) || b.zoneId.startsWith("GMT"));
    }

    @Test public void sunTimesAreMovedToPlaceTime() {
        ForecastBundle b = CacheRepair.repair(legacy("National Weather Service"), LAT, LON,
                savedAt(), CHICAGO);
        int rise = minutes(b.current.sunrise), set = minutes(b.current.sunset);
        assertTrue("sunrise " + b.current.sunrise, rise >= 6 * 60 + 45 && rise <= 7 * 60 + 45);
        assertTrue("sunset " + b.current.sunset, set >= 16 * 60 && set <= 17 * 60 + 15);
        assertEquals(b.current.sunrise, b.days.get(0).sunrise);
        assertNotEquals("9:21 AM", b.days.get(0).sunrise);
    }

    @Test public void hourLabelsMoveTwoHoursEarlierForPacific() {
        ForecastBundle b = CacheRepair.repair(legacy("MET Norway"), LAT, LON, savedAt(), CHICAGO);
        assertEquals("Tue 2 PM", b.hours.get(0).label);
        assertEquals("Tue 9 PM", b.hours.get(1).label);
        assertEquals("Tue 11 PM", b.hours.get(2).label);     // Wed 1 AM -> Tue 11 PM
        assertEquals("Wed 10 AM", b.hours.get(3).label);
    }

    @Test public void openMeteoWasAlreadyLocalSoTimesStay() {
        ForecastBundle old = legacy("Open-Meteo");
        ForecastBundle b = CacheRepair.repair(old, LAT, LON, savedAt(), CHICAGO);
        assertEquals("Tue 4 PM", b.hours.get(0).label);
        assertEquals("9:21 AM", b.current.sunrise);
        assertNotEquals("", b.zoneId);
    }

    @Test public void nothingChangesWhenPhoneIsAlreadyInThePlaceZone() {
        TimeZone la = TimeZone.getTimeZone("America/Los_Angeles");
        ForecastBundle b = CacheRepair.repair(legacy("National Weather Service"), LAT, LON,
                savedAt(), la);
        assertEquals("America/Los_Angeles", b.zoneId);
        assertEquals("Tue 4 PM", b.hours.get(0).label);
    }

    @Test public void shiftLabelWrapsWeekdaysAndLeavesOddLabelsAlone() {
        assertEquals("Sat 11 PM", CacheRepair.shiftLabel("Sun 1 AM", -2));
        assertEquals("Mon 1 AM", CacheRepair.shiftLabel("Sun 11 PM", 2));
        assertEquals("Tue 12 PM", CacheRepair.shiftLabel("Tue 1 PM", -1));
        assertEquals("Tue 12 AM", CacheRepair.shiftLabel("Tue 1 AM", -1));
        assertEquals("Now", CacheRepair.shiftLabel("Now", -2));
        assertNull(CacheRepair.shiftLabel(null, -2));
    }
}
