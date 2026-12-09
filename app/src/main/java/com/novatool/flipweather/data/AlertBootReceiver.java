package com.novatool.flipweather.data;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class AlertBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // BOOT_COMPLETED or MY_PACKAGE_REPLACED (app updated): alarms and notifications are gone.
        Prefs.init(context);
        Context app = context.getApplicationContext();
        StatusTemp.init(app);
        AlertNotifier.schedule(app);
        StatusTemp.repostFromCache(app);
    }
}
