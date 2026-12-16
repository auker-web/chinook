package com.novatool.flipweather.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;

import com.novatool.flipweather.data.Prefs;

public abstract class BaseFlipActivity extends Activity {
    private String paintedThemeId;

    /** Tiny screens get a slightly smaller effective density so more fits; others are unchanged. */
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(AdaptiveDensity.wrap(base));
    }

    /**
     * Softkey bar: shows what the two soft keys do. While it is showing, the soft keys run
     * {@link #onSoftLeft()} / {@link #onSoftRight()} before any view sees them; with the bar off
     * they reach onKeyDown below. Either way they do the same thing.
     */
    protected boolean softkeyBarAllowed() { return true; }

    /** Puts the bar on, updates it, or takes it off to match Menu &gt; Softkey bar. */
    protected void syncSoftkeyBar() {
        boolean wanted = softkeyBarAllowed() && Prefs.softkeyMode().showsOn(this);
        SoftkeyBar bar = SoftkeyBar.sync(this, wanted, softLeftLabel(), softRightLabel());
        if (bar != null) bar.setActions(v -> onSoftLeft(), v -> onSoftRight());
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        SoftkeyBar bar = SoftkeyBar.find(this);
        int side = bar != null && bar.isShown() ? SoftkeyKeys.side(event.getKeyCode()) : 0;
        if (side != 0) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                bar.setPressedSide(side);
                if (event.getRepeatCount() == 0) {
                    if (side < 0) onSoftLeft(); else onSoftRight();
                }
            } else if (event.getAction() == KeyEvent.ACTION_UP) {
                bar.setPressedSide(0);
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    /** Label over the left soft key; must match what {@link #onSoftLeft()} does. */
    protected String softLeftLabel() { return "Menu"; }

    /** Label over the right soft key; must match what {@link #onSoftRight()} does. */
    protected String softRightLabel() { return "Back"; }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        syncSoftkeyBar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeApplier.apply(this);
        MenuButton.bind(this);
        LayoutChrome.apply(this);
        syncSoftkeyBar();
        // The layout may have changed in Menu while this screen stayed open.
        SectionNav.Section mine = screenSection();
        if (mine != null && !Prefs.layout().canOpen(mine)) {
            Intent home = new Intent(this, MainActivity.class);
            home.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(home);
            finish();
            return;
        }
        TabBar.refresh(this);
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

    /** Which tab this screen is, for the layout check (Radar pans with the D-pad, so it differs). */
    protected SectionNav.Section screenSection() { return dpadSection(); }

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
