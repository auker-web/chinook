package com.novatool.flipweather.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;

import com.novatool.flipweather.util.Http;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class RadarMapView extends View {
    private final ExecutorService pool = Executors.newFixedThreadPool(2);
    private final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Map<String, Bitmap> cache = Collections.synchronizedMap(new LinkedHashMap<String, Bitmap>(40, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Entry<String, Bitmap> eldest) {
            Bitmap b = eldest.getValue();
            if (b != null && !b.isRecycled()) b.recycle();
            return size() > 36;
        }
    });
    private final Map<String, Long> failed = new ConcurrentHashMap<>();
    private final Set<String> inflight = ConcurrentHashMap.newKeySet();

    private double lat = 41.88, lon = -87.63;
    private double centerX, centerY;
    int zoom = 7;
    private String host, framePath;
    private final Paint crossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint missingPaint = new Paint();
    private final Rect dst = new Rect();
    private final BitmapFactory.Options decodeOpts = new BitmapFactory.Options();

    public RadarMapView(Context context) {
        super(context);
        setFocusable(true);
        setFocusableInTouchMode(true);
        crossPaint.setStyle(Paint.Style.STROKE);
        crossPaint.setStrokeWidth(3f);
        crossPaint.setColor(0xFF3D2A1F);
        pinPaint.setStyle(Paint.Style.FILL);
        pinPaint.setColor(0xFFE86B5A);
        missingPaint.setColor(0xFF4A3428);
        decodeOpts.inPreferredConfig = Bitmap.Config.RGB_565;
        project();
    }

    public void setLocation(double lat, double lon) {
        this.lat = lat; this.lon = lon;
        project();
        invalidate();
    }

    public void setFrame(String host, String path) {
        this.host = normalizeHost(host);
        this.framePath = path == null ? null : (path.startsWith("/") ? path : "/" + path);
        invalidate();
    }

    private static String normalizeHost(String host) {
        if (host == null || host.length() == 0) return null;
        String h = host.trim();
        while (h.endsWith("/")) h = h.substring(0, h.length() - 1);
        if (!h.startsWith("http")) h = "https://" + h;
        if (!h.startsWith("https://")) return null;
        return h;
    }

    public int getZoom() { return zoom; }

    public void nudgeZoom(int delta) {
        // Wider range for Flip — was capped at 7 (too far out)
        zoom = Math.max(2, Math.min(11, zoom + delta));
        project();
        invalidate();
    }

    public void pan(int dx, int dy) {
        double n = Math.pow(2, zoom);
        centerX += dx * 0.08;
        centerY += dy * 0.08;
        centerX = Math.max(0, Math.min(n, centerX));
        centerY = Math.max(0, Math.min(n, centerY));
        invalidate();
    }

    public void goHome() { project(); invalidate(); }

    public void shutdown() {
        pool.shutdownNow();
        synchronized (cache) {
            for (Bitmap b : cache.values()) if (b != null && !b.isRecycled()) b.recycle();
            cache.clear();
        }
    }

    private void project() {
        double n = Math.pow(2, zoom);
        centerX = ((lon + 180.0) / 360.0) * n;
        double latRad = Math.toRadians(lat);
        centerY = (1.0 - Math.log(Math.tan(latRad) + 1.0 / Math.cos(latRad)) / Math.PI) / 2.0 * n;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        canvas.drawColor(0xFF0B1C33);
        int tile = 256;
        double px = centerX * tile, py = centerY * tile;
        int startX = (int) Math.floor((px - w / 2.0) / tile);
        int startY = (int) Math.floor((py - h / 2.0) / tile);
        int endX = (int) Math.floor((px + w / 2.0) / tile);
        int endY = (int) Math.floor((py + h / 2.0) / tile);
        int max = 1 << zoom;
        int count = 0;
        for (int ty = startY; ty <= endY; ty++) {
            for (int tx = startX; tx <= endX; tx++) {
                if (tx < 0 || ty < 0 || tx >= max || ty >= max) continue;
                if (count++ >= 9) break;
                int left = (int) Math.round(tx * tile - px + w / 2.0);
                int top = (int) Math.round(ty * tile - py + h / 2.0);
                dst.set(left, top, left + tile, top + tile);
                Bitmap base = tileBitmap("base", tx, ty);
                if (base != null) canvas.drawBitmap(base, null, dst, null);
                else canvas.drawRect(dst, missingPaint);
                if (host != null && framePath != null) {
                    Bitmap rad = tileBitmap("radar", tx, ty);
                    if (rad != null) canvas.drawBitmap(rad, null, dst, null);
                }
            }
        }
        float cx = w / 2f, cy = h / 2f;
        float r = 12 * getResources().getDisplayMetrics().density;
        canvas.drawCircle(cx, cy, r, crossPaint);
        canvas.drawCircle(cx, cy, r / 2.5f, pinPaint);
    }

    private Bitmap tileBitmap(String kind, int x, int y) {
        String key = kind + "|" + zoom + "|" + x + "|" + y + "|" + (framePath == null ? "" : framePath);
        Bitmap cached = cache.get(key);
        if (cached != null && !cached.isRecycled()) return cached;
        Long failAt = failed.get(key);
        if (failAt != null && System.currentTimeMillis() - failAt < 45000) return null;
        if (!inflight.add(key)) return null;
        pool.execute(() -> {
            try {
                String url;
                if ("base".equals(kind)) {
                    // Free basemaps — no API key. Carto returns "API KEY REQUIRED" on many carriers.
                    byte[] bytes = null;
                    Exception last = null;
                    String[] urls = {
                            // ArcGIS World Street Map (z/y/x)
                            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"
                                    + zoom + "/" + y + "/" + x,
                            "https://tile.openstreetmap.org/" + zoom + "/" + x + "/" + y + ".png",
                            "https://tile.opentopomap.org/" + zoom + "/" + x + "/" + y + ".png"
                    };
                    for (String u : urls) {
                        try {
                            bytes = Http.getBytes(u);
                            if (bytes != null && bytes.length > 100) break;
                        } catch (Exception e) {
                            last = e;
                            bytes = null;
                        }
                    }
                    if (bytes == null) throw last != null ? last : new Exception("basemap failed");
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, decodeOpts);
                    if (bmp != null) {
                        failed.remove(key);
                        cache.put(key, bmp);
                    } else failed.put(key, System.currentTimeMillis());
                } else {
                    url = host + framePath + "/256/" + zoom + "/" + x + "/" + y + "/2/1_1.png";
                    byte[] bytes = Http.getBytes(url);
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, decodeOpts);
                    if (bmp != null) {
                        failed.remove(key);
                        cache.put(key, bmp);
                    } else failed.put(key, System.currentTimeMillis());
                }
            } catch (Exception e) {
                failed.put(key, System.currentTimeMillis());
            } finally {
                inflight.remove(key);
                ui.post(this::invalidate);
            }
        });
        return null;
    }
}
