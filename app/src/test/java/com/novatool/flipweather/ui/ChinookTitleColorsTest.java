package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.novatool.flipweather.model.ThemeColors;

import org.junit.Test;

public class ChinookTitleColorsTest {
    @Test public void oneColorPerLetter() {
        assertEquals("Chinook".length(), LayoutChrome.CHINOOK_COLORS.length);
    }

    @Test public void lettersAreAllDifferentColors() {
        for (int i = 0; i < LayoutChrome.CHINOOK_COLORS.length; i++)
            for (int j = i + 1; j < LayoutChrome.CHINOOK_COLORS.length; j++)
                assertTrue(LayoutChrome.CHINOOK_COLORS[i] != LayoutChrome.CHINOOK_COLORS[j]);
    }

    @Test public void everyLetterAndWhiteTextContrastWithEveryThemeHeader() {
        for (ThemeColors t : ThemeColors.all()) {
            int bar = LayoutChrome.headerBar(t.accent);
            for (int c : LayoutChrome.CHINOOK_COLORS)
                assertTrue(t.id + " " + Integer.toHexString(c) + " contrast " + LayoutChrome.contrast(c, bar),
                        LayoutChrome.contrast(c, bar) >= LayoutChrome.MIN_CONTRAST);
            assertTrue(t.id + " white", LayoutChrome.contrast(0xFFFFFFFF, bar) >= 4.5);
        }
    }

    @Test public void navyKeepsTheChosenDarkenedAccent() {
        assertEquals(LayoutChrome.darken(ThemeColors.navy().accent, 0.45f),
                LayoutChrome.headerBar(ThemeColors.navy().accent));
    }
}
