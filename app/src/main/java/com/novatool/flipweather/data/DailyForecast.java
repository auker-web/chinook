package com.novatool.flipweather.data;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PowerManager;

import com.novatool.flipweather.model.DayForecast;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.WeatherAlert;
import com.novatool.flipweather.ui.DailySummaryActivity;
import com.novatool.flipweather.util.ForecastDetail;
import com.novatool.flipweather.R;
import com.novatool.flipweather.util.DailyForecastText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Opt-in "Daily forecast": one notification a day at the chosen time. Its own inexact one-shot
 * alarm ({@code setAndAllowWhileIdle}, no exact-alarm permission), re-armed after every delivery,
 * after boot, app update, and a clock or time-zone change. Uses the saved place and the chosen
 * forecast source; never asks for a location fix.
 */
public final class DailyForecast {
    public static final String CHANNEL_ID = "chinook_daily_forecast";
    private static final int NOTIFY_ID = 7301;
    private static final int OPEN_REQ = 7302;
    private static final int ALARM_REQ = 7303;
    private static final long WAKELOCK_MS = 90_000L;

    private DailyForecast() {}

    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Daily forecast",
                NotificationManager.IMPORTANCE_DEFAULT);
        ch.setDescription("Today's forecast, once a day at the time you choose");
        nm.createNotificationChannel(ch);
    }

    private static PendingIntent alarmIntent(Context ctx) {
        Intent i = new Intent(ctx, DailyForecastReceiver.class);
        return PendingIntent.getBroadcast(ctx, ALARM_REQ, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** (Re)arms the next delivery, or cancels the alarm when the setting is Off. */
    public static void schedule(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = alarmIntent(ctx);
        am.cancel(pi);
        if (!Prefs.dailyForecastEnabled()) return;
        long at = DailyForecastText.nextTriggerMs(System.currentTimeMillis(),
                Prefs.dailyForecastMinute(), TimeZone.getDefault());
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
    }

    /** Turned Off: no more alarms, and today's notification goes away. */
    public static void cancel(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(alarmIntent(ctx));
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            try { nm.cancel(NOTIFY_ID); } catch (Exception ignored) {}
        }
    }

    /** Alarm fired (background thread): fetch fresh, else use the saved forecast, post, re-arm. */
    static void deliver(Context ctx) {
        PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = null;
        if (pm != null) {
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "chinook:dailyforecast");
            wl.setReferenceCounted(false);
            wl.acquire(WAKELOCK_MS);
        }
        try {
            if (!Prefs.dailyForecastEnabled()) return;
            Place place = Prefs.getPlace();
            if (place == null) return;
            long start = System.currentTimeMillis();
            ForecastBundle b;
            boolean saved;
            try {
                b = WeatherRepository.get(place, true);
                // A successful fetch stamps the saved forecast; offline returns the older one.
                saved = Prefs.forecastCacheAt() < start;
            } catch (Exception e) {
                b = WeatherRepository.peekCached(place);
                saved = true;
            }
            if (b != null) post(ctx, place, b, saved);
        } catch (Exception ignored) {
        } finally {
            try { schedule(ctx); } catch (Exception ignored) {}
            if (wl != null && wl.isHeld()) {
                try { wl.release(); } catch (Exception ignored) {}
            }
        }
    }

    private static void post(Context ctx, Place place, ForecastBundle b, boolean saved) {
        if (b.days.isEmpty()) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        ensureChannel(ctx);
        DayForecast d = b.days.get(Math.max(0, DailyForecastText.pickToday(b.days, todayAt(b))));
        String collapsed = DailyForecastText.collapsed(d, Prefs.celsius(), saved);
        List<String> lines = new ArrayList<>();
        long now = System.currentTimeMillis();
        List<WeatherAlert> active = AlertFetcher.enabledOnly(b.alerts);
        if (active != null) {
            for (WeatherAlert a : active) {
                if (a == null || (a.expiresAtMillis > 0 && a.expiresAtMillis < now)) continue;
                String line = a.event.length() > 0 ? a.event : a.headline;
                if (line.length() > 0) lines.add(line);
            }
        }
        String big = DailyForecastText.expanded(collapsed, lines);

        // Keep the full day summary for the popup the notification opens.
        List<String> summaryAlerts = lines;
        ctx.getSharedPreferences(SUMMARY_PREFS, Context.MODE_PRIVATE).edit()
                .putString(SUMMARY_TITLE, place.label)
                .putString(SUMMARY_BODY, summaryBody(place, b, d, saved, summaryAlerts))
                .apply();

        // Opens the standalone summary popup in its own task, over whatever is on screen,
        // without opening the main app.
        Intent open = new Intent(ctx, DailySummaryActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        PendingIntent pi = PendingIntent.getActivity(ctx, OPEN_REQ, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL_ID)
                : new Notification.Builder(ctx);
        nb.setSmallIcon(R.drawable.ic_stat_chinook)
                .setContentTitle(place.label)
                .setContentText(collapsed)
                .setStyle(new Notification.BigTextStyle().bigText(big))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setLocalOnly(true)
                .setCategory(Notification.CATEGORY_RECOMMENDATION)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        nm.notify(NOTIFY_ID, nb.build());
    }

    private static final String SUMMARY_PREFS = "chinook_daily_summary";
    private static final String SUMMARY_TITLE = "title";
    private static final String SUMMARY_BODY = "body";

    /** Place label saved with the last Daily forecast notification ("" if none). */
    public static String summaryTitle(Context ctx) {
        return ctx.getSharedPreferences(SUMMARY_PREFS, Context.MODE_PRIVATE).getString(SUMMARY_TITLE, "");
    }

    /** Day summary saved with the last Daily forecast notification ("" if none). */
    public static String summaryBody(Context ctx) {
        return ctx.getSharedPreferences(SUMMARY_PREFS, Context.MODE_PRIVATE).getString(SUMMARY_BODY, "");
    }

    /** The day's forecast in plain language (high/low included), plus any active alerts. */
    private static String summaryBody(Place place, ForecastBundle b, DayForecast d, boolean saved,
                                      List<String> alerts) {
        String text;
        try {
            text = ForecastDetail.forDay(d, null, 0, null, b.hours);
        } catch (Exception e) {
            text = DailyForecastText.collapsed(d, Prefs.celsius(), false);
        }
        StringBuilder sb = new StringBuilder();
        if (saved) sb.append("Saved forecast (could not update)\n\n");
        sb.append(text.trim());
        if (alerts != null && !alerts.isEmpty()) {
            sb.append("\n\nActive alerts:");
            for (String a : alerts) sb.append("\n• ").append(a);
        }
        return sb.toString();
    }

    /** Today's date at the place ("yyyy-MM-dd"), or null when the source gave no zone. */
    private static String todayAt(ForecastBundle b) {
        if (b.zoneId.length() == 0) return null;
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            f.setTimeZone(TimeZone.getTimeZone(b.zoneId));
            return f.format(new java.util.Date());
        } catch (Exception e) {
            return null;
        }
    }
}
