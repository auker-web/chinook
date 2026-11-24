package com.novatool.flipweather.ui;

import android.app.Activity;
import android.view.KeyEvent;

/**
 * Formerly flipped Home ↔ Hourly ↔ Hunt on D-Pad left/right.
 * That felt like the app was jumping screens unexpectedly, so section
 * changes now go through the bottom tabs only. Kept as a no-op stub so
 * older call sites compile cleanly.
 */
public final class SectionNav {
    private SectionNav() {}

    public enum Section { CURRENT, HOURLY, HUNT }

    public static boolean handleDpad(Activity from, Section current, int keyCode) {
        // Disabled — D-Pad is for scrolling / radar pan.
        return false;
    }
}
