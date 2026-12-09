package com.novatool.flipweather.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.widget.EditText;

/**
 * Place screen text box. Reports a physical "*" press that arrives through the input-method
 * path, which the Activity's dispatchKeyEvent never sees:
 * <ul>
 *   <li>{@link #onKeyPreIme}: keys offered to the IME before the window callback;</li>
 *   <li>the {@link InputConnection}: hardware keys the IME sends back with sendKeyEvent, and
 *       "*" the IME commits as text.</li>
 * </ul>
 * The Activity decides what to do (toggle ZIP/City, debounced with its own * handling).
 */
public class StarEditText extends EditText {
    public interface StarListener {
        /** @return true to consume the key */
        boolean onStarKey(KeyEvent event);
        /** The IME put "*" text into the field. */
        void onStarText();
    }

    private StarListener starListener;

    public StarEditText(Context c) { super(c); }
    public StarEditText(Context c, AttributeSet a) { super(c, a); }
    public StarEditText(Context c, AttributeSet a, int d) { super(c, a, d); }

    public void setStarListener(StarListener l) { starListener = l; }

    static boolean isStar(KeyEvent e) {
        if (e == null) return false;
        if (Keys.isStar(e.getKeyCode()) || Keys.isStarEvent(e)) return true;
        int ch = e.getUnicodeChar();
        return ch == '*' || ch == '\u00d7' || ch == 0x2217;
    }

    static boolean hasStar(CharSequence s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '*' || c == '\u00d7' || c == 0x2217) return true;
        }
        return false;
    }

    @Override
    public boolean onKeyPreIme(int keyCode, KeyEvent event) {
        if (starListener != null && isStar(event) && starListener.onStarKey(event)) return true;
        return super.onKeyPreIme(keyCode, event);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (starListener != null && isStar(event) && starListener.onStarKey(event)) return true;
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (starListener != null && isStar(event)) {
            starListener.onStarKey(event);
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
        InputConnection ic = super.onCreateInputConnection(outAttrs);
        if (ic == null) return null;
        return new InputConnectionWrapper(ic, false) {
            @Override
            public boolean sendKeyEvent(KeyEvent event) {
                if (starListener != null && isStar(event)) {
                    starListener.onStarKey(event);
                    return true;
                }
                return super.sendKeyEvent(event);
            }

            @Override
            public boolean commitText(CharSequence text, int newCursorPosition) {
                boolean star = hasStar(text);
                boolean r = super.commitText(star ? StarText.stripStars(text) : text, newCursorPosition);
                if (star && starListener != null) starListener.onStarText();
                return r;
            }

            @Override
            public boolean setComposingText(CharSequence text, int newCursorPosition) {
                boolean star = hasStar(text);
                boolean r = super.setComposingText(star ? StarText.stripStars(text) : text, newCursorPosition);
                if (star && starListener != null) starListener.onStarText();
                return r;
            }
        };
    }
}
