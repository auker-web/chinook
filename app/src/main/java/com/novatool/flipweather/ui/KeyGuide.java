package com.novatool.flipweather.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.util.TypedValue;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/**
 * The key guide: a scrollable dialog that lists what the keys do. It replaces the old key-hint
 * bar at the bottom of each screen. Shown once, as the last of the first-startup dialogs (also
 * once for people updating from an earlier version), and any time from Menu &gt; Updates &amp; About.
 */
final class KeyGuide {
    private KeyGuide() {}

    /** Once, after the other startup dialogs. Does nothing once it has been closed. */
    static void showOnceIfNeeded(Activity a, OnboardingDialogs.Done after) {
        if (a == null || a.isFinishing()) return;
        if (Prefs.seenKeyGuide()) {
            if (after != null) after.onDone();
            return;
        }
        show(a, true, after);
    }

    /** From Menu &gt; Updates &amp; About. */
    static void showFromMenu(Activity a) {
        show(a, false, null);
    }

    private static void show(Activity a, boolean markSeen, OnboardingDialogs.Done after) {
        if (a == null || a.isFinishing()) return;
        ThemeColors t = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (12 * dens);

        TextView tv = new TextView(a);
        tv.setText(text(Prefs.layout()));
        tv.setTextColor(t.text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setPadding(pad, pad / 2, pad, pad);
        tv.setLineSpacing(0, 1.15f);

        ScrollView scroll = new ScrollView(a);
        scroll.addView(tv);
        scroll.setFocusable(true);
        scroll.requestFocus();

        AlertDialog d = AppDialog.builder(a)
                .setTitle("Key guide")
                .setView(scroll)
                .setCancelable(true)
                .setPositiveButton("OK", null)
                .create();
        d.setOnDismissListener(di -> {
            if (markSeen) Prefs.setSeenKeyGuide(true);
            if (after != null) after.onDone();
        });
        AppDialog.showRounded(d, t);
    }

    /** Keys for the layout in use: only the tabs you have are listed. */
    static String text(LayoutMode m) {
        String tabs;
        switch (m) {
            case SIMPLE: tabs = "Current, Daily, Hourly"; break;
            case STANDARD: tabs = "Current, Daily, Hourly, Radar"; break;
            default: tabs = "Current, Daily, Hourly, Hunt / Fish, Radar"; break;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("↑ ↓ scroll or select\n");
        sb.append("← → move between tabs:\n").append(tabs).append('\n');
        sb.append("OK opens details or picks the highlighted item\n");
        sb.append("Left soft key: Menu\n");
        sb.append("Right soft key: Back (Exit on Current)\n");
        sb.append("# also opens Menu\n");
        sb.append("Back or Clear goes back\n");
        sb.append("\nPlace\n");
        sb.append("* switches ZIP and City\n");
        if (m.canOpen(SectionNav.Section.RADAR)) {
            sb.append("\nRadar\n");
            sb.append("D-pad pans the map\n");
            sb.append("1 / 3 zoom out / in\n");
            sb.append("0 play / pause\n");
            sb.append("7 / 9 earlier / later frame\n");
            sb.append("5 recenter\n");
            sb.append("2 legend and controls\n");
        }
        sb.append("\nYou can open this guide again in Menu > Updates & About > Key guide.");
        return sb.toString();
    }
}
