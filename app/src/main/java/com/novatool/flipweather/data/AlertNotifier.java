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
import android.os.SystemClock;

import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.WeatherAlert;
import com.novatool.flipweather.ui.AlertsActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AlertNotifier {
    public static final String CHANNEL_ID = "chinook_severe";
    private static final int ALARM_REQ = 7101;
    private static final long WAKELOCK_MS = 60_000L;

    private AlertNotifier() {}

    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Severe weather", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Severe weather and unhealthy air quality alerts");
        nm.createNotificationChannel(ch);
    }

    /**
     * (Re)arms the one shared inexact repeating alarm that serves severe weather alerts and/or
     * the status bar temperature, at the interval {@link RefreshPlan} picks; cancels it when
     * neither is on.
     */
    public static void schedule(Context ctx) {
        ensureChannel(ctx);
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(ctx, AlertAlarmReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, ALARM_REQ, i,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        am.cancel(pi);
        long interval = currentIntervalMs();
        if (interval <= 0) return;
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 15_000L, interval, pi);
    }

    /** Shared alarm interval for the current settings, or 0 when nothing needs it. */
    public static long currentIntervalMs() {
        return RefreshPlan.alarmIntervalMs(Prefs.alertsEnabled(), Prefs.statusTempEnabled(),
                Prefs.statusTempIntervalMin());
    }

    /**
     * Alerts were turned off. The shared alarm is re-evaluated rather than simply cancelled,
     * so it keeps running when the status bar temperature still needs it.
     */
    public static void cancel(Context ctx) {
        schedule(ctx);
    }

    public static void checkNow(Context ctx) {
        PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = null;
        if (pm != null) {
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "chinook:alerts");
            wl.setReferenceCounted(false);
            wl.acquire(WAKELOCK_MS);
        }
        try {
            checkNowLocked(ctx);
        } finally {
            if (wl != null && wl.isHeld()) {
                try { wl.release(); } catch (Exception ignored) {}
            }
        }
    }

    private static void checkNowLocked(Context ctx) {
        long now = System.currentTimeMillis();
        List<PostedAlertLog.Entry> log = loadLog(now);
        log = pruneAndCancel(ctx, log, now, null);
        persist(log);
        if (!Prefs.alertsEnabled()) return;
        Place place = Prefs.getPlace();
        if (place == null) return;
        try {
            notifyNew(ctx, AlertFetcher.fetch(place), true);
        } catch (Exception ignored) {
            // Fetch failed: keep remaining log (already age-pruned); do not treat IDs as expired.
        }
    }

    /**
     * @param fetchSucceeded when true, IDs no longer in {@code alerts} are treated as expired
     *                       (the alert has ended) and their notifications are cancelled.
     */
    public static void notifyNew(Context ctx, List<WeatherAlert> alerts, boolean fetchSucceeded) {
        if (!Prefs.alertsEnabled()) return;
        long now = System.currentTimeMillis();
        List<PostedAlertLog.Entry> log = loadLog(now);
        log = pruneAndCancel(ctx, log, now, fetchSucceeded ? currentIds(alerts) : null);

        List<WeatherAlert> enabled = AlertFetcher.enabledOnly(alerts);
        if (enabled == null) enabled = new ArrayList<>();

        ensureChannel(ctx);
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            persist(log);
            return;
        }

        List<PostedAlertLog.Entry> next = new ArrayList<>(log);
        for (WeatherAlert a : enabled) {
            if (a == null || a.id.length() == 0) continue;
            PostedAlertLog.Entry existing = PostedAlertLog.find(next, a.id);
            if (existing != null) continue; // already posted and not yet due for removal
            long expireAt = a.expiresAtMillis > 0 ? a.expiresAtMillis : 0L;
            int notifyId = PostedAlertLog.notificationIdFor(a.id);
            PostedAlertLog.Entry entry = new PostedAlertLog.Entry(a.id, now, expireAt, notifyId);
            long deadline = PostedAlertLog.deadline(entry);
            long timeout = deadline - now;
            if (timeout <= 0) continue; // already past expiry
            Intent open = new Intent(ctx, AlertsActivity.class);
            open.putExtra("alert_id", a.id);
            open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(ctx, notifyId, open,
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
            if (Build.VERSION.SDK_INT >= 26) {
                b.setTimeoutAfter(timeout);
            }
            nm.notify(notifyId, b.build());
            next.add(entry);
        }
        persist(next);
    }

    /** Backward-compatible entry used by older call sites; assumes a successful fetch. */
    public static void notifyNew(Context ctx, List<WeatherAlert> alerts) {
        notifyNew(ctx, alerts, true);
    }

    private static Set<String> currentIds(List<WeatherAlert> alerts) {
        Set<String> ids = new HashSet<>();
        List<WeatherAlert> enabled = AlertFetcher.enabledOnly(alerts);
        if (enabled == null) return ids;
        for (WeatherAlert a : enabled) {
            if (a != null && a.id.length() > 0) ids.add(a.id);
        }
        return ids;
    }

    private static List<PostedAlertLog.Entry> loadLog(long now) {
        String v2 = Prefs.postedAlertsRaw();
        if (v2 != null && v2.length() > 0) return PostedAlertLog.parse(v2);
        String legacy = Prefs.lastAlertIds();
        if (legacy != null && legacy.length() > 0) return PostedAlertLog.parseLegacy(legacy, now);
        return new ArrayList<>();
    }

    /**
     * Drop entries past their deadline, and (when {@code stillActive} is non-null) entries
     * no longer in the latest successful fetch. Cancel the matching notifications.
     */
    private static List<PostedAlertLog.Entry> pruneAndCancel(Context ctx, List<PostedAlertLog.Entry> log,
                                                            long now, Set<String> stillActive) {
        List<PostedAlertLog.Entry> aged = PostedAlertLog.prune(log, now);
        List<PostedAlertLog.Entry> kept = aged;
        if (stillActive != null) {
            kept = new ArrayList<>();
            for (PostedAlertLog.Entry e : aged) {
                if (stillActive.contains(e.id)) kept.add(e);
            }
        }
        List<PostedAlertLog.Entry> gone = PostedAlertLog.removed(log, kept);
        if (!gone.isEmpty()) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                for (PostedAlertLog.Entry e : gone) {
                    try { nm.cancel(e.notifyId); } catch (Exception ignored) {}
                }
            }
        }
        return kept;
    }

    private static void persist(List<PostedAlertLog.Entry> log) {
        Prefs.setPostedAlertsRaw(PostedAlertLog.serialize(log));
    }
}
