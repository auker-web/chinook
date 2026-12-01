package com.novatool.flipweather.util;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ClothingAdviceTest {
    private static ClothingAdvice.Input in(double hi, double lo) {
        ClothingAdvice.Input i = new ClothingAdvice.Input();
        i.highF = hi; i.lowF = lo;
        return i;
    }

    private static int sentences(String s) {
        return s.split("(?<=[.!?])\\s+").length;
    }

    private static ClothingAdvice.Trend cooling() {
        // 60 at 2 PM falling to 40 by 11 PM, 12 hourly points
        List<Double> t = new ArrayList<>(); List<Integer> h = new ArrayList<>();
        for (int hr = 12; hr <= 23; hr++) { t.add(62.0 - (hr - 12) * 2.0); h.add(hr); }
        return ClothingAdvice.Trend.from(t, h);
    }

    private static ClothingAdvice.Trend warming() {
        List<Double> t = new ArrayList<>(); List<Integer> h = new ArrayList<>();
        for (int hr = 6; hr <= 17; hr++) { t.add(40.0 + (hr - 6) * 2.5); h.add(hr); }
        return ClothingAdvice.Trend.from(t, h);
    }

    // ---- bands ----
    @Test public void bandCutoffs() {
        assertEquals(ClothingAdvice.BITTER, ClothingAdvice.band(19));
        assertEquals(ClothingAdvice.FREEZING, ClothingAdvice.band(20));
        assertEquals(ClothingAdvice.FREEZING, ClothingAdvice.band(32));
        assertEquals(ClothingAdvice.COLD, ClothingAdvice.band(33));
        assertEquals(ClothingAdvice.COLD, ClothingAdvice.band(50));
        assertEquals(ClothingAdvice.COOL, ClothingAdvice.band(51));
        assertEquals(ClothingAdvice.COOL, ClothingAdvice.band(65));
        assertEquals(ClothingAdvice.WARM, ClothingAdvice.band(66));
        assertEquals(ClothingAdvice.WARM, ClothingAdvice.band(80));
        assertEquals(ClothingAdvice.HOT, ClothingAdvice.band(81));
        assertEquals(ClothingAdvice.HOT, ClothingAdvice.band(89));
        assertEquals(ClothingAdvice.VERY_HOT, ClothingAdvice.band(90));
    }

    @Test public void steadyEachBand() {
        assertEquals("Temperatures stay steady around 12°F, so wear a heavy coat, hat, gloves and layers.",
                ClothingAdvice.advise(in(13, 11)));
        assertEquals("Temperatures stay steady around 27°F, so wear a warm coat, hat and gloves.",
                ClothingAdvice.advise(in(28, 26)));
        assertEquals("Temperatures stay steady around 47°F, so wear a jacket or warm sweater.",
                ClothingAdvice.advise(in(47, 47)));
        assertEquals("Temperatures stay steady around 58°F, so a light jacket or sweater works.",
                ClothingAdvice.advise(in(59, 57)));
        assertEquals("Temperatures stay steady around 72°F, so light clothes are fine.",
                ClothingAdvice.advise(in(73, 71)));
        assertEquals("Temperatures stay steady around 85°F, so wear light, loose clothes and drink water.",
                ClothingAdvice.advise(in(86, 84)));
        assertTrue(ClothingAdvice.advise(in(96, 94)).contains("find shade"));
    }

    @Test public void sameBandWithSmallSwing() {
        assertEquals("Wear a jacket or warm sweater.", ClothingAdvice.advise(in(48, 40)));
        assertEquals("Light clothes are fine.", ClothingAdvice.advise(in(78, 68)));
    }

    // ---- swing tiers ----
    @Test public void swingTiers() {
        // same band, 17F: layers help
        String s = ClothingAdvice.advise(in(50, 33));
        assertEquals("Wear a jacket or warm sweater. A swing of 17°F, so layers help.", s);
        // 12F in one band: no swing note
        assertFalse(ClothingAdvice.advise(in(50, 38)).contains("swing"));
        // 25F+ crossing: stronger note present via layering sentence or big swing
        assertEquals("Temps run from 50°F to 80°F, so dress in layers you can add or remove.",
                ClothingAdvice.advise(in(80, 50)));
        assertEquals("Temps run from 50°F to 66°F, so dress in layers.",
                ClothingAdvice.advise(in(66, 50)));
    }

    // ---- crossing bands ----
    @Test public void coldToWarmWithHourlyDataSuggestsSheddableJacket() {
        ClothingAdvice.Input i = in(70, 40);
        i.trend = warming();
        assertEquals("Start with a jacket you can shed as it warms up.", ClothingAdvice.advise(i));
    }

    @Test public void warmToHotPlansWorkEarly() {
        ClothingAdvice.Input i = in(92, 70);
        i.trend = warming();
        // warming trend table is 40->67 but only the order matters
        assertTrue(ClothingAdvice.advise(i).startsWith("Plan outdoor work early"));
    }

    @Test public void coolToHotShedAndPlanEarly() {
        ClothingAdvice.Input i = in(88, 55);
        i.trend = warming();
        assertEquals("Start with a jacket you can shed, and plan outdoor work early.", ClothingAdvice.advise(i));
    }

    @Test public void withoutHourlyDataWordingIsNeutral() {
        String s = ClothingAdvice.advise(in(70, 40));
        assertEquals("Temps run from 40°F to 70°F, so dress in layers you can add or remove.", s);
        for (String bad : new String[]{"overnight", "afternoon", "morning", "evening", "warms up", "Turning"}) {
            assertFalse(s.contains(bad));
        }
        String hot = ClothingAdvice.advise(in(93, 72));
        assertEquals("Temps run from 72°F to 93°F, so plan outdoor work for the cooler hours.", hot);
    }

    // ---- cooling days ----
    @Test public void coolingDayUsesHourlyTiming() {
        ClothingAdvice.Input i = in(62, 40);
        i.trend = cooling();
        assertEquals("Turning colder after 12 PM, so bring a coat.", ClothingAdvice.advise(i));
    }

    @Test public void coolingCoatDependsOnTheLow() {
        ClothingAdvice.Input i = in(70, 55);
        i.trend = cooling();
        assertTrue(ClothingAdvice.advise(i).endsWith("bring a jacket."));
        i = in(40, 15);
        i.trend = cooling();
        assertTrue(ClothingAdvice.advise(i).contains("a warm coat"));
        i = in(85, 70);
        i.trend = cooling();
        assertTrue(ClothingAdvice.advise(i).contains("a light layer"));
    }

    @Test public void lowThenHighOrderIsNeverAssumed() {
        // Cooling day where the LOW is at night and HIGH early: trend says cooling, not "warms up"
        ClothingAdvice.Input i = in(60, 40);
        i.trend = cooling();
        assertFalse(ClothingAdvice.advise(i).contains("warms up"));
        i.trend = warming();
        assertFalse(ClothingAdvice.advise(i).contains("Turning colder"));
    }

    @Test public void rightNowPopupSaysColderNowWhenAlreadyFalling() {
        ClothingAdvice.Input i = in(60, 40);
        i.fromNow = true;
        i.trend = cooling();       // maxAtStart is true: first hour is the warmest
        assertTrue(ClothingAdvice.advise(i).startsWith("Getting colder now"));
    }

    @Test public void trendNeedsEnoughHoursAndSpread() {
        assertFalse(ClothingAdvice.Trend.from(Arrays.asList(50.0, 55.0, 60.0),
                Arrays.asList(8, 9, 10)).known);
        assertFalse(ClothingAdvice.Trend.from(Arrays.asList(50.0, 51.0, 52.0, 51.0, 50.0, 51.0),
                Arrays.asList(8, 9, 10, 11, 12, 13)).known);
        assertFalse(ClothingAdvice.Trend.from(null, null).known);
        assertTrue(cooling().known && cooling().cooling);
        assertTrue(warming().known && !warming().cooling);
    }

    // ---- freezing, ice, frostbite, heat ----
    @Test public void frostbiteNeedsLowWindChillAndFreezingAir() {
        ClothingAdvice.Input i = in(5, -5);
        i.windChillF = ClothingAdvice.windChillF(-5, 15);          // about -26
        String s = ClothingAdvice.advise(i);
        assertTrue(s, s.contains("bare skin can freeze in 30 minutes"));
        assertTrue(s.contains("Wind chill -26°F"));
        // wind chill only -10: no frostbite note
        i = in(10, 0);
        i.windChillF = -10;
        assertFalse(ClothingAdvice.advise(i).contains("bare skin"));
        // air above freezing never gets a frostbite note even with a silly value
        i = in(45, 40);
        i.windChillF = -30;
        assertFalse(ClothingAdvice.advise(i).contains("bare skin"));
    }

    @Test public void iceNoteWhenNearFreezingWithPrecip() {
        ClothingAdvice.Input i = in(36, 29);
        i.icy = true;
        assertEquals(2, sentences(ClothingAdvice.advise(i)));
        assertTrue(ClothingAdvice.advise(i).endsWith("Watch for icy roads and walkways."));
    }

    @Test public void heatIndexTiers() {
        ClothingAdvice.Input i = in(92, 92);
        i.heatIndexF = 95;
        assertTrue(ClothingAdvice.advise(i).contains("Heat index 95°F: take breaks"));
        i.heatIndexF = 108;
        assertTrue(ClothingAdvice.advise(i).contains("Heat index 108°F is dangerous, so limit time outside"));
        i.heatIndexF = 85;
        assertFalse(ClothingAdvice.advise(i).contains("Heat index"));
    }

    @Test public void windChillAndHeatIndexFormulas() {
        assertEquals(-19.0, ClothingAdvice.windChillF(0, 15), 0.6);     // NWS: 0F at 15 mph is -19F
        assertTrue(Double.isNaN(ClothingAdvice.windChillF(60, 20)));
        assertTrue(Double.isNaN(ClothingAdvice.windChillF(20, 3)));
        assertEquals(124.0, ClothingAdvice.heatIndexF(100, 55), 2.0);   // NWS example
        assertTrue(Double.isNaN(ClothingAdvice.heatIndexF(70, 80)));
    }

    // ---- °C and length ----
    @Test public void celsiusShowsCelsiusNumbers() {
        ClothingAdvice.Input i = in(47, 47);
        i.celsius = true;
        assertEquals("Temperatures stay steady around 8°C, so wear a jacket or warm sweater.",
                ClothingAdvice.advise(i));
        i = in(70, 40);
        i.celsius = true;
        assertEquals("Temps run from 4°C to 21°C, so dress in layers you can add or remove.", ClothingAdvice.advise(i));
        i = in(50, 33);
        i.celsius = true;
        assertTrue(ClothingAdvice.advise(i).contains("A swing of 9°C"));   // 17F = 9C difference
        i = in(5, -5);
        i.celsius = true;
        i.windChillF = -29;
        assertTrue(ClothingAdvice.advise(i).contains("Wind chill -34°C"));
    }

    @Test public void neverMoreThanTwoSentencesAndNoEmDashes() {
        ClothingAdvice.Trend[] trends = {ClothingAdvice.Trend.NONE, cooling(), warming()};
        for (double hi = -10; hi <= 110; hi += 7) {
            for (double lo = hi - 40; lo <= hi; lo += 5) {
                for (ClothingAdvice.Trend t : trends) {
                    for (int mode = 0; mode < 4; mode++) {
                        ClothingAdvice.Input i = in(hi, lo);
                        i.trend = t;
                        i.icy = mode == 1;
                        if (mode == 2) i.windChillF = -30;
                        if (mode == 3) i.heatIndexF = 110;
                        String s = ClothingAdvice.advise(i);
                        assertTrue(s, sentences(s) <= 2);
                        assertFalse(s, s.contains("—"));
                        assertTrue(s, s.length() <= 140);
                    }
                }
            }
        }
    }
}
