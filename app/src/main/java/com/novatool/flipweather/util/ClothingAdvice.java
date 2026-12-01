package com.novatool.flipweather.util;

import java.util.List;
import java.util.Locale;

/**
 * Short, friendly "what to wear" text (at most two sentences) for the detail popups.
 * Works in degrees F internally; numbers are shown in F or C as the user chose.
 *
 * Temperature bands (F): under 20 bitter, 20-32 freezing, 33-50 cold, 51-65 cool,
 * 66-80 warm, 81-89 hot, 90+ very hot.
 * Safety notes follow National Weather Service guidance:
 *  - Wind chill of about -18F or lower can cause frostbite on exposed skin in about 30 minutes.
 *    Frostbite needs an AIR temperature below freezing.
 *  - Heat index 90-103F is "extreme caution", 103F and up is "danger".
 */
public final class ClothingAdvice {
    private ClothingAdvice() {}

    public static final double STEADY_RANGE_F = 5.0;
    /** Day-long drop/rise that counts as a real trend when hourly data is present. */
    static final double TREND_MIN_RANGE_F = 8.0;
    static final int TREND_MIN_HOURS = 6;
    static final double FROSTBITE_WIND_CHILL_F = -18.0;
    static final double HEAT_EXTREME_CAUTION_F = 90.0, HEAT_DANGER_F = 103.0;

    public static final int BITTER = 0, FREEZING = 1, COLD = 2, COOL = 3, WARM = 4, HOT = 5, VERY_HOT = 6;

    public static int band(double tempF) {
        long t = Math.round(tempF);
        if (t < 20) return BITTER;
        if (t <= 32) return FREEZING;
        if (t <= 50) return COLD;
        if (t <= 65) return COOL;
        if (t <= 80) return WARM;
        if (t <= 89) return HOT;
        return VERY_HOT;
    }

    /** What the hourly temperatures do over the day. */
    public static final class Trend {
        public static final Trend NONE = new Trend(false, false, -1, 0);
        public final boolean known, cooling, maxAtStart;
        /** Local hour (0-23) when the day's high happens (start of the cooling). */
        public final int maxHour;
        public final double range;
        Trend(boolean cooling, boolean known, int maxHour, double range) {
            this(cooling, known, maxHour, range, false);
        }
        Trend(boolean cooling, boolean known, int maxHour, double range, boolean maxAtStart) {
            this.cooling = cooling; this.known = known; this.maxHour = maxHour; this.range = range;
            this.maxAtStart = maxAtStart;
        }

        /**
         * @param temps hourly temperatures in time order for ONE local day
         * @param hours local hour of each entry (0-23)
         * Needs at least 6 hours and an 8F spread, otherwise {@link #NONE} (order unknown).
         */
        public static Trend from(List<Double> temps, List<Integer> hours) {
            if (temps == null || hours == null || temps.size() != hours.size()
                    || temps.size() < TREND_MIN_HOURS) return NONE;
            int iMax = 0, iMin = 0;
            for (int i = 1; i < temps.size(); i++) {
                if (temps.get(i) > temps.get(iMax)) iMax = i;
                if (temps.get(i) < temps.get(iMin)) iMin = i;
            }
            double range = temps.get(iMax) - temps.get(iMin);
            if (range < TREND_MIN_RANGE_F || iMax == iMin) return NONE;
            return new Trend(iMax < iMin, true, hours.get(iMax), range, iMax == 0);
        }
    }

    /** Everything the advice needs; NaN means "not known". */
    public static final class Input {
        public double highF, lowF;
        public boolean celsius;
        public Trend trend = Trend.NONE;
        public double windChillF = Double.NaN;
        public double heatIndexF = Double.NaN;
        public boolean icy;          // precipitation or ice risk with temperatures near freezing
        public boolean fromNow;      // trend covers only the rest of today (Right now popup)
    }

    public static String advise(Input in) {
        double hi = Math.max(in.highF, in.lowF), lo = Math.min(in.highF, in.lowF);
        boolean c = in.celsius;
        String u = c ? "°C" : "°F";
        double range = hi - lo;
        int bLo = band(lo), bHi = band(hi);
        StringBuilder out = new StringBuilder();

        // Sentence 1: clothing.
        String first;
        if (range < STEADY_RANGE_F) {
            double mid = (hi + lo) / 2.0;
            first = "Temperatures stay steady around " + Format.temp(mid, c) + u + ", so "
                    + clothing(band(mid)) + ".";
        } else if (in.trend.known && in.trend.cooling) {
            first = (in.fromNow && in.trend.maxAtStart ? "Getting colder now"
                    : "Turning colder after " + hour12(in.trend.maxHour)) + ", so bring "
                    + coldLayer(bLo) + ".";
        } else if (bLo == bHi) {
            first = cap(clothing(bHi)) + ".";
        } else if (in.trend.known) {                       // warming day, order known
            if (bHi >= HOT && bLo >= WARM) first = "Plan outdoor work early, before the heat.";
            else if (bHi >= HOT) first = "Start with a jacket you can shed, and plan outdoor work early.";
            else if (bHi >= WARM) first = "Start with a jacket you can shed as it warms up.";
            else first = "Start with a warm layer you can shed as it warms up.";
        } else {                                           // no hourly data: order unknown
            if (bHi >= HOT && bLo >= WARM) {
                first = "Temps run from " + Format.temp(lo, c) + u + " to " + Format.temp(hi, c) + u
                        + ", so plan outdoor work for the cooler hours.";
            } else {
                first = "Temps run from " + Format.temp(lo, c) + u + " to " + Format.temp(hi, c) + u
                        + (range >= 25 ? ", so dress in layers you can add or remove."
                                       : ", so dress in layers.");
            }
        }
        out.append(first);

        // Sentence 2: one safety note, else a swing note.
        String second = safety(in, c, u);
        if (second.length() == 0 && range >= 15 && bLo == bHi) {
            second = range >= 25
                    ? "A big swing of " + delta(range, c) + u + ", so keep layers handy."
                    : "A swing of " + delta(range, c) + u + ", so layers help.";
        }
        if (second.length() > 0) out.append(' ').append(second);
        return out.toString();
    }

    private static String safety(Input in, boolean c, String u) {
        double coldest = Math.min(in.highF, in.lowF);
        // Frostbite: needs wind chill very low AND air below freezing (NWS).
        if (!Double.isNaN(in.windChillF) && in.windChillF <= FROSTBITE_WIND_CHILL_F && coldest < 32) {
            return "Wind chill " + Format.temp(in.windChillF, c) + u
                    + ": bare skin can freeze in 30 minutes.";
        }
        if (in.icy) return "Watch for icy roads and walkways.";
        if (!Double.isNaN(in.heatIndexF) && Math.max(in.highF, in.lowF) >= 80) {
            if (in.heatIndexF >= HEAT_DANGER_F) {
                return "Heat index " + Format.temp(in.heatIndexF, c) + u
                        + " is dangerous, so limit time outside.";
            }
            if (in.heatIndexF >= HEAT_EXTREME_CAUTION_F) {
                return "Heat index " + Format.temp(in.heatIndexF, c) + u
                        + ": take breaks, heat exhaustion is possible.";
            }
        }
        return "";
    }

    /** Weather codes with snow, freezing rain or any rain (used for the icy-surface note). */
    public static boolean wetCode(int code) {
        return code >= 51 && code <= 99 && !(code >= 95);
    }

    /** NWS wind chill (F). Only defined at or below 50F with wind over 3 mph; else NaN. */
    public static double windChillF(double tempF, double windMph) {
        if (tempF > 50 || windMph <= 3) return Double.NaN;
        double v = Math.pow(windMph, 0.16);
        return 35.74 + 0.6215 * tempF - 35.75 * v + 0.4275 * tempF * v;
    }

    /** NWS heat index (F, Rothfusz regression). Only meaningful at 80F and up; else NaN. */
    public static double heatIndexF(double tempF, double humidityPct) {
        if (tempF < 80 || humidityPct <= 0) return Double.NaN;
        double t = tempF, r = humidityPct;
        return -42.379 + 2.04901523 * t + 10.14333127 * r - 0.22475541 * t * r
                - 0.00683783 * t * t - 0.05481717 * r * r + 0.00122874 * t * t * r
                + 0.00085282 * t * r * r - 0.00000199 * t * t * r * r;
    }

    private static String clothing(int band) {
        switch (band) {
            case BITTER: return "wear a heavy coat, hat, gloves and layers";
            case FREEZING: return "wear a warm coat, hat and gloves";
            case COLD: return "wear a jacket or warm sweater";
            case COOL: return "a light jacket or sweater works";
            case WARM: return "light clothes are fine";
            case HOT: return "wear light, loose clothes and drink water";
            default: return "wear light clothes, drink water, find shade";
        }
    }

    private static String coldLayer(int lowBand) {
        if (lowBand <= FREEZING) return "a warm coat";
        if (lowBand == COLD) return "a coat";
        if (lowBand == COOL) return "a jacket";
        return "a light layer";
    }

    static String hour12(int h) {
        int x = h % 12 == 0 ? 12 : h % 12;
        return String.format(Locale.US, "%d %s", x, h < 12 ? "AM" : "PM");
    }

    /** A temperature DIFFERENCE in the shown unit (no 32 degree offset). */
    static long delta(double rangeF, boolean c) {
        return Math.round(c ? rangeF * 5.0 / 9.0 : rangeF);
    }

    private static String cap(String s) {
        return s.length() == 0 ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
