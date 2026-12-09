package com.novatool.flipweather;

import android.app.Application;

import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.data.StatusTemp;
import com.novatool.flipweather.ui.SoftkeyBarStyle;
import com.novatool.flipweather.ui.SoftkeyKeys;
import com.theonionsarewatching.yapchik.Yapchik;

public final class ChinookApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        Prefs.init(this);
        // Menu / Back softkey bar. Mode (Automatic / On / Off) is chosen in Menu.
        Yapchik.install(this);
        // Only the two soft keys belong to the bar; the Menu key keeps opening Menu everywhere.
        Yapchik.INSTANCE.setKeyProfile(SoftkeyKeys.profile());
        SoftkeyBarStyle.init();
        AlertNotifier.ensureChannel(this);
        StatusTemp.init(this);
        AlertNotifier.schedule(this);
        // Force-stop clears our notification; put the status bar temperature back on start.
        StatusTemp.repostFromCache(this);
    }
}
