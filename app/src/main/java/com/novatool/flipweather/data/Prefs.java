package com.novatool.flipweather.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.ui.LayoutMode;
import com.novatool.flipweather.ui.SoftkeyMode;

public final class Prefs {
    private static SharedPreferences sp;

    private Prefs() {}

    public static void init(Context ctx) {
        sp = ctx.getApplicationContext().getSharedPreferences("chinook", Context.MODE_PRIVATE);
        carryOverSoftkeyMode(ctx.getApplicationContext());
        // Layout: new installs start on Standard; an install that already accepted the terms
        // (1.0.43 and earlier) starts on Advanced so nothing disappears, and is asked once.
        if (!sp.contains("layout_mode")) {
            LayoutMode first = sp.getBoolean("accepted_terms_v1", false)
                    ? LayoutMode.ADVANCED : LayoutMode.STANDARD;
            sp.edit().putString("layout_mode", first.id).apply();
        }
        if (!sp.getBoolean("defaults_v15", false)) {
            sp.edit()
                    .putString("theme", "navy")
                    .putString("provider", "nws")
                    // Do not write alerts_enabled here: the 1.0.24 step below reads it as "this user
                    // already decided about alerts", which hid the opt-in question on every fresh install.
                    .putBoolean("celsius", false)
                    .putBoolean("defaults_v15", true)
                    .apply();
        }
        // 1.0.23+: mark migration. New installs already get provider=nws from defaults_v15.
        // Do not override an existing user's chosen forecast source.
        if (!sp.getBoolean("defaults_v23", false)) {
            SharedPreferences.Editor e = sp.edit();
            if (!sp.contains("theme")) e.putString("theme", "navy");
            e.putBoolean("defaults_v23", true);
            e.apply();
        }
        // 1.0.24+: existing users (alerts_enabled already stored by an older version) already
        // decided alerts — don't re-prompt opt-in. Fresh installs have no alerts_enabled yet, so
        // they are asked once after the layout choice.
        if (!sp.getBoolean("defaults_v24", false)) {
            SharedPreferences.Editor e = sp.edit();
            if (sp.contains("alerts_enabled")) {
                e.putBoolean("asked_alerts_opt_in", true);
            }
            e.putBoolean("defaults_v24", true);
            e.apply();
        }
        // 1.0.29+: NWS is the default for rural U.S. accuracy. Restore unless the user
        // explicitly picked another source (provider_user_set). Soft Open-Meteo fallback
        // abroad must not stick as the preferred provider.
        if (!sp.getBoolean("defaults_v29", false)) {
            SharedPreferences.Editor e = sp.edit();
            if (!sp.getBoolean("provider_user_set", false)) {
                e.putString("provider", "nws");
            }
            e.putBoolean("defaults_v29", true);
            e.apply();
        }
        // 1.0.36+: track GPS follow for place; keep alert sub-flags in sync with master.
        if (!sp.getBoolean("defaults_v36", false)) {
            SharedPreferences.Editor e = sp.edit();
            boolean legacyAlerts = sp.getBoolean("alerts_enabled", false);
            e.putBoolean("severe_alerts_enabled", legacyAlerts);
            e.putBoolean("aqi_alerts_enabled", legacyAlerts);
            // GPS reverse-geocode places use zipOrId "gps"; typed ZIP/city should stay sticky.
            if (!sp.contains("place_follow_gps")) {
                e.putBoolean("place_follow_gps", "gps".equals(sp.getString("zip", "")));
            }
            e.putBoolean("defaults_v36", true);
            e.apply();
        }
    }

    private static SharedPreferences sp() { return sp; }

    /** The one-time key guide dialog has been closed. */
    public static boolean seenKeyGuide() { return sp().getBoolean("seen_key_guide_v1", false); }
    public static void setSeenKeyGuide(boolean v) { sp().edit().putBoolean("seen_key_guide_v1", v).apply(); }

    public static boolean seenIntro() { return sp().getBoolean("seen_intro", false); }
    public static void setSeenIntro(boolean v) { sp().edit().putBoolean("seen_intro", v).apply(); }

    public static boolean acceptedTerms() { return sp().getBoolean("accepted_terms_v1", false); }
    public static void setAcceptedTerms(boolean v) { sp().edit().putBoolean("accepted_terms_v1", v).apply(); }

    public static boolean chosenTheme() { return sp().getBoolean("chosen_theme_v1", false); }
    public static void setChosenTheme(boolean v) { sp().edit().putBoolean("chosen_theme_v1", v).apply(); }

    public static boolean askedAlertsOptIn() { return sp().getBoolean("asked_alerts_opt_in", false); }
    public static void setAskedAlertsOptIn(boolean v) {
        sp().edit().putBoolean("asked_alerts_opt_in", v).apply();
    }

    public static boolean alertsEnabled() { return sp().getBoolean("alerts_enabled", false); }

    /** Master On/Off for severe weather + air quality notifications (Menu radio rows). */
    public static void setAlertsEnabled(boolean v) {
        sp().edit()
                .putBoolean("alerts_enabled", v)
                .putBoolean("severe_alerts_enabled", v)
                .putBoolean("aqi_alerts_enabled", v)
                .apply();
    }

    /** When true, Home refreshes place from GPS periodically. False for typed ZIP/city. */
    public static boolean placeFollowsGps() {
        return sp().getBoolean("place_follow_gps", "gps".equals(sp().getString("zip", "")));
    }
    public static void setPlaceFollowsGps(boolean v) {
        sp().edit().putBoolean("place_follow_gps", v).apply();
    }
    public static long lastGpsLocateAt() { return sp().getLong("last_gps_locate_at", 0L); }
    public static void setLastGpsLocateAt(long at) {
        sp().edit().putLong("last_gps_locate_at", at).apply();
    }

    /** Last place key we already showed the NWS coverage tip for. */
    public static String nwsTipPlaceKey() { return sp().getString("nws_tip_place_key", ""); }
    public static void setNwsTipPlaceKey(String key) {
        sp().edit().putString("nws_tip_place_key", key == null ? "" : key).apply();
    }

    public static int locateFailCount() { return sp().getInt("locate_fail_count", 0); }
    public static void setLocateFailCount(int n) { sp().edit().putInt("locate_fail_count", n).apply(); }
    public static long locateReminderAt() { return sp().getLong("locate_reminder_at", 0L); }
    public static void setLocateReminderAt(long at) { sp().edit().putLong("locate_reminder_at", at).apply(); }

    /** Opt-in status bar temperature (ongoing notification). Off by default. */
    public static boolean statusTempEnabled() { return sp().getBoolean("status_temp_enabled", false); }
    public static void setStatusTempEnabled(boolean v) {
        sp().edit().putBoolean("status_temp_enabled", v).apply();
    }
    /** Refresh interval in minutes: 5, 20 (default), 40 or 60. A saved 30 reads as 20. */
    public static int statusTempIntervalMin() {
        return RefreshPlan.normalizeInterval(sp().getInt("status_temp_interval_min", RefreshPlan.DEFAULT_TEMP_INTERVAL));
    }
    public static void setStatusTempIntervalMin(int minutes) {
        sp().edit().putInt("status_temp_interval_min", RefreshPlan.normalizeInterval(minutes)).apply();
    }

    /** Opt-in Daily forecast notification. Off by default, at 7:00 AM. */
    public static boolean dailyForecastEnabled() { return sp().getBoolean("daily_forecast_enabled", false); }
    public static void setDailyForecastEnabled(boolean v) {
        sp().edit().putBoolean("daily_forecast_enabled", v).apply();
    }
    public static int dailyForecastMinute() {
        return com.novatool.flipweather.util.DailyForecastText.normalizeMinute(
                sp().getInt("daily_forecast_minute", com.novatool.flipweather.util.DailyForecastText.DEFAULT_MINUTE));
    }
    public static void setDailyForecastMinute(int minuteOfDay) {
        sp().edit().putInt("daily_forecast_minute",
                com.novatool.flipweather.util.DailyForecastText.normalizeMinute(minuteOfDay)).apply();
    }

    /** Last time the shared alarm checked severe weather alerts (0 = never). */
    public static long lastAlertAlarmCheckAt() { return sp().getLong("last_alert_alarm_check_at", 0L); }
    public static void setLastAlertAlarmCheckAt(long at) {
        sp().edit().putLong("last_alert_alarm_check_at", at).apply();
    }

    public static boolean celsius() { return sp().getBoolean("celsius", false); }
    public static void setCelsius(boolean v) { sp().edit().putBoolean("celsius", v).apply(); }

    public static String providerId() { return sp().getString("provider", "nws"); }
    public static void setProviderId(String id) {
        sp().edit().putString("provider", id).putBoolean("provider_user_set", true).apply();
    }

    public static String themeId() { return sp().getString("theme", "navy"); }
    public static void setThemeId(String id) {
        sp().edit().putString("theme", id).putBoolean("chosen_theme_v1", true).apply();
    }

    public static ThemeColors getTheme() { return ThemeColors.byId(themeId()); }

    /** Menu > Display > Layout: Simple, Standard or Advanced. */
    public static LayoutMode layout() {
        return LayoutMode.fromPref(sp().getString("layout_mode", null), LayoutMode.STANDARD);
    }
    public static void setLayout(LayoutMode mode) {
        sp().edit().putString("layout_mode", mode.id).apply();
    }

    /**
     * 1.0.42 and earlier kept the Softkey bar choice in a separate "yapchik" preferences file
     * (key "mode": AUTO, ON or OFF). Keep the user's choice once, then drop that old file.
     */
    private static void carryOverSoftkeyMode(Context app) {
        if (sp.contains("softkey_bar_mode")) return;
        SharedPreferences old = app.getSharedPreferences("yapchik", Context.MODE_PRIVATE);
        String was = old.getString("mode", null);
        SoftkeyMode mode = "ON".equals(was) ? SoftkeyMode.ON
                : "OFF".equals(was) ? SoftkeyMode.OFF : SoftkeyMode.AUTO;
        sp.edit().putString("softkey_bar_mode", mode.prefValue()).apply();
        if (!old.getAll().isEmpty()) old.edit().clear().apply();
        // deleteSharedPreferences() needs API 24; clearing and removing the file works on API 23.
        old.edit().clear().commit();
        new java.io.File(new java.io.File(app.getApplicationInfo().dataDir, "shared_prefs"),
                "yapchik.xml").delete();
    }

    /** Menu > Softkey bar: Automatic (default), On or Off. */
    public static SoftkeyMode softkeyMode() {
        return SoftkeyMode.fromPref(sp().getString("softkey_bar_mode", null));
    }
    public static void setSoftkeyMode(SoftkeyMode mode) {
        sp().edit().putString("softkey_bar_mode", mode.prefValue()).apply();
    }

    public static Place getPlace() {
        if (!sp().contains("lat")) return null;
        String label = sp().getString("place", "");
        String zip = sp().getString("zip", "");
        double lat = Double.longBitsToDouble(sp().getLong("lat", 0));
        double lon = Double.longBitsToDouble(sp().getLong("lon", 0));
        if (label.length() == 0 && zip.length() == 0) return null;
        return new Place(zip, label, lat, lon);
    }

    public static void setPlace(Place place) {
        setPlace(place, placeFollowsGps());
    }

    /** @param followGps true after Use my location / silent GPS refresh; false for ZIP/city. */
    public static void setPlace(Place place, boolean followGps) {
        SharedPreferences.Editor e = sp().edit();
        e.putString("place", place.label);
        e.putString("zip", place.zipOrId);
        e.putLong("lat", Double.doubleToRawLongBits(place.lat));
        e.putLong("lon", Double.doubleToRawLongBits(place.lon));
        e.putBoolean("place_follow_gps", followGps);
        if (followGps) e.putLong("last_gps_locate_at", System.currentTimeMillis());
        String line = place.zipOrId + "|" + place.label + "|" +
                String.format(java.util.Locale.US, "%.5f|%.5f", place.lat, place.lon);
        String raw = sp().getString("recent", "");
        StringBuilder nb = new StringBuilder(line);
        if (raw != null) {
            for (String row : raw.split("\n")) {
                if (row == null || row.trim().isEmpty()) continue;
                if (row.equals(line)) continue;
                if (row.startsWith(place.zipOrId + "|")) continue;
                nb.append('\n').append(row);
            }
        }
        String out = nb.toString();
        String[] lines = out.split("\n");
        if (lines.length > 8) {
            StringBuilder trim = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                if (i > 0) trim.append('\n');
                trim.append(lines[i]);
            }
            out = trim.toString();
        }
        e.putString("recent", out);
        e.apply();
    }

    public static String getRecentRaw() { return sp().getString("recent", ""); }
    public static void clearRecent() { sp().edit().remove("recent").apply(); }

    /** Radar first-open legend dialog — show once then stop (Press 2 anytime). */
    public static int radarHelpShownCount() { return sp().getInt("radar_help_shown", 0); }
    public static void setRadarHelpShownCount(int n) {
        sp().edit().putInt("radar_help_shown", n).apply();
    }
    public static String lastAlertIds() { return sp().getString("last_alert_ids", ""); }
    public static void setLastAlertIds(String ids) { sp().edit().putString("last_alert_ids", ids).apply(); }

    /** Posted-alert log (notifyId, postedAt, expireAt, id). Replaces last_alert_ids. */
    public static String postedAlertsRaw() { return sp().getString("posted_alerts_v2", ""); }
    public static void setPostedAlertsRaw(String raw) {
        SharedPreferences.Editor e = sp().edit();
        if (raw == null || raw.length() == 0) e.remove("posted_alerts_v2");
        else e.putString("posted_alerts_v2", raw);
        e.remove("last_alert_ids");
        e.apply();
    }

    public static boolean seenLocationAccuracyTip() {
        return sp().getBoolean("seen_location_accuracy_tip", false);
    }
    public static void setSeenLocationAccuracyTip(boolean v) {
        sp().edit().putBoolean("seen_location_accuracy_tip", v).apply();
    }

    /** Disk forecast cache (JSON). Cleared/replaced when fresh data arrives. */
    public static String forecastCacheJson() { return sp().getString("forecast_cache_json", ""); }
    public static void setForecastCacheJson(String json) {
        if (json == null || json.length() == 0) {
            sp().edit().remove("forecast_cache_json").remove("forecast_cache_key").remove("forecast_cache_at").apply();
        } else {
            sp().edit().putString("forecast_cache_json", json).apply();
        }
    }
    /** Atomic replace — never clears the previous cache before the new payload is written. */
    public static void writeForecastCache(String key, String json, long at) {
        if (json == null || json.length() == 0) {
            setForecastCacheJson("");
            return;
        }
        sp().edit()
                .putString("forecast_cache_json", json)
                .putString("forecast_cache_key", key == null ? "" : key)
                .putLong("forecast_cache_at", at)
                .apply();
    }
    public static String forecastCacheKey() { return sp().getString("forecast_cache_key", ""); }
    public static void setForecastCacheKey(String key) { sp().edit().putString("forecast_cache_key", key).apply(); }
    public static long forecastCacheAt() { return sp().getLong("forecast_cache_at", 0L); }
    public static void setForecastCacheAt(long at) { sp().edit().putLong("forecast_cache_at", at).apply(); }
}
