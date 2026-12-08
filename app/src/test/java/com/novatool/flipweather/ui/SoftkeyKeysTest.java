package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;

/** The softkey bar may only ever take the two soft keys; Menu and every other key stay Chinook's. */
public class SoftkeyKeysTest {
    private static final Set<Integer> NONE = Collections.emptySet();

    @Test public void menuKeyIsNeverABarKey() {
        assertFalse(SoftkeyKeys.leftKeys(NONE).contains(KeyEvent.KEYCODE_MENU));
        assertFalse(SoftkeyKeys.rightKeys(NONE).contains(KeyEvent.KEYCODE_MENU));
        // even if a vendor list tried to add it
        assertFalse(SoftkeyKeys.leftKeys(Arrays.asList(KeyEvent.KEYCODE_MENU)).contains(KeyEvent.KEYCODE_MENU));
        assertFalse(SoftkeyKeys.rightKeys(Arrays.asList(KeyEvent.KEYCODE_MENU)).contains(KeyEvent.KEYCODE_MENU));
    }

    @Test public void softKeysAreBarKeys() {
        Set<Integer> l = SoftkeyKeys.leftKeys(NONE);
        Set<Integer> r = SoftkeyKeys.rightKeys(NONE);
        assertTrue(l.contains(KeyEvent.KEYCODE_SOFT_LEFT));
        assertTrue(l.contains(KeyEvent.KEYCODE_F1));
        assertTrue(r.contains(KeyEvent.KEYCODE_SOFT_RIGHT));
        assertTrue(r.contains(KeyEvent.KEYCODE_F2));
        assertEquals(2, l.size());
        assertEquals(2, r.size());
    }

    @Test public void everyBarKeyIsAlsoASoftKeyForChinook() {
        for (int c : SoftkeyKeys.leftKeys(NONE)) assertTrue(Keys.isSoftLeft(c));
        for (int c : SoftkeyKeys.rightKeys(NONE)) assertTrue(Keys.isSoftRight(c));
    }

    @Test public void nonSoftKeysAreFilteredOut() {
        int[] normal = {
                KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_POUND, KeyEvent.KEYCODE_STAR,
                KeyEvent.KEYCODE_NUMPAD_MULTIPLY, KeyEvent.KEYCODE_NUMPAD_EQUALS,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_CLEAR, KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_CALL, KeyEvent.KEYCODE_ENDCALL,
                KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_UNKNOWN
        };
        for (int c : normal) {
            assertTrue("sanitize should drop " + c, SoftkeyKeys.sanitize(Arrays.asList(c)).isEmpty());
        }
    }

    @Test public void vendorSoftKeyCodesPassThrough() {
        // an unlisted vendor code (e.g. 139 / 140 on some keypad phones) is allowed
        Set<Integer> l = SoftkeyKeys.leftKeys(Arrays.asList(139));
        assertTrue(l.contains(139));
    }
}
