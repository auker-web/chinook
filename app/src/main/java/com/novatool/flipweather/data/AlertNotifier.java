package com.novatool.flipweather.data;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;

import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.WeatherAlert;
import com.novatool.flipweather.ui.AlertsActivity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AlertNotifier {
    public static final String CHANNEL_ID = "chinook_severe";
    private static final int ALARM_REQ = 7101;
    private static final long INTERVAL_MS = 20 * 60 * 1000L;

    private AlertNotifier() {}

    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Severe weather", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Severe weather and unhealthy air quality alerts");
        nm.createNotificationChannel(ch);
    }

    public static void schedule(Context ctx) {
        ensureChannel(ctx);
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, AlertAlarmReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, ALARM_REQ, i,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        am.cancel(pi);
        if (!Prefs.alertsEnabled()) return;
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 15_000L, INTERVAL_MS, pi);
    }

    public static void cancel(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, AlertAlarmReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, ALARM_REQ, i,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        am.cancel(pi);
    }

    public static void checkNow(Context ctx) {
        if (!Prefs.alertsEnabled()) return;
        Place place = Prefs.getPlace();
        if (place == null) return;
        try {
            notifyNew(ctx, AlertFetcher.fetch(place));
        } catch (Exception ignored) {}
    }

    public static void notifyNew(Context ctx, List<WeatherAlert> alerts) {
        if (!Prefs.alertsEnabled()) return;
        List<WeatherAlert> enabled = AlertFetcher.enabledOnly(alerts);
        if (enabled == null || enabled.isEmpty()) return;
        ensureChannel(ctx);
        Set<String> prev = new HashSet<>();
        String raw = Prefs.lastAlertIds();
        if (raw != null) {
            for (String s : raw.split("\\|")) if (s.length() > 0) prev.add(s);
        }
        StringBuilder ids = new StringBuilder();
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        int n = 0;
        for (WeatherAlert a : enabled) {
            if (ids.length() > 0) ids.append('|');
            ids.append(a.id);
            if (prev.contains(a.id)) continue;
            Intent open = new Intent(ctx, AlertsActivity.class);
            open.putExtra("alert_id", a.id);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(ctx, 8000 + n, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(ctx, CHANNEL_ID)
                    : new Notification.Builder(ctx);
            b.setContentTitle(a.event)
                    .setContentText(a.headline)
                    .setStyle(new Notification.BigTextStyle().bigText(a.headline + "\n\n" + a.description))
                    .setSmallIcon(android.R.drawable.ic_dialog_alert)
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .setPriority(Notification.PRIORITY_HIGH);
            nm.notify(9000 + n, b.build());
            n++;
        }
        Prefs.setLastAlertIds(ids.toString());
    }
}
