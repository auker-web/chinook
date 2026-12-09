package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StarTextTest {
    @Test public void stripsStarsOnly() {
        assertEquals("", StarText.stripStars("*"));
        assertEquals("54457", StarText.stripStars("*544*57*"));
        assertEquals("Nekoosa", StarText.stripStars("Ne*koosa"));
        assertEquals("ab", StarText.stripStars("a\u00d7b\u2217"));
    }

    @Test public void unchangedTextIsReturnedAsIs() {
        String s = "Nekoosa";
        assertSame(s, StarText.stripStars(s));
        assertEquals(null, StarText.stripStars(null));
    }

    @Test public void detectsStarChars() {
        assertTrue(StarText.isStarChar('*'));
        assertTrue(StarText.isStarChar('\u00d7'));
        assertFalse(StarText.isStarChar('5'));
        assertFalse(StarText.isStarChar('#'));
    }

    @Test public void filterDropsStarAndReportsIt() {
        int[] calls = {0};
        StarText.StarFilter f = new StarText.StarFilter(() -> calls[0]++);
        assertEquals(null, f.filter("54457", 0, 5, null, 0, 0));
        assertEquals(0, calls[0]);
        assertEquals("", f.filter("*", 0, 1, null, 0, 0).toString());
        assertEquals("12", f.filter("1*2", 0, 3, null, 0, 0).toString());
        assertEquals("ab", f.filter("xa*by", 1, 4, null, 0, 0).toString());
        assertEquals(3, calls[0]);
    }
}
