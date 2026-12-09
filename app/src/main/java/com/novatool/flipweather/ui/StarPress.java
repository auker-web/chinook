package com.novatool.flipweather.ui;

/**
 * Decides whether a "*" key event (or "*" text) is a new physical press that should switch
 * ZIP/City. One press can be reported more than once: ACTION_DOWN and ACTION_UP, the field's
 * pre-IME hook and the Activity, a key the IME sends back, or "*" committed as text. Some
 * keypads deliver only one of DOWN / UP. Pure logic, unit tested.
 *
 * <ul>
 *   <li>DOWN (not auto-repeat): a new press, unless a lone UP was just taken as this press.</li>
 *   <li>Auto-repeat DOWNs: ignored.</li>
 *   <li>UP: ends the press. If no DOWN was seen for it (DOWN was swallowed), it is a new press.</li>
 *   <li>"*" text: a new press, unless a key event just reported the same press.</li>
 * </ul>
 */
public final class StarPress {
    public static final int DOWN = 0;
    public static final int UP = 1;
    public static final int TEXT = 2;

    /** Two reports closer than this belong to the same physical press. */
    public static final long SAME_PRESS_MS = 400;

    private static final long NEVER = Long.MIN_VALUE / 2;

    private long lastToggleAt = NEVER;
    private long lastDownAt = NEVER;
    private long lastUpAt = NEVER;
    private boolean upSeen;
    private boolean downSeen;          // DOWN of the current press was handled, UP not yet
    private long lastOrphanUp = NEVER; // UP that was taken as a press because no DOWN came

    /**
     * @param kind        {@link #DOWN}, {@link #UP} or {@link #TEXT}
     * @param repeatCount KeyEvent.getRepeatCount() (0 for the first DOWN)
     * @param now         time in ms
     * @return true if ZIP/City should switch now
     */
    public boolean onEvent(int kind, int repeatCount, long now) {
        if (kind == DOWN) {
            if (repeatCount > 0) return false;
            boolean dupDown = downSeen && close(now, lastDownAt);
            boolean afterOrphanUp = close(now, lastOrphanUp);
            downSeen = true;
            upSeen = false;
            lastDownAt = now;
            lastOrphanUp = NEVER;
            if (afterOrphanUp || dupDown) return false;
            lastToggleAt = now;
            return true;
        }
        if (kind == UP) {
            if (upSeen && close(now, lastUpAt)) return false; // same UP reported by two hooks
            upSeen = true;
            lastUpAt = now;
            if (downSeen) {
                downSeen = false;
                return false;
            }
            lastOrphanUp = now;
            lastToggleAt = now;
            return true;
        }
        // TEXT
        if (downSeen || close(now, lastToggleAt)) return false;
        lastToggleAt = now;
        return true;
    }

    private static boolean close(long now, long then) {
        return then != NEVER && now >= then && now - then < SAME_PRESS_MS;
    }
}
