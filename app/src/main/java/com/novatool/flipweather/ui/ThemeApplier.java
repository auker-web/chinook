package com.novatool.flipweather.ui;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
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
        float dens = a.getResources().getDisplayMetrics().density;
        View root = a.findViewById(R.id.root);
        if (root != null) root.setBackgroundColor(t.bg);
        View bar = a.findViewById(R.id.titleBar);
        if (bar != null) bar.setBackgroundColor(t.bar);
        TextView title = a.findViewById(R.id.title);
        if (title != null) title.setTextColor(t.text);

        View accent = a.findViewById(R.id.accentStrip);
        if (accent != null) {
            GradientDrawable pill = new GradientDrawable();
            pill.setColor(t.accent);
            pill.setCornerRadius(2 * dens);
            accent.setBackground(pill);
        }

        View current = a.findViewById(R.id.currentBody);
        if (current != null && current.isFocusable()) {
            // Preserve focus ring if Home already focused the current box
            FocusRows.applyFocusChrome(current, current.hasFocus(), dens);
        }
        View alert = a.findViewById(R.id.alertBanner);
        if (alert != null && alert.getVisibility() == View.VISIBLE && alert.isFocusable()) {
            FocusRows.applyFocusChrome(alert, alert.hasFocus(), dens, 0xFFE85D5D, 0xFFFF6B6B);
        }
        View header = a.findViewById(R.id.forecastHeader);
        if (header != null) {
            header.setBackground(roundRect(t.bar, 12 * dens));
            if (header instanceof TextView) ((TextView) header).setTextColor(t.accent);
        }
        View soft = a.findViewById(R.id.softKeys);
        if (soft != null) {
            soft.setBackground(roundRectTop(t.bar, 12 * dens));
            if (soft instanceof TextView) ((TextView) soft).setTextColor(t.dim);
        }

        // Tab strip stays high-contrast black/white — do not theme it.
        paint(root, t);
    }

    public static GradientDrawable roundRect(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    public static GradientDrawable roundRectTop(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadii(new float[]{ radius, radius, radius, radius, 0, 0, 0, 0 });
        return d;
    }

    /** Themed focusable row background — bright white ring when focused. */
    public static GradientDrawable rowBackground(ThemeColors t, boolean focused, float dens) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(12 * dens);
        if (focused) {
            d.setColor(t.focus);
            d.setStroke(Math.max(4, (int) (4.5f * dens)), 0xFFFFFFFF);
        } else {
            d.setColor(t.panel);
            d.setStroke(Math.max(2, (int) (2 * dens)), 0xFF9AA8B8);
        }
        return d;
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
