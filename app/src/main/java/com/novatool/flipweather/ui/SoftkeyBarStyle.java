package com.novatool.flipweather.ui;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.model.ThemeColors;
import com.theonionsarewatching.yapchik.SoftkeyBar;
import com.theonionsarewatching.yapchik.Yapchik;
import com.theonionsarewatching.yapchik.YapchikStyle;

/**
 * Keeps the yapchik softkey bar (Menu / Back labels over the two soft keys) in Chinook's
 * small-text look and the current color theme, and keeps it out of D-pad focus.
 */
public final class SoftkeyBarStyle {
    private SoftkeyBarStyle() {}

    /** Bar size and text: matches the 12sp hint lines. Call once at startup. */
    public static void init() {
        YapchikStyle s = Yapchik.INSTANCE.getStyle();
        s.setHeightDp(26);
        s.setTextSizeSp(12f);
        s.setBold(true);
        s.setHorizontalPaddingDp(8);
        // Chinook's phones have no on-screen navigation bar; never touch system bars.
        Yapchik.INSTANCE.setNavigationBarPolicy(Yapchik.NavBarPolicy.LEAVE_ALONE);
        applyThemeColors(Prefs.getTheme());
    }

    static void applyThemeColors(ThemeColors t) {
        YapchikStyle s = Yapchik.INSTANCE.getStyle();
        s.setBackgroundColor(t.bar);
        s.setTextColor(t.text);
        s.setPressedTextColor(t.accent);
        s.setDividerColor((t.dim & 0x00FFFFFF) | 0x55000000);
    }

    /** Watch the content frame so a bar added later (mode changed, screen resumed) is styled too. */
    static void watch(final Activity a) {
        View content = a.findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup)) return;
        ((ViewGroup) content).setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
            @Override public void onChildViewAdded(View parent, View child) {
                if (child instanceof SoftkeyBar) paint(child, Prefs.getTheme());
            }
            @Override public void onChildViewRemoved(View parent, View child) {}
        });
        apply(a);
    }

    /** Re-color an already visible bar (e.g. after Appearance changes). */
    static void apply(Activity a) {
        ThemeColors t = Prefs.getTheme();
        applyThemeColors(t);
        View content = a.findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup)) return;
        ViewGroup g = (ViewGroup) content;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c instanceof SoftkeyBar) paint(c, t);
        }
    }

    private static void paint(View v, ThemeColors t) {
        // The bar's labels are clickable for touch phones; on a D-pad phone a clickable view
        // would also take focus, so focus could land on "Menu" / "Back". Never let it.
        v.setFocusable(false);
        if (v instanceof TextView) {
            ((TextView) v).setTextColor(t.text);
        } else if (v instanceof SoftkeyBar) {
            v.setBackgroundColor(t.bar);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            if (v instanceof SoftkeyBar && g.getChildCount() > 0 && !(g.getChildAt(0) instanceof ViewGroup)) {
                g.getChildAt(0).setBackgroundColor((t.dim & 0x00FFFFFF) | 0x55000000); // top hairline
            }
            g.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
            for (int i = 0; i < g.getChildCount(); i++) paint(g.getChildAt(i), t);
        }
    }
}
