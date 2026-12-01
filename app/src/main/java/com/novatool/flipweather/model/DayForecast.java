package com.novatool.flipweather.model;

public final class DayForecast {
    public final String label, summary, bestHunt, bestFish, moon, sunrise, sunset;
    /** Local calendar date of this day at the place ("yyyy-MM-dd"), or "" if unknown. */
    public final String date;
    public final double highF, lowF, precipIn, windMph;
    public final int weatherCode, precipChance, huntScore, fishScore;

    public DayForecast(String label, double highF, double lowF, String summary, int weatherCode,
                       int precipChance, double precipIn, double windMph,
                       String bestHunt, String bestFish, int huntScore, int fishScore, String moon,
                       String sunrise, String sunset) {
        this(label, highF, lowF, summary, weatherCode, precipChance, precipIn, windMph, bestHunt,
                bestFish, huntScore, fishScore, moon, sunrise, sunset, "");
    }

    public DayForecast(String label, double highF, double lowF, String summary, int weatherCode,
                       int precipChance, double precipIn, double windMph,
                       String bestHunt, String bestFish, int huntScore, int fishScore, String moon,
                       String sunrise, String sunset, String date) {
        this.date = date == null ? "" : date;
        this.label = label; this.highF = highF; this.lowF = lowF; this.summary = summary;
        this.weatherCode = weatherCode; this.precipChance = precipChance; this.precipIn = precipIn;
        this.windMph = windMph; this.bestHunt = bestHunt; this.bestFish = bestFish;
        this.huntScore = huntScore; this.fishScore = fishScore; this.moon = moon;
        this.sunrise = sunrise == null ? "" : sunrise;
        this.sunset = sunset == null ? "" : sunset;
    }
}
