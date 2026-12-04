package com.novatool.flipweather.util;

import java.util.List;
import java.util.Locale;

/**
 * Picks the nearest populated place (pure logic). Used when OpenStreetMap labels a rural spot
 * with its civil township ("Town of Unity") instead of a village or city.
 * Incorporated places (city, village, town, borough) are the default; a much nearer hamlet /
 * census-designated place wins over a distant incorporated place (see {@link #pick}).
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
    /** Search radius for unincorporated communities (hamlets / CDPs), metres. */
    public static final int HAMLET_RADIUS_M = 10000;
    /**
     * A community this close (and closer than the best incorporated place) is where the
     * person actually is, so it wins even if an incorporated place is not much farther.
     */
    public static final int HAMLET_PREFERRED_M = 3000;
    /**
     * Otherwise a community still wins when the incorporated place is at least this many
     * times farther away (a point 1 km from a hamlet is not "in" a city 9 km away).
     */
    public static final double INCORPORATED_FAR_FACTOR = 2.0;

    /**
     * Name of the best place, or "" when none is in range. The nearest incorporated place is
     * the default; a nearer unincorporated community (hamlet / census-designated place) beats
     * it when it is within {@link #HAMLET_PREFERRED_M}, or when the incorporated place is at
     * least {@link #INCORPORATED_FAR_FACTOR} times as far. With no incorporated place in
     * range the nearest community is used.
     */
    public static String pick(List<Candidate> all, double lat, double lon) {
        Candidate inc = nearest(all, lat, lon, true, INCORPORATED_RADIUS_M);
        Candidate ham = nearest(all, lat, lon, false, HAMLET_RADIUS_M);
        if (inc == null) return ham == null ? "" : ham.name;
        if (ham == null) return inc.name;
        double di = meters(lat, lon, inc.lat, inc.lon);
        double dh = meters(lat, lon, ham.lat, ham.lon);
        boolean hamletWins = dh < di
                && (dh <= HAMLET_PREFERRED_M || di >= INCORPORATED_FAR_FACTOR * dh);
        return hamletWins ? ham.name : inc.name;
    }

    private static Candidate nearest(List<Candidate> all, double lat, double lon,
                                     boolean incorporated, double maxM) {
        Candidate best = null;
        double bestD = Double.MAX_VALUE;
        for (Candidate c : all) {
            if (c.name.length() == 0 || AddressLabel.isCivilDivision(c.name)) continue;
            boolean ok = incorporated ? c.incorporated() : c.kind.equals("hamlet");
            if (!ok) continue;
            double d = meters(lat, lon, c.lat, c.lon);
            if (d <= maxM && d < bestD) {
                best = c;
                bestD = d;
            }
        }
        return best;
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
