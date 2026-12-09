package com.novatool.flipweather.data;

/**
 * Pure decisions for the one shared background alarm that serves severe weather alerts
 * and/or the status bar temperature. No Android classes, so it is unit tested.
 */
public final class RefreshPlan {
    private RefreshPlan() {}

    public static final long MINUTE = 60_000L;
    /** Alerts have always checked every 20 minutes. */
    public static final int ALERT_INTERVAL_MIN = 20;
    /** Status bar temperature interval choices, in Menu order. */
    public static final int[] TEMP_INTERVALS = {20, 30, 60};
    public static final int DEFAULT_TEMP_INTERVAL = 30;
    /** A cached forecast younger than this is reused instead of fetching again. */
    public static final long FRESH_CACHE_MS = 15 * MINUTE;

    /** Any saved value that is not one of the choices becomes the default (30). */
    public static int normalizeInterval(int minutes) {
        for (int m : TEMP_INTERVALS) if (m == minutes) return m;
        return DEFAULT_TEMP_INTERVAL;
    }

    /** Next choice when OK is pressed on the interval row: 20 → 30 → 60 → 20. */
    public static int nextInterval(int minutes) {
        int cur = normalizeInterval(minutes);
        for (int i = 0; i < TEMP_INTERVALS.length; i++) {
            if (TEMP_INTERVALS[i] == cur) return TEMP_INTERVALS[(i + 1) % TEMP_INTERVALS.length];
        }
        return DEFAULT_TEMP_INTERVAL;
    }

    /**
     * Repeat interval for the shared alarm, or 0 when nothing needs it (alarm cancelled).
     * With alerts on, the alarm keeps its 20-minute pace (the shortest choice), and the
     * temperature refreshes on the ticks where it is due.
     */
    public static long alarmIntervalMs(boolean alertsOn, boolean tempOn, int tempIntervalMin) {
        int t = normalizeInterval(tempIntervalMin);
        if (alertsOn && tempOn) return Math.min(ALERT_INTERVAL_MIN, t) * MINUTE;
        if (alertsOn) return ALERT_INTERVAL_MIN * MINUTE;
        if (tempOn) return t * MINUTE;
        return 0L;
    }

    /**
     * On an alarm tick: should the temperature fetch a new forecast? Never when the cache is
     * under 15 minutes old. Otherwise fetch once the data is due, counting a tick that lands
     * within half an alarm interval of the due time as due (inexact alarms drift, and the next
     * tick would otherwise make the number up to a whole interval late).
     *
     * @param cacheAgeMs age of the saved forecast (Long.MAX_VALUE when there is none)
     * @param tickMs     the shared alarm's repeat interval
     */
    public static boolean needsFetch(long cacheAgeMs, int tempIntervalMin, long tickMs) {
        if (cacheAgeMs < 0) cacheAgeMs = Long.MAX_VALUE; // clock moved back: treat as old
        if (cacheAgeMs < FRESH_CACHE_MS) return false;
        long due = normalizeInterval(tempIntervalMin) * MINUTE;
        if (cacheAgeMs >= due) return true;
        return cacheAgeMs + tickMs / 2 >= due;
    }
}
