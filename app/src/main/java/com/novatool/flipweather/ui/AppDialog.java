package com.novatool.flipweather.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.content.DialogInterface;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/** AlertDialogs with rounded panels matching the rest of Chinook. */
public final class AppDialog {
    private AppDialog() {}

    public static AlertDialog.Builder builder(Activity a) {
        return new AlertDialog.Builder(a);
    }

    /** Show a text dialog with rounded, themed chrome. */
    public static AlertDialog showText(Activity a, String title, String body) {
        if (a == null || a.isFinishing()) return null;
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
        scroll.setBackgroundColor(0x00000000);
        scroll.addView(tv);

        AlertDialog d = builder(a)
                .setTitle(title == null ? "" : title)
                .setView(scroll)
                .setPositiveButton("OK", null)
                .create();
        showRounded(d, t);
        return d;
    }

    /** Show a custom-view dialog with rounded, themed chrome. */
    public static AlertDialog showView(Activity a, String title, View content,
                                       String positive, Runnable onPositive) {
        if (a == null || a.isFinishing()) return null;
        ThemeColors t = Prefs.getTheme();
        AlertDialog.Builder b = builder(a).setTitle(title == null ? "" : title).setView(content);
        if (positive != null) {
            b.setPositiveButton(positive, (d, w) -> {
                if (onPositive != null) onPositive.run();
            });
        } else {
            b.setPositiveButton("OK", null);
        }
        AlertDialog d = b.create();
        showRounded(d, t);
        return d;
    }

    public static AlertDialog showMessage(Activity a, String title, String message,
                                          String positive, Runnable onPositive,
                                          String negative, Runnable onNegative) {
        if (a == null || a.isFinishing()) return null;
        ThemeColors t = Prefs.getTheme();
        AlertDialog.Builder b = builder(a)
                .setTitle(title == null ? "" : title)
                .setMessage(message == null ? "" : message);
        if (positive != null) {
            b.setPositiveButton(positive, (d, w) -> {
                if (onPositive != null) onPositive.run();
            });
        }
        if (negative != null) {
            b.setNegativeButton(negative, (d, w) -> {
                if (onNegative != null) onNegative.run();
            });
        }
        AlertDialog d = b.create();
        showRounded(d, t);
        return d;
    }

    public static void showRounded(AlertDialog d, ThemeColors t) {
        if (d == null) return;
        try {
            d.show();
        } catch (Exception ignored) {
            return;
        }
        installKeys(d);
        Window w = d.getWindow();
        if (w == null || t == null) return;
        float dens = w.getContext().getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(t.bg);
        bg.setCornerRadius(18 * dens);
        bg.setStroke(Math.max(1, (int) (1 * dens)), t.bar);
        w.setBackgroundDrawable(bg);
    }

    /**
     * Back / Clear / Esc dismiss on the first press, right soft key presses the positive
     * button, OK does too when focus is on plain text. See {@link DialogKeyPolicy}.
     */
    private static void installKeys(final AlertDialog d) {
        d.setOnKeyListener((dialog, keyCode, event) -> {
            Button pos = d.getButton(DialogInterface.BUTTON_POSITIVE);
            boolean hasPositive = pos != null && pos.getVisibility() == View.VISIBLE && pos.isEnabled();
            View f = d.getCurrentFocus();
            boolean content = f != null && !(f instanceof Button) && !(f instanceof CompoundButton)
                    && !(f instanceof EditText);
            int act = DialogKeyPolicy.decide(keyCode, event.getAction(), event.getRepeatCount(),
                    content, hasPositive);
            switch (act) {
                case DialogKeyPolicy.POSITIVE:
                    pos.performClick();
                    return true;
                case DialogKeyPolicy.BACK:
                    d.onBackPressed();   // honours setCancelable(false)
                    return true;
                case DialogKeyPolicy.CONSUME:
                    return true;
                default:
                    return false;
            }
        });
    }
}
