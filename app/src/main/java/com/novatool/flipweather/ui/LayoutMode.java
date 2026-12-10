package com.novatool.flipweather.ui;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * How much of Chinook is shown: which tabs along the bottom, and how long Menu is.
 * The simpler the layout, the simpler the interface. Chosen at first start and in Menu.
 */
public enum LayoutMode {
    SIMPLE("simple", "Simple", "Big buttons. Current, Daily, Hourly.",
            SectionNav.Section.HOME, SectionNav.Section.DAYS, SectionNav.Section.HOURLY),
    STANDARD("standard", "Standard", "Current, Daily, Hourly, Radar.",
            SectionNav.Section.HOME, SectionNav.Section.DAYS, SectionNav.Section.HOURLY,
            SectionNav.Section.RADAR),
    ADVANCED("advanced", "Advanced", "Everything: Place, Hunt / Fish, Radar.",
            SectionNav.Section.LOCATION, SectionNav.Section.HOME, SectionNav.Section.DAYS,
            SectionNav.Section.HOURLY, SectionNav.Section.HUNT, SectionNav.Section.RADAR);

    public final String id;
    public final String label;
    public final String description;
    private final List<SectionNav.Section> tabs;

    LayoutMode(String id, String label, String description, SectionNav.Section... tabs) {
        this.id = id;
        this.label = label;
        this.description = description;
        this.tabs = Collections.unmodifiableList(Arrays.asList(tabs));
    }

    /** Tabs along the bottom, left to right. This is also the order of D-pad left / right. */
    public List<SectionNav.Section> tabs() { return tabs; }

    public boolean hasTab(SectionNav.Section s) { return tabs.contains(s); }

    /**
     * Whether a screen may be open. Place is always reachable (Menu > Place) even where it is
     * not a tab; Radar and Hunt / Fish only where they are tabs.
     */
    public boolean canOpen(SectionNav.Section s) {
        return s == SectionNav.Section.LOCATION || tabs.contains(s);
    }

    /** Standard and Advanced show more of Menu than Simple. */
    public boolean atLeastStandard() { return this != SIMPLE; }

    /** Only Advanced shows the expert items in Menu (forecast source, softkey bar). */
    public boolean isAdvanced() { return this == ADVANCED; }

    /** Stored value to mode; missing or unknown gives {@code fallback}. */
    public static LayoutMode fromPref(String id, LayoutMode fallback) {
        for (LayoutMode m : values()) if (m.id.equals(id)) return m;
        return fallback;
    }

    public LayoutMode next() { return values()[(ordinal() + 1) % values().length]; }
}
