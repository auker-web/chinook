package com.novatool.flipweather.model;

public final class WeatherAlert {
    public final String id, event, severity, headline, description, instruction, source;

    public WeatherAlert(String id, String event, String severity, String headline,
                        String description, String instruction, String source) {
        this.id = id == null ? "" : id;
        this.event = event == null ? "" : event;
        this.severity = severity == null ? "" : severity;
        this.headline = headline == null ? "" : headline;
        this.description = description == null ? "" : description;
        this.instruction = instruction == null ? "" : instruction;
        this.source = source == null ? "" : source;
    }
}
