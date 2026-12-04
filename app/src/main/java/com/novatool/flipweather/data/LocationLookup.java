package com.novatool.flipweather.data;

import com.novatool.flipweather.model.Place;
import com.novatool.flipweather.util.AddressLabel;
import com.novatool.flipweather.util.Http;
import com.novatool.flipweather.util.NearestPlace;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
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
                + "&countrycodes=us&format=jsonv2&limit=1&addressdetails=1";
        JSONArray arr = new JSONArray(Http.getString(url, "application/json"));
        if (arr.length() == 0) return null;
        JSONObject r = arr.getJSONObject(0);
        double lat = r.getDouble("lat"), lon = r.getDouble("lon");
        // The result's own name is the postcode ("95501"); never show that as the place.
        String label = AddressLabel.label(addressMap(r.optJSONObject("address")));
        if (label.length() == 0) {
            Place near = reverseNominatim(lat, lon);        // nearest town for the ZIP's centre
            if (near != null) label = near.label;
        }
        if (label.length() == 0) {
            label = AddressLabel.labelOrCounty(addressMap(r.optJSONObject("address")));
        }
        if (label.length() == 0) label = "ZIP " + zip;
        else label = nearbyVillageLabel(label, lat, lon);
        return new Place(zip, label, lat, lon);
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
            label = nearbyVillageLabel(label, lat, lon);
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
            label = nearbyVillageLabel(label, lat, lon);
            return new Place("gps", label, lat, lon);
        } catch (Exception ignored) {}
        return null;
    }

    /** US Census TIGERweb: incorporated places (layer 4) and census-designated places (layer 5). */
    private static final String TIGER =
            "https://tigerweb.geo.census.gov/arcgis/rest/services/TIGERweb/"
                    + "Places_CouSub_ConCity_SubMCD/MapServer/";

    /**
     * Rural Wisconsin spots come back from OpenStreetMap as the civil township ("Town of Unity").
     * Swap that for the nearest village / city (or, failing that, a nearby unincorporated
     * community) and keep the ", ST". If the lookup fails or finds nothing (for example outside
     * the US) the original label is kept.
     */
    static String nearbyVillageLabel(String label, double lat, double lon) {
        if (label == null || !AddressLabel.labelIsCivilDivision(label)) return label;
        try {
            String name = nearestPlaceName(lat, lon);
            if (name.length() > 0) return AddressLabel.withName(label, name);
        } catch (Exception ignored) {}
        return label;
    }

    private static String nearestPlaceName(double lat, double lon) throws Exception {
        List<NearestPlace.Candidate> list = new ArrayList<>();
        // Incorporated places are required for the lookup to count as successful; the CDP
        // layer is best effort so a CDP outage still leaves the incorporated result.
        tigerCandidates(4, "city", NearestPlace.INCORPORATED_RADIUS_M, lat, lon, list);
        try {
            tigerCandidates(5, "hamlet", NearestPlace.HAMLET_RADIUS_M, lat, lon, list);
        } catch (Exception ignored) {}
        return NearestPlace.pick(list, lat, lon);
    }

    private static void tigerCandidates(int layer, String kind, int radiusM, double lat,
                                        double lon, List<NearestPlace.Candidate> list)
            throws Exception {
        String url = TIGER + layer + "/query?f=json&returnGeometry=false&inSR=4326"
                + "&geometryType=esriGeometryPoint&spatialRel=esriSpatialRelIntersects"
                + "&units=esriSRUnit_Meter&distance=" + radiusM
                + "&outFields=" + URLEncoder.encode("BASENAME,NAME,LSADC,CENTLAT,CENTLON", "UTF-8")
                + "&geometry=" + String.format(Locale.US, "%.5f,%.5f", lon, lat);
        JSONObject root = new JSONObject(Http.getString(url, "application/json", 8000, 15000));
        if (root.has("error")) throw new Exception("TIGERweb error");
        JSONArray feats = root.optJSONArray("features");
        if (feats == null) return;
        for (int i = 0; i < feats.length(); i++) {
            JSONObject f = feats.optJSONObject(i);
            JSONObject a = f == null ? null : f.optJSONObject("attributes");
            if (a == null) continue;
            String lsad = a.optString("LSADC", "");
            // Only real places: city 25, village 47, town 43, borough 21, CDP 57.
            String k = layer == 4 ? incorporatedKind(lsad) : (lsad.equals("57") ? kind : "");
            if (k.length() == 0) continue;
            String name = a.optString("BASENAME", "").trim();
            if (name.length() == 0) name = a.optString("NAME", "").trim();
            double clat = parseCoord(a.optString("CENTLAT", ""));
            double clon = parseCoord(a.optString("CENTLON", ""));
            if (Double.isNaN(clat) || Double.isNaN(clon)) continue;
            list.add(new NearestPlace.Candidate(name, k, clat, clon));
        }
    }

    private static String incorporatedKind(String lsad) {
        switch (lsad) {
            case "25": return "city";
            case "47": return "village";
            case "43": return "town";
            case "21": return "borough";
            default: return "";
        }
    }

    private static double parseCoord(String s) {
        try {
            return Double.parseDouble(s.trim().replace("+", ""));
        } catch (Exception e) {
            return Double.NaN;
        }
    }

    private static String settlementLabelFromNominatim(JSONObject root, String fallback) {
        Map<String, String> addr = addressMap(root.optJSONObject("address"));
        String label = AddressLabel.label(addr);
        if (label.length() == 0) {
            // Only use the top-level name if it looks like a settlement type (never a postcode)
            String type = root.optString("type", root.optString("addresstype", ""));
            String name = isSettlementType(type) ? root.optString("name", "").trim() : "";
            if (name.length() > 0) {
                String st = AddressLabel.labelOrCounty(addr);
                int comma = st.lastIndexOf(", ");
                label = comma > 0 ? name + st.substring(comma) : name;
            }
        }
        if (label.length() == 0) label = AddressLabel.labelOrCounty(addr);
        if (label.length() == 0) label = fallback == null ? "" : fallback;
        return label;
    }

    private static Map<String, String> addressMap(JSONObject addr) {
        Map<String, String> m = new HashMap<>();
        if (addr == null) return m;
        java.util.Iterator<String> it = addr.keys();
        while (it.hasNext()) {
            String k = it.next();
            m.put(k, addr.optString(k, ""));
        }
        return m;
    }

    private static boolean isSettlementType(String type) {
        if (type == null) return false;
        String t = type.toLowerCase(Locale.US);
        return t.equals("city") || t.equals("town") || t.equals("village")
                || t.equals("municipality") || t.equals("hamlet")
                || t.equals("suburb") || t.equals("neighbourhood")
                || t.equals("administrative");
    }
}
