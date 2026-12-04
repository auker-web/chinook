package com.novatool.flipweather.util;

import java.util.Map;

/**
 * Builds a "City, ST" label from OpenStreetMap / Nominatim address fields (pure logic).
 * The postcode is never used as a name: a ZIP search must come back as "Eureka, CA",
 * not "95501".
 */
public final class AddressLabel {
    private AddressLabel() {}

    /** Settlement names, most specific civic place first. */
    private static final String[] SETTLEMENT_KEYS = {
            "city", "town", "village", "municipality", "hamlet", "suburb", "neighbourhood"
    };

    /** The place name only (no state), or "" if the address has no settlement. */
    public static String settlement(Map<String, String> addr) {
        if (addr == null) return "";
        String civil = "";
        for (String k : SETTLEMENT_KEYS) {
            String v = plainName(addr.get(k));
            if (v.length() == 0) continue;
            if (!isCivilDivision(v)) return v;        // a real place beats a township
            if (civil.length() == 0) civil = v;       // keep it as the last resort
        }
        return civil;
    }

    /**
     * True for a civil township name ("Town of Unity", "Township of Lee", "Lee Township"),
     * which is a land division, not a place people name as where they are.
     */
    public static boolean isCivilDivision(String name) {
        String n = clean(name).toLowerCase(java.util.Locale.US);
        return n.startsWith("town of ") || n.startsWith("township of ")
                || n.startsWith("charter township of ")
                || n.endsWith(" township") || n.endsWith(" twp") || n.endsWith(" twp.");
    }

    /** Drops a leading "Village of " ("Village of Unity" becomes "Unity"). */
    public static String plainName(String name) {
        String n = clean(name);
        String l = n.toLowerCase(java.util.Locale.US);
        String[] pre = {"village of "};
        for (String p : pre) {
            if (l.startsWith(p) && n.length() > p.length()) return n.substring(p.length()).trim();
        }
        return n;
    }

    /** True when a "Name, ST" label (or bare name) is a civil township. */
    public static boolean labelIsCivilDivision(String label) {
        String n = clean(label);
        int comma = n.lastIndexOf(", ");
        return isCivilDivision(comma > 0 ? n.substring(0, comma) : n);
    }

    /** Replaces the place part of a "Name, ST" label, keeping its ", ST" suffix. */
    public static String withName(String label, String newName) {
        String n = clean(label);
        int comma = n.lastIndexOf(", ");
        return comma > 0 ? newName + n.substring(comma) : newName;
    }

    /** "Eureka, CA" from address fields; "" when there is no settlement name. */
    public static String label(Map<String, String> addr) {
        String name = settlement(addr);
        if (name.length() == 0) return "";
        return withState(name, addr);
    }

    /** Like {@link #label} but falls back to the county, for places with no settlement. */
    public static String labelOrCounty(Map<String, String> addr) {
        String l = label(addr);
        if (l.length() > 0) return l;
        String county = addr == null ? "" : clean(addr.get("county"));
        return county.length() == 0 ? "" : withState(county, addr);
    }

    private static String withState(String name, Map<String, String> addr) {
        String admin = state(addr);
        return admin.length() > 0 && !name.equals(admin) ? name + ", " + admin : name;
    }

    /** Two-letter code from "US-CA" style ISO fields, else the full state/region name. */
    static String state(Map<String, String> addr) {
        if (addr == null) return "";
        String iso = clean(addr.get("ISO3166-2-lvl4"));
        int dash = iso.lastIndexOf('-');
        if (dash >= 0 && iso.length() - dash - 1 == 2) return iso.substring(dash + 1);
        String s = clean(addr.get("state"));
        return s.length() > 0 ? s : clean(addr.get("region"));
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }
}
