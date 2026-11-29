package com.novatool.flipweather.ui;

/**
 * Zoom limits for the radar map. RainViewer radar tiles only exist up to zoom 7;
 * asking for more returns a "Zoom Level Not Supported" placeholder image, so the
 * map never goes past {@link #MAX}.
 */
public final class RadarZoom {
    private RadarZoom() {}

    public static final int MIN = 2;
    public static final int MAX = 7;
    public static final int DEFAULT = 5;

    /** Clamp a zoom level into the supported range. */
    public static int clamp(int zoom) {
        return Math.max(MIN, Math.min(MAX, zoom));
    }

    /** Zoom after applying delta, never outside {@link #MIN}..{@link #MAX}. */
    public static int apply(int zoom, int delta) {
        return clamp(zoom + delta);
    }

    /** True when delta would go past a limit (so nothing changes). */
    public static boolean atLimit(int zoom, int delta) {
        int z = clamp(zoom);
        return (delta > 0 && z >= MAX) || (delta < 0 && z <= MIN);
    }

    /** User-facing message when a zoom key hits a limit; null when zoom can still change. */
    public static String limitMessage(int zoom, int delta) {
        if (!atLimit(zoom, delta)) return null;
        return delta > 0
                ? "Closest radar zoom (Z" + MAX + ")"
                : "Widest radar zoom (Z" + MIN + ")";
    }

    /** Short tag for the status line: " MAX" / " MIN" at a limit, else empty. */
    public static String statusTag(int zoom) {
        int z = clamp(zoom);
        if (z == MAX) return " MAX";
        if (z == MIN) return " MIN";
        return "";
    }
}
