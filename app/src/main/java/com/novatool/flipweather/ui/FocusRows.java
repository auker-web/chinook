package com.novatool.flipweather.ui;

import android.app.Activity;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;

/** Focusable forecast rows for Flip D-Pad ↑↓ + OK. */
public final class FocusRows {
    private FocusRows() {}

    public static LinearLayout row(Activity a, final Runnable onOpen) {
        final LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setClickable(true);
        final float dens = a.getResources().getDisplayMetrics().density;
        applyFocusChrome(row, false, dens);
        int pad = Math.max(8, (int) (10 * dens));
        row.setPadding(pad, pad, pad, pad);
        row.setMinimumHeight((int) (48 * dens));
        row.setOnClickListener(v -> {
            if (onOpen != null) onOpen.run();
        });
        // Default listener paints the ring; callers should use decorateFocus() so the ring stays.
        row.setOnFocusChangeListener((v, hasFocus) -> {
            applyFocusChrome(v, hasFocus, dens);
            if (hasFocus) ensureVisible(v);
        });
        row.setOnKeyListener((v, keyCode, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (Keys.isOk(keyCode)) {
                v.performClick();
                return true;
            }
            return false;
        });
        return row;
    }

    /**
     * Attach extra focus behavior without dropping the highlight ring.
     * Days/Hourly previously replaced the listener and lost the ring.
     */
    public static void decorateFocus(View row, float dens, View.OnFocusChangeListener extra) {
        row.setOnFocusChangeListener((v, hasFocus) -> {
            applyFocusChrome(v, hasFocus, dens);
            if (hasFocus) ensureVisible(v);
            if (extra != null) extra.onFocusChange(v, hasFocus);
        });
    }

    /** High-contrast focus ring — thick bright outline Flip users can see. */
    public static void applyFocusChrome(View v, boolean focused, float dens) {
        ThemeColors t = Prefs.getTheme();
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(12 * dens);
        if (focused) {
            d.setColor(t.focus);
            // Outer ring: bright white so it reads on every theme
            int stroke = Math.max(3, (int) (3.5f * dens));
            d.setStroke(stroke, 0xFFFFFFFF);
        } else {
            d.setColor(t.panel);
            d.setStroke(Math.max(1, (int) dens), t.bar);
        }
        v.setBackground(d);
    }

    public static void ensureVisible(View v) {
        if (v == null) return;
        v.post(() -> {
            ScrollView scroll = findScrollParent(v);
            if (scroll == null) return;
            Rect r = new Rect();
            v.getDrawingRect(r);
            scroll.offsetDescendantRectToMyCoords(v, r);
            int top = r.top;
            int bottom = r.bottom;
            int svTop = scroll.getScrollY();
            int svBottom = svTop + scroll.getHeight();
            if (top < svTop) {
                scroll.smoothScrollTo(0, top);
            } else if (bottom > svBottom) {
                scroll.smoothScrollTo(0, bottom - scroll.getHeight());
            }
        });
    }

    private static ScrollView findScrollParent(View v) {
        ViewParent p = v.getParent();
        while (p != null) {
            if (p instanceof ScrollView) return (ScrollView) p;
            p = p.getParent();
        }
        return null;
    }

    /** Prefer moving focus inside a list container; returns true if handled. */
    public static boolean moveFocus(ViewGroup list, int keyCode) {
        if (list == null) return false;
        View focused = list.findFocus();
        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            View next = focused == null ? firstFocusable(list) : focused.focusSearch(View.FOCUS_DOWN);
            if (next != null && isDescendant(list, next)) {
                next.requestFocus();
                return true;
            }
            if (focused == null) {
                View f = firstFocusable(list);
                if (f != null) { f.requestFocus(); return true; }
            }
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
            View prev = focused == null ? null : focused.focusSearch(View.FOCUS_UP);
            if (prev != null && isDescendant(list, prev)) {
                prev.requestFocus();
                return true;
            }
        }
        return false;
    }

    private static View firstFocusable(ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c.isFocusable() && c.getVisibility() == View.VISIBLE) return c;
            if (c instanceof ViewGroup) {
                View nested = firstFocusable((ViewGroup) c);
                if (nested != null) return nested;
            }
        }
        return null;
    }

    private static boolean isDescendant(ViewGroup root, View child) {
        ViewParent p = child.getParent();
        while (p != null) {
            if (p == root) return true;
            p = p.getParent();
        }
        return false;
    }
}
