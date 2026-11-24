package com.novatool.flipweather.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;

/** Wi‑Fi vs cellular helpers for Flip / E4830. */
public final class NetworkUtil {
    private NetworkUtil() {}

    public static boolean hasNetwork(Context ctx) {
        ConnectivityManager cm = cm(ctx);
        if (cm == null) return true;
        if (Build.VERSION.SDK_INT >= 23) {
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        }
        NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected();
    }

    public static boolean onCellular(Context ctx) {
        ConnectivityManager cm = cm(ctx);
        if (cm == null) return false;
        if (Build.VERSION.SDK_INT >= 23) {
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                    && !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        }
        NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected()
                && info.getType() == ConnectivityManager.TYPE_MOBILE;
    }

    public static boolean onWifi(Context ctx) {
        ConnectivityManager cm = cm(ctx);
        if (cm == null) return false;
        if (Build.VERSION.SDK_INT >= 23) {
            Network n = cm.getActiveNetwork();
            if (n == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        }
        NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected()
                && info.getType() == ConnectivityManager.TYPE_WIFI;
    }

    private static ConnectivityManager cm(Context ctx) {
        if (ctx == null) return null;
        return (ConnectivityManager) ctx.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
    }
}
