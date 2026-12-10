package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.res.Configuration;

import org.junit.Test;

public class SoftkeyModeTest {
    @Test public void storedValuesRoundTrip() {
        for (SoftkeyMode m : SoftkeyMode.values()) assertEquals(m, SoftkeyMode.fromPref(m.prefValue()));
    }

    @Test public void missingOrUnknownMeansAutomatic() {
        assertEquals(SoftkeyMode.AUTO, SoftkeyMode.fromPref(null));
        assertEquals(SoftkeyMode.AUTO, SoftkeyMode.fromPref(""));
        assertEquals(SoftkeyMode.AUTO, SoftkeyMode.fromPref("sideways"));
    }

    @Test public void automaticShowsOnKeypadPhones() {
        assertTrue(SoftkeyMode.isKeypadPhone(Configuration.TOUCHSCREEN_NOTOUCH, Configuration.KEYBOARD_12KEY));
        assertTrue(SoftkeyMode.isKeypadPhone(Configuration.TOUCHSCREEN_NOTOUCH, Configuration.KEYBOARD_QWERTY));
        assertTrue(SoftkeyMode.isKeypadPhone(Configuration.TOUCHSCREEN_FINGER, Configuration.KEYBOARD_12KEY));
        assertFalse(SoftkeyMode.isKeypadPhone(Configuration.TOUCHSCREEN_FINGER, Configuration.KEYBOARD_NOKEYS));
    }
}
