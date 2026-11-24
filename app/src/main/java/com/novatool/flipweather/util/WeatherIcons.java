package com.novatool.flipweather.util;

import java.util.Locale;

/**
 * Weather glyphs for Flip / E4830.
 * Uses basic BMP weather symbols (no emoji variation selectors) so each
 * condition looks different on limited handset fonts.
 */
public final class WeatherIcons {
    private WeatherIcons() {}

    public static String glyph(int code) {
        // Clear / clouds — distinct BMP symbols (U+2600.., not ☀️ FE0F forms)
        if (code == 0) return "\u2600";          // ☀ clear
        if (code == 1) return "\u2600";          // ☀ mainly clear
        if (code == 2) return "\u26C5";          // ⛅ partly cloudy
        if (code == 3) return "\u2601";          // ☁ overcast
        // Fog
        if (code == 45 || code == 48) return "\u2592"; // ▒ fog-ish
        // Drizzle / rain / showers
        if (code >= 51 && code <= 57) return "\u2602"; // ☂ drizzle
        if (code >= 61 && code <= 67) return "\u2614"; // ☔ rain
        if (code >= 80 && code <= 82) return "\u2614"; // ☔ showers
        // Snow
        if (code >= 71 && code <= 77) return "\u2744"; // ❄ snow
        if (code >= 85 && code <= 86) return "\u2744";
        // Thunder
        if (code >= 95) return "\u26A1";         // ⚡ thunder
        return "\u2601";
    }

    /** Map NWS / free-text short forecasts → WMO-like codes. */
    public static int fromText(String forecast) {
        String s = forecast == null ? "" : forecast.toLowerCase(Locale.US);
        if (s.contains("thunder") || s.contains("t-storm") || s.contains("tstorm")
                || s.contains("storm")) return 95;
        if (s.contains("blizzard") || s.contains("flurr") || s.contains("snow")) return 71;
        if (s.contains("sleet") || s.contains("ice pellet")) return 77;
        if (s.contains("freezing rain") || s.contains("freezing drizzle")) return 66;
        if (s.contains("drizzle")) return 51;
        if (s.contains("shower")) return 80;
        if (s.contains("rain") || s.contains("precip")) return 61;
        if (s.contains("fog") || s.contains("mist") || s.contains("haze")
                || s.contains("smoke")) return 45;
        if (s.contains("partly cloudy") || s.contains("partly sunny")
                || s.contains("mostly cloudy") || s.contains("few clouds")
                || s.contains("decreasing clouds") || s.contains("increasing clouds")) return 2;
        if (s.contains("mostly clear") || s.contains("mostly sunny")
                || s.contains("fair")) return 1;
        if (s.contains("clear") || s.contains("sunny") || s.contains("hot")) return 0;
        if (s.contains("overcast") || s.contains("cloudy") || s.contains("cloud")) return 3;
        if (s.contains("wind")) return 1;
        return 3;
    }

    /** MET Norway symbol_code → WMO-like code. */
    public static int fromMetNoSymbol(String symbol) {
        String s = symbol == null ? "" : symbol.toLowerCase(Locale.US);
        if (s.contains("thunder")) return 95;
        if (s.contains("snow") || s.contains("sleet")) return 71;
        if (s.contains("rainshowers") || s.contains("lightrainshowers")) return 80;
        if (s.contains("rain") || s.contains("drizzle")) return 61;
        if (s.contains("fog")) return 45;
        if (s.equals("clearsky") || s.startsWith("clearsky")) return 0;
        if (s.startsWith("fair")) return 1;
        if (s.startsWith("partlycloudy")) return 2;
        if (s.startsWith("cloudy")) return 3;
        return fromText(s);
    }

    public static float largeSize() { return 30f; }

    /** Mood for hunt/fish: Excellent / Good / Fair / Bad (BMP-friendly faces). */
    public static String mood(int score) {
        if (score >= 3) return "\u263A"; // ☺
        if (score == 2) return "\u263A";
        if (score == 1) return "\u2013";  // –
        return "\u2639";                 // ☹
    }

    /** Prefer emoji faces when we want stronger expression; Flip may fall back. */
    public static String moodEmoji(int score) {
        if (score >= 3) return "😄";
        if (score == 2) return "🙂";
        if (score == 1) return "😐";
        return "😞";
    }
}
