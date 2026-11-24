package com.novatool.flipweather.util;

/** WMO weather-interpretation codes → emoji (Open-Meteo / similar). */
public final class WeatherIcons {
    private WeatherIcons() {}

    public static String glyph(int code) {
        // Clear / cloudy
        if (code == 0) return "☀️";
        if (code == 1) return "🌤️";      // mainly clear
        if (code == 2) return "⛅";       // partly cloudy
        if (code == 3) return "☁️";
        // Fog
        if (code == 45 || code == 48) return "🌫️";
        // Drizzle
        if (code >= 51 && code <= 55) return "🌦️";
        if (code == 56 || code == 57) return "🌧️"; // freezing drizzle
        // Rain
        if (code == 61 || code == 63) return "🌧️";
        if (code == 65) return "🌧️";
        if (code == 66 || code == 67) return "🌨️"; // freezing rain
        // Snow
        if (code >= 71 && code <= 77) return "❄️";
        if (code >= 85 && code <= 86) return "🌨️";
        // Showers
        if (code == 80) return "🌦️";
        if (code == 81 || code == 82) return "🌧️";
        // Thunder
        if (code == 95) return "⛈️";
        if (code == 96 || code == 99) return "⛈️";
        return "☁️";
    }

    /** Larger display size hint for list rows (sp). */
    public static float largeSize() { return 28f; }

    /** Mood face for hunt/fish chance: Excellent / Good / Fair / Bad. */
    public static String mood(int score) {
        if (score >= 3) return "😄";
        if (score == 2) return "🙂";
        if (score == 1) return "😐";
        return "😞";
    }
}
