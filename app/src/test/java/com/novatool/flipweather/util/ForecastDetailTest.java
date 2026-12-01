package com.novatool.flipweather.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ForecastDetailTest {
    @Test public void sameHighAndLowIsSteady() {
        assertEquals("Temperatures stay steady around 47°F.", ForecastDetail.tempAdvice(47, 47, false));
    }

    @Test public void smallRangeIsSteadyAroundTheMiddle() {
        String s = ForecastDetail.tempAdvice(49, 45, false);
        assertEquals("Temperatures stay steady around 47°F.", s);
        assertFalse(s.contains("swing"));
    }

    @Test public void justUnderFiveDegreesIsStillSteady() {
        assertTrue(ForecastDetail.tempAdvice(50, 45.1, false).startsWith("Temperatures stay steady"));
    }

    @Test public void fiveDegreesOrMoreIsASwing() {
        String s = ForecastDetail.tempAdvice(50, 45, false);
        assertEquals("Dress for a swing from 45°F overnight/early to 50°F in the afternoon.", s);
    }

    @Test public void wideRangeAddsLayersHint() {
        String s = ForecastDetail.tempAdvice(80, 40, false);
        assertTrue(s.contains("layers help"));
    }

    @Test public void celsiusUsesCelsiusNumbers() {
        assertEquals("Temperatures stay steady around 8°C.", ForecastDetail.tempAdvice(47, 47, true));
        assertEquals("Dress for a swing from 4°C overnight/early to 16°C in the afternoon.",
                ForecastDetail.tempAdvice(61, 40, true));
    }

    @Test public void swappedArgumentsStillWork() {
        assertEquals("Dress for a swing from 40°F overnight/early to 60°F in the afternoon.",
                ForecastDetail.tempAdvice(40, 60, false));
    }
}
