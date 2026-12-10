package com.novatool.flipweather.data;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class AlertBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // BOOT_COMPLETED or MY_PACKAGE_REPLACED (app updated): alarms and notifications are gone.
        // TIME_SET / TIMEZONE_CHANGED: only the Daily forecast time of day depends on the clock.
        Prefs.init(context);
        Context app = context.getApplicationContext();
        String action = intent == null ? null : intent.getAction();
        if (Intent.ACTION_TIME_CHANGED.equals(action) || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            DailyForecast.schedule(app);
            return;
        }
        StatusTemp.init(app);
        AlertNotifier.schedule(app);
        StatusTemp.repostFromCache(app);
        // Boot, app update, clock or time-zone change: the Daily forecast alarm needs re-arming.
        DailyForecast.schedule(app);
    }
}
