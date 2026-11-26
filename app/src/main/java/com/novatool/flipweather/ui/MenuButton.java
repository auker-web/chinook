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
 * Title-bar Menu control: the black “Press # / for Menu” tip box.
 * The old separate Menu button is removed; # still opens Menu via BaseFlipActivity.
 */
public final class MenuButton {
    private MenuButton() {}

    public static void bind(Activity a) {
        // Hide legacy button if present in older inflated layouts
        Button legacy = a.findViewById(R.id.btnTitleMenu);
        if (legacy != null) legacy.setVisibility(View.GONE);

        TextView tip = a.findViewById(R.id.menuHint);
        if (tip == null) return;
        ThemeColors t = Prefs.getTheme();
        boolean on = a instanceof SettingsActivity;
        tip.setVisibility(View.VISIBLE);
        tip.setFocusable(false);
        tip.setClickable(true);
        tip.setTypeface(Typeface.DEFAULT_BOLD);
        tip.setTextSize(13);
        tip.setMinHeight((int) (44 * a.getResources().getDisplayMetrics().density));
        if (on) {
            tip.setText("Close\nMenu");
            tip.setBackgroundColor(0xFF1E4A73);
            tip.setTextColor(0xFFFFFFFF);
            tip.setOnClickListener(v -> a.finish());
        } else {
            tip.setText("Press #\nfor Menu");
            tip.setBackgroundColor(0xFF000000);
            tip.setTextColor(0xFFFFFFFF);
            tip.setOnClickListener(v ->
                    a.startActivity(new Intent(a, SettingsActivity.class)));
        }
        // Keep accent available for theming status only
        tip.setTag(t.accent);
    }
}
