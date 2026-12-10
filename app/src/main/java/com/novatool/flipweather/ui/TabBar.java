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
        View place = a.findViewById(R.id.btnPlace);
        if (place != null) {
            place.setTag(R.id.tabActive, active);
            ViewGroup row = (ViewGroup) place.getParent();
            if (row != null) {
                row.setBackgroundColor(0xFF000000);
                // Same bar height and text size in every layout; Simple has only three tabs,
                // so each one is simply wider.
                float dens = a.getResources().getDisplayMetrics().density;
                ViewGroup.LayoutParams lp = row.getLayoutParams();
                if (lp != null) {
                    lp.height = (int) (50 * dens);
                    row.setLayoutParams(lp);
                }
                View outer = (View) row.getParent();
                if (outer != null) outer.setBackgroundColor(0xFF000000);
            }
        }
        // Place is not a tab in any layout (Menu > Place).
        Button placeBtn = a.findViewById(R.id.btnPlace);
        if (placeBtn != null) placeBtn.setVisibility(View.GONE);
        wire(a, R.id.btnMenu, SectionNav.Section.HOME, "Current", Tab.HOME, active, MainActivity.class, mode);
        wire(a, R.id.btnDays, SectionNav.Section.DAYS, "Daily", Tab.DAYS, active, ForecastActivity.class, mode);
        wire(a, R.id.btnHourly, SectionNav.Section.HOURLY, "Hourly", Tab.HOURLY, active, HourlyActivity.class, mode);
        wire(a, R.id.btnHunt, SectionNav.Section.HUNT, "Hunt", Tab.HUNT, active, HuntActivity.class, mode);
        wire(a, R.id.btnRadar, SectionNav.Section.RADAR, "Radar", Tab.RADAR, active, RadarActivity.class, mode);
    }

    /** Re-draws the tabs of a screen that stayed open while the layout changed in Menu. */
    static void refresh(Activity a) {
        View place = a.findViewById(R.id.btnPlace);
        if (place == null) return;
        Object active = place.getTag(R.id.tabActive);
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
        b.setTextSize(mode == LayoutMode.ADVANCED ? 11 : 12);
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
