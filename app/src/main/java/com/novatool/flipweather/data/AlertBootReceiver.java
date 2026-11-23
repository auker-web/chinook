package com.novatool.flipweather.data;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class AlertBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs.init(context);
        AlertNotifier.schedule(context.getApplicationContext());
    }
}
