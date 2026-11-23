package com.novatool.flipweather.model;

public final class ThemeColors {
    public final int bg, bar, text, dim, accent;

    public ThemeColors(int bg, int bar, int text, int dim, int accent) {
        this.bg = bg; this.bar = bar; this.text = text; this.dim = dim; this.accent = accent;
    }

    public static ThemeColors chinook() {
        return new ThemeColors(0xFF2A1C14, 0xFF3D2A1F, 0xFFFFF8F0, 0xFFD4B8A0, 0xFFF2A65A);
    }
}
