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

/**
 * Flip radar map. Basemap tiles are keyed without the radar frame so play
 * advances only the overlay — avoiding a full-map flash between frames.
 */
public final class RadarMapView extends View {
    private final ExecutorService pool = Executors.newFixedThreadPool(4);
    private final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    private volatile boolean alive = true;
    private final Map<String, Bitmap> cache = Collections.synchronizedMap(new LinkedHashMap<String, Bitmap>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Entry<String, Bitmap> eldest) {
            // Drop references only — never recycle off the UI thread while onDraw may still use them.
            return size() > 72;
        }
    });
    private final Map<String, Bitmap> lastRadar = new ConcurrentHashMap<>();
    private final Map<String, Long> failed = new ConcurrentHashMap<>();
    // newKeySet() needs API 24; a set backed by a concurrent map works on API 23.
    private final Set<String> inflight =
            Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());

    private double lat = 41.88, lon = -87.63;
    private double centerX, centerY;
    /** Start a bit more zoomed out so rural users see wider coverage. */
    int zoom = RadarZoom.DEFAULT;
    private String host, framePath;
    private final Paint crossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pinPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint missingPaint = new Paint();
    private final Paint radarPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect dst = new Rect();
    public RadarMapView(Context context) {
        super(context);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setWillNotDraw(false);
        crossPaint.setStyle(Paint.Style.STROKE);
        crossPaint.setStrokeWidth(3f);
        crossPaint.setColor(0xFF1A3A5C);
        pinPaint.setStyle(Paint.Style.FILL);
        pinPaint.setColor(0xFFE85D5D);
        missingPaint.setColor(0xFFD6DDE6);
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

    public void prefetchFrame(String host, String path) {
        String h = normalizeHost(host);
        String p = path == null ? null : (path.startsWith("/") ? path : "/" + path);
        if (h == null || p == null) return;
        int w = getWidth(), ht = getHeight();
        if (w <= 0 || ht <= 0) return;
        int tile = 256;
        double px = centerX * tile, py = centerY * tile;
        int startX = (int) Math.floor((px - w / 2.0) / tile);
        int startY = (int) Math.floor((py - ht / 2.0) / tile);
        int endX = (int) Math.floor((px + w / 2.0) / tile);
        int endY = (int) Math.floor((py + ht / 2.0) / tile);
        int max = 1 << zoom;
        int count = 0;
        String savedHost = this.host;
        String savedPath = this.framePath;
        this.host = h;
        this.framePath = p;
        for (int ty = startY; ty <= endY; ty++) {
            for (int tx = startX; tx <= endX; tx++) {
                if (tx < 0 || ty < 0 || tx >= max || ty >= max) continue;
                if (count++ >= 9) break;
                tileBitmap("radar", tx, ty, true);
            }
        }
        this.host = savedHost;
        this.framePath = savedPath;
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

    /** Changes zoom within {@link RadarZoom#MIN}..{@link RadarZoom#MAX}; returns false at a limit. */
    public boolean nudgeZoom(int delta) {
        int next = RadarZoom.apply(zoom, delta);
        if (next == zoom) return false;
        zoom = next;
        lastRadar.clear();
        project();
        invalidate();
        return true;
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
        alive = false;
        ui.removeCallbacksAndMessages(null);
        pool.shutdownNow();
        lastRadar.clear();
        synchronized (cache) {
            for (Bitmap b : cache.values()) {
                if (b != null && !b.isRecycled()) b.recycle();
            }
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
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        canvas.drawColor(0xFFD6DDE6);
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
                if (count++ >= 12) break;
                int left = (int) Math.round(tx * tile - px + w / 2.0);
                int top = (int) Math.round(ty * tile - py + h / 2.0);
                dst.set(left, top, left + tile, top + tile);
                Bitmap base = tileBitmap("base", tx, ty, false);
                if (base != null) canvas.drawBitmap(base, null, dst, null);
                else canvas.drawRect(dst, missingPaint);
                if (host != null && framePath != null) {
                    Bitmap rad = tileBitmap("radar", tx, ty, false);
                    if (rad == null) rad = lastRadar.get(cellKey(tx, ty));
                    if (rad != null && !rad.isRecycled()) {
                        canvas.drawBitmap(rad, null, dst, radarPaint);
                    }
                }
            }
        }
        float cx = w / 2f, cy = h / 2f;
        float r = 12 * getResources().getDisplayMetrics().density;
        canvas.drawCircle(cx, cy, r, crossPaint);
        canvas.drawCircle(cx, cy, r / 2.5f, pinPaint);
    }

    private String cellKey(int x, int y) {
        return zoom + "|" + x + "|" + y;
    }

    private Bitmap tileBitmap(String kind, int x, int y, boolean prefetchOnly) {
        if (!alive || pool.isShutdown()) return null;
        String key = "base".equals(kind)
                ? ("base|" + zoom + "|" + x + "|" + y)
                : ("radar|" + zoom + "|" + x + "|" + y + "|" + (framePath == null ? "" : framePath));
        Bitmap cached = cache.get(key);
        if (cached != null && !cached.isRecycled()) {
            if ("radar".equals(kind)) lastRadar.put(cellKey(x, y), cached);
            return cached;
        }
        Long failAt = failed.get(key);
        if (failAt != null && System.currentTimeMillis() - failAt < 30000) return null;
        if (!inflight.add(key)) return null;
        final String hostSnap = host;
        final String pathSnap = framePath;
        final int z = zoom;
        try {
            pool.execute(() -> {
                if (!alive) {
                    inflight.remove(key);
                    return;
                }
                try {
                    byte[] bytes;
                    // Options must be local — BitmapFactory.Options is not thread-safe
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    if ("base".equals(kind)) {
                        opts.inPreferredConfig = Bitmap.Config.RGB_565;
                        bytes = null;
                        Exception last = null;
                        String[] urls = {
                                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"
                                        + z + "/" + y + "/" + x,
                                "https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/"
                                        + z + "/" + y + "/" + x,
                                "https://tile.openstreetmap.de/" + z + "/" + x + "/" + y + ".png",
                                "https://tile.openstreetmap.org/" + z + "/" + x + "/" + y + ".png"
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
                    } else {
                        // RainViewer tiles are RGBA
                        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
                        if (hostSnap == null || pathSnap == null) return;
                        String url = hostSnap + pathSnap + "/256/" + z + "/" + x + "/" + y + "/2/1_1.png";
                        bytes = Http.getBytes(url);
                    }
                    if (!alive) return;
                    Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);
                    if (bmp == null) {
                        bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    }
                    if (bmp != null) {
                        failed.remove(key);
                        cache.put(key, bmp);
                        if ("radar".equals(kind)) lastRadar.put(z + "|" + x + "|" + y, bmp);
                    } else {
                        failed.put(key, System.currentTimeMillis());
                    }
                } catch (Exception e) {
                    failed.put(key, System.currentTimeMillis());
                } finally {
                    inflight.remove(key);
                    if (alive && !prefetchOnly) ui.post(() -> {
                        if (alive) invalidate();
                    });
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException ignored) {
            inflight.remove(key);
        }
        return null;
    }
}
