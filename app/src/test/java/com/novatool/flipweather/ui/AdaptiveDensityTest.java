package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AdaptiveDensityTest {
    @Test public void tinyScreenShrinksToMinimumWidth() {
        // 240 px at 120 dpi = 320 dp wide: becomes 240 * 160 / 360 = 106 dpi, i.e. 360 dp wide.
        assertEquals(106, AdaptiveDensity.adjustedDpi(240, 120));
        assertTrue(240 * 160 / AdaptiveDensity.adjustedDpi(240, 120) >= AdaptiveDensity.MIN_WIDTH_DP - 2);
    }

    @Test public void normalScreensAreLeftAlone() {
        assertEquals(160, AdaptiveDensity.adjustedDpi(360, 160));   // 360 dp
        assertEquals(320, AdaptiveDensity.adjustedDpi(720, 320));   // 360 dp
        assertEquals(420, AdaptiveDensity.adjustedDpi(1080, 420));  // 411 dp
        assertEquals(240, AdaptiveDensity.adjustedDpi(800, 240));   // 533 dp
    }

    @Test public void neverShrinksBelowReadableDensity() {
        assertEquals(AdaptiveDensity.MIN_DENSITY_DPI, AdaptiveDensity.adjustedDpi(120, 120));
    }

    @Test public void badValuesAreLeftAlone() {
        assertEquals(120, AdaptiveDensity.adjustedDpi(0, 120));
        assertEquals(0, AdaptiveDensity.adjustedDpi(240, 0));
    }
}
