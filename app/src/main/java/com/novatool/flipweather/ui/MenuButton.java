package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.Button;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/** Wires the always-visible title-bar Menu button (and # shortcut). */
public final class MenuButton {
    private MenuButton() {}

    public static void bind(Activity a) {
        Button b = a.findViewById(R.id.btnTitleMenu);
        if (b == null) return;
        ThemeColors t = Prefs.getTheme();
        if (a instanceof SettingsActivity) {
            // Already in Menu — show as inactive/back affordance
            b.setText("Done");
            b.setTextColor(t.dim);
            b.setOnClickListener(v -> a.finish());
        } else {
            b.setText("Menu");
            b.setTextColor(t.accent);
            b.setVisibility(View.VISIBLE);
            b.setOnClickListener(v ->
                    a.startActivity(new Intent(a, SettingsActivity.class)));
        }
    }
}
