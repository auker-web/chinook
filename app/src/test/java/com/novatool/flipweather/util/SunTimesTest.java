package com.novatool.flipweather.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;
import java.util.TimeZone;

public class SunTimesTest {
    // Eureka, CA
    private static final double LAT = 40.80, LON = -124.16;

    private static long at(String zone, int y, int mo, int d, int h) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone(zone));
        c.clear();
        c.set(y, mo - 1, d, h, 0, 0);
        return c.getTimeInMillis();
    }

    /** minutes after midnight of a "h:mm AM/PM" string */
    private static int minutes(String s) {
        String[] p = s.split("[: ]");
        int h = Integer.parseInt(p[0]) % 12, m = Integer.parseInt(p[1]);
        if (p[2].equals("PM")) h += 12;
        return h * 60 + m;
    }

    @Test public void eurekaDecemberIsPacificTime() {
        TimeZone pt = TimeZone.getTimeZone("America/Los_Angeles");
        String[] sun = SunTimes.forDay(LAT, LON, 0, pt, at("America/Los_Angeles", 2026, 12, 1, 9));
        assertTrue(sun[0], sun[0].endsWith("AM"));
        assertTrue(sun[1], sun[1].endsWith("PM"));
        int rise = minutes(sun[0]), set = minutes(sun[1]);
        assertTrue("sunrise " + sun[0], rise >= 7 * 60 && rise <= 7 * 60 + 30);
        assertTrue("sunset " + sun[1], set >= 16 * 60 + 35 && set <= 17 * 60 + 5);
    }

    @Test public void phoneZoneMustNotChangeAPlacesTimes() {
        long now = at("America/Los_Angeles", 2026, 12, 1, 9);
        TimeZone original = TimeZone.getDefault();
        try {
            TimeZone pt = TimeZone.getTimeZone("America/Los_Angeles");
            TimeZone.setDefault(TimeZone.getTimeZone("America/Chicago"));
            String[] onCentralPhone = SunTimes.forDay(LAT, LON, 0, pt, now);
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));
            String[] onTokyoPhone = SunTimes.forDay(LAT, LON, 0, pt, now);
            assertEquals(onCentralPhone[0], onTokyoPhone[0]);
            assertEquals(onCentralPhone[1], onTokyoPhone[1]);
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test public void centralClockShowsTwoHoursLaterThanPacificForTheSameSun() {
        // This is the 1.0.39 bug: Eureka computed on a Central-time phone.
        long now = at("America/Los_Angeles", 2026, 12, 1, 9);
        String[] pt = SunTimes.forDay(LAT, LON, 0, TimeZone.getTimeZone("America/Los_Angeles"), now);
        String[] ct = SunTimes.forDay(LAT, LON, 0, TimeZone.getTimeZone("America/Chicago"), now);
        assertEquals(minutes(pt[0]) + 120, minutes(ct[0]));
        assertEquals(minutes(pt[1]) + 120, minutes(ct[1]));
    }

    @Test public void daylightSavingIsAppliedInSummer() {
        TimeZone pt = TimeZone.getTimeZone("America/Los_Angeles");
        String[] sun = SunTimes.forDay(LAT, LON, 0, pt, at("America/Los_Angeles", 2026, 7, 1, 9));
        int rise = minutes(sun[0]), set = minutes(sun[1]);
        assertTrue("sunrise " + sun[0], rise >= 5 * 60 + 30 && rise <= 6 * 60 + 10);
        assertTrue("sunset " + sun[1], set >= 20 * 60 + 20 && set <= 21 * 60 + 5);
    }

    @Test public void otherZonesAreInThatPlacesClock() {
        // New York, December: ~7:05 AM / ~4:30 PM Eastern
        String[] ny = SunTimes.forDay(40.71, -74.01, 0, TimeZone.getTimeZone("America/New_York"),
                at("America/New_York", 2026, 12, 1, 9));
        assertTrue(ny[0], minutes(ny[0]) >= 6 * 60 + 50 && minutes(ny[0]) <= 7 * 60 + 20);
        assertTrue(ny[1], minutes(ny[1]) >= 16 * 60 + 15 && minutes(ny[1]) <= 16 * 60 + 45);
        // Honolulu has no DST: ~6:40 AM / ~5:50 PM HST
        String[] hnl = SunTimes.forDay(21.31, -157.86, 0, TimeZone.getTimeZone("Pacific/Honolulu"),
                at("Pacific/Honolulu", 2026, 12, 1, 9));
        assertTrue(hnl[0], minutes(hnl[0]) >= 6 * 60 + 25 && minutes(hnl[0]) <= 6 * 60 + 55);
        assertTrue(hnl[1], minutes(hnl[1]) >= 17 * 60 + 35 && minutes(hnl[1]) <= 18 * 60 + 5);
    }

    @Test public void polarNightGivesDashes() {
        String[] s = SunTimes.forDay(78.2, 15.6, 0, TimeZone.getTimeZone("Europe/Oslo"),
                at("Europe/Oslo", 2026, 12, 21, 12));
        assertEquals("—", s[0]);
    }

    @Test public void clockFormatting() {
        assertEquals("12:00 AM", SunTimes.clock(0));
        assertEquals("7:05 AM", SunTimes.clock(7 + 5 / 60.0));
        assertEquals("12:30 PM", SunTimes.clock(12.5));
        assertEquals("4:50 PM", SunTimes.clock(16 + 50 / 60.0));
        assertEquals("12:00 AM", SunTimes.clock(23.9999));
    }
}
