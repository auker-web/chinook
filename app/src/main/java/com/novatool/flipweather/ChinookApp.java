package com.novatool.flipweather;

import android.app.Application;

import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.ui.SoftkeyBarStyle;
import com.theonionsarewatching.yapchik.Yapchik;

public final class ChinookApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Prefs.init(this);
        // Menu / Back softkey bar. Mode (Automatic / On / Off) is chosen in Menu.
        Yapchik.install(this);
        SoftkeyBarStyle.init();
        AlertNotifier.ensureChannel(this);
        AlertNotifier.schedule(this);
    }
}
