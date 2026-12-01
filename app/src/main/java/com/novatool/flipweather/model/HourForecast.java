package com.novatool.flipweather.model;

public final class HourForecast {
    public final String label, summary;
    public final double tempF, windMph;
    public final int weatherCode, precipChance;
    /** Local calendar date of this hour at the place ("yyyy-MM-dd"), or "" if unknown. */
    public final String date;
    /** Local hour of day 0-23 at the place, or -1 if unknown (old saved forecasts). */
    public final int hour;

    public HourForecast(String label, double tempF, String summary, int weatherCode,
                        int precipChance, double windMph) {
        this(label, tempF, summary, weatherCode, precipChance, windMph, "", -1);
    }

    public HourForecast(String label, double tempF, String summary, int weatherCode,
                        int precipChance, double windMph, String date, int hour) {
        this.label = label; this.tempF = tempF; this.summary = summary;
        this.weatherCode = weatherCode; this.precipChance = precipChance; this.windMph = windMph;
        this.date = date == null ? "" : date;
        this.hour = hour;
    }
}
