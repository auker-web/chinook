package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Intent;
import android.view.KeyEvent;

import com.novatool.flipweather.data.Prefs;

public abstract class BaseFlipActivity extends Activity {
    private String paintedThemeId;

    @Override
    protected void onResume() {
        super.onResume();
        ThemeApplier.apply(this);
        MenuButton.bind(this);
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
