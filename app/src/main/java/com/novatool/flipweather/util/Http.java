package com.novatool.flipweather.util;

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
 */
public final class Http {
    /** Identify Chinook on Flip / E4830 — required by NWS, Nominatim, MET Norway, OSM tiles. */
    public static final String USER_AGENT =
            "Chinook/1.0.42 (+https://github.com/auker-web/chinook)";

    public static final ExecutorService IO = Executors.newFixedThreadPool(3);

    private Http() {}

    public static String getString(String url) throws Exception {
        return getString(url, null);
    }

    public static String getString(String url, String accept) throws Exception {
        return getString(url, accept, 15000, 20000);
    }

    /** Same as {@link #getString(String, String)} with explicit timeouts (milliseconds). */
    public static String getString(String url, String accept, int connectMs, int readMs)
            throws Exception {
        requireHttps(url);
        HttpURLConnection c = open(url, accept, connectMs, readMs);
        try {
            int code = c.getResponseCode();
            for (int hop = 0; LegacyTls.isRedirect(code) && LegacyTls.followRedirectsManually(c); hop++) {
                String next = hop < 5 ? LegacyTls.redirectTarget(url, c.getHeaderField("Location")) : null;
                c.disconnect();
                if (next == null) throw new Exception("HTTP " + code + ": bad redirect");
                url = next;
                c = open(url, accept, connectMs, readMs);
                code = c.getResponseCode();
            }
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            if (in == null) throw new Exception("HTTP " + code);
            String body = readAll(in);
            if (code >= 400) throw new Exception("HTTP " + code + ": " + body);
            return body;
        } finally {
            c.disconnect();
        }
    }

    public static byte[] getBytes(String url) throws Exception {
        requireHttps(url);
        HttpURLConnection c = open(url, "image/*,*/*", 15000, 20000);
        try {
            int code = c.getResponseCode();
            for (int hop = 0; LegacyTls.isRedirect(code) && LegacyTls.followRedirectsManually(c); hop++) {
                String next = hop < 5 ? LegacyTls.redirectTarget(url, c.getHeaderField("Location")) : null;
                c.disconnect();
                if (next == null) throw new Exception("HTTP " + code + ": bad redirect");
                url = next;
                c = open(url, "image/*,*/*", 15000, 20000);
                code = c.getResponseCode();
            }
            if (code >= 400) throw new Exception("HTTP " + code);
            return readBytes(c.getInputStream());
        } finally {
            c.disconnect();
        }
    }

    private static void requireHttps(String url) throws Exception {
        if (url == null || !url.startsWith("https://")) {
            throw new Exception("Blocked non-HTTPS URL (E4830 cellular policy)");
        }
    }

    private static HttpURLConnection open(String url, String accept, int connectMs, int readMs)
            throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        LegacyTls.apply(c); // Android 6.0-7.0: also trust ISRG Root X1 and HARICA 2015
        c.setConnectTimeout(connectMs);
        c.setReadTimeout(readMs);
        // On Android 6.0-7.0 redirects are followed by hand so each hop keeps the extra roots.
        c.setInstanceFollowRedirects(!LegacyTls.followRedirectsManually(c));
        c.setRequestProperty("User-Agent", USER_AGENT);
        c.setRequestProperty("Accept", accept == null ? "application/json,geo+json,*/*" : accept);
        c.setRequestProperty("Accept-Language", "en-US,en;q=0.8");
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
