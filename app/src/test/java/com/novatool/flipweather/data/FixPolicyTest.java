package com.novatool.flipweather.data;

import static org.junit.Assert.*;

import org.junit.Test;

public class FixPolicyTest {
    @Test public void timeoutIsAboutAMinute() {
        assertEquals(60_000L, FixPolicy.TIMEOUT_MS);   // was 25 s before 1.0.40
        assertEquals(120_000L, FixPolicy.MAX_AGE_MS);
    }

    @Test public void oldSavedFixIsRejected() {
        // The bug: a 24 hour old "last known" fix was accepted instantly.
        assertFalse(FixPolicy.isFresh(24L * 60 * 60 * 1000));
        assertFalse(FixPolicy.isFresh(3 * 60 * 1000L));
        assertTrue(FixPolicy.isFresh(90_000L));
        assertTrue(FixPolicy.isFresh(0L));
        assertTrue(FixPolicy.isFresh(-2000L));          // tiny clock jitter
        assertFalse(FixPolicy.isFresh(-10 * 60 * 1000L)); // fix from the "future" is bogus
    }

    @Test public void ageUsesMonotonicClockWhenAvailable() {
        long nowNanos = 500_000_000_000L;
        long fixNanos = nowNanos - 30_000L * 1_000_000L;
        // Wall clocks wildly different (phone clock changed): monotonic age wins.
        assertEquals(30_000L, FixPolicy.ageMs(nowNanos, fixNanos, 1_000_000L, 5L));
        // No elapsed time on the fix: use wall clock
        assertEquals(45_000L, FixPolicy.ageMs(nowNanos, 0L, 100_000L, 55_000L));
    }

    @Test public void accuracy() {
        assertTrue(FixPolicy.isGoodEnough(25f));
        assertFalse(FixPolicy.isGoodEnough(0f));        // unknown
        assertFalse(FixPolicy.isGoodEnough(2500f));
        assertTrue(FixPolicy.isBetter(20f, 3000f));
        assertFalse(FixPolicy.isBetter(0f, 3000f));
        assertTrue(FixPolicy.isBetter(3000f, 0f));
    }

    @Test public void gpsUpgradesNetworkFix() {
        assertTrue(FixPolicy.shouldUpgrade(true, 40f, false, 1800f));
        assertTrue(FixPolicy.shouldUpgrade(true, 0f, false, 1800f));
    }

    @Test public void gpsFixIsNeverReplaced() {
        assertFalse(FixPolicy.shouldUpgrade(true, 5f, true, 30f));
        assertFalse(FixPolicy.shouldUpgrade(false, 5f, true, 30f));
    }

    @Test public void anotherNetworkFixOnlyIfMuchBetter() {
        assertFalse(FixPolicy.shouldUpgrade(false, 1500f, false, 1800f));
        assertTrue(FixPolicy.shouldUpgrade(false, 800f, false, 1800f));
        assertFalse(FixPolicy.shouldUpgrade(false, 0f, false, 1800f));
    }

    @Test public void distanceCurtissToWitheeIsAboutTenMiles() {
        // Curtiss, WI to Withee, WI (roughly 44.82,-90.35 and 44.96,-90.61)
        double d = FixPolicy.distanceMeters(44.8275, -90.3560, 44.9608, -90.6142);
        assertTrue(d > 20_000 && d < 30_000);
        assertEquals(0.0, FixPolicy.distanceMeters(44.0, -90.0, 44.0, -90.0), 0.001);
    }
}
