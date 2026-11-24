package com.novatool.flipweather.ui;

import android.view.KeyEvent;

/** Physical-key helpers for Kyocera Flip / E4830 remotes. */
public final class Keys {
    private Keys() {}

    public static boolean isOk(int code) {
        return code == KeyEvent.KEYCODE_ENTER
                || code == KeyEvent.KEYCODE_DPAD_CENTER
                || code == KeyEvent.KEYCODE_BUTTON_A
                || code == KeyEvent.KEYCODE_NUMPAD_ENTER;
    }

    public static boolean isBack(int code) {
        return code == KeyEvent.KEYCODE_BACK
                || code == KeyEvent.KEYCODE_ESCAPE
                || code == KeyEvent.KEYCODE_CLEAR;
    }

    public static boolean isSoftLeft(int code) {
        return code == KeyEvent.KEYCODE_SOFT_LEFT
                || code == KeyEvent.KEYCODE_F1
                || code == KeyEvent.KEYCODE_CALL;
    }

    public static boolean isSoftRight(int code) {
        return code == KeyEvent.KEYCODE_SOFT_RIGHT
                || code == KeyEvent.KEYCODE_F2
                || code == KeyEvent.KEYCODE_ENDCALL;
    }

    /** Star / * — E4830 firmware varies; also accept numpad multiply. */
    public static boolean isStar(int code) {
        return code == KeyEvent.KEYCODE_STAR
                || code == KeyEvent.KEYCODE_NUMPAD_MULTIPLY;
    }

    public static boolean isStarEvent(KeyEvent event) {
        if (event == null) return false;
        if (isStar(event.getKeyCode())) return true;
        int ch = event.getUnicodeChar();
        if (ch == '*' || ch == '×' || ch == 0x2217) return true;
        char label = event.getDisplayLabel();
        return label == '*' || label == '×';
    }

    public static boolean isPound(int code) {
        return code == KeyEvent.KEYCODE_POUND || code == KeyEvent.KEYCODE_NUMPAD_EQUALS;
    }

    public static int digitOf(int code) {
        if (code >= KeyEvent.KEYCODE_0 && code <= KeyEvent.KEYCODE_9) return code - KeyEvent.KEYCODE_0;
        if (code >= KeyEvent.KEYCODE_NUMPAD_0 && code <= KeyEvent.KEYCODE_NUMPAD_9)
            return code - KeyEvent.KEYCODE_NUMPAD_0;
        return -1;
    }

    public static final String[] MULTITAP = {
            " 0", "1.,?!-", "abc2", "def3", "ghi4", "jkl5", "mno6", "pqrs7", "tuv8", "wxyz9"
    };
}
