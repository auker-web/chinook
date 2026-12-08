package com.novatool.flipweather.ui;

import android.view.KeyEvent;

import com.theonionsarewatching.yapchik.KeyProfile;
import com.theonionsarewatching.yapchik.ReservedKeys;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Which physical keys the softkey bar (yapchik) may take. Only the two soft keys: yapchik's
 * default "universal" layout also grabs the dedicated Menu key as a left soft key, which would
 * stop that key opening Menu (on Place it would switch ZIP/City, on Menu it would close it).
 * Chinook's own handling of Menu, #, Back, Clear, Call/End, D-pad, OK and digits is untouched.
 */
public final class SoftkeyKeys {
    private SoftkeyKeys() {}

    /** Same keys {@link Keys#isSoftLeft} / {@link Keys#isSoftRight} treat as soft keys, minus Call/End. */
    private static final int[] LEFT = {KeyEvent.KEYCODE_SOFT_LEFT, KeyEvent.KEYCODE_F1};
    private static final int[] RIGHT = {KeyEvent.KEYCODE_SOFT_RIGHT, KeyEvent.KEYCODE_F2};

    /** Keys that must never be bar keys, whatever a layout says. */
    static boolean isNeverBarKey(int code) {
        return code == KeyEvent.KEYCODE_MENU
                || code == KeyEvent.KEYCODE_BACK
                || Keys.isPound(code)
                || Keys.isStar(code)
                || ReservedKeys.isReserved(code);
    }

    /** Drops Menu, Back, # , *, D-pad, digits and other normal keys from a candidate set. */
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

    /** The one layout Chinook uses. Vendor-named soft keys (MULTIFUNC_*) are looked up on this device. */
    public static KeyProfile profile() {
        return new KeyProfile("chinook", "Chinook soft keys",
                leftKeys(KeyProfile.resolveNames("MULTIFUNC_LEFT")),
                rightKeys(KeyProfile.resolveNames("MULTIFUNC_RIGHT")));
    }
}
