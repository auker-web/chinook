package com.novatool.flipweather.data;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/**
 * On-disk log of posted alert notifications. One line per alert:
 * {@code notifyId\\tpostedAtMillis\\texpireAtMillis\\tid}
 * The id is last so it may contain tabs only if we never emit them (NWS ids do not).
 * Pure Java so the 30-day prune can be unit-tested without Android.
 */
public final class PostedAlertLog {
    public static final long MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000;

    public static final class Entry {
        public final String id;
        public final long postedAt;
        /** Epoch millis when the alert itself expires; 0 if unknown. */
        public final long expireAt;
        public final int notifyId;

        public Entry(String id, long postedAt, long expireAt, int notifyId) {
            this.id = id == null ? "" : id;
            this.postedAt = postedAt;
            this.expireAt = expireAt;
            this.notifyId = notifyId;
        }
    }

    private PostedAlertLog() {}

    public static int notificationIdFor(String alertId) {
        int h = (alertId == null ? "" : alertId).hashCode();
        if (h == Integer.MIN_VALUE) h = 1;
        if (h < 0) h = -h;
        if (h == 0) h = 1;
        return h;
    }

    /** Deadline used for timeout and prune: 30 days after post, or alert expiry if sooner. */
    public static long deadline(Entry e) {
        long d = e.postedAt + MAX_AGE_MS;
        if (e.expireAt > 0 && e.expireAt < d) d = e.expireAt;
        return d;
    }

    /**
     * Drop entries that have reached their deadline. {@code now} is epoch millis.
     * Does not mutate {@code entries}.
     */
    public static List<Entry> prune(List<Entry> entries, long now) {
        List<Entry> kept = new ArrayList<>();
        if (entries == null) return kept;
        for (Entry e : entries) {
            if (e == null || e.id.isEmpty()) continue;
            if (now >= deadline(e)) continue;
            kept.add(e);
        }
        return kept;
    }

    /** Entries in {@code previous} that are not in {@code kept} (for cancelling notifications). */
    public static List<Entry> removed(List<Entry> previous, List<Entry> kept) {
        List<Entry> out = new ArrayList<>();
        if (previous == null) return out;
        for (Entry e : previous) {
            if (e == null) continue;
            boolean found = false;
            if (kept != null) {
                for (Entry k : kept) {
                    if (k != null && e.id.equals(k.id)) { found = true; break; }
                }
            }
            if (!found) out.add(e);
        }
        return out;
    }

    public static List<Entry> parse(String raw) {
        List<Entry> out = new ArrayList<>();
        if (raw == null || raw.length() == 0) return out;
        // New format: one record per line.
        if (raw.indexOf('\t') >= 0 || raw.indexOf('\n') >= 0) {
            String[] lines = raw.split("\n", -1);
            for (String line : lines) {
                if (line == null || line.length() == 0) continue;
                String[] p = line.split("\t", 4);
                if (p.length < 4) continue;
                try {
                    int notifyId = Integer.parseInt(p[0]);
                    long postedAt = Long.parseLong(p[1]);
                    long expireAt = Long.parseLong(p[2]);
                    String id = p[3];
                    if (id.length() == 0) continue;
                    out.add(new Entry(id, postedAt, expireAt, notifyId));
                } catch (NumberFormatException ignored) {}
            }
            return out;
        }
        // Legacy 1.0.38 pipe-separated ids, no timestamps. Treat as posted at {migratedAt}.
        return parseLegacy(raw, 0L);
    }

    /**
     * Migrate {@code last_alert_ids} ("id1|id2") using {@code migratedAt} as postedAt
     * so we do not re-notify, and they expire 30 days from migration if no expiry is known.
     */
    public static List<Entry> parseLegacy(String raw, long migratedAt) {
        List<Entry> out = new ArrayList<>();
        if (raw == null || raw.length() == 0) return out;
        for (String s : raw.split("\\|")) {
            if (s == null || s.length() == 0) continue;
            out.add(new Entry(s, migratedAt, 0L, notificationIdFor(s)));
        }
        return out;
    }

    public static String serialize(List<Entry> entries) {
        if (entries == null || entries.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Entry e : entries) {
            if (e == null || e.id.length() == 0) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(e.notifyId).append('\t')
                    .append(e.postedAt).append('\t')
                    .append(e.expireAt).append('\t')
                    .append(e.id);
        }
        return sb.toString();
    }

    public static Entry find(List<Entry> entries, String id) {
        if (entries == null || id == null) return null;
        for (Entry e : entries) {
            if (e != null && id.equals(e.id)) return e;
        }
        return null;
    }

    /** Parse an NWS-style ISO-8601 timestamp to epoch millis, or 0 if it cannot be read. */
    public static long parseIsoMillis(String raw) {
        if (raw == null) return 0;
        String s = raw.trim();
        if (s.length() < 19) return 0;
        try {
            // Drop fractional seconds: 2024-01-02T03:04:05.123Z
            s = s.replaceAll("\\.\\d+", "");
            if (s.endsWith("Z") || s.endsWith("z")) {
                s = s.substring(0, s.length() - 1) + "+0000";
            }
            // +00:00 or -06:00 -> +0000 / -0600
            if (s.matches(".*[+-]\\d\\d:\\d\\d$")) {
                s = s.substring(0, s.length() - 3) + s.substring(s.length() - 2);
            }
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US);
            f.setLenient(false);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date d = f.parse(s);
            return d == null ? 0L : d.getTime();
        } catch (Exception e) {
            return 0L;
        }
    }
}
