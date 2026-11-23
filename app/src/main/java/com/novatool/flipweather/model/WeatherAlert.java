package com.novatool.flipweather.model;

public final class WeatherAlert {
    public final String id, event, severity, headline, description, instruction, source;

    public WeatherAlert(String id, String event, String severity, String headline,
                        String description, String instruction, String source) {
        this.id = id; this.event = event; this.severity = severity; this.headline = headline;
        this.description = description; this.instruction = instruction; this.source = source;
    }
}
