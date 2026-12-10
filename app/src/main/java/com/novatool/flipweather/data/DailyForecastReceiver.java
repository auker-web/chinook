package com.novatool.flipweather.data;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.novatool.flipweather.util.Http;

/** The Daily forecast alarm: deliver on a background thread, then re-arm for tomorrow. */
public final class DailyForecastReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs.init(context);
        final PendingResult result = goAsync();
        final Context app = context.getApplicationContext();
        StatusTemp.init(app);
        Http.IO.execute(() -> {
            try {
                DailyForecast.deliver(app);
            } finally {
                result.finish();
            }
        });
    }
}
