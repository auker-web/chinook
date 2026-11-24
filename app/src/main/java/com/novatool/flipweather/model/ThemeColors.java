package com.novatool.flipweather.model;

public final class ThemeColors {
    public final int bg, bar, text, dim, accent;

    public ThemeColors(int bg, int bar, int text, int dim, int accent) {
        this.bg = bg; this.bar = bar; this.text = text; this.dim = dim; this.accent = accent;
    }

    /** Default navy theme for Flip / E4830. */
    public static ThemeColors navy() {
        return new ThemeColors(0xFF0B1C33, 0xFF132A4A, 0xFFFFFFFF, 0xFF9BB0C9, 0xFF5BA3E0);
    }

    /** @deprecated use {@link #navy()} */
    public static ThemeColors chinook() {
        return navy();
    }
}
