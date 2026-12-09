package com.novatool.flipweather.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StatusTempTextTest {
    @Test public void fahrenheitOneAndTwoDigitsKeepDegree() {
        assertEquals("29°", StatusTempText.iconText(29.0, false));
        assertEquals("0°", StatusTempText.iconText(0.2, false));
        assertEquals("7°", StatusTempText.iconText(7.4, false));
        assertEquals("99°", StatusTempText.iconText(99.4, false));
    }

    @Test public void roundsToWholeNumber() {
        assertEquals("30°", StatusTempText.iconText(29.5, false));
        assertEquals("29°", StatusTempText.iconText(29.49, false));
        assertEquals("100", StatusTempText.iconText(99.5, false));
    }

    @Test public void threeDigitsDropDegree() {
        assertEquals("100", StatusTempText.iconText(100, false));
        assertEquals("120", StatusTempText.iconText(120, false));
    }

    @Test public void negativesDropDegree() {
        assertEquals("-1", StatusTempText.iconText(-1, false));
        assertEquals("-40", StatusTempText.iconText(-40, false));
        assertEquals("-12", StatusTempText.iconText(-12.3, false));
    }

    @Test public void fullRangeFitsInThreeCharacters() {
        for (int f = -40; f <= 120; f++) {
            String s = StatusTempText.iconText(f, false);
            assertTrue(f + " -> " + s, s.length() <= 3);
            String c = StatusTempText.iconText(f, true);
            assertTrue(f + "C -> " + c, c.length() <= 3);
        }
    }

    @Test public void celsiusConversion() {
        assertEquals("0°", StatusTempText.iconText(32, true));
        assertEquals("-2", StatusTempText.iconText(29, true));   // -1.67 rounds to -2
        assertEquals("-40", StatusTempText.iconText(-40, true));
        assertEquals("49°", StatusTempText.iconText(120, true));  // 48.9
        assertEquals("37°", StatusTempText.iconText(98.6, true));
        assertEquals("100", StatusTempText.iconText(212, true));
    }

    @Test public void unknownShowsDashes() {
        assertEquals("--", StatusTempText.iconText(Double.NaN, false));
        assertEquals("--", StatusTempText.iconText(Double.NaN, true));
        assertEquals("--", StatusTempText.iconText(Double.POSITIVE_INFINITY, false));
        assertNull(StatusTempText.whole(Double.NaN, false));
    }

    @Test public void titleText() {
        assertEquals("29°F Clear · Nekoosa, WI", StatusTempText.title(29.2, false, "Clear", "Nekoosa, WI"));
        assertEquals("-2°C Snow · Nekoosa, WI", StatusTempText.title(29, true, " Snow ", "Nekoosa, WI"));
        assertEquals("29°F · Nekoosa, WI", StatusTempText.title(29, false, "", "Nekoosa, WI"));
        assertEquals("29°F Clear", StatusTempText.title(29, false, "Clear", null));
        assertEquals("--°F", StatusTempText.title(Double.NaN, false, null, null));
    }

    @Test public void intervalLabel() {
        assertEquals("30 min", StatusTempText.intervalLabel(30));
    }
}
