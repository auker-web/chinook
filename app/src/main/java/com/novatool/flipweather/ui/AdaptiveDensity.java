package com.novatool.flipweather.ui;

import android.content.Context;
import android.content.res.Configuration;
import android.util.DisplayMetrics;

/**
 * Roomier layout on tiny screens only. A screen whose shorter side is narrower than
 * {@link #MIN_WIDTH_DP} dp gets a lower effective density, so that side becomes MIN_WIDTH_DP dp
 * wide and everything drawn in dp/sp shrinks a little, leaving more room for the forecast.
 * Screens that are already MIN_WIDTH_DP dp wide or wider are left exactly as they are.
 * Written for Chinook; applied to every screen in {@link BaseFlipActivity#attachBaseContext}.
 */
public final class AdaptiveDensity {
    /** Target width in dp for tiny screens (a 240 px wide screen at 120 dpi is 320 dp wide). */
    static final int MIN_WIDTH_DP = 360;
    /** Never shrink below this density, so text stays readable. */
    static final int MIN_DENSITY_DPI = 80;

    private AdaptiveDensity() {}

    /**
     * The density (dpi) to use, or {@code densityDpi} unchanged when the screen is not tiny.
     *
     * @param shortSidePx the shorter side of the screen in pixels
     */
    static int adjustedDpi(int shortSidePx, int densityDpi) {
        if (shortSidePx <= 0 || densityDpi <= 0) return densityDpi;
        long widthDp = (long) shortSidePx * DisplayMetrics.DENSITY_DEFAULT / densityDpi;
        if (widthDp >= MIN_WIDTH_DP) return densityDpi;
        int wanted = (int) ((long) shortSidePx * DisplayMetrics.DENSITY_DEFAULT / MIN_WIDTH_DP);
        wanted = Math.max(wanted, MIN_DENSITY_DPI);
        return wanted < densityDpi ? wanted : densityDpi;
    }

    /** {@code base} itself, or a context whose resources use the smaller density. */
    public static Context wrap(Context base) {
        if (base == null) return null;
        try {
            Configuration cfg = base.getResources().getConfiguration();
            DisplayMetrics dm = base.getResources().getDisplayMetrics();
            int dpi = cfg.densityDpi > 0 ? cfg.densityDpi : dm.densityDpi;
            int shortSidePx = Math.min(dm.widthPixels, dm.heightPixels);
            int adjusted = adjustedDpi(shortSidePx, dpi);
            if (adjusted == dpi) return base;
            Configuration smaller = new Configuration(cfg);
            smaller.densityDpi = adjusted;
            return base.createConfigurationContext(smaller);
        } catch (Exception e) {
            return base;
        }
    }
}
