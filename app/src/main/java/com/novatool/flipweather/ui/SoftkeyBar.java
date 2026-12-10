package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.novatool.flipweather.R;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/**
 * The label bar at the bottom of the screen: the left label sits over the left soft key and the
 * right label over the right soft key. It only shows what the keys do; the keys themselves are
 * handled by {@link BaseFlipActivity}. It never takes D-pad focus.
 */
public final class SoftkeyBar extends LinearLayout {
    static final int HEIGHT_DP = 26;
    static final float TEXT_SP = 12f;
    static final int SIDE_PADDING_DP = 8;

    private final TextView left;
    private final TextView right;
    private int pressedSide;
    private ThemeColors colors;

    public SoftkeyBar(Context ctx) {
        super(ctx);
        setId(R.id.softkeyBar);
        setOrientation(HORIZONTAL);
        setFocusable(false);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        left = label(ctx, Gravity.START | Gravity.CENTER_VERTICAL);
        right = label(ctx, Gravity.END | Gravity.CENTER_VERTICAL);
        addView(left, new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        addView(right, new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
    }

    private static TextView label(Context ctx, int gravity) {
        TextView tv = new TextView(ctx);
        int pad = (int) (SIDE_PADDING_DP * ctx.getResources().getDisplayMetrics().density);
        tv.setPadding(pad, 0, pad, 0);
        tv.setGravity(gravity);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SP);
        // Medium weight: reads as bold at 12sp on a 120 dpi screen without the strokes running together.
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setFocusable(false);
        tv.setIncludeFontPadding(true);
        return tv;
    }

    /** Touch phones: tapping a label does what its soft key does. Labels still never take focus. */
    void setActions(View.OnClickListener onLeft, View.OnClickListener onRight) {
        left.setOnClickListener(onLeft);
        right.setOnClickListener(onRight);
        left.setFocusable(false);
        right.setFocusable(false);
    }

    void setLabels(String leftText, String rightText) {
        left.setText(leftText);
        right.setText(rightText);
    }

    void setColors(ThemeColors t) {
        colors = t;
        setBackgroundColor(t.bar);
        paintLabels();
    }

    /** -1 left, +1 right, 0 none: the label of a held soft key shows in the accent color. */
    void setPressedSide(int side) {
        if (pressedSide == side) return;
        pressedSide = side;
        paintLabels();
    }

    private void paintLabels() {
        if (colors == null) return;
        left.setTextColor(pressedSide < 0 ? colors.accent : colors.text);
        right.setTextColor(pressedSide > 0 ? colors.accent : colors.text);
    }

    String leftText() { return left.getText().toString(); }
    String rightText() { return right.getText().toString(); }

    static int heightPx(Context ctx) {
        return (int) (HEIGHT_DP * ctx.getResources().getDisplayMetrics().density);
    }

    // ---- placing the bar on a screen ----

    /** The bar on this screen, or null when none is showing. */
    static SoftkeyBar find(Activity a) {
        View v = a.findViewById(R.id.softkeyBar);
        return v instanceof SoftkeyBar ? (SoftkeyBar) v : null;
    }

    /**
     * Shows, updates or removes the bar so it matches the current mode. The screen's own layout
     * gets extra bottom padding the height of the bar, so nothing is hidden behind it.
     */
    static SoftkeyBar sync(Activity a, boolean wanted, String leftText, String rightText) {
        View content = a.findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) return null;
        FrameLayout frame = (FrameLayout) content;
        SoftkeyBar bar = find(a);
        View page = firstPage(frame);
        if (!wanted) {
            if (bar != null) frame.removeView(bar);
            if (page != null) setBarPadding(page, 0);
            return null;
        }
        if (page == null) return null; // nothing on screen yet
        int h = heightPx(a);
        if (bar == null) {
            bar = new SoftkeyBar(a);
            frame.addView(bar, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, h, Gravity.BOTTOM));
        } else if (frame.indexOfChild(bar) != frame.getChildCount() - 1) {
            bar.bringToFront();
        }
        bar.setLabels(leftText, rightText);
        bar.setColors(Prefs.getTheme());
        setBarPadding(page, h);
        return bar;
    }

    private static View firstPage(FrameLayout frame) {
        for (int i = 0; i < frame.getChildCount(); i++) {
            View c = frame.getChildAt(i);
            if (!(c instanceof SoftkeyBar)) return c;
        }
        return null;
    }

    /** Adds {@code extra} px to the page's own bottom padding (remembered the first time). */
    private static void setBarPadding(View page, int extra) {
        Object tag = page.getTag(R.id.softkeyBarPadding);
        int own;
        if (tag instanceof Integer) {
            own = (Integer) tag;
        } else {
            own = page.getPaddingBottom();
            page.setTag(R.id.softkeyBarPadding, own);
        }
        int want = own + extra;
        if (page.getPaddingBottom() != want) {
            page.setPadding(page.getPaddingLeft(), page.getPaddingTop(), page.getPaddingRight(), want);
        }
    }
}
