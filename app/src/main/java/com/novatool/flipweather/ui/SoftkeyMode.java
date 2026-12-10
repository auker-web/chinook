package com.novatool.flipweather.ui;

import android.content.Context;
import android.content.res.Configuration;

/** Menu &gt; Softkey bar: when the label bar over the two soft keys is shown. */
public enum SoftkeyMode {
    /** Shown on phones with a keypad and no touch screen (Chinook's flip phones). */
    AUTO,
    /** Always shown. */
    ON,
    /** Never shown; the soft keys still work the same. */
    OFF;

    /** Stored value; unknown or missing values mean {@link #AUTO}. */
    public static SoftkeyMode fromPref(String value) {
        if ("on".equals(value)) return ON;
        if ("off".equals(value)) return OFF;
        return AUTO;
    }

    public String prefValue() {
        switch (this) {
            case ON: return "on";
            case OFF: return "off";
            default: return "auto";
        }
    }

    /** Whether the bar shows in this mode on this device. */
    public boolean showsOn(Context ctx) {
        if (this == ON) return true;
        if (this == OFF) return false;
        return isKeypadPhone(ctx.getResources().getConfiguration());
    }

    /** No touch screen, or a 12-key phone keypad. */
    static boolean isKeypadPhone(Configuration c) {
        return isKeypadPhone(c.touchscreen, c.keyboard);
    }

    static boolean isKeypadPhone(int touchscreen, int keyboard) {
        return touchscreen == Configuration.TOUCHSCREEN_NOTOUCH
                || keyboard == Configuration.KEYBOARD_12KEY;
    }
}
