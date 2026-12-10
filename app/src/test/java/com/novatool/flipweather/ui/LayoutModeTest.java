package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

public class LayoutModeTest {
    private static final SectionNav.Section H = SectionNav.Section.HOME;
    private static final SectionNav.Section D = SectionNav.Section.DAYS;
    private static final SectionNav.Section HR = SectionNav.Section.HOURLY;
    private static final SectionNav.Section R = SectionNav.Section.RADAR;
    private static final SectionNav.Section HU = SectionNav.Section.HUNT;
    private static final SectionNav.Section L = SectionNav.Section.LOCATION;

    @Test public void simpleHasThreeTabs() {
        assertEquals(Arrays.asList(H, D, HR), LayoutMode.SIMPLE.tabs());
    }

    @Test public void standardAddsRadar() {
        assertEquals(Arrays.asList(H, D, HR, R), LayoutMode.STANDARD.tabs());
    }

    @Test public void advancedHasEverything() {
        assertEquals(Arrays.asList(L, H, D, HR, HU, R), LayoutMode.ADVANCED.tabs());
    }

    @Test public void radarAndHuntOnlyWhereTheyAreTabs() {
        assertFalse(LayoutMode.SIMPLE.canOpen(R));
        assertFalse(LayoutMode.SIMPLE.canOpen(HU));
        assertTrue(LayoutMode.STANDARD.canOpen(R));
        assertFalse(LayoutMode.STANDARD.canOpen(HU));
        assertTrue(LayoutMode.ADVANCED.canOpen(HU));
    }

    @Test public void placeAlwaysReachableFromMenu() {
        for (LayoutMode m : LayoutMode.values()) assertTrue(m.canOpen(L));
    }

    @Test public void menuDepth() {
        assertFalse(LayoutMode.SIMPLE.atLeastStandard());
        assertTrue(LayoutMode.STANDARD.atLeastStandard());
        assertFalse(LayoutMode.STANDARD.isAdvanced());
        assertTrue(LayoutMode.ADVANCED.isAdvanced());
    }

    @Test public void fromPref() {
        assertEquals(LayoutMode.SIMPLE, LayoutMode.fromPref("simple", LayoutMode.STANDARD));
        assertEquals(LayoutMode.ADVANCED, LayoutMode.fromPref("advanced", LayoutMode.STANDARD));
        assertEquals(LayoutMode.STANDARD, LayoutMode.fromPref(null, LayoutMode.STANDARD));
        assertEquals(LayoutMode.ADVANCED, LayoutMode.fromPref("bogus", LayoutMode.ADVANCED));
    }

    @Test public void everyLayoutHasAOneLineDescription() {
        for (LayoutMode m : LayoutMode.values()) {
            assertFalse(m.description.isEmpty());
            assertFalse(m.description.contains("\n"));
        }
    }
}
