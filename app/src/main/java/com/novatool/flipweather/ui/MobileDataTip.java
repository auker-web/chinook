package com.novatool.flipweather.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.util.NetworkUtil;

/**
 * Flip phones often block per-app cellular data while Wi‑Fi works.
 * There is no runtime permission — we prompt the user to enable it in Settings.
 */
public final class MobileDataTip {
    private MobileDataTip() {}

    public static final String MESSAGE =
            "Chinook works on Wi‑Fi, but this phone may be blocking mobile data for the app.\n\n"
                    + "Please allow cellular data:\n\n"
                    + "1. Open phone Settings\n"
                    + "2. Apps → Chinook (or Application manager)\n"
                    + "3. Mobile data / Data usage\n"
                    + "4. Allow mobile data / Unrestricted\n\n"
                    + "Also turn on Cellular data in the status/quick settings.";

    /** Show once when we detect cellular (or force after a load failure). */
    public static void maybeShow(Activity a, boolean force) {
        if (a == null || a.isFinishing()) return;
        if (!force && Prefs.seenMobileDataTip()) return;
        if (!force && !NetworkUtil.onCellular(a)) return;
        Prefs.setSeenMobileDataTip(true);
        show(a);
    }

    public static void showOnFailure(Activity a) {
        if (a == null || a.isFinishing()) return;
        // Remind when loads fail off Wi‑Fi (cellular or unknown)
        if (NetworkUtil.onWifi(a)) return;
        if (Prefs.seenMobileDataTip()) {
            // Still hint once more if they failed after already seeing the tip
            if (Prefs.mobileDataFailHintShown()) return;
            Prefs.setMobileDataFailHintShown(true);
        } else {
            Prefs.setSeenMobileDataTip(true);
        }
        show(a);
    }

    private static void show(Activity a) {
        new AlertDialog.Builder(a)
                .setTitle("Allow mobile data")
                .setMessage(MESSAGE)
                .setPositiveButton("App settings", (d, w) -> {
                    try {
                        Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        i.setData(Uri.parse("package:" + a.getPackageName()));
                        a.startActivity(i);
                    } catch (Exception e) {
                        try {
                            a.startActivity(new Intent(Settings.ACTION_SETTINGS));
                        } catch (Exception ignored) {}
                    }
                })
                .setNegativeButton("OK", null)
                .show();
    }
}
