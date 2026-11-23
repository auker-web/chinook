package com.novatool.flipweather.model;

public final class HourForecast {
    public final String label, summary;
    public final double tempF, windMph;
    public final int weatherCode, precipChance;

    public HourForecast(String label, double tempF, String summary, int weatherCode,
                        int precipChance, double windMph) {
        this.label = label; this.tempF = tempF; this.summary = summary;
        this.weatherCode = weatherCode; this.precipChance = precipChance; this.windMph = windMph;
    }
}
