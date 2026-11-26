package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import com.novatool.flipweather.R;

/**
 * Bottom tabs — always black bar with white labels for Flip legibility.
 * Order: Place · Home · Days · Hourly · Hunt · Radar
 * Home (current conditions) remains the app landing page.
 */
public final class TabBar {
    public enum Tab { HOME, DAYS, LOCATION, HOURLY, RADAR, HUNT, NONE }

    private TabBar() {}

    public static void bind(Activity a, Tab active) {
        // Force the strip black regardless of color theme
        View place = a.findViewById(R.id.btnPlace);
        if (place != null) {
            ViewGroup row = (ViewGroup) place.getParent();
            if (row != null) {
                row.setBackgroundColor(0xFF000000);
                View outer = (View) row.getParent();
                if (outer != null) outer.setBackgroundColor(0xFF000000);
            }
        }
        wire(a, R.id.btnPlace, Tab.LOCATION, active, LocationActivity.class);
        wire(a, R.id.btnMenu, Tab.HOME, active, MainActivity.class);
        wire(a, R.id.btnDays, Tab.DAYS, active, ForecastActivity.class);
        wire(a, R.id.btnHourly, Tab.HOURLY, active, HourlyActivity.class);
        wire(a, R.id.btnHunt, Tab.HUNT, active, HuntActivity.class);
        wire(a, R.id.btnRadar, Tab.RADAR, active, RadarActivity.class);
    }

    private static void wire(Activity a, int id, Tab tab, Tab active, Class<?> cls) {
        Button b = a.findViewById(id);
        if (b == null) return;
        boolean on = tab == active;
        if (id == R.id.btnMenu) b.setText("Home");
        if (id == R.id.btnDays) b.setText("Days");
        b.setTextColor(0xFFFFFFFF);
        b.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        b.setBackgroundResource(on ? R.drawable.tab_pill_on : R.drawable.tab_pill_off);
        b.setTextSize(11);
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
