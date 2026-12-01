package com.novatool.flipweather.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.TimeZone;

public class PlaceZoneTest {
    private static final long DEC = 1796000000000L;   // Dec 2026
    private static final TimeZone CHICAGO = TimeZone.getTimeZone("America/Chicago");

    @Test public void sourceZoneIdWins() {
        TimeZone tz = PlaceZone.resolve("America/Los_Angeles", -124.16, CHICAGO, DEC);
        assertEquals("America/Los_Angeles", tz.getID());
    }

    @Test public void unknownIdsAreRejected() {
        assertFalse(PlaceZone.valid(null));
        assertFalse(PlaceZone.valid(""));
        assertFalse(PlaceZone.valid("Mars/Olympus"));
        assertTrue(PlaceZone.valid("Europe/Oslo"));
    }

    @Test public void estimateKeepsPhoneZoneWhenItFitsThePlace() {
        // Phone on Central time, place in Chicago (-87.6)
        assertEquals("America/Chicago", PlaceZone.estimate(-87.6, CHICAGO, DEC).getID());
    }

    @Test public void estimateDoesNotUsePhoneZoneForFarAwayPlace() {
        // Eureka CA (-124.2) on a Central phone: about 8 h behind UTC, not 6
        TimeZone tz = PlaceZone.estimate(-124.16, CHICAGO, DEC);
        assertEquals(-8 * 3600000, tz.getOffset(DEC));
    }

    @Test public void unknownIdFallsBackToEstimate() {
        TimeZone tz = PlaceZone.resolve("", -124.16, CHICAGO, DEC);
        assertEquals(-8 * 3600000, tz.getOffset(DEC));
    }
}
