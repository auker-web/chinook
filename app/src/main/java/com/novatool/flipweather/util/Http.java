package com.novatool.flipweather.util;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * All weather / geocode / radar traffic goes through here.
 * <p>
 * E4830 requirements:
 * - HTTPS only ({@code https://} URLs)
 * - Custom {@code User-Agent} on every request so cellular carriers / APIs do not block us
 * - Plain {@link HttpURLConnection} (no Play Services networking)
 * - Longer timeouts on cellular (Flip radios are slow)
 */
public final class Http {
    /** Identify Chinook on Flip / E4830 — required by NWS, Nominatim, MET Norway, OSM tiles. */
    public static final String USER_AGENT =
            "Chinook/1.0.15 (Android; Kyocera Flip/E4830; keypad weather; contact=chinook@novatool.local)";

    public static final ExecutorService IO = Executors.newFixedThreadPool(3);

    private static volatile Context appCtx;

    private Http() {}

    public static void init(Context ctx) {
        if (ctx != null) appCtx = ctx.getApplicationContext();
    }

    public static String getString(String url) throws Exception {
        return getString(url, null);
    }

    public static String getString(String url, String accept) throws Exception {
        requireHttps(url);
        Exception last = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            HttpURLConnection c = open(url, accept);
            try {
                int code = c.getResponseCode();
                InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                if (in == null) throw new Exception("HTTP " + code);
                String body = readAll(in);
                if (code >= 400) throw new Exception("HTTP " + code + ": " + body);
                return body;
            } catch (Exception e) {
                last = e;
                // One retry helps flaky Flip cellular
                if (attempt == 0) {
                    try { Thread.sleep(400); } catch (InterruptedException ignored) {}
                    continue;
                }
            } finally {
                c.disconnect();
            }
        }
        throw last != null ? last : new Exception("Network failed");
    }

    public static byte[] getBytes(String url) throws Exception {
        requireHttps(url);
        Exception last = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            HttpURLConnection c = open(url, "image/*,*/*");
            try {
                int code = c.getResponseCode();
                if (code >= 400) throw new Exception("HTTP " + code);
                return readBytes(c.getInputStream());
            } catch (Exception e) {
                last = e;
                if (attempt == 0) {
                    try { Thread.sleep(300); } catch (InterruptedException ignored) {}
                    continue;
                }
            } finally {
                c.disconnect();
            }
        }
        throw last != null ? last : new Exception("Network failed");
    }

    private static void requireHttps(String url) throws Exception {
        if (url == null || !url.startsWith("https://")) {
            throw new Exception("Blocked non-HTTPS URL (E4830 cellular policy)");
        }
    }

    private static HttpURLConnection open(String url, String accept) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        boolean cell = appCtx != null && NetworkUtil.onCellular(appCtx);
        // Cellular on Flip needs more patience than Wi‑Fi
        c.setConnectTimeout(cell ? 25000 : 15000);
        c.setReadTimeout(cell ? 35000 : 20000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", USER_AGENT);
        c.setRequestProperty("Accept", accept == null ? "application/json,geo+json,*/*" : accept);
        c.setRequestProperty("Accept-Language", "en-US,en;q=0.8");
        if (cell) c.setRequestProperty("Connection", "close");
        return c;
    }

    private static String readAll(InputStream in) throws Exception {
        return new String(readBytes(in), "UTF-8");
    }

    private static byte[] readBytes(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
        return out.toByteArray();
    }

    public static String niceError(Exception e) {
        String m = e.getMessage();
        if (m == null || m.length() == 0) return e.getClass().getSimpleName();
        if (m.length() > 80) return m.substring(0, 77) + "…";
        return m;
    }
}
