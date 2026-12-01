package com.novatool.flipweather.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.TimeZone;

public class LocalTimeTest {
    private interface Check { void run() throws Exception; }

    /** Run under several phone time zones: results must not change. */
    private static void onAnyPhone(Check c) throws Exception {
        TimeZone orig = TimeZone.getDefault();
        try {
            for (String z : new String[]{"America/Chicago", "America/Los_Angeles", "Asia/Tokyo", "UTC"}) {
                TimeZone.setDefault(TimeZone.getTimeZone(z));
                c.run();
            }
        } finally {
            TimeZone.setDefault(orig);
        }
    }

    @Test public void nwsHourLabelKeepsThePlacesWallClock() throws Exception {
        // NWS: startTime carries the PLACE's offset (-08:00 for Eureka)
        onAnyPhone(() -> assertEquals("Tue 5 AM", LocalTime.hourLabel("2026-12-01T05:00:00-08:00")));
        onAnyPhone(() -> assertEquals("Tue 4 PM", LocalTime.hourLabel("2026-12-01T16:00:00-08:00")));
        onAnyPhone(() -> assertEquals("Wed 12 AM", LocalTime.hourLabel("2026-12-02T00:00:00-08:00")));
    }

    @Test public void openMeteoLocalStringsAreNotShifted() throws Exception {
        onAnyPhone(() -> assertEquals("7:12 AM", LocalTime.clock("2026-12-01T07:12")));
        onAnyPhone(() -> assertEquals("4:49 PM", LocalTime.clock("2026-12-01T16:49")));
        onAnyPhone(() -> assertEquals("Tue 12/1", LocalTime.dayLabel("2026-12-01")));
    }

    @Test public void daylightSavingGapHoursSurvive() throws Exception {
        // 2:30 AM does not exist on the phone's zone on that day; must still print 2:30 AM
        onAnyPhone(() -> assertEquals("2:30 AM", LocalTime.clock("2026-03-08T02:30")));
    }

    @Test public void unparsableInputIsHandled() {
        assertEquals("—", LocalTime.clock("nonsense"));
        assertEquals("nonsense", LocalTime.hourLabel("nonsense").length() > 0 ? "nonsense" : "");
    }

    @Test public void utcInstantsAreShownOnThePlacesClock() {
        TimeZone pt = TimeZone.getTimeZone("America/Los_Angeles");
        assertEquals("Tue 5 AM", LocalTime.hourLabelFromUtc("2026-12-01T13:00:00Z", pt));
        assertEquals("2026-11-30", LocalTime.localDate("2026-12-01T03:00:00Z", pt));
        assertEquals("2026-12-01", LocalTime.localDate("2026-12-01T09:00:00Z", pt));
    }
}
