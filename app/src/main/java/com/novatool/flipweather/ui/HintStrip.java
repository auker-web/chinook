package com.novatool.flipweather.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** High-contrast black tip strips for Flip users (exit, menu, scroll). */
public final class HintStrip {
    private HintStrip() {}

    public static TextView bar(Context c, String text) {
        TextView tv = new TextView(c);
        tv.setBackgroundColor(0xFF000000);
        tv.setTextColor(0xFFFFFFFF);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        float dens = c.getResources().getDisplayMetrics().density;
        int pad = Math.max(8, (int) (10 * dens));
        tv.setPadding(pad, pad, pad, pad);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return tv;
    }

    /** Compact two-line tip box (e.g. Press # / for Menu). */
    public static TextView tipBox(Context c, String line1, String line2) {
        TextView tv = new TextView(c);
        tv.setBackgroundColor(0xFF000000);
        tv.setTextColor(0xFFFFFFFF);
        tv.setText(line2 == null || line2.length() == 0 ? line1 : line1 + "\n" + line2);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        float dens = c.getResources().getDisplayMetrics().density;
        int padH = Math.max(6, (int) (8 * dens));
        int padV = Math.max(4, (int) (5 * dens));
        tv.setPadding(padH, padV, padH, padV);
        tv.setMinWidth((int) (64 * dens));
        return tv;
    }
}
