package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import com.novatool.flipweather.R;

/**
 * Small one-line tip in the header: “# Menu”, or on Menu “CLR exits”. Tapping it does the same.
 */
public final class MenuButton {
    private MenuButton() {}

    public static void bind(Activity a) {
        TextView tip = a.findViewById(R.id.menuHint);
        if (tip == null) {
            LayoutChrome.apply(a);
            return;
        }
        boolean onMenu = a instanceof SettingsActivity;
        tip.setVisibility(View.VISIBLE);
        tip.setFocusable(false);
        tip.setClickable(true);
        if (onMenu) {
            tip.setOnClickListener(v -> a.finish());
        } else {
            tip.setOnClickListener(v ->
                    a.startActivity(new Intent(a, SettingsActivity.class)));
        }
        // Slim black header with the tip text; done here so every re-bind keeps it.
        LayoutChrome.apply(a);
    }
}
