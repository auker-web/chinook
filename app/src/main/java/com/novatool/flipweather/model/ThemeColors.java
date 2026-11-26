package com.novatool.flipweather.model;

/** Flip-friendly dark themes — high contrast on small screens. */
public final class ThemeColors {
    public final String id;
    public final String label;
    public final int bg, bar, text, dim, accent;

    public ThemeColors(String id, String label, int bg, int bar, int text, int dim, int accent) {
        this.id = id;
        this.label = label;
        this.bg = bg;
        this.bar = bar;
        this.text = text;
        this.dim = dim;
        this.accent = accent;
    }

    public static ThemeColors navy() {
        return new ThemeColors("navy", "Navy Blue",
                0xFF0B1C33, 0xFF132A4A, 0xFFFFFFFF, 0xFF9BB0C9, 0xFF5BA3E0);
    }

    public static ThemeColors midnight() {
        return new ThemeColors("midnight", "Midnight",
                0xFF0A0A0C, 0xFF1A1A22, 0xFFF2F2F5, 0xFFA0A0B0, 0xFF7EB6FF);
    }

    public static ThemeColors forest() {
        return new ThemeColors("forest", "Forest",
                0xFF0C1A14, 0xFF143026, 0xFFF0F7F2, 0xFF9BB5A8, 0xFF6BCB8A);
    }

    public static ThemeColors steel() {
        return new ThemeColors("steel", "Steel",
                0xFF12151A, 0xFF1E242C, 0xFFF5F7FA, 0xFFA8B0BC, 0xFF8FA4B8);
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
