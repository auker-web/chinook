package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.view.KeyEvent;

/**
 * D-Pad left/right cycles main tabs and highlights via each screen's {@link TabBar.bind}.
 * Radar is omitted — its D-Pad pans the map.
 */
public final class SectionNav {
    private SectionNav() {}

    public enum Section { HOME, LOCATION, HOURLY, HUNT }

    public static boolean handleDpad(Activity from, Section current, int keyCode) {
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
            default: return Section.HOME;
        }
    }

    private static Section previous(Section s) {
        switch (s) {
            case HOME: return Section.HUNT;
            case LOCATION: return Section.HOME;
            case HOURLY: return Section.LOCATION;
            default: return Section.HOURLY;
        }
    }

    private static void go(Activity from, Section target) {
        Class<?> cls;
        switch (target) {
            case LOCATION: cls = LocationActivity.class; break;
            case HOURLY: cls = HourlyActivity.class; break;
            case HUNT: cls = HuntActivity.class; break;
            default: cls = MainActivity.class; break;
        }
        if (cls.isInstance(from)) return;
        Intent i = new Intent(from, cls);
        i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        from.startActivity(i);
        if (!(from instanceof MainActivity)) from.finish();
    }
}
