package com.novatool.flipweather.ui;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.model.ThemeColors;

/**
 * Header, the same in every layout: a bar in the theme's accent color (darkened so text stays
 * readable), a bold 18sp title on the left, the saved place name on the right, and a compact
 * black "# Menu" box ("CLR exits" on the Menu screen). The word "Chinook" on Home is colored
 * letter by letter; other screen titles stay white.
 */
final class LayoutChrome {
    private LayoutChrome() {}

    /** Bright, playful letter colors for "Chinook" (C h i n o o k). */
    static final int[] CHINOOK_COLORS = {
            0xFFA9D3FF, // C blue
            0xFFFFB3B3, // h red
            0xFFFFD23F, // i yellow
            0xFF8FEBA6, // n green
            0xFFFFC170, // o orange
            0xFFDCC4FF, // o purple
            0xFF7FE8F2, // k cyan
    };

    /** Accent is darkened to this share first (as in the chosen header design)... */
    static final float DARKEN = 0.45f;
    /** ...and further, if needed, until every letter color reaches this contrast on the bar. */
    static final double MIN_CONTRAST = 4.5;

    /** Header bar color for a theme: the accent hue, darkened enough for the letter colors. */
    static int headerBar(int accent) {
        float f = DARKEN;
        int bar = darken(accent, f);
        while (f > 0.05f && minLetterContrast(bar) < MIN_CONTRAST) {
            f -= 0.01f;
            bar = darken(accent, f);
        }
        return bar;
    }

    private static double minLetterContrast(int bar) {
        double min = Double.MAX_VALUE;
        for (int c : CHINOOK_COLORS) min = Math.min(min, contrast(c, bar));
        return min;
    }

    static int darken(int c, float f) {
        return 0xFF000000 | ((int) (((c >> 16) & 0xFF) * f) << 16) | ((int) (((c >> 8) & 0xFF) * f) << 8)
                | (int) ((c & 0xFF) * f);
    }

    /** WCAG contrast ratio between two opaque colors. */
    static double contrast(int a, int b) {
        double la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminance(int c) {
        double[] v = new double[3];
        for (int i = 0; i < 3; i++) {
            double x = ((c >> (16 - 8 * i)) & 0xFF) / 255.0;
            v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    /** "Chinook" with one color per letter; any other title unchanged. */
    static CharSequence colorize(CharSequence title) {
        if (title == null || !"Chinook".contentEquals(title)) return title;
        SpannableString s = new SpannableString(title);
        for (int i = 0; i < CHINOOK_COLORS.length; i++) {
            s.setSpan(new ForegroundColorSpan(CHINOOK_COLORS[i]), i, i + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return s;
    }

    static void apply(Activity a) {
        View bar = a.findViewById(R.id.titleBar);
        if (bar == null) return;
        float d = a.getResources().getDisplayMetrics().density;
        ThemeColors t = Prefs.getTheme();
        bar.setVisibility(View.VISIBLE);
        bar.setBackgroundColor(headerBar(t.accent));
        bar.setPadding(dp(10, d), dp(5, d), dp(6, d), dp(5, d));
        TextView title = a.findViewById(R.id.title);
        if (title != null) {
            title.setTextColor(0xFFFFFFFF);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
            title.setSingleLine(true);
            title.setText(colorize(title.getText()));
        }
        TextView info = a.findViewById(R.id.headerInfo);
        if (info != null) {
            Place p = Prefs.getPlace();
            boolean show = p != null && p.label != null && p.label.length() > 0
                    && !(a instanceof LocationActivity);
            info.setText(show ? p.label : "");
            info.setTextColor(0xFFFFFFFF);
            info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            info.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        TextView tip = a.findViewById(R.id.menuHint);
        if (tip != null) {
            tip.setText(a instanceof SettingsActivity ? "CLR exits" : "# Menu");
            tip.setTextColor(0xFFFFFFFF);
            tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            tip.setTypeface(Typeface.DEFAULT_BOLD);
            GradientDrawable g = new GradientDrawable();
            g.setColor(0xFF000000);
            g.setCornerRadius(4 * d);
            tip.setBackground(g);
            tip.setPadding(dp(7, d), dp(3, d), dp(7, d), dp(3, d));
        }
    }

    private static int dp(float v, float d) {
        return (int) (v * d + 0.5f);
    }
}
