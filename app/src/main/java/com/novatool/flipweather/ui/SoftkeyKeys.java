package com.novatool.flipweather.ui;

import android.view.KeyEvent;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Which physical keys the softkey bar takes while it is showing: only the two soft keys.
 * The dedicated Menu key is never a bar key, so it keeps opening Menu everywhere.
 * Chinook's own handling of Menu, #, Back, Clear, Call/End, D-pad, OK and digits is untouched.
 */
public final class SoftkeyKeys {
    private SoftkeyKeys() {}

    /** Same keys {@link Keys#isSoftLeft} / {@link Keys#isSoftRight} treat as soft keys, minus Call/End. */
    private static final int[] LEFT = {KeyEvent.KEYCODE_SOFT_LEFT, KeyEvent.KEYCODE_F1};
    private static final int[] RIGHT = {KeyEvent.KEYCODE_SOFT_RIGHT, KeyEvent.KEYCODE_F2};

    private static Set<Integer> left;
    private static Set<Integer> right;

    /** Keys that must never be bar keys, whatever a device reports. */
    static boolean isNeverBarKey(int code) {
        return code == KeyEvent.KEYCODE_MENU
                || code == KeyEvent.KEYCODE_BACK
                || Keys.isPound(code)
                || Keys.isStar(code)
                || Keys.isOk(code)
                || Keys.isBack(code)
                || Keys.digitOf(code) >= 0
                || code == KeyEvent.KEYCODE_DPAD_UP
                || code == KeyEvent.KEYCODE_DPAD_DOWN
                || code == KeyEvent.KEYCODE_DPAD_LEFT
                || code == KeyEvent.KEYCODE_DPAD_RIGHT
                || code == KeyEvent.KEYCODE_CALL
                || code == KeyEvent.KEYCODE_ENDCALL
                || code == KeyEvent.KEYCODE_DEL
                || code == KeyEvent.KEYCODE_HOME
                || code == KeyEvent.KEYCODE_POWER
                || code == KeyEvent.KEYCODE_VOLUME_UP
                || code == KeyEvent.KEYCODE_VOLUME_DOWN;
    }

    /** Drops Menu, Back, #, *, D-pad, digits and other normal keys from a candidate set. */
    static Set<Integer> sanitize(Collection<Integer> codes) {
        Set<Integer> out = new LinkedHashSet<>();
        for (Integer c : codes) {
            if (c != null && c != KeyEvent.KEYCODE_UNKNOWN && !isNeverBarKey(c)) out.add(c);
        }
        return out;
    }

    static Set<Integer> leftKeys(Collection<Integer> vendorExtras) {
        Set<Integer> s = new LinkedHashSet<>();
        for (int c : LEFT) s.add(c);
        s.addAll(vendorExtras);
        return sanitize(s);
    }

    static Set<Integer> rightKeys(Collection<Integer> vendorExtras) {
        Set<Integer> s = new LinkedHashSet<>();
        for (int c : RIGHT) s.add(c);
        s.addAll(vendorExtras);
        return sanitize(s);
    }

    /** A vendor key code by its KEYCODE_ name on this device (some keypad phones add soft keys this way). */
    static Set<Integer> vendorCode(String name) {
        int code;
        try {
            code = KeyEvent.keyCodeFromString("KEYCODE_" + name);
        } catch (RuntimeException e) {
            code = KeyEvent.KEYCODE_UNKNOWN;
        }
        if (code == KeyEvent.KEYCODE_UNKNOWN) return Collections.emptySet();
        return Collections.singleton(code);
    }

    /** -1 for a left bar key, +1 for a right bar key, 0 for any other key. */
    static int side(int code) {
        if (left == null) {
            left = leftKeys(vendorCode("MULTIFUNC_LEFT"));
            right = rightKeys(vendorCode("MULTIFUNC_RIGHT"));
        }
        if (left.contains(code)) return -1;
        if (right.contains(code)) return 1;
        return 0;
    }
}
