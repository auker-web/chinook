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
        for (String k : SETTLEMENT_KEYS) {
            String v = clean(addr.get(k));
            if (v.length() > 0) return v;
        }
        return "";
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
