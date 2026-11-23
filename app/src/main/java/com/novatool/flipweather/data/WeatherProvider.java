package com.novatool.flipweather.data;

import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.Place;

public interface WeatherProvider {
    String id();
    String displayName();
    String detail();
    ForecastBundle fetch(Place place) throws Exception;
}
