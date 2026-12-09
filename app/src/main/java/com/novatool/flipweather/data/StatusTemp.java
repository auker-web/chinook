package com.novatool.flipweather.data;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.PowerManager;
import android.text.format.DateUtils;

import com.novatool.flipweather.model.CurrentWeather;
import com.novatool.flipweather.model.ForecastBundle;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.ui.IntroActivity;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.StatusTempText;

/**
 * Opt-in "Status bar temperature": an ongoing, silent notification whose small icon is the
 * current temperature drawn as white digits. No foreground service; refreshed by the shared
 * inexact alarm (see {@link AlertNotifier#schedule}) and whenever the app loads a forecast.
 * Background refresh only uses the saved place and never asks for a GPS fix.
 */
public final class StatusTemp {
    public static final String CHANNEL_ID = "chinook_status_temp";
    static final int NOTIFY_ID = 7201;
    private static final int OPEN_REQ = 7202;
    private static final long WAKELOCK_MS = 60_000L;
    /** Icon bitmap edge in px. The system scales it down to the status bar icon size. */
    private static final int ICON_PX = 96;

    private static volatile Context app;

    private StatusTemp() {}

    /** Called once from Application.onCreate so data code (WeatherRepository) can post. */
    public static void init(Context ctx) {
        app = ctx.getApplicationContext();
    }

    public static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "Status bar temperature",
                NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Current temperature as a number in the status bar");
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.enableLights(false);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    /** Menu turned it On/Off or changed the interval: re-arm the alarm and show / hide now. */
    public static void settingChanged(Context ctx) {
        final Context a = ctx.getApplicationContext();
        AlertNotifier.schedule(a);
        if (!Prefs.statusTempEnabled()) {
            cancel(a);
            return;
        }
        // Paint from the saved forecast right away, then fetch if it is old.
        repostFromCache(a);
        Http.IO.execute(() -> refresh(a, false));
    }

    /** Cheap: redraw from the saved forecast (units change, app start, boot). No network. */
    public static void repostFromCache(Context ctx) {
        if (!Prefs.statusTempEnabled()) return;
        try {
            Place place = Prefs.getPlace();
            ForecastBundle b = place == null ? null : WeatherRepository.peekCached(place);
            post(ctx, place, b, b == null ? 0L : Prefs.forecastCacheAt());
        } catch (Exception ignored) {}
    }

    /** WeatherRepository loaded a fresh forecast for the saved place. */
    static void onFreshForecast(Place place, ForecastBundle bundle) {
        Context c = app;
        if (c == null || !Prefs.statusTempEnabled()) return;
        Place saved = Prefs.getPlace();
        if (saved == null || place == null
                || !ForecastCache.keyFor(saved, "").equals(ForecastCache.keyFor(place, ""))) return;
        try {
            post(c, place, bundle, System.currentTimeMillis());
        } catch (Exception ignored) {}
    }

    /** Shared alarm tick (background thread). */
    public static void onAlarmTick(Context ctx, long tickMs) {
        if (!Prefs.statusTempEnabled()) return;
        PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wl = null;
        if (pm != null) {
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "chinook:statustemp");
            wl.setReferenceCounted(false);
            wl.acquire(WAKELOCK_MS);
        }
        try {
            boolean fetch = RefreshPlan.needsFetch(ForecastCache.ageMs(), Prefs.statusTempIntervalMin(), tickMs);
            if (fetch) refresh(ctx, true);
            else repostFromCache(ctx);
        } finally {
            if (wl != null && wl.isHeld()) {
                try { wl.release(); } catch (Exception ignored) {}
            }
        }
    }

    /**
     * Network refresh for the saved place (background thread). Uses the cached forecast when
     * it is under 15 minutes old unless {@code dueByAlarm}. Falls back to the saved forecast
     * or "--" offline. Never requests a location fix.
     */
    static void refresh(Context ctx, boolean dueByAlarm) {
        if (!Prefs.statusTempEnabled()) return;
        Place place = Prefs.getPlace();
        if (place == null) {
            post(ctx, null, null, 0L);
            return;
        }
        if (!dueByAlarm && ForecastCache.ageMs() < RefreshPlan.FRESH_CACHE_MS
                && WeatherRepository.peekCached(place) != null) {
            repostFromCache(ctx);
            return;
        }
        try {
            // Success posts through onFreshForecast; offline returns the saved forecast.
            ForecastBundle b = WeatherRepository.get(place, true);
            if (b != null) post(ctx, place, b, Prefs.forecastCacheAt());
        } catch (Exception e) {
            repostFromCache(ctx);
        }
    }

    public static void cancel(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        try { nm.cancel(NOTIFY_ID); } catch (Exception ignored) {}
    }

    private static synchronized void post(Context ctx, Place place, ForecastBundle b, long dataAt) {
        if (!Prefs.statusTempEnabled()) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        ensureChannel(ctx);
        boolean c = Prefs.celsius();
        CurrentWeather cur = b == null ? null : b.current;
        double tempF = cur == null ? Double.NaN : cur.tempF;
        String iconText = StatusTempText.iconText(tempF, c);
        String title;
        String text;
        if (cur == null) {
            title = place == null ? "Chinook" : "Chinook · " + place.label;
            text = place == null ? "Choose a place in Chinook" : "No forecast yet";
        } else {
            title = StatusTempText.title(tempF, c, cur.summary, place == null ? null : place.label);
            text = dataAt > 0 ? "Updated " + updatedAt(ctx, dataAt) : "Saved forecast";
        }

        Intent open = new Intent(ctx, IntroActivity.class);
        open.setAction(Intent.ACTION_MAIN);
        open.addCategory(Intent.CATEGORY_LAUNCHER);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        PendingIntent pi = PendingIntent.getActivity(ctx, OPEN_REQ, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL_ID)
                : new Notification.Builder(ctx);
        nb.setSmallIcon(Icon.createWithBitmap(drawIcon(iconText)))
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setLocalOnly(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setPriority(Notification.PRIORITY_LOW)
                .setSound(null)
                .setVibrate(null);
        Notification n = nb.build();
        n.flags |= Notification.FLAG_ONGOING_EVENT | Notification.FLAG_NO_CLEAR;
        nm.notify(NOTIFY_ID, n);
    }

    private static String updatedAt(Context ctx, long at) {
        int flags = DateUtils.FORMAT_SHOW_TIME;
        if (!DateUtils.isToday(at)) flags |= DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH;
        return DateUtils.formatDateTime(ctx, at, flags);
    }

    /**
     * White digits on a transparent square, as tall as the square allows. The status bar draws
     * the icon in a square slot, so wide text is squeezed horizontally (condensed bold, then
     * text scale X) instead of shrinking it.
     */
    static Bitmap drawIcon(String text) {
        Bitmap bmp = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        p.setTextAlign(Paint.Align.LEFT);

        boolean degree = text.endsWith("°");
        String digits = degree ? text.substring(0, text.length() - 1) : text;
        float edge = ICON_PX;
        float degScale = 0.55f;

        // Size so the digits' ink fills the full height.
        p.setTextSize(100f);
        Rect r = new Rect();
        p.getTextBounds("0123456789", 0, 10, r);
        float size = 100f * edge / Math.max(1, r.height());
        p.setTextSize(size);

        float width = measure(p, digits, degree, degScale);
        if (width > edge) {
            float sx = edge / width;
            if (sx < 0.62f) {
                // Too squeezed: shrink the text instead of going below 0.62 width.
                size = size * sx / 0.62f;
                p.setTextSize(size);
                sx = 0.62f;
            }
            p.setTextScaleX(sx);
            width = measure(p, digits, degree, degScale);
            if (width > edge) {
                size *= edge / width;
                p.setTextSize(size);
                width = measure(p, digits, degree, degScale);
            }
        }
        // Vertically center the digit ink.
        p.getTextBounds("0123456789", 0, 10, r);
        float baseline = (edge - r.height()) / 2f - r.top;
        float x = (edge - width) / 2f;
        cv.drawText(digits, x, baseline, p);
        if (degree) {
            float dw = p.measureText(digits);
            Paint dp = new Paint(p);
            dp.setTextSize(size * degScale);
            Rect dr = new Rect();
            dp.getTextBounds("°", 0, 1, dr);
            cv.drawText("°", x + dw - dr.left, (edge - r.height()) / 2f - dr.top, dp);
        }
        return bmp;
    }

    private static float measure(Paint p, String digits, boolean degree, float degScale) {
        float w = p.measureText(digits);
        if (degree) {
            Paint dp = new Paint(p);
            dp.setTextSize(p.getTextSize() * degScale);
            Rect dr = new Rect();
            dp.getTextBounds("°", 0, 1, dr);
            w += dr.right;
        }
        return w;
    }
}
