package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;

import android.view.KeyEvent;

import org.junit.Test;

public class DialogKeyPolicyTest {
    private static final int DOWN = KeyEvent.ACTION_DOWN;
    private static final int UP = KeyEvent.ACTION_UP;

    private static int d(int key, int action, int repeat, boolean content, boolean pos) {
        return DialogKeyPolicy.decide(key, action, repeat, content, pos);
    }

    @Test public void backClearEscapeDismissOnFirstPress() {
        for (int k : new int[]{KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_CLEAR, KeyEvent.KEYCODE_ESCAPE}) {
            assertEquals(DialogKeyPolicy.BACK, d(k, DOWN, 0, false, true));
            assertEquals(DialogKeyPolicy.BACK, d(k, DOWN, 0, true, false));
        }
    }

    @Test public void heldBackNeverFiresTwice() {
        assertEquals(DialogKeyPolicy.CONSUME, d(KeyEvent.KEYCODE_BACK, DOWN, 1, true, true));
        assertEquals(DialogKeyPolicy.CONSUME, d(KeyEvent.KEYCODE_SOFT_RIGHT, DOWN, 3, true, true));
    }

    @Test public void keyUpIsLeftToTheStockDialog() {
        assertEquals(DialogKeyPolicy.PASS, d(KeyEvent.KEYCODE_BACK, UP, 0, true, true));
        assertEquals(DialogKeyPolicy.PASS, d(KeyEvent.KEYCODE_SOFT_RIGHT, UP, 0, true, true));
        assertEquals(DialogKeyPolicy.PASS, d(KeyEvent.KEYCODE_DPAD_CENTER, UP, 0, true, true));
    }

    @Test public void rightSoftKeyAcceptsWhenThereIsAPositiveButton() {
        for (int k : new int[]{KeyEvent.KEYCODE_SOFT_RIGHT, KeyEvent.KEYCODE_F2, KeyEvent.KEYCODE_ENDCALL}) {
            assertEquals(DialogKeyPolicy.POSITIVE, d(k, DOWN, 0, false, true));
        }
    }

    @Test public void rightSoftKeyActsLikeBackWithoutPositiveButton() {
        assertEquals(DialogKeyPolicy.BACK, d(KeyEvent.KEYCODE_SOFT_RIGHT, DOWN, 0, false, false));
    }

    @Test public void okAcceptsOnlyWhenFocusIsPlainContent() {
        assertEquals(DialogKeyPolicy.POSITIVE, d(KeyEvent.KEYCODE_DPAD_CENTER, DOWN, 0, true, true));
        assertEquals(DialogKeyPolicy.POSITIVE, d(KeyEvent.KEYCODE_ENTER, DOWN, 0, true, true));
        // focus on a button / radio / text field: the widget handles OK itself
        assertEquals(DialogKeyPolicy.PASS, d(KeyEvent.KEYCODE_DPAD_CENTER, DOWN, 0, false, true));
        // nothing to accept
        assertEquals(DialogKeyPolicy.PASS, d(KeyEvent.KEYCODE_DPAD_CENTER, DOWN, 0, true, false));
    }

    @Test public void otherKeysAreUntouched() {
        assertEquals(DialogKeyPolicy.PASS, d(KeyEvent.KEYCODE_DPAD_DOWN, DOWN, 0, true, true));
        assertEquals(DialogKeyPolicy.PASS, d(KeyEvent.KEYCODE_SOFT_LEFT, DOWN, 0, true, true));
        assertEquals(DialogKeyPolicy.PASS, d(KeyEvent.KEYCODE_POUND, DOWN, 0, true, true));
        assertEquals(DialogKeyPolicy.PASS, d(KeyEvent.KEYCODE_3, DOWN, 0, true, true));
    }
}
