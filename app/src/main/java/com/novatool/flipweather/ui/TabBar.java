package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.widget.Button;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/**
 * Bottom tabs. Active tab always highlighted (including after D-Pad section jumps).
 * Home = Current ({@link MainActivity}). Settings remains on # / Menu soft key.
 */
public final class TabBar {
    public enum Tab { HOME, LOCATION, HOURLY, RADAR, HUNT, NONE }

    private TabBar() {}

    public static void bind(Activity a, Tab active) {
        ThemeColors t = Prefs.getTheme();
        wire(a, R.id.btnMenu, Tab.HOME, active, t, MainActivity.class);
        wire(a, R.id.btnPlace, Tab.LOCATION, active, t, LocationActivity.class);
        wire(a, R.id.btnHourly, Tab.HOURLY, active, t, HourlyActivity.class);
        wire(a, R.id.btnRadar, Tab.RADAR, active, t, RadarActivity.class);
        wire(a, R.id.btnHunt, Tab.HUNT, active, t, HuntActivity.class);
    }

    private static void wire(Activity a, int id, Tab tab, Tab active, ThemeColors t, Class<?> cls) {
        Button b = a.findViewById(id);
        if (b == null) return;
        boolean on = tab == active;
        if (id == R.id.btnMenu) b.setText("Home");
        b.setTextColor(on ? 0xFFFFFFFF : t.dim);
        b.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        b.setBackgroundColor(on ? 0xFF1A3A5C : 0x00000000);
        b.setTextSize(13);
        b.setOnClickListener(v -> {
            if (tab == active) return;
            Intent i = new Intent(a, cls);
            i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            a.startActivity(i);
            if (!(a instanceof MainActivity)) a.finish();
        });
    }
}
