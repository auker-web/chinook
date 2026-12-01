package com.novatool.flipweather.data;

/**
 * Decision logic for ONE "get my location" request (pure, unit-tested). Every press of
 * Use my location creates a brand-new session, so no state (stale fix, "already running"
 * flag, finished flag) can carry over from an earlier press during the same app run.
 */
public final class FixSession {
    public enum Action { IGNORE, DELIVER, DELIVER_AND_STOP, UPGRADE_AND_STOP }
    public enum TimeoutAction { NOTHING, REPORT_ERROR }

    private boolean done;
    private boolean delivered;
    private boolean deliveredGps;
    private float deliveredAccuracy;

    public boolean isDone() { return done; }
    public boolean hasDelivered() { return delivered; }

    /** A position arrived (or a saved one was found). */
    public Action onFix(long ageMs, float accuracyM, boolean isGps) {
        if (done || !FixPolicy.isFresh(ageMs)) return Action.IGNORE;
        if (!delivered) {
            delivered = true;
            deliveredGps = isGps;
            deliveredAccuracy = accuracyM;
            if (isGps || FixPolicy.isGoodEnough(accuracyM)) {
                done = true;
                return Action.DELIVER_AND_STOP;
            }
            return Action.DELIVER;      // quick network fix: keep listening for GPS
        }
        if (FixPolicy.shouldUpgrade(isGps, accuracyM, deliveredGps, deliveredAccuracy)) {
            done = true;
            return Action.UPGRADE_AND_STOP;
        }
        return Action.IGNORE;
    }

    /** The 60 second window ended. Always finishes the session. */
    public TimeoutAction onTimeout() {
        if (done) return TimeoutAction.NOTHING;
        done = true;
        return delivered ? TimeoutAction.NOTHING : TimeoutAction.REPORT_ERROR;
    }

    /** A newer press (or leaving the screen) replaced this request: ignore everything after. */
    public void cancel() { done = true; }
}
