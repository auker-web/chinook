package com.novatool.flipweather.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import org.junit.Test;

public class KeysTest {
    @Test public void backFamily() {
        assertTrue(Keys.isBack(KeyEvent.KEYCODE_BACK));
        assertTrue(Keys.isBack(KeyEvent.KEYCODE_CLEAR));
        assertTrue(Keys.isBack(KeyEvent.KEYCODE_ESCAPE));
        assertFalse(Keys.isBack(KeyEvent.KEYCODE_DPAD_CENTER));
    }

    @Test public void softRightFamily() {
        assertTrue(Keys.isSoftRight(KeyEvent.KEYCODE_SOFT_RIGHT));
        assertTrue(Keys.isSoftRight(KeyEvent.KEYCODE_F2));
        assertTrue(Keys.isSoftRight(KeyEvent.KEYCODE_ENDCALL));
        assertFalse(Keys.isSoftRight(KeyEvent.KEYCODE_SOFT_LEFT));
    }

    @Test public void okFamily() {
        assertTrue(Keys.isOk(KeyEvent.KEYCODE_DPAD_CENTER));
        assertTrue(Keys.isOk(KeyEvent.KEYCODE_ENTER));
        assertFalse(Keys.isOk(KeyEvent.KEYCODE_BACK));
    }
}
