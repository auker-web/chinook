package com.novatool.flipweather.data;

import android.content.Context;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/**
 * Kyocera E4830-safe location: uses only {@link LocationManager} (GPS / NETWORK / PASSIVE).
 * Never uses Google FusedLocationProviderClient — E4830 has no Play Services.
 */
public final class DeviceLocation {
    public interface Callback {
        void onFix(double lat, double lon);
        void onError(String message);
    }

    private DeviceLocation() {}

    public static void requestFix(Context ctx, Callback cb) {
        final LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            cb.onError("Location services unavailable.");
            return;
        }

        Location cached = bestLastKnown(lm);
        if (cached != null && System.currentTimeMillis() - cached.getTime() < 24L * 60 * 60 * 1000) {
            cb.onFix(cached.getLatitude(), cached.getLongitude());
            return;
        }

        final boolean[] settled = {false};
        final Handler ui = new Handler(Looper.getMainLooper());
        final LocationListener listener = new LocationListener() {
            @Override public void onLocationChanged(Location location) {
                if (location == null || settled[0]) return;
                settled[0] = true;
                try { lm.removeUpdates(this); } catch (Exception ignored) {}
                cb.onFix(location.getLatitude(), location.getLongitude());
            }
            @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
            @Override public void onProviderEnabled(String provider) {}
            @Override public void onProviderDisabled(String provider) {}
        };

        int started = 0;
        started += listen(lm, LocationManager.NETWORK_PROVIDER, listener);
        started += listen(lm, LocationManager.GPS_PROVIDER, listener);
        started += listen(lm, LocationManager.PASSIVE_PROVIDER, listener);
        if (started == 0) {
            try {
                Criteria criteria = new Criteria();
                criteria.setAccuracy(Criteria.ACCURACY_COARSE);
                criteria.setPowerRequirement(Criteria.POWER_LOW);
                String best = lm.getBestProvider(criteria, true);
                if (best != null) started += listen(lm, best, listener);
            } catch (Exception ignored) {}
        }

        if (started == 0) {
            if (cached != null) {
                cb.onFix(cached.getLatitude(), cached.getLongitude());
            } else {
                cb.onError("Turn on Location in system settings, then try again.");
            }
            return;
        }

        ui.postDelayed(() -> {
            if (settled[0]) return;
            settled[0] = true;
            try { lm.removeUpdates(listener); } catch (Exception ignored) {}
            Location last = bestLastKnown(lm);
            if (last != null) cb.onFix(last.getLatitude(), last.getLongitude());
            else cb.onError("Could not get a fix. Try outdoors, or enter ZIP/city.");
        }, 25000);
    }

    private static int listen(LocationManager lm, String provider, LocationListener listener) {
        try {
            if (lm == null || provider == null) return 0;
            // Do not require isProviderEnabled — some Flip builds report it incorrectly.
            lm.requestLocationUpdates(provider, 500, 0, listener, Looper.getMainLooper());
            return 1;
        } catch (SecurityException se) {
            return 0;
        } catch (Exception e) {
            return 0;
        }
    }

    private static Location bestLastKnown(LocationManager lm) {
        Location best = null;
        String[] providers = {
                LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
        };
        for (String p : providers) {
            try {
                Location loc = lm.getLastKnownLocation(p);
                if (loc == null) continue;
                if (best == null || loc.getTime() > best.getTime()) best = loc;
            } catch (Exception ignored) {}
        }
        return best;
    }
}
