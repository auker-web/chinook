package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FocusRestoreTest {
    private static final boolean T = true, F = false;

    @Test public void keepsTheSavedRow() {
        assertEquals(3, FocusRestore.pick(3, new boolean[]{T, F, T, T, F, T}));
    }

    @Test public void fallsBackToNearestFocusableAbove() {
        assertEquals(2, FocusRestore.pick(4, new boolean[]{T, F, T, F, F, T}));
    }

    @Test public void firstOpenFocusesFirstFocusable() {
        assertEquals(1, FocusRestore.pick(-1, new boolean[]{F, T, T}));
    }

    @Test public void savedIndexPastTheEndIsClamped() {
        assertEquals(2, FocusRestore.pick(40, new boolean[]{T, F, T}));
    }

    @Test public void nothingFocusable() {
        assertEquals(-1, FocusRestore.pick(2, new boolean[]{F, F, F}));
        assertEquals(-1, FocusRestore.pick(2, new boolean[0]));
        assertEquals(-1, FocusRestore.pick(2, null));
    }
}
