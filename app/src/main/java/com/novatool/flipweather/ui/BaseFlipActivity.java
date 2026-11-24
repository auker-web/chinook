package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.view.KeyEvent;

public abstract class BaseFlipActivity extends Activity {
    @Override
    protected void onResume() {
        super.onResume();
        ThemeApplier.apply(this);
        MenuButton.bind(this);
        // One-time tip when running on cellular (Wi‑Fi often works; mobile may be blocked)
        MobileDataTip.maybeShow(this, false);
    }

    protected void onOk() {}

    /** Soft-left opens Menu unless a screen overrides (e.g. Place search). */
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
        if (Keys.isOk(keyCode)) { onOk(); return true; }
        if (Keys.isSoftLeft(keyCode)) { onSoftLeft(); return true; }
        if (Keys.isSoftRight(keyCode)) { onSoftRight(); return true; }
        if (Keys.isBack(keyCode)) { onFlipBack(); return true; }
        if (Keys.isPound(keyCode) || keyCode == KeyEvent.KEYCODE_MENU) {
            openMenu();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
