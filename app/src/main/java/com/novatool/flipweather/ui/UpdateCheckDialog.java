package com.novatool.flipweather.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.UpdateCheck;

/**
 * "Check for updates" from Menu: one dialog that says "Checking\u2026", then the result.
 * Runs only when the user picks it; nothing is checked in the background, nothing is
 * downloaded or installed. Uses the app's existing {@link Http} (HTTPS only, same
 * User-Agent). If no browser can open links, the download URL is still shown as text.
 */
public final class UpdateCheckDialog {
    private UpdateCheckDialog() {}

    public static void show(final Activity a) {
        if (a == null || a.isFinishing()) return;
        ThemeColors t = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (14 * dens);

        final TextView tv = new TextView(a);
        tv.setText(UpdateCheck.CHECKING);
        tv.setTextColor(t.text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tv.setPadding(pad, pad, pad, pad);
        tv.setLineSpacing(0, 1.15f);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(tv);

        final AlertDialog d = AppDialog.builder(a)
                .setTitle("Check for updates")
                .setView(scroll)
                .setPositiveButton("OK", null)
                .setNeutralButton("Open link", null)
                .create();
        AppDialog.showRounded(d, t);

        // "Open link" only appears once a newer version is found and a browser exists.
        final Button open = d.getButton(DialogInterface.BUTTON_NEUTRAL);
        if (open != null) open.setVisibility(View.GONE);

        final String installed = installedVersion(a);
        final Handler main = new Handler(Looper.getMainLooper());
        Http.IO.execute(() -> {
            String msg;
            try {
                String body = Http.getString(UpdateCheck.LATEST_API, "application/vnd.github+json");
                msg = UpdateCheck.resultMessage(body, installed);
            } catch (Exception e) {
                msg = UpdateCheck.ERROR;
            }
            final String result = msg;
            main.post(() -> {
                if (a.isFinishing() || !d.isShowing()) return;
                tv.setText(result);
                if (open != null && UpdateCheck.isUpdateAvailable(result) && hasBrowser(a)) {
                    open.setOnClickListener(v -> openInBrowser(a));
                    open.setVisibility(View.VISIBLE);
                }
            });
        });
    }

    private static String installedVersion(Activity a) {
        try {
            PackageInfo pi = a.getPackageManager().getPackageInfo(a.getPackageName(), 0);
            return pi.versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private static Intent browserIntent() {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(UpdateCheck.DOWNLOAD_URL));
        i.addCategory(Intent.CATEGORY_BROWSABLE);
        return i;
    }

    /** True if some app (other than Chinook) can open https links. */
    static boolean hasBrowser(Activity a) {
        try {
            PackageManager pm = a.getPackageManager();
            for (ResolveInfo ri : pm.queryIntentActivities(browserIntent(), 0)) {
                if (ri.activityInfo != null && !a.getPackageName().equals(ri.activityInfo.packageName)) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private static void openInBrowser(Activity a) {
        try {
            a.startActivity(browserIntent());
        } catch (ActivityNotFoundException | SecurityException ignored) {
            // No browser after all: the URL stays on screen as text.
        }
    }
}
