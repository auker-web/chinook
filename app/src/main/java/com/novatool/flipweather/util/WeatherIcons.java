package com.novatool.flipweather.util;

public final class WeatherIcons {
    private WeatherIcons() {}

    public static String glyph(int code) {
        if (code == 0 || code == 1) return "☀";
        if (code == 2) return "⛅";
        if (code == 3) return "☁";
        if (code == 45 || code == 48) return "fog";
        if (code >= 71 && code <= 86) return "❄";
        if (code >= 95) return "⛈";
        if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return "☂";
        return "☁";
    }
}
