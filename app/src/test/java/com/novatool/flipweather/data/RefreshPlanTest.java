package com.novatool.flipweather.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RefreshPlanTest {
    private static final long M = RefreshPlan.MINUTE;

    @Test public void intervalChoices() {
        assertEquals(20, RefreshPlan.normalizeInterval(20));
        assertEquals(30, RefreshPlan.normalizeInterval(30));
        assertEquals(60, RefreshPlan.normalizeInterval(60));
        assertEquals(30, RefreshPlan.normalizeInterval(0));
        assertEquals(30, RefreshPlan.normalizeInterval(45));
        assertEquals(30, RefreshPlan.normalizeInterval(-5));
        assertEquals(30, RefreshPlan.DEFAULT_TEMP_INTERVAL);
    }

    @Test public void nextIntervalCycles() {
        assertEquals(30, RefreshPlan.nextInterval(20));
        assertEquals(60, RefreshPlan.nextInterval(30));
        assertEquals(20, RefreshPlan.nextInterval(60));
        assertEquals(60, RefreshPlan.nextInterval(99)); // bad value is 30, then 60
    }

    @Test public void alarmNeededOnlyWhenSomethingIsOn() {
        assertEquals(0L, RefreshPlan.alarmIntervalMs(false, false, 30));
        assertEquals(0L, RefreshPlan.alarmIntervalMs(false, false, 20));
    }

    @Test public void alertsAloneKeepTwentyMinutes() {
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(true, false, 60));
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(true, false, 30));
    }

    @Test public void temperatureAloneUsesItsInterval() {
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(false, true, 20));
        assertEquals(30 * M, RefreshPlan.alarmIntervalMs(false, true, 30));
        assertEquals(60 * M, RefreshPlan.alarmIntervalMs(false, true, 60));
        assertEquals(30 * M, RefreshPlan.alarmIntervalMs(false, true, 7));
    }

    @Test public void bothOnShareTheAlertPace() {
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(true, true, 20));
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(true, true, 30));
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(true, true, 60));
    }

    @Test public void freshCacheIsReused() {
        assertFalse(RefreshPlan.needsFetch(0, 20, 20 * M));
        assertFalse(RefreshPlan.needsFetch(14 * M, 20, 20 * M));
        assertTrue(RefreshPlan.needsFetch(15 * M, 20, 20 * M));
    }

    @Test public void noCacheOrClockBackFetches() {
        assertTrue(RefreshPlan.needsFetch(Long.MAX_VALUE, 60, 60 * M));
        assertTrue(RefreshPlan.needsFetch(-1, 60, 60 * M));
    }

    @Test public void temperatureAloneFetchesEachTick() {
        // Inexact alarm may fire a bit early: still due.
        assertTrue(RefreshPlan.needsFetch(29 * M, 30, 30 * M));
        assertTrue(RefreshPlan.needsFetch(58 * M, 60, 60 * M));
        assertTrue(RefreshPlan.needsFetch(20 * M, 20, 20 * M));
    }

    @Test public void sharedTwentyMinuteTickWithHourlyTemperature() {
        // Alerts on (20 min ticks), temperature every 60: fetch at 60, not at 20 or 40.
        assertFalse(RefreshPlan.needsFetch(20 * M, 60, 20 * M));
        assertFalse(RefreshPlan.needsFetch(40 * M, 60, 20 * M));
        assertTrue(RefreshPlan.needsFetch(50 * M, 60, 20 * M));
        assertTrue(RefreshPlan.needsFetch(60 * M, 60, 20 * M));
    }

    @Test public void sharedTwentyMinuteTickWithThirtyMinuteTemperature() {
        // 20 + 10 >= 30: refreshes on each 20-minute tick rather than waiting 40 minutes.
        assertTrue(RefreshPlan.needsFetch(20 * M, 30, 20 * M));
    }
}
