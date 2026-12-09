package com.novatool.flipweather.data;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class AlertAlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Prefs.init(context);
        final PendingResult result = goAsync();
        final Context app = context.getApplicationContext();
        HttpIO.run(() -> {
            try {
                try {
                    // A 5-minute temperature makes the shared alarm tick every 5 min; alerts
                    // are still checked only about every 20 min.
                    long last = Prefs.lastAlertAlarmCheckAt();
                    long since = last <= 0 ? Long.MAX_VALUE : System.currentTimeMillis() - last;
                    if (RefreshPlan.alertsDue(Prefs.alertsEnabled(), since, AlertNotifier.currentIntervalMs())) {
                        Prefs.setLastAlertAlarmCheckAt(System.currentTimeMillis());
                        AlertNotifier.checkNow(app);
                    }
                } catch (Exception ignored) {}
                // Same alarm also refreshes the status bar temperature when it is on.
                StatusTemp.onAlarmTick(app, AlertNotifier.currentIntervalMs());
            } catch (Exception ignored) {
            } finally {
                result.finish();
            }
        });
    }

    /** Tiny helper so we don't pull util.Http into receiver class loading oddly. */
    private static final class HttpIO {
        static void run(Runnable r) {
            com.novatool.flipweather.util.Http.IO.execute(r);
        }
    }
}
