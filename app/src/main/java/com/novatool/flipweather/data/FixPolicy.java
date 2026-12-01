package com.novatool.flipweather.data;

/**
 * Rules for accepting a device location fix (pure logic, unit-tested).
 * A saved "last known" fix can be hours or days old; using it made Use my location keep
 * answering with a town the phone had already driven away from.
 */
public final class FixPolicy {
    private FixPolicy() {}

    /** A fix older than this is never used as "where I am now". */
    public static final long MAX_AGE_MS = 2 * 60 * 1000L;
    /** A fix with at least this accuracy (metres, smaller is better) is taken right away. */
    public static final float GOOD_ACCURACY_M = 300f;
    /**
     * How long we keep listening: a cold GPS lock in the countryside can take a minute.
     * (Before 1.0.40 this was 25 seconds, then it fell back to a saved fix of any age.)
     * The first fresh fix, from network or GPS, is used immediately; GPS can upgrade it later.
     */
    public static final long TIMEOUT_MS = 60000L;

    /**
     * After a fix was already delivered, should this newer fix replace it?
     * GPS always upgrades a network fix; otherwise it must be at least twice as accurate.
     */
    public static boolean shouldUpgrade(boolean newIsGps, float newAccuracyM,
                                        boolean deliveredWasGps, float deliveredAccuracyM) {
        if (deliveredWasGps) return false;
        if (newIsGps) return true;
        return newAccuracyM > 0f && (deliveredAccuracyM <= 0f || newAccuracyM * 2f <= deliveredAccuracyM);
    }

    /** Age of a fix. Prefers the monotonic clock; falls back to wall-clock time. */
    public static long ageMs(long nowElapsedNanos, long fixElapsedNanos, long nowWallMs, long fixWallMs) {
        if (fixElapsedNanos > 0) return (nowElapsedNanos - fixElapsedNanos) / 1_000_000L;
        return nowWallMs - fixWallMs;
    }

    /** Fresh means not older than {@link #MAX_AGE_MS}. Small negative ages (clock jitter) are fine. */
    public static boolean isFresh(long ageMs) {
        return ageMs <= MAX_AGE_MS && ageMs > -60_000L;
    }

    /** Accuracy 0 means "unknown" and counts as poor. */
    public static boolean isGoodEnough(float accuracyM) {
        return accuracyM > 0f && accuracyM <= GOOD_ACCURACY_M;
    }

    /** True if the candidate fix is more accurate than the best one so far (unknown = worst). */
    public static boolean isBetter(float candidateAccuracyM, float bestAccuracyM) {
        float c = candidateAccuracyM > 0f ? candidateAccuracyM : 100000f;
        float b = bestAccuracyM > 0f ? bestAccuracyM : 100000f;
        return c < b;
    }

    /** Whether a new place name is far enough from the old one to count as "moved" (metres). */
    public static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }
}
