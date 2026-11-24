package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.widget.Button;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/**
 * Bottom tabs. Active tab is always highlighted.
 * Home = Current ({@link MainActivity}). Settings stays on #.
 * Screens switch via tabs only — D-Pad is for pan/scroll, not section jumps.
 */
public final class TabBar {
    public enum Tab { HOME, LOCATION, HOURLY, RADAR, HUNT, NONE }

    private TabBar() {}

    public static void bind(Activity a, Tab active) {
        ThemeColors t = Prefs.getTheme();
        // Visual order: Home · Place · Hourly · Hunt · Radar (far right)
        wire(a, R.id.btnMenu, Tab.HOME, active, t, MainActivity.class);
        wire(a, R.id.btnPlace, Tab.LOCATION, active, t, LocationActivity.class);
        wire(a, R.id.btnHourly, Tab.HOURLY, active, t, HourlyActivity.class);
        wire(a, R.id.btnHunt, Tab.HUNT, active, t, HuntActivity.class);
        wire(a, R.id.btnRadar, Tab.RADAR, active, t, RadarActivity.class);
    }

    private static void wire(Activity a, int id, Tab tab, Tab active, ThemeColors t, Class<?> cls) {
        Button b = a.findViewById(id);
        if (b == null) return;
        boolean on = tab == active;
        if (id == R.id.btnMenu) b.setText("Home");
        b.setTextColor(on ? 0xFFFFFFFF : t.dim);
        b.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        b.setBackgroundResource(on ? R.drawable.tab_pill_on : R.drawable.tab_pill_off);
        b.setTextSize(12);
        // Keep D-Pad ↑↓ inside forecast lists — tabs use ←→ / taps
        b.setFocusable(false);
        b.setFocusableInTouchMode(false);
        b.setOnClickListener(v -> {
            if (tab == active) return;
            Intent i = new Intent(a, cls);
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            a.startActivity(i);
            if (!(a instanceof MainActivity)) a.finish();
        });
    }
}
