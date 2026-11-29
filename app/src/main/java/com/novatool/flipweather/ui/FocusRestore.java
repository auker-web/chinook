package com.novatool.flipweather.ui;

/** Picks which row to re-focus after a list screen is rebuilt (e.g. Menu after a selection). */
public final class FocusRestore {
    private FocusRestore() {}

    /**
     * @param saved     child index that had focus before the rebuild, or -1 if none
     * @param focusable per new child, whether it can take focus
     * @return index to focus: the saved one if still focusable, else the nearest focusable
     *         row before it, else the first focusable row, else -1
     */
    public static int pick(int saved, boolean[] focusable) {
        if (focusable == null || focusable.length == 0) return -1;
        if (saved >= 0) {
            int s = Math.min(saved, focusable.length - 1);
            if (focusable[s]) return s;
            for (int i = s - 1; i >= 0; i--) if (focusable[i]) return i;
        }
        for (int i = 0; i < focusable.length; i++) if (focusable[i]) return i;
        return -1;
    }
}
