package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SectionNavTest {
    private static final SectionNav.Section H = SectionNav.Section.HOME;
    private static final SectionNav.Section D = SectionNav.Section.DAYS;
    private static final SectionNav.Section HR = SectionNav.Section.HOURLY;
    private static final SectionNav.Section R = SectionNav.Section.RADAR;
    private static final SectionNav.Section HU = SectionNav.Section.HUNT;
    private static final SectionNav.Section L = SectionNav.Section.LOCATION;

    @Test public void simpleCyclesThreeTabs() {
        LayoutMode m = LayoutMode.SIMPLE;
        assertEquals(D, SectionNav.next(m, H));
        assertEquals(HR, SectionNav.next(m, D));
        assertEquals(H, SectionNav.next(m, HR));
        assertEquals(HR, SectionNav.previous(m, H));
    }

    @Test public void standardEndsAtRadarThenWraps() {
        LayoutMode m = LayoutMode.STANDARD;
        assertEquals(R, SectionNav.next(m, HR));
        assertEquals(H, SectionNav.next(m, R));
        assertEquals(R, SectionNav.previous(m, H));
    }

    @Test public void advancedKeepsTodaysOrder() {
        LayoutMode m = LayoutMode.ADVANCED;
        assertEquals(H, SectionNav.next(m, L));
        assertEquals(HU, SectionNav.next(m, HR));
        assertEquals(R, SectionNav.next(m, HU));
        assertEquals(L, SectionNav.next(m, R));
        assertEquals(R, SectionNav.previous(m, L));
    }

    @Test public void screenOutsideTheTabsJoinsAtTheEnds() {
        // Place is not a tab in Simple / Standard; arrows from it land on the first / last tab.
        assertEquals(H, SectionNav.next(LayoutMode.SIMPLE, L));
        assertEquals(HR, SectionNav.previous(LayoutMode.SIMPLE, L));
        assertEquals(R, SectionNav.previous(LayoutMode.STANDARD, L));
    }
}
