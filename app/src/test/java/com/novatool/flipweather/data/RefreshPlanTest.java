package com.novatool.flipweather.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RefreshPlanTest {
    private static final long M = RefreshPlan.MINUTE;

    @Test public void intervalChoices() {
        assertEquals(5, RefreshPlan.normalizeInterval(5));
        assertEquals(20, RefreshPlan.normalizeInterval(20));
        assertEquals(40, RefreshPlan.normalizeInterval(40));
        assertEquals(60, RefreshPlan.normalizeInterval(60));
        assertEquals(20, RefreshPlan.normalizeInterval(30)); // old 30-minute choice
        assertEquals(20, RefreshPlan.normalizeInterval(0));
        assertEquals(20, RefreshPlan.normalizeInterval(45));
        assertEquals(20, RefreshPlan.normalizeInterval(-5));
        assertEquals(20, RefreshPlan.DEFAULT_TEMP_INTERVAL);
    }

    @Test public void nextIntervalCycles() {
        assertEquals(20, RefreshPlan.nextInterval(5));
        assertEquals(40, RefreshPlan.nextInterval(20));
        assertEquals(60, RefreshPlan.nextInterval(40));
        assertEquals(5, RefreshPlan.nextInterval(60));
        assertEquals(40, RefreshPlan.nextInterval(30)); // old 30 reads as 20, then 40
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
        assertEquals(5 * M, RefreshPlan.alarmIntervalMs(false, true, 5));
        assertEquals(40 * M, RefreshPlan.alarmIntervalMs(false, true, 40));
        assertEquals(60 * M, RefreshPlan.alarmIntervalMs(false, true, 60));
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(false, true, 7));
    }

    @Test public void bothOnUseTheShorterPace() {
        assertEquals(5 * M, RefreshPlan.alarmIntervalMs(true, true, 5));
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(true, true, 20));
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(true, true, 40));
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(true, true, 60));
        assertEquals(20 * M, RefreshPlan.alarmIntervalMs(true, false, 5));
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

    @Test public void fiveMinuteTemperatureIsNotHeldByTheFifteenMinuteCacheRule() {
        assertEquals(5 * M * 3 / 4, RefreshPlan.freshCacheMs(5));
        assertEquals(15 * M, RefreshPlan.freshCacheMs(20));
        assertFalse(RefreshPlan.needsFetch(3 * M, 5, 5 * M));
        assertTrue(RefreshPlan.needsFetch(5 * M, 5, 5 * M));
        assertTrue(RefreshPlan.needsFetch(4 * M, 5, 5 * M)); // early inexact tick
    }

    @Test public void alertsCheckedEveryTwentyMinutesOnAFiveMinuteAlarm() {
        long tick = 5 * M;
        assertTrue(RefreshPlan.alertsDue(true, Long.MAX_VALUE, tick)); // never checked
        assertFalse(RefreshPlan.alertsDue(true, 5 * M, tick));
        assertFalse(RefreshPlan.alertsDue(true, 10 * M, tick));
        assertFalse(RefreshPlan.alertsDue(true, 15 * M, tick));
        assertTrue(RefreshPlan.alertsDue(true, 20 * M, tick));
        assertTrue(RefreshPlan.alertsDue(true, 18 * M, tick)); // early tick counts as due
    }

    @Test public void alertsNeverCheckedWhenOff() {
        assertFalse(RefreshPlan.alertsDue(false, Long.MAX_VALUE, 20 * M));
        assertFalse(RefreshPlan.alertsDue(false, 60 * M, 5 * M));
    }

    @Test public void alertsOnTwentyMinuteAlarmCheckedEachTick() {
        assertTrue(RefreshPlan.alertsDue(true, 20 * M, 20 * M));
        assertTrue(RefreshPlan.alertsDue(true, -5, 20 * M)); // clock moved back
    }
}
