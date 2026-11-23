package com.novatool.flipweather.model;

public final class Place {
    public final String zipOrId;
    public final String label;
    public final double lat;
    public final double lon;

    public Place(String zipOrId, String label, double lat, double lon) {
        this.zipOrId = zipOrId == null ? "" : zipOrId;
        this.label = label == null ? "" : label;
        this.lat = lat;
        this.lon = lon;
    }
}
