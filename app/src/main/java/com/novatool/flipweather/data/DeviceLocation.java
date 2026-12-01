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
        /** Called later if a more accurate GPS fix arrives after {@link #onFix}. */
        void onRefined(double lat, double lon);
        void onError(String message);
    }

    private DeviceLocation() {}

    /**
     * Asks the phone for a FRESH fix every time. A fix older than {@link FixPolicy#MAX_AGE_MS}
     * is never used, so repeated presses while driving keep following the car. The first fresh
     * fix (network or GPS) is delivered right away via {@link Callback#onFix}; we keep listening
     * for up to {@link FixPolicy#TIMEOUT_MS} and call {@link Callback#onRefined} if GPS then
     * gives a better one. If nothing fresh arrives, {@link Callback#onError} is called and the
     * caller keeps the old place.
     */
    public static void requestFix(Context ctx, Callback cb) {
        final LocationManager lm = (LocationManager) ctx.getApplicationContext()
                .getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            cb.onError("Location services unavailable.");
            return;
        }

        final Handler ui = new Handler(Looper.getMainLooper());
        final Location[] delivered = {null};
        final boolean[] done = {false};
        final LocationListener[] holder = new LocationListener[1];

        final Runnable stop = () -> {
            if (done[0]) return;
            done[0] = true;
            try { lm.removeUpdates(holder[0]); } catch (Exception ignored) {}
            ui.removeCallbacksAndMessages(null);
        };
        final Runnable timeout = () -> {
            if (done[0]) return;
            boolean had = delivered[0] != null;
            stop.run();
            if (!had) cb.onError("No fresh GPS or network fix after a minute. "
                    + "Try near a window or outdoors.");
        };
        // Handles one candidate fix: first fresh one is delivered, GPS may upgrade it.
        final java.util.function.Consumer<Location> offer = (loc) -> {
            if (done[0] || loc == null) return;
            if (!FixPolicy.isFresh(ageOf(loc))) return;            // stale: ignore
            boolean isGps = LocationManager.GPS_PROVIDER.equals(loc.getProvider());
            if (delivered[0] == null) {
                delivered[0] = loc;
                cb.onFix(loc.getLatitude(), loc.getLongitude());
                if (isGps || FixPolicy.isGoodEnough(loc.getAccuracy())) stop.run();
                return;
            }
            Location d = delivered[0];
            boolean dGps = LocationManager.GPS_PROVIDER.equals(d.getProvider());
            if (FixPolicy.shouldUpgrade(isGps, loc.getAccuracy(), dGps, d.getAccuracy())) {
                stop.run();
                cb.onRefined(loc.getLatitude(), loc.getLongitude());
            }
        };

        holder[0] = new LocationListener() {
            @Override public void onLocationChanged(Location location) { offer.accept(location); }
            @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
            @Override public void onProviderEnabled(String provider) {}
            @Override public void onProviderDisabled(String provider) {}
        };

        int started = 0;
        started += listen(lm, LocationManager.GPS_PROVIDER, holder[0]);
        started += listen(lm, LocationManager.NETWORK_PROVIDER, holder[0]);
        started += listen(lm, LocationManager.PASSIVE_PROVIDER, holder[0]);
        if (started == 0) {
            try {
                Criteria criteria = new Criteria();
                criteria.setAccuracy(Criteria.ACCURACY_COARSE);
                criteria.setPowerRequirement(Criteria.POWER_LOW);
                String bestProvider = lm.getBestProvider(criteria, true);
                if (bestProvider != null) started += listen(lm, bestProvider, holder[0]);
            } catch (Exception ignored) {}
        }
        if (started == 0) {
            done[0] = true;
            cb.onError("Turn on Location in system settings, then try again.");
            return;
        }

        ui.postDelayed(timeout, FixPolicy.TIMEOUT_MS);

        // A saved fix is acceptable only if it is under 2 minutes old.
        offer.accept(bestLastKnown(lm));
    }

    /** Age of a Location in ms, using the monotonic clock when the provider supplies it. */
    private static long ageOf(Location loc) {
        return FixPolicy.ageMs(android.os.SystemClock.elapsedRealtimeNanos(),
                loc.getElapsedRealtimeNanos(), System.currentTimeMillis(), loc.getTime());
    }

    private static int listen(LocationManager lm, String provider, LocationListener listener) {
        try {
            if (lm == null || provider == null) return 0;
            // Do not require isProviderEnabled — some Flip builds report it incorrectly.
            lm.requestLocationUpdates(provider, 0, 0, listener, Looper.getMainLooper());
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
                if (best == null || ageOf(loc) < ageOf(best)) best = loc;
            } catch (Exception ignored) {}
        }
        return best;
    }
}
