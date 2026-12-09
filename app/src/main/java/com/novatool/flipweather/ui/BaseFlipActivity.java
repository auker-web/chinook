package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;

import com.novatool.flipweather.data.Prefs;
import com.theonionsarewatching.yapchik.SoftkeyConfig;
import com.theonionsarewatching.yapchik.SoftkeyProvider;

public abstract class BaseFlipActivity extends Activity implements SoftkeyProvider {
    private String paintedThemeId;

    /**
     * Softkey bar (yapchik): LEFT runs the same action as the left soft key, RIGHT the same as
     * the right soft key. When the bar is showing, yapchik takes the soft key presses and calls
     * these; with the bar off the keys reach onKeyDown below exactly as before.
     */
    @Override
    public void onCreateSoftkeys(SoftkeyConfig softkeys) {
        softkeys.left(softLeftLabel(), this::onSoftLeft);
        softkeys.right(softRightLabel(), this::onSoftRight);
    }

    /** Label over the left soft key; must match what {@link #onSoftLeft()} does. */
    protected String softLeftLabel() { return "Menu"; }

    /** Label over the right soft key; must match what {@link #onSoftRight()} does. */
    protected String softRightLabel() { return "Back"; }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        SoftkeyBarStyle.watch(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeApplier.apply(this);
        MenuButton.bind(this);
        SoftkeyBarStyle.apply(this);
        String tid = Prefs.themeId();
        if (paintedThemeId == null) {
            paintedThemeId = tid;
        } else if (!tid.equals(paintedThemeId)) {
            paintedThemeId = tid;
            onThemeChanged();
        }
    }

    /** Called when the user changes Appearance while this screen is still alive. */
    protected void onThemeChanged() {}

    protected void onOk() {}

    /** Soft-left opens Menu on every screen (Place included); the Menu screen overrides it to Close. */
    protected void onSoftLeft() {
        openMenu();
    }

    protected void onSoftRight() { finish(); }
    protected void onFlipBack() { finish(); }

    protected void openMenu() {
        if (this instanceof SettingsActivity) return;
        startActivity(new Intent(this, SettingsActivity.class));
    }

    /** Override to enable D-Pad left/right section flipping. Null = disabled. */
    protected SectionNav.Section dpadSection() { return null; }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        SectionNav.Section section = dpadSection();
        if (section != null && SectionNav.handleDpad(this, section, keyCode)) {
            return true;
        }
        // Back, soft keys and # act once per physical press. A held key repeats ACTION_DOWN,
        // which would otherwise close several screens (or reopen Menu) in a row.
        boolean repeat = event != null && event.getRepeatCount() > 0;
        if (Keys.isOk(keyCode)) { onOk(); return true; }
        if (Keys.isSoftLeft(keyCode)) { if (!repeat) onSoftLeft(); return true; }
        if (Keys.isSoftRight(keyCode)) { if (!repeat) onSoftRight(); return true; }
        if (Keys.isBack(keyCode)) { if (!repeat) onFlipBack(); return true; }
        if (Keys.isPound(keyCode) || keyCode == KeyEvent.KEYCODE_MENU) {
            if (!repeat) openMenu();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
