package com.novatool.flipweather.ui;

import android.app.Activity;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import com.novatool.flipweather.R;

/**
 * Slim, high-contrast header, the same in every layout: bold white title on a solid black bar,
 * with a small one-line "# Menu" tip on the right ("CLR exits" on the Menu screen).
 */
final class LayoutChrome {
    private LayoutChrome() {}

    static void apply(Activity a) {
        View bar = a.findViewById(R.id.titleBar);
        if (bar == null) return;
        float dens = a.getResources().getDisplayMetrics().density;
        bar.setVisibility(View.VISIBLE);
        bar.setBackgroundColor(0xFF000000);
        bar.setPadding((int) (8 * dens), (int) (2 * dens), (int) (6 * dens), (int) (2 * dens));
        TextView title = a.findViewById(R.id.title);
        if (title != null) {
            title.setTextColor(0xFFFFFFFF);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            title.setSingleLine(true);
        }
        TextView tip = a.findViewById(R.id.menuHint);
        if (tip != null) {
            tip.setText(a instanceof SettingsActivity ? "CLR exits" : "# Menu");
            tip.setTextColor(0xFFFFFFFF);
            tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            int h = (int) (4 * dens);
            tip.setPadding(h, 0, h, 0);
            tip.setMinHeight(0);
            tip.setMinimumHeight(0);
            tip.setMinWidth(0);
            tip.setMinimumWidth(0);
        }
    }
}
