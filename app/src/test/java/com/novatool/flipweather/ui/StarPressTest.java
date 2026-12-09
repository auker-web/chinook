package com.novatool.flipweather.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StarPressTest {
    @Test public void downThenUpIsOnePress() {
        StarPress p = new StarPress();
        assertTrue(p.onEvent(StarPress.DOWN, 0, 1000));
        assertFalse(p.onEvent(StarPress.UP, 0, 1100));
    }

    @Test public void upOnlyIsAPress() {
        StarPress p = new StarPress();
        assertTrue(p.onEvent(StarPress.UP, 0, 1000));
    }

    @Test public void downAfterOrphanUpOfSamePressIsIgnored() {
        // firmware delivered UP first, then DOWN
        StarPress p = new StarPress();
        assertTrue(p.onEvent(StarPress.UP, 0, 1000));
        assertFalse(p.onEvent(StarPress.DOWN, 0, 1050));
        assertFalse(p.onEvent(StarPress.UP, 0, 1080));
    }

    @Test public void secondPressTogglesAgain() {
        StarPress p = new StarPress();
        assertTrue(p.onEvent(StarPress.DOWN, 0, 1000));
        assertFalse(p.onEvent(StarPress.UP, 0, 1100));
        assertTrue(p.onEvent(StarPress.DOWN, 0, 1500));
        assertFalse(p.onEvent(StarPress.UP, 0, 1600));
    }

    @Test public void quickSecondPressStillToggles() {
        // two taps 300 ms apart: each DOWN is its own press
        StarPress p = new StarPress();
        assertTrue(p.onEvent(StarPress.DOWN, 0, 1000));
        assertFalse(p.onEvent(StarPress.UP, 0, 1050));
        assertTrue(p.onEvent(StarPress.DOWN, 0, 1300));
        assertFalse(p.onEvent(StarPress.UP, 0, 1350));
    }

    @Test public void heldKeyDoesNotRepeat() {
        StarPress p = new StarPress();
        assertTrue(p.onEvent(StarPress.DOWN, 0, 1000));
        assertFalse(p.onEvent(StarPress.DOWN, 1, 1500));
        assertFalse(p.onEvent(StarPress.DOWN, 2, 2000));
        assertFalse(p.onEvent(StarPress.UP, 0, 2100));
    }

    @Test public void samePressSeenByTwoHooksCountsOnce() {
        // pre-IME DOWN and Activity DOWN for one press
        StarPress p = new StarPress();
        assertTrue(p.onEvent(StarPress.DOWN, 0, 1000));
        assertFalse(p.onEvent(StarPress.DOWN, 0, 1005));
        assertFalse(p.onEvent(StarPress.UP, 0, 1100));
        assertFalse(p.onEvent(StarPress.UP, 0, 1105));
    }

    @Test public void textStarAloneToggles() {
        StarPress p = new StarPress();
        assertTrue(p.onEvent(StarPress.TEXT, 0, 1000));
    }

    @Test public void textAfterKeyIsSamePress() {
        StarPress p = new StarPress();
        assertTrue(p.onEvent(StarPress.DOWN, 0, 1000));
        assertFalse(p.onEvent(StarPress.TEXT, 0, 1100));
        assertFalse(p.onEvent(StarPress.UP, 0, 1150));
    }
}
