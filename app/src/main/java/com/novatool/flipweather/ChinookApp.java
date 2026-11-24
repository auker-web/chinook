package com.novatool.flipweather;

import android.app.Application;

import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.Prefs;

public final class ChinookApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Prefs.init(this);
        AlertNotifier.ensureChannel(this);
        AlertNotifier.schedule(this);
    }
}
