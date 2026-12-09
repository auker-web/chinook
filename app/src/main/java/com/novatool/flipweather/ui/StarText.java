package com.novatool.flipweather.ui;

import android.text.InputFilter;
import android.text.Spanned;

/** Removes "*" (and the look-alike multiply signs) from text headed for the Place text box. */
public final class StarText {
    private StarText() {}

    public static boolean isStarChar(char c) {
        return c == '*' || c == '\u00d7' || c == 0x2217;
    }

    /** The text without star characters; the same object when there are none. */
    public static CharSequence stripStars(CharSequence s) {
        if (s == null) return null;
        StringBuilder sb = null;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (isStarChar(c)) {
                if (sb == null) sb = new StringBuilder(s.subSequence(0, i));
            } else if (sb != null) {
                sb.append(c);
            }
        }
        return sb == null ? s : sb.toString();
    }

    /**
     * InputFilter backstop: drops "*" from anything inserted into the field (typing, IME commit,
     * paste) and tells {@code onStar} so the screen can switch ZIP/City.
     */
    public static final class StarFilter implements InputFilter {
        public interface OnStar { void onStar(); }
        private final OnStar onStar;

        public StarFilter(OnStar onStar) { this.onStar = onStar; }

        @Override
        public CharSequence filter(CharSequence source, int start, int end, Spanned dest, int dstart, int dend) {
            CharSequence in = source.subSequence(start, end);
            CharSequence out = StarText.stripStars(in);
            if (out == in || out.length() == in.length()) return null; // keep as is
            if (onStar != null) onStar.onStar();
            return out;
        }
    }
}
