package com.novatool.flipweather.data;

import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.WeatherAlert;
import com.novatool.flipweather.util.Geo;

import java.util.ArrayList;
import java.util.List;

public final class WeatherRepository {
    private static ForecastBundle cache;
    private static String cacheKey;
    private static long cacheAt;

    private WeatherRepository() {}

    public static ForecastBundle get(Place place, boolean force) throws Exception {
        String key = ForecastCache.keyFor(place, Prefs.providerId());
        if (!force && cache != null && key.equals(cacheKey) && System.currentTimeMillis() - cacheAt < 10 * 60 * 1000L) {
            return cache;
        }
        Exception last = null;
        ForecastBundle bundle = null;
        try {
            WeatherProvider provider = WeatherProviders.byId(Prefs.providerId());
            bundle = provider.fetch(place);
        } catch (Exception e) {
            last = e;
            // Only soft-fall back to Open-Meteo outside likely NWS coverage.
            // Inside the U.S., keep NWS as the source of truth (rural accuracy).
            if ("nws".equals(Prefs.providerId()) && !Geo.likelyNwsCoverage(place)) {
                try {
                    bundle = new OpenMeteoProvider().fetch(place);
                } catch (Exception e2) {
                    last = e2;
                }
            }
        }
        if (bundle == null) {
            ForecastBundle disk = ForecastCache.load(place);
            if (disk != null) return disk;
            throw last != null ? last : new Exception("No forecast available");
        }
        List<WeatherAlert> alerts = new ArrayList<>();
        try { alerts = AlertFetcher.fetch(place); } catch (Exception ignored) {}
        bundle = new ForecastBundle(bundle.current, bundle.days, bundle.hours, alerts, bundle.providerName, bundle.zoneId);
        cache = bundle;
        cacheKey = key;
        cacheAt = System.currentTimeMillis();
        ForecastCache.save(place, bundle); // clears previous, writes new
        StatusTemp.onFreshForecast(place, bundle); // no-op unless Status bar temperature is On
        return bundle;
    }

    /** Instant disk snapshot for offline paint (may be null). */
    public static ForecastBundle peekCached(Place place) {
        String key = ForecastCache.keyFor(place, Prefs.providerId());
        if (cache != null && key.equals(cacheKey)) return cache;
        return ForecastCache.load(place);
    }
}
