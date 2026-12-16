package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;

/**
 * Bottom tabs: always a black bar with white labels for Flip legibility.
 * Which tabs show, and how big they are, depends on the layout chosen in Menu:
 * Simple: Current, Daily, Hourly (wider tabs). Standard: plus Radar.
 * Advanced: Place, Current, Daily, Hourly, Hunt, Radar. Current is the landing page.
 */
public final class TabBar {
    public enum Tab { HOME, DAYS, LOCATION, HOURLY, RADAR, HUNT, NONE }

    private TabBar() {}

    public static void bind(Activity a, Tab active) {
        LayoutMode mode = Prefs.layout();
        // Force the strip black regardless of color theme
        View home = a.findViewById(R.id.btnMenu);
        if (home != null) {
            home.setTag(R.id.tabActive, active);
            ViewGroup row = (ViewGroup) home.getParent();
            if (row != null) {
                row.setBackgroundColor(0xFF000000);
                // Small tabs in every layout; Simple (three tabs) gets very small ones.
                boolean simple = mode == LayoutMode.SIMPLE;
                float dens = a.getResources().getDisplayMetrics().density;
                ViewGroup.LayoutParams lp = row.getLayoutParams();
                if (lp != null) {
                    lp.height = (int) ((simple ? 26 : 32) * dens);
                    row.setLayoutParams(lp);
                }
                int padV = (int) ((simple ? 1 : 2) * dens);
                int padH = row.getPaddingLeft();
                row.setPadding(padH, padV, padH, padV);
                View outer = (View) row.getParent();
                if (outer != null) outer.setBackgroundColor(0xFF000000);
            }
        }
        wire(a, R.id.btnMenu, SectionNav.Section.HOME, "Current", Tab.HOME, active, MainActivity.class, mode);
        wire(a, R.id.btnDays, SectionNav.Section.DAYS, "Daily", Tab.DAYS, active, ForecastActivity.class, mode);
        wire(a, R.id.btnHourly, SectionNav.Section.HOURLY, "Hourly", Tab.HOURLY, active, HourlyActivity.class, mode);
        wire(a, R.id.btnHunt, SectionNav.Section.HUNT, "Hunt", Tab.HUNT, active, HuntActivity.class, mode);
        wire(a, R.id.btnRadar, SectionNav.Section.RADAR, "Radar", Tab.RADAR, active, RadarActivity.class, mode);
    }

    /** Re-draws the tabs of a screen that stayed open while the layout changed in Menu. */
    static void refresh(Activity a) {
        View home = a.findViewById(R.id.btnMenu);
        if (home == null) return;
        Object active = home.getTag(R.id.tabActive);
        if (active instanceof Tab) bind(a, (Tab) active);
    }

    private static void wire(Activity a, int id, SectionNav.Section section, String label, Tab tab,
                             Tab active, Class<?> cls, LayoutMode mode) {
        Button b = a.findViewById(id);
        if (b == null) return;
        boolean shown = mode.hasTab(section);
        b.setVisibility(shown ? View.VISIBLE : View.GONE);
        if (!shown) return;
        boolean on = tab == active;
        b.setText(label);
        b.setTextColor(0xFFFFFFFF);
        b.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        b.setBackgroundResource(on ? R.drawable.tab_pill_on : R.drawable.tab_pill_off);
        b.setTextSize(mode == LayoutMode.SIMPLE ? 11 : (mode == LayoutMode.ADVANCED ? 10 : 11));
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(0, 0, 0, 0);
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
