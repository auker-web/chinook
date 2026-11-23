package com.novatool.flipweather.model;

public final class DayForecast {
    public final String label, summary, bestHunt, bestFish, moon;
    public final double highF, lowF, precipIn, windMph;
    public final int weatherCode, precipChance, huntScore, fishScore;

    public DayForecast(String label, double highF, double lowF, String summary, int weatherCode,
                       int precipChance, double precipIn, double windMph,
                       String bestHunt, String bestFish, int huntScore, int fishScore, String moon) {
        this.label = label; this.highF = highF; this.lowF = lowF; this.summary = summary;
        this.weatherCode = weatherCode; this.precipChance = precipChance; this.precipIn = precipIn;
        this.windMph = windMph; this.bestHunt = bestHunt; this.bestFish = bestFish;
        this.huntScore = huntScore; this.fishScore = fishScore; this.moon = moon;
    }
}
