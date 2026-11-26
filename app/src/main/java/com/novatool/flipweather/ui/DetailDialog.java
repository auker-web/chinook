package com.novatool.flipweather.ui;

import android.app.Activity;
import android.util.TypedValue;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/** Scrollable text detail popup for Flip keypad (OK / Back dismisses). */
public final class DetailDialog {
    private DetailDialog() {}

    public static void show(Activity a, String title, String body) {
        if (a == null || a.isFinishing()) return;
        ThemeColors t = Prefs.getTheme();
        float dens = a.getResources().getDisplayMetrics().density;
        int pad = (int) (14 * dens);

        TextView tv = new TextView(a);
        tv.setText(body == null ? "" : body);
        tv.setTextColor(t.text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tv.setPadding(pad, pad, pad, pad);
        tv.setLineSpacing(0, 1.15f);

        ScrollView scroll = new ScrollView(a);
        scroll.addView(tv);
        scroll.setFocusable(true);
        scroll.requestFocus();

        AppDialog.showView(a, title == null ? "Details" : title, scroll, "OK", null);
    }
}
