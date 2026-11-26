package com.novatool.flipweather.model;

/**
 * Flip-friendly themes with clearly different backgrounds and accents
 * so a theme change is obvious on a small screen.
 */
public final class ThemeColors {
    public final String id;
    public final String label;
    public final int bg, bar, text, dim, accent;
    /** Slightly elevated panel / row surface. */
    public final int panel;
    /** Focused row fill. */
    public final int focus;

    public ThemeColors(String id, String label, int bg, int bar, int panel, int focus,
                       int text, int dim, int accent) {
        this.id = id;
        this.label = label;
        this.bg = bg;
        this.bar = bar;
        this.panel = panel;
        this.focus = focus;
        this.text = text;
        this.dim = dim;
        this.accent = accent;
    }

    public static ThemeColors navy() {
        return new ThemeColors("navy", "Navy Blue",
                0xFF0B1C33, 0xFF1A3A66, 0xFF132F52, 0xFF1E4A7A,
                0xFFFFFFFF, 0xFF9BB0C9, 0xFF4DB0FF);
    }

    public static ThemeColors midnight() {
        return new ThemeColors("midnight", "Midnight",
                0xFF000000, 0xFF1A1A1A, 0xFF141414, 0xFF2A2A2A,
                0xFFF5F5F5, 0xFFAAAAAA, 0xFF7EC8FF);
    }

    public static ThemeColors forest() {
        return new ThemeColors("forest", "Forest",
                0xFF071A10, 0xFF1A4A2E, 0xFF0F2E1C, 0xFF226B40,
                0xFFF0FFF4, 0xFF9BC4A8, 0xFF3DDB7A);
    }

    public static ThemeColors steel() {
        return new ThemeColors("steel", "Steel",
                0xFF2A3038, 0xFF3E4854, 0xFF343C46, 0xFF505A68,
                0xFFF5F7FA, 0xFFB0B8C4, 0xFFD0D8E4);
    }

    /** @deprecated use {@link #navy()} */
    public static ThemeColors chinook() {
        return navy();
    }

    public static ThemeColors[] all() {
        return new ThemeColors[] { navy(), midnight(), forest(), steel() };
    }

    public static ThemeColors byId(String id) {
        if (id == null) return navy();
        for (ThemeColors t : all()) {
            if (t.id.equals(id)) return t;
        }
        return navy();
    }
}
