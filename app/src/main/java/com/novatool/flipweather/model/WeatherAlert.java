package com.novatool.flipweather.model;

public final class WeatherAlert {
    public final String id, event, severity, headline, description, instruction, source;
    /** Epoch millis when this alert expires; 0 if unknown. */
    public final long expiresAtMillis;

    public WeatherAlert(String id, String event, String severity, String headline,
                        String description, String instruction, String source) {
        this(id, event, severity, headline, description, instruction, source, 0L);
    }

    public WeatherAlert(String id, String event, String severity, String headline,
                        String description, String instruction, String source,
                        long expiresAtMillis) {
        this.id = id == null ? "" : id;
        this.event = event == null ? "" : event;
        this.severity = severity == null ? "" : severity;
        this.headline = headline == null ? "" : headline;
        this.description = description == null ? "" : description;
        this.instruction = instruction == null ? "" : instruction;
        this.source = source == null ? "" : source;
        this.expiresAtMillis = expiresAtMillis;
    }
}
