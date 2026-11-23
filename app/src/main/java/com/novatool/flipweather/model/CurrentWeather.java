package com.novatool.flipweather.model;

public final class CurrentWeather {
    public final double tempF, feelsF, windMph, gustMph, highF, lowF;
    public final int humidity, weatherCode;
    public final String windDir, summary, sunrise, sunset;

    public CurrentWeather(double tempF, double feelsF, int humidity, double windMph, double gustMph,
                          String windDir, String summary, int weatherCode,
                          double highF, double lowF, String sunrise, String sunset) {
        this.tempF = tempF; this.feelsF = feelsF; this.humidity = humidity;
        this.windMph = windMph; this.gustMph = gustMph; this.windDir = windDir;
        this.summary = summary; this.weatherCode = weatherCode;
        this.highF = highF; this.lowF = lowF; this.sunrise = sunrise; this.sunset = sunset;
    }
}
