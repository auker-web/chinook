package com.novatool.flipweather.ui;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

public final class ThemeApplier {
    private ThemeApplier() {}

    public static void apply(Activity a) {
        ThemeColors t = Prefs.getTheme();
        View root = a.findViewById(R.id.root);
        if (root != null) root.setBackgroundColor(t.bg);
        View bar = a.findViewById(R.id.titleBar);
        if (bar != null) bar.setBackgroundColor(t.bar);
        TextView title = a.findViewById(R.id.title);
        if (title != null) title.setTextColor(t.text);
        paint(root, t);
    }

    private static void paint(View v, ThemeColors t) {
        if (v == null) return;
        if (v instanceof TextView && !(v instanceof Button)) {
            TextView tv = (TextView) v;
            int id = tv.getId();
            if (id == R.id.modeLabel || id == R.id.resultsLabel || id == R.id.recentLabel) {
                tv.setTextColor(t.accent);
            } else if (id == R.id.status || id == R.id.modeNote || id == R.id.softKeys) {
                tv.setTextColor(t.dim);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) paint(g.getChildAt(i), t);
        }
    }
}
