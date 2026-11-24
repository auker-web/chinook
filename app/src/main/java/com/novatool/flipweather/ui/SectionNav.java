package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.view.KeyEvent;

/**
 * D-Pad left/right cycles Home → Place → Hourly → Hunt → Radar.
 * Once on Radar, D-Pad pans the map; Clear / Back exits Radar.
 */
public final class SectionNav {
    private SectionNav() {}

    public enum Section { HOME, LOCATION, HOURLY, HUNT, RADAR }

    public static boolean handleDpad(Activity from, Section current, int keyCode) {
        // Radar keeps D-Pad for panning — enter via tab cycle from Hunt/Home; exit with Clear
        if (current == Section.RADAR) return false;
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            go(from, previous(current));
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            go(from, next(current));
            return true;
        }
        return false;
    }

    private static Section next(Section s) {
        switch (s) {
            case HOME: return Section.LOCATION;
            case LOCATION: return Section.HOURLY;
            case HOURLY: return Section.HUNT;
            case HUNT: return Section.RADAR;
            default: return Section.HOME;
        }
    }

    private static Section previous(Section s) {
        switch (s) {
            case HOME: return Section.RADAR;
            case LOCATION: return Section.HOME;
            case HOURLY: return Section.LOCATION;
            case HUNT: return Section.HOURLY;
            default: return Section.HUNT;
        }
    }

    private static void go(Activity from, Section target) {
        Class<?> cls;
        switch (target) {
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
