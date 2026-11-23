package com.novatool.flipweather.data;

public final class WeatherProviders {
    private WeatherProviders() {}

    public static WeatherProvider[] all() {
        return new WeatherProvider[] {
                new OpenMeteoProvider(),
                new NwsProvider(),
                new MetNoProvider()
        };
    }

    public static WeatherProvider byId(String id) {
        for (WeatherProvider p : all()) {
            if (p.id().equals(id)) return p;
        }
        return new OpenMeteoProvider();
    }
}
