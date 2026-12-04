package com.novatool.flipweather.util;

import java.util.List;
import java.util.Locale;

/**
 * Picks the nearest populated place (pure logic). Used when OpenStreetMap labels a rural spot
 * with its civil township ("Town of Unity") instead of a village or city.
 * Incorporated places (city, village, town, borough) win over hamlets / census-designated
 * places; a hamlet is used only when no incorporated place is in range.
 */
public final class NearestPlace {
    private NearestPlace() {}

    /** One OSM place node. */
    public static final class Candidate {
        public final String name;
        public final String kind;      // city | town | village | borough | hamlet
        public final double lat, lon;

        public Candidate(String name, String kind, double lat, double lon) {
            this.name = name == null ? "" : name.trim();
            this.kind = kind == null ? "" : kind.toLowerCase(Locale.US);
            this.lat = lat;
            this.lon = lon;
        }

        boolean incorporated() {
            return kind.equals("city") || kind.equals("town") || kind.equals("village")
                    || kind.equals("borough");
        }
    }

    /** Search radius for incorporated places, metres. */
    public static final int INCORPORATED_RADIUS_M = 25000;
    /** Search radius for the hamlet fallback, metres. */
    public static final int HAMLET_RADIUS_M = 10000;

    /** Name of the nearest suitable place, or "" when none is in range. */
    public static String pick(List<Candidate> all, double lat, double lon) {
        Candidate best = null;
        double bestD = Double.MAX_VALUE;
        for (int pass = 0; pass < 2 && best == null; pass++) {
            double max = pass == 0 ? INCORPORATED_RADIUS_M : HAMLET_RADIUS_M;
            for (Candidate c : all) {
                if (c.name.length() == 0 || AddressLabel.isCivilDivision(c.name)) continue;
                boolean ok = pass == 0 ? c.incorporated() : c.kind.equals("hamlet");
                if (!ok) continue;
                double d = meters(lat, lon, c.lat, c.lon);
                if (d <= max && d < bestD) {
                    best = c;
                    bestD = d;
                }
            }
        }
        return best == null ? "" : best.name;
    }

    /** Great-circle distance in metres. */
    static double meters(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371000.0;
        double p1 = Math.toRadians(lat1), p2 = Math.toRadians(lat2);
        double dp = p2 - p1, dl = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dp / 2) * Math.sin(dp / 2)
                + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return 2 * r * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }
}
