package com.novatool.flipweather;

import android.app.Application;

import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.StatusTemp;

public final class ChinookApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Prefs.init(this);
        AlertNotifier.ensureChannel(this);
        StatusTemp.init(this);
        AlertNotifier.schedule(this);
        com.novatool.flipweather.data.DailyForecast.schedule(this);
        // Force-stop clears our notification; put the status bar temperature back on start.
        StatusTemp.repostFromCache(this);
    }
}
