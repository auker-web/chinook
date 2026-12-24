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

    /** The request currently running, if any. A new press cancels it first. */
    private static Runnable cancelActive;

    /** Cancel any pending request: listeners are removed and its callbacks never fire. */
    public static synchronized void cancelPending() {
        Runnable c = cancelActive;
        cancelActive = null;
        if (c != null) c.run();
    }

    /**
     * Asks the phone for a FRESH fix every time. Any request still pending from an earlier
     * press is cancelled first (listener removed, timer cancelled), so nothing can get stuck
     * "in flight" for the rest of the app run. A fix older than {@link FixPolicy#MAX_AGE_MS}
     * is never used. The first fresh fix (network or GPS) is delivered right away via
     * {@link Callback#onFix}; we keep listening up to {@link FixPolicy#TIMEOUT_MS} and call
     * {@link Callback#onRefined} if GPS then gives a better one. If nothing fresh arrives,
     * {@link Callback#onError} is always called and the caller keeps the old place.
     */
    public static void requestFix(Context ctx, Callback cb) {
        cancelPending();
        final LocationManager lm = (LocationManager) ctx.getApplicationContext()
                .getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            cb.onError("Location services unavailable.");
            return;
        }

        final Handler ui = new Handler(Looper.getMainLooper());
        final FixSession session = new FixSession();
        final LocationListener[] holder = new LocationListener[1];
        final Runnable[] timeoutRef = new Runnable[1];

        final Runnable cancel = () -> {
            session.cancel();
            try { lm.removeUpdates(holder[0]); } catch (Exception ignored) {}
            if (timeoutRef[0] != null) ui.removeCallbacks(timeoutRef[0]);
        };

        final FixOffer offer = new FixOffer() {
            @Override public void accept(Location loc) {
            if (loc == null) return;
            boolean isGps = LocationManager.GPS_PROVIDER.equals(loc.getProvider());
            FixSession.Action act = session.onFix(ageOf(loc), loc.getAccuracy(), isGps);
            switch (act) {
                case DELIVER:
                    cb.onFix(loc.getLatitude(), loc.getLongitude());
                    break;
                case DELIVER_AND_STOP:
                    cancel.run();
                    cb.onFix(loc.getLatitude(), loc.getLongitude());
                    break;
                case UPGRADE_AND_STOP:
                    cancel.run();
                    cb.onRefined(loc.getLatitude(), loc.getLongitude());
                    break;
                default:
                    break;
            }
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
            session.cancel();
            cb.onError("Turn on Location in system settings, then try again.");
            return;
        }

        // The timer is what guarantees the request ends: it always fires on the main thread,
        // removes the listeners, and reports an error if no fresh fix ever came.
        timeoutRef[0] = () -> {
            FixSession.TimeoutAction t = session.onTimeout();
            try { lm.removeUpdates(holder[0]); } catch (Exception ignored) {}
            synchronized (DeviceLocation.class) { if (cancelActive == cancel) cancelActive = null; }
            if (t == FixSession.TimeoutAction.REPORT_ERROR) {
                cb.onError("No fresh GPS or network fix after a minute. "
                        + "Try near a window or outdoors.");
            }
        };
        synchronized (DeviceLocation.class) { cancelActive = cancel; }
        ui.postDelayed(timeoutRef[0], FixPolicy.TIMEOUT_MS);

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
    /** Receives each location offered to the fix session (a plain interface: java.util.function needs API 24). */
    private interface FixOffer {
        void accept(Location loc);
    }
}
