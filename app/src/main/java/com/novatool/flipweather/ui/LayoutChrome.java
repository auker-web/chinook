package com.novatool.flipweather.ui;

import android.app.Activity;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;

/**
 * Top bar per layout. Simple has no top bar at all (no "Chinook" title, no "Press # for Menu"
 * box). Standard and Advanced keep a much slimmer top bar: a smaller title and a small one-line
 * "Press # for Menu" tip.
 */
final class LayoutChrome {
    private LayoutChrome() {}

    static void apply(Activity a) {
        View bar = a.findViewById(R.id.titleBar);
        if (bar == null) return;
        float dens = a.getResources().getDisplayMetrics().density;
        if (Prefs.layout() == LayoutMode.SIMPLE) {
            bar.setVisibility(View.GONE);
            return;
        }
        bar.setVisibility(View.VISIBLE);
        bar.setPadding((int) (8 * dens), (int) (2 * dens), (int) (4 * dens), (int) (2 * dens));
        TextView title = a.findViewById(R.id.title);
        if (title != null) title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        View accent = a.findViewById(R.id.accentStrip);
        if (accent != null) accent.setVisibility(View.GONE);
        TextView tip = a.findViewById(R.id.menuHint);
        if (tip != null) {
            tip.setText(a instanceof SettingsActivity ? "CLR exits" : "# Menu");
            tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            // XML asks for 44dp / 88dp; keep the slim tip just tall and wide enough for one line.
            int oneLine = (int) (20 * dens);
            tip.setMinHeight(oneLine);
            tip.setMinimumHeight(oneLine);
            tip.setMinWidth((int) (44 * dens));
            tip.setMinimumWidth((int) (44 * dens));
            int h = (int) (6 * dens);
            int v = (int) (3 * dens);
            tip.setPadding(h, v, h, v);
            tip.setIncludeFontPadding(true);
            ViewGroup.LayoutParams lp = tip.getLayoutParams();
            if (lp != null) {
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                tip.setLayoutParams(lp);
            }
        }
    }
}
