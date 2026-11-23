package com.novatool.flipweather.data;

import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.WeatherAlert;

import java.util.ArrayList;
import java.util.List;

public final class WeatherRepository {
    private static ForecastBundle cache;
    private static String cacheKey;
    private static long cacheAt;

    private WeatherRepository() {}

    public static ForecastBundle get(Place place, boolean force) throws Exception {
        String key = place.lat + "," + place.lon + "|" + Prefs.providerId();
        if (!force && cache != null && key.equals(cacheKey) && System.currentTimeMillis() - cacheAt < 10 * 60 * 1000L) {
            return cache;
        }
        WeatherProvider provider = WeatherProviders.byId(Prefs.providerId());
        ForecastBundle bundle = provider.fetch(place);
        List<WeatherAlert> alerts = new ArrayList<>();
        try { alerts = AlertFetcher.fetch(place); } catch (Exception ignored) {}
        bundle = new ForecastBundle(bundle.current, bundle.days, bundle.hours, alerts, bundle.providerName);
        cache = bundle;
        cacheKey = key;
        cacheAt = System.currentTimeMillis();
        return bundle;
    }
}
