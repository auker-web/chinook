package com.novatool.flipweather.ui;

import android.app.Activity;
import android.view.KeyEvent;

public abstract class BaseFlipActivity extends Activity {
    @Override
    protected void onResume() {
        super.onResume();
        ThemeApplier.apply(this);
    }

    protected void onOk() {}
    protected void onSoftLeft() {}
    protected void onSoftRight() { finish(); }
    protected void onFlipBack() { finish(); }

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
        return super.onKeyDown(keyCode, event);
    }
}
