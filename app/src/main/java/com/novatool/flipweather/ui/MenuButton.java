package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.widget.Button;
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
        Button legacy = a.findViewById(R.id.btnTitleMenu);
        if (legacy != null) legacy.setVisibility(View.GONE);

        TextView tip = a.findViewById(R.id.menuHint);
        if (tip == null) return;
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
    }
}
