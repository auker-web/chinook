package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/**
 * Title-bar tip box: “Press # / for Menu”, or on Menu “Press CLR / to exit”.
 */
public final class MenuButton {
    private MenuButton() {}

    public static void bind(Activity a) {
        TextView tip = a.findViewById(R.id.menuHint);
        if (tip == null) {
            LayoutChrome.apply(a);
            return;
        }
        ThemeColors t = Prefs.getTheme();
        boolean onMenu = a instanceof SettingsActivity;
        tip.setVisibility(View.VISIBLE);
        tip.setFocusable(false);
        tip.setClickable(true);
        tip.setTypeface(Typeface.DEFAULT_BOLD);
        tip.setTextSize(13);
        tip.setMinHeight((int) (44 * a.getResources().getDisplayMetrics().density));
        tip.setBackgroundColor(0xFF000000);
        tip.setTextColor(0xFFFFFFFF);
        if (onMenu) {
            tip.setText("Press CLR\nto exit");
            tip.setOnClickListener(v -> a.finish());
        } else {
            tip.setText("Press #\nfor Menu");
            tip.setOnClickListener(v ->
                    a.startActivity(new Intent(a, SettingsActivity.class)));
        }
        tip.setTag(t.accent);
        // Slim (or, in Simple, hidden) top bar; done here so every re-bind keeps it.
        LayoutChrome.apply(a);
    }
}
