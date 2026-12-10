package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.view.KeyEvent;

import com.novatool.flipweather.data.Prefs;

/**
 * D-Pad left/right cycles the tabs of the chosen layout (see {@link LayoutMode#tabs()}),
 * matching the tab bar left to right. On Radar, D-Pad pans; Clear / Back exits.
 */
public final class SectionNav {
    private SectionNav() {}

    public enum Section { HOME, DAYS, LOCATION, HOURLY, HUNT, RADAR }

    public static boolean handleDpad(Activity from, Section current, int keyCode) {
        if (current == Section.RADAR) return false;
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            go(from, previous(Prefs.layout(), current));
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            go(from, next(Prefs.layout(), current));
            return true;
        }
        return false;
    }

    /**
     * The tab after {@code s} in this layout, wrapping around. A screen that is not a tab
     * (Place in Simple / Standard) goes to the first tab.
     */
    static Section next(LayoutMode m, Section s) {
        java.util.List<Section> tabs = m.tabs();
        int i = tabs.indexOf(s);
        return i < 0 ? tabs.get(0) : tabs.get((i + 1) % tabs.size());
    }

    /** The tab before {@code s}, wrapping around. A non-tab screen goes to the last tab. */
    static Section previous(LayoutMode m, Section s) {
        java.util.List<Section> tabs = m.tabs();
        int i = tabs.indexOf(s);
        return i < 0 ? tabs.get(tabs.size() - 1) : tabs.get((i + tabs.size() - 1) % tabs.size());
    }

    private static void go(Activity from, Section target) {
        Class<?> cls;
        switch (target) {
            case DAYS: cls = ForecastActivity.class; break;
            case LOCATION: cls = LocationActivity.class; break;
            case HOURLY: cls = HourlyActivity.class; break;
            case HUNT: cls = HuntActivity.class; break;
            case RADAR: cls = RadarActivity.class; break;
            default: cls = MainActivity.class; break;
        }
        if (cls.isInstance(from)) return;
        Intent i = new Intent(from, cls);
        i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        from.startActivity(i);
        if (!(from instanceof MainActivity)) from.finish();
    }
}
