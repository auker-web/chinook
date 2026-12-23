package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.novatool.flipweather.model.ThemeColors;

import org.junit.Test;

public class HeaderContrastTest {
    @Test public void whiteTextContrastsWithEveryThemeHeader() {
        for (ThemeColors t : ThemeColors.all()) {
            int bar = LayoutChrome.headerBar(t.accent);
            assertTrue(t.id + " white", LayoutChrome.contrast(0xFFFFFFFF, bar) >= LayoutChrome.MIN_CONTRAST);
        }
    }

    @Test public void navyKeepsTheChosenDarkenedAccent() {
        assertEquals(LayoutChrome.darken(ThemeColors.navy().accent, 0.45f),
                LayoutChrome.headerBar(ThemeColors.navy().accent));
    }
}
