package com.novatool.flipweather;

import android.app.Application;

import com.novatool.flipweather.data.AlertNotifier;
import com.novatool.flipweather.data.Prefs;
import com.novatool.flipweather.util.Http;

public final class ChinookApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Flip cellular stacks often mishandle IPv6 — prefer IPv4
        try {
            System.setProperty("java.net.preferIPv4Stack", "true");
            System.setProperty("java.net.preferIPv6Addresses", "false");
        } catch (Exception ignored) {}
        Prefs.init(this);
        Http.init(this);
        AlertNotifier.ensureChannel(this);
        AlertNotifier.schedule(this);
    }
}
