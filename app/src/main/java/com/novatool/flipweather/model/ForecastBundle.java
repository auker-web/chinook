package com.novatool.flipweather.model;

import java.util.ArrayList;
import java.util.List;

public final class ForecastBundle {
    public final CurrentWeather current;
    public final List<DayForecast> days;
    public final List<HourForecast> hours;
    public final List<WeatherAlert> alerts;
    public final String providerName;
    /** IANA zone id of the PLACE (e.g. "America/Los_Angeles"), or "" when the source gave none. */
    public final String zoneId;

    public ForecastBundle(CurrentWeather current, List<DayForecast> days, List<HourForecast> hours,
                          List<WeatherAlert> alerts, String providerName) {
        this(current, days, hours, alerts, providerName, "");
    }

    public ForecastBundle(CurrentWeather current, List<DayForecast> days, List<HourForecast> hours,
                          List<WeatherAlert> alerts, String providerName, String zoneId) {
        this.zoneId = zoneId == null ? "" : zoneId;
        this.current = current;
        this.days = days != null ? days : new ArrayList<DayForecast>();
        this.hours = hours != null ? hours : new ArrayList<HourForecast>();
        this.alerts = alerts != null ? alerts : new ArrayList<WeatherAlert>();
        this.providerName = providerName == null ? "" : providerName;
    }
}
