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
        applyFocusChrome(v, focused, dens, t.panel, t.focus);
    }

    /** Focus ring with custom fill colors (e.g. red alert banner). */
    public static void applyFocusChrome(View v, boolean focused, float dens,
                                        int fillNormal, int fillFocused) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(12 * dens);
        if (focused) {
            d.setColor(fillFocused);
            // Thick white ring — Flip screens need a strong edge
            int stroke = Math.max(4, (int) (4.5f * dens));
            d.setStroke(stroke, 0xFFFFFFFF);
        } else {
            d.setColor(fillNormal);
            d.setStroke(Math.max(2, (int) (2 * dens)), 0xFF9AA8B8);
        }
        v.setBackground(d);
    }

    /**
     * Wire a view as a Flip-selectable surface with a reliable focus ring.
     * Always re-paints after requestFocus so an already-focused view still shows the ring.
     */
    public static void bindSelectable(View v, float dens, int fillNormal, int fillFocused,
                                      Runnable onActivate) {
        if (v == null) return;
        v.setFocusable(true);
        v.setFocusableInTouchMode(true);
        v.setClickable(true);
        if (v instanceof ViewGroup) {
            ((ViewGroup) v).setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        }
        applyFocusChrome(v, false, dens, fillNormal, fillFocused);
        v.setOnFocusChangeListener((view, hasFocus) ->
                applyFocusChrome(view, hasFocus, dens, fillNormal, fillFocused));
        if (onActivate != null) {
            v.setOnClickListener(view -> onActivate.run());
            v.setOnKeyListener((view, keyCode, event) -> {
                if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
                if (Keys.isOk(keyCode)) {
                    view.performClick();
                    return true;
                }
                return false;
            });
        }
    }

    /** Request focus and force-paint the ring (handles already-focused case). */
    public static void takeFocus(View v, float dens, int fillNormal, int fillFocused) {
        if (v == null) return;
        v.post(() -> {
            v.requestFocus();
            applyFocusChrome(v, v.hasFocus(), dens, fillNormal, fillFocused);
        });
    }

    public static void takeFocus(View v, float dens) {
        ThemeColors t = Prefs.getTheme();
        takeFocus(v, dens, t.panel, t.focus);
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
        java.util.ArrayList<View> items = new java.util.ArrayList<>();
        collectFocusables(list, items);
        if (items.isEmpty()) return false;

        View focused = list.findFocus();
        int idx = indexOfFocusItem(items, focused);

        if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            int next = idx < 0 ? 0 : idx + 1;
            if (next < items.size()) {
                items.get(next).requestFocus();
                ensureVisible(items.get(next));
                return true;
            }
            return false;
        }
        if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
            int prev = idx < 0 ? items.size() - 1 : idx - 1;
            if (prev >= 0) {
                items.get(prev).requestFocus();
                ensureVisible(items.get(prev));
                return true;
            }
            return false;
        }
        return false;
    }

    private static int indexOfFocusItem(java.util.ArrayList<View> items, View focused) {
        if (focused == null) return -1;
        int direct = items.indexOf(focused);
        if (direct >= 0) return direct;
        for (int i = 0; i < items.size(); i++) {
            View item = items.get(i);
            if (item instanceof ViewGroup && isDescendant((ViewGroup) item, focused)) return i;
        }
        return -1;
    }

    private static void collectFocusables(ViewGroup g, java.util.ArrayList<View> out) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c.getVisibility() != View.VISIBLE) continue;
            if (c.isFocusable()) {
                out.add(c);
            } else if (c instanceof ViewGroup) {
                collectFocusables((ViewGroup) c, out);
            }
        }
    }

    private static View firstFocusable(ViewGroup g) {
        java.util.ArrayList<View> items = new java.util.ArrayList<>();
        collectFocusables(g, items);
        return items.isEmpty() ? null : items.get(0);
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
