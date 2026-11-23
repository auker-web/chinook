package com.novatool.flipweather.util;

public final class Format {
    private Format() {}

    public static String temp(double f, boolean celsius) {
        if (celsius) return String.valueOf(Math.round((f - 32) * 5 / 9.0));
        return String.valueOf(Math.round(f));
    }

    public static String windDir(double deg) {
        String[] dirs = {"N","NNE","NE","ENE","E","ESE","SE","SSE","S","SSW","SW","WSW","W","WNW","NW","NNW"};
        int i = (int) Math.round((((deg % 360) + 360) % 360) / 22.5) % 16;
        return dirs[i];
    }

    public static String summary(int code) {
        switch (code) {
            case 0: return "Clear";
            case 1: return "Mainly clear";
            case 2: return "Partly cloudy";
            case 3: return "Overcast";
            case 45: case 48: return "Fog";
            case 51: case 53: case 55: return "Drizzle";
            case 61: case 63: return "Rain";
            case 65: return "Heavy rain";
            case 71: case 73: return "Snow";
            case 75: case 77: return "Heavy snow";
            case 80: case 81: return "Showers";
            case 82: return "Heavy showers";
            case 95: return "Thunderstorm";
            case 96: case 99: return "T-storm hail";
            default: return "Weather";
        }
    }

    public static double num(Object o) {
        if (o == null) return 0;
        if (o instanceof Number) return ((Number) o).doubleValue();
        try { return Double.parseDouble(String.valueOf(o)); } catch (Exception e) { return 0; }
    }

    public static int numInt(Object o) {
        return (int) Math.round(num(o));
    }
}
