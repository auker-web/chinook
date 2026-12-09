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
    public static final int[] TEMP_INTERVALS = {5, 20, 40, 60};
    public static final int DEFAULT_TEMP_INTERVAL = 20;
    /** A cached forecast younger than this is reused instead of fetching again. */
    public static final long FRESH_CACHE_MS = 15 * MINUTE;

    /**
     * Any saved value that is not one of the choices becomes the default (20). The old 30-minute
     * choice (test build) becomes 20 too.
     */
    public static int normalizeInterval(int minutes) {
        for (int m : TEMP_INTERVALS) if (m == minutes) return m;
        return DEFAULT_TEMP_INTERVAL;
    }

    /** Next choice when OK is pressed on the interval row: 5 → 20 → 40 → 60 → 5. */
    public static int nextInterval(int minutes) {
        int cur = normalizeInterval(minutes);
        for (int i = 0; i < TEMP_INTERVALS.length; i++) {
            if (TEMP_INTERVALS[i] == cur) return TEMP_INTERVALS[(i + 1) % TEMP_INTERVALS.length];
        }
        return DEFAULT_TEMP_INTERVAL;
    }

    /**
     * Repeat interval for the shared alarm, or 0 when nothing needs it (alarm cancelled):
     * the shorter of the alerts pace (20 min) and the temperature interval. With a 5-minute
     * temperature the shared alarm runs every 5 minutes, and each job runs only when it is due
     * ({@link #needsFetch}, {@link #alertsDue}).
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
        if (cacheAgeMs < freshCacheMs(tempIntervalMin)) return false;
        long due = normalizeInterval(tempIntervalMin) * MINUTE;
        if (cacheAgeMs >= due) return true;
        return cacheAgeMs + tickMs / 2 >= due;
    }

    /**
     * On an alarm tick: should the severe weather alerts be checked over the network? Only when
     * alerts are on, and only when about 20 minutes have passed since the last alert check, so a
     * faster shared alarm (5-minute temperature) does not mean extra alert fetches.
     *
     * @param sinceLastCheckMs time since the last alert check from the alarm (Long.MAX_VALUE if none)
     * @param tickMs           the shared alarm's repeat interval
     */
    public static boolean alertsDue(boolean alertsOn, long sinceLastCheckMs, long tickMs) {
        if (!alertsOn) return false;
        if (sinceLastCheckMs < 0) return true; // clock moved back
        long due = ALERT_INTERVAL_MIN * MINUTE;
        if (sinceLastCheckMs >= due) return true;
        return sinceLastCheckMs + tickMs / 2 >= due;
    }

    /** A cache counts as fresh (reuse, no fetch) while younger than this. */
    public static long freshCacheMs(int tempIntervalMin) {
        // Three quarters of the interval leaves room for an early inexact tick to count as due.
        return Math.min(FRESH_CACHE_MS, normalizeInterval(tempIntervalMin) * MINUTE * 3 / 4);
    }
}
