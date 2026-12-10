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
    ADVANCED("advanced", "Advanced", "Everything: Hunt / Fish and Radar.",
            SectionNav.Section.HOME, SectionNav.Section.DAYS, SectionNav.Section.HOURLY,
            SectionNav.Section.HUNT, SectionNav.Section.RADAR);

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
     * Whether a screen may be open. Place is not a tab in any layout; it is reached from
     * Menu > Place. Radar and Hunt / Fish only where they are tabs.
     */
    public boolean canOpen(SectionNav.Section s) {
        return s == SectionNav.Section.LOCATION || tabs.contains(s);
    }

    /** Standard and Advanced have Radar (and Advanced also Hunt / Fish). */
    public boolean atLeastStandard() { return this != SIMPLE; }

    /** Advanced has Hunt / Fish. */
    public boolean isAdvanced() { return this == ADVANCED; }

    /** Stored value to mode; missing or unknown gives {@code fallback}. */
    public static LayoutMode fromPref(String id, LayoutMode fallback) {
        for (LayoutMode m : values()) if (m.id.equals(id)) return m;
        return fallback;
    }

    public LayoutMode next() { return values()[(ordinal() + 1) % values().length]; }
}
