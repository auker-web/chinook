package com.novatool.flipweather.data;

import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.util.Http;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** HTTPS geocoding helpers (User-Agent applied via {@link Http}). */
public final class LocationLookup {
    private LocationLookup() {}

    public static Place lookupZip(String zip) throws Exception {
        try {
            JSONObject root = new JSONObject(Http.getString("https://api.zippopotam.us/us/" + zip));
            JSONArray places = root.getJSONArray("places");
            if (places.length() > 0) {
                JSONObject p = places.getJSONObject(0);
                String label = p.getString("place name") + ", " + p.getString("state abbreviation");
                double lat = Double.parseDouble(p.getString("latitude"));
                double lon = Double.parseDouble(p.getString("longitude"));
                return new Place(zip, label, lat, lon);
            }
        } catch (Exception ignored) {
            // Fall through — Zippopotam often fails DNS on some carriers
        }
        // Nominatim postal-code fallback (HTTPS + User-Agent)
        String q = URLEncoder.encode(zip, "UTF-8");
        String url = "https://nominatim.openstreetmap.org/search?postalcode=" + q
                + "&countrycodes=us&format=jsonv2&limit=1";
        JSONArray arr = new JSONArray(Http.getString(url, "application/json"));
        if (arr.length() == 0) return null;
        JSONObject r = arr.getJSONObject(0);
        String label = settlementLabelFromNominatim(r, zip);
        return new Place(zip, label, r.getDouble("lat"), r.getDouble("lon"));
    }

    public static List<Place> searchCities(String query, int limit) throws Exception {
        List<Place> out = new ArrayList<>();
        String q = URLEncoder.encode(query, "UTF-8");
        String url = "https://geocoding-api.open-meteo.com/v1/search?name=" + q
                + "&count=" + limit + "&language=en&format=json";
        JSONObject root = new JSONObject(Http.getString(url));
        if (!root.has("results")) return out;
        JSONArray results = root.getJSONArray("results");
        for (int i = 0; i < results.length(); i++) {
            JSONObject r = results.getJSONObject(i);
            String name = r.getString("name");
            String admin = r.optString("admin1", "");
            String country = r.optString("country_code", "");
            String label = name;
            if (admin.length() > 0) label += ", " + admin;
            if (country.length() > 0) label += " (" + country + ")";
            out.add(new Place(String.valueOf(r.optLong("id", i)), label,
                    r.getDouble("latitude"), r.getDouble("longitude")));
        }
        return out;
    }

    /**
     * Reverse-geocode GPS to the nearest town / village / city label.
     * Weather still uses the GPS lat/lon; only the display name snaps to a settlement.
     */
    public static Place reverse(double lat, double lon) {
        // Nominatim first at city/town zoom — better nearest settlement than street-level name.
        Place p = reverseNominatim(lat, lon);
        if (p != null) return p;
        p = reverseBigDataCloud(lat, lon);
        if (p != null) return p;
        return new Place("gps", String.format(Locale.US, "My location (%.3f, %.3f)", lat, lon), lat, lon);
    }

    private static Place reverseBigDataCloud(double lat, double lon) {
        try {
            String url = String.format(Locale.US,
                    "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.5f&longitude=%.5f&localityLanguage=en",
                    lat, lon);
            JSONObject root = new JSONObject(Http.getString(url, "application/json"));
            String city = pickBigDataSettlement(root);
            if (city.length() == 0) return null;
            String admin = root.optString("principalSubdivisionCode", "");
            if (admin.contains("-")) {
                int dash = admin.lastIndexOf('-');
                if (dash >= 0 && dash < admin.length() - 1) admin = admin.substring(dash + 1);
            } else {
                admin = root.optString("principalSubdivision", "");
            }
            String label = admin.length() > 0 && !city.equals(admin) ? city + ", " + admin : city;
            return new Place("gps", label, lat, lon);
        } catch (Exception e) {
            return null;
        }
    }

    /** Prefer city / town / village over county or vague locality strings. */
    private static String pickBigDataSettlement(JSONObject root) {
        String city = root.optString("city", "").trim();
        String locality = root.optString("locality", "").trim();
        JSONObject info = root.optJSONObject("localityInfo");
        if (info != null) {
            String fromAdmin = bestFromLocalityArray(info.optJSONArray("administrative"));
            if (fromAdmin.length() > 0) return fromAdmin;
            String fromInfo = bestFromLocalityArray(info.optJSONArray("informative"));
            if (fromInfo.length() > 0) return fromInfo;
        }
        if (city.length() > 0) return city;
        if (locality.length() > 0) return locality;
        return root.optString("principalSubdivision", "").trim();
    }

    private static String bestFromLocalityArray(JSONArray arr) {
        if (arr == null) return "";
        String city = "";
        String town = "";
        String village = "";
        String other = "";
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String name = o.optString("name", "").trim();
            if (name.length() == 0) continue;
            String desc = (o.optString("description", "") + " " + o.optString("isoName", "")).toLowerCase(Locale.US);
            if (desc.contains("city")) city = name;
            else if (desc.contains("town")) town = name;
            else if (desc.contains("village") || desc.contains("municipality")) village = name;
            else if (other.length() == 0
                    && !desc.contains("county")
                    && !desc.contains("state")
                    && !desc.contains("country")
                    && !desc.contains("postcode")) {
                other = name;
            }
        }
        if (city.length() > 0) return city;
        if (town.length() > 0) return town;
        if (village.length() > 0) return village;
        return other;
    }

    private static Place reverseNominatim(double lat, double lon) {
        try {
            // zoom=14 ≈ city/town; street zoom often returns a road name instead of a settlement.
            String url = String.format(Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.5f&lon=%.5f"
                            + "&zoom=14&addressdetails=1",
                    lat, lon);
            JSONObject root = new JSONObject(Http.getString(url, "application/json"));
            String label = settlementLabelFromNominatim(root, "");
            if (label.length() == 0) return null;
            return new Place("gps", label, lat, lon);
        } catch (Exception ignored) {}
        return null;
    }

    private static String settlementLabelFromNominatim(JSONObject root, String fallback) {
        JSONObject addr = root.optJSONObject("address");
        String name = "";
        String admin = "";
        if (addr != null) {
            name = firstNonEmpty(addr,
                    "city", "town", "village", "municipality", "hamlet",
                    "suburb", "neighbourhood", "county");
            admin = firstNonEmpty(addr, "state", "region");
            // Prefer short US state if present in ISO code fields
            String iso = addr.optString("ISO3166-2-lvl4", "");
            if (iso.contains("-")) {
                String abbr = iso.substring(iso.lastIndexOf('-') + 1);
                if (abbr.length() == 2) admin = abbr;
            }
        }
        if (name.length() == 0) {
            // Only use top-level name if it looks like a settlement type
            String type = root.optString("type", root.optString("addresstype", ""));
            if (isSettlementType(type)) name = root.optString("name", "").trim();
        }
        if (name.length() == 0) name = fallback;
        if (name.length() == 0) return "";
        if (admin.length() > 0 && !name.equals(admin)) return name + ", " + admin;
        return name;
    }

    private static boolean isSettlementType(String type) {
        if (type == null) return false;
        String t = type.toLowerCase(Locale.US);
        return t.equals("city") || t.equals("town") || t.equals("village")
                || t.equals("municipality") || t.equals("hamlet")
                || t.equals("suburb") || t.equals("neighbourhood")
                || t.equals("administrative");
    }

    private static String firstNonEmpty(JSONObject o, String... keys) {
        for (String k : keys) {
            String v = o.optString(k, "").trim();
            if (v.length() > 0) return v;
        }
        return "";
    }
}
