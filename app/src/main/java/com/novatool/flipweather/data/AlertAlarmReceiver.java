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
                    AlertNotifier.checkNow(app);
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
