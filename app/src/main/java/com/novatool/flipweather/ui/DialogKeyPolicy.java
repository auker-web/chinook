package com.novatool.flipweather.ui;

/**
 * Key rules shared by every Chinook dialog (pure logic, unit-tested).
 *
 * <ul>
 *   <li>Back, Clear and Escape dismiss a cancelable dialog on the FIRST press (stock dialogs
 *       only honour KEYCODE_BACK, and only on key-up).</li>
 *   <li>Right soft key presses the positive button (Accept, Continue, OK...).</li>
 *   <li>OK presses the positive button only when focus is on plain content such as the scrolled
 *       text, never when it is on a button, radio button or text field.</li>
 * </ul>
 * Actions fire on key-down with repeatCount 0, so a held key never fires twice or leaks into
 * the screen underneath.
 */
public final class DialogKeyPolicy {
    private DialogKeyPolicy() {}

    public static final int PASS = 0;      // let the stock dialog handle it
    public static final int CONSUME = 1;   // swallow, do nothing
    public static final int POSITIVE = 2;  // click the positive button
    public static final int BACK = 3;      // dialog.onBackPressed() (respects setCancelable)

    private static final int ACTION_DOWN = 0; // KeyEvent.ACTION_DOWN

    public static int decide(int keyCode, int action, int repeatCount,
                             boolean focusOnContent, boolean hasPositive) {
        boolean back = Keys.isBack(keyCode);
        boolean softRight = Keys.isSoftRight(keyCode);
        boolean ok = Keys.isOk(keyCode) && focusOnContent && hasPositive;
        if (!back && !softRight && !ok) return PASS;
        if (action != ACTION_DOWN) return PASS;      // key-up: nothing left to do
        if (repeatCount > 0) return CONSUME;         // held key: never fire twice
        if (back) return BACK;
        return hasPositive ? POSITIVE : BACK;
    }
}
