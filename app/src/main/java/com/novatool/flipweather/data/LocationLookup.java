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
        String label = r.optString("display_name", zip);
        if (label.contains(",")) {
            String[] parts = label.split(",");
            if (parts.length >= 2) label = parts[0].trim() + ", " + parts[1].trim();
        }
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

    public static Place reverse(double lat, double lon) {
        Place p = reverseBigDataCloud(lat, lon);
        if (p != null) return p;
        p = reverseNominatim(lat, lon);
        if (p != null) return p;
        return new Place("gps", String.format(Locale.US, "My location (%.3f, %.3f)", lat, lon), lat, lon);
    }

    private static Place reverseBigDataCloud(double lat, double lon) {
        try {
            String url = String.format(Locale.US,
                    "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.5f&longitude=%.5f&localityLanguage=en",
                    lat, lon);
            JSONObject root = new JSONObject(Http.getString(url, "application/json"));
            String city = root.optString("city", "");
            if (city.length() == 0) city = root.optString("locality", "");
            if (city.length() == 0) city = root.optString("principalSubdivision", "");
            String admin = root.optString("principalSubdivisionCode", "");
            if (admin.contains("-")) {
                int dash = admin.lastIndexOf('-');
                if (dash >= 0 && dash < admin.length() - 1) admin = admin.substring(dash + 1);
            } else {
                admin = root.optString("principalSubdivision", "");
            }
            if (city.length() == 0) return null;
            String label = admin.length() > 0 && !city.equals(admin) ? city + ", " + admin : city;
            return new Place("gps", label, lat, lon);
        } catch (Exception e) {
            return null;
        }
    }

    private static Place reverseNominatim(double lat, double lon) {
        try {
            String url = String.format(Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.5f&lon=%.5f",
                    lat, lon);
            JSONObject root = new JSONObject(Http.getString(url, "application/json"));
            String name = root.optString("name", "");
            JSONObject addr = root.optJSONObject("address");
            if (addr != null) {
                if (name.length() == 0) {
                    name = addr.optString("city", addr.optString("town",
                            addr.optString("village", addr.optString("hamlet", "My location"))));
                }
                String admin = addr.optString("state", addr.optString("region", ""));
                return new Place("gps", admin.length() > 0 ? name + ", " + admin : name, lat, lon);
            }
            if (name.length() > 0) return new Place("gps", name, lat, lon);
        } catch (Exception ignored) {}
        return null;
    }
}
