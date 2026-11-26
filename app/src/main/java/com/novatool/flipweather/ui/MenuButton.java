package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.widget.Button;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/** Wires the always-visible title-bar Menu button. */
public final class MenuButton {
    private MenuButton() {}

    public static void bind(Activity a) {
        Button b = a.findViewById(R.id.btnTitleMenu);
        if (b == null) return;
        ThemeColors t = Prefs.getTheme();
        boolean on = a instanceof SettingsActivity;
        b.setVisibility(View.VISIBLE);
        b.setText("Menu");
        b.setFocusable(false);
        b.setFocusableInTouchMode(false);
        // Tip box beside Menu (Press # / for Menu) is in the title bar layout.
        if (on) {
            // Selected / active highlight (matches tab style)
            b.setTextColor(0xFFFFFFFF);
            b.setTypeface(null, Typeface.BOLD);
            b.setBackgroundColor(0xFF1E4A73);
            b.setOnClickListener(v -> a.finish());
        } else {
            b.setTextColor(t.accent);
            b.setTypeface(null, Typeface.BOLD);
            b.setBackgroundColor(0x00000000);
            b.setOnClickListener(v ->
                    a.startActivity(new Intent(a, SettingsActivity.class)));
        }
    }
}
