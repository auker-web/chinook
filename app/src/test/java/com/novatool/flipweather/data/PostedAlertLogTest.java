package com.novatool.flipweather.data;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class PostedAlertLogTest {
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long NOW = 1_700_000_000_000L; // fixed instant

    private static PostedAlertLog.Entry entry(String id, long postedAt, long expireAt) {
        return new PostedAlertLog.Entry(id, postedAt, expireAt, PostedAlertLog.notificationIdFor(id));
    }

    @Test
    public void pruneRemovesAfterThirtyDays() {
        PostedAlertLog.Entry old = entry("old", NOW - PostedAlertLog.MAX_AGE_MS - 1, 0);
        PostedAlertLog.Entry keep = entry("keep", NOW - PostedAlertLog.MAX_AGE_MS + DAY, 0);
        List<PostedAlertLog.Entry> kept = PostedAlertLog.prune(Arrays.asList(old, keep), NOW);
        assertEquals(1, kept.size());
        assertEquals("keep", kept.get(0).id);
    }

    @Test
    public void pruneRemovesAtExactlyThirtyDays() {
        PostedAlertLog.Entry edge = entry("edge", NOW - PostedAlertLog.MAX_AGE_MS, 0);
        List<PostedAlertLog.Entry> kept = PostedAlertLog.prune(Arrays.asList(edge), NOW);
        assertTrue(kept.isEmpty());
    }

    @Test
    public void pruneRemovesWhenAlertExpiresSooner() {
        PostedAlertLog.Entry expired = entry("gone", NOW - DAY, NOW - 1);
        PostedAlertLog.Entry living = entry("live", NOW - DAY, NOW + DAY);
        List<PostedAlertLog.Entry> kept = PostedAlertLog.prune(Arrays.asList(expired, living), NOW);
        assertEquals(1, kept.size());
        assertEquals("live", kept.get(0).id);
    }

    @Test
    public void deadlineUsesSoonerOfExpiryAndThirtyDays() {
        PostedAlertLog.Entry e = entry("a", NOW, NOW + 2 * DAY);
        assertEquals(NOW + 2 * DAY, PostedAlertLog.deadline(e));
        PostedAlertLog.Entry noExpiry = entry("b", NOW, 0);
        assertEquals(NOW + PostedAlertLog.MAX_AGE_MS, PostedAlertLog.deadline(noExpiry));
        PostedAlertLog.Entry farExpiry = entry("c", NOW, NOW + PostedAlertLog.MAX_AGE_MS + DAY);
        assertEquals(NOW + PostedAlertLog.MAX_AGE_MS, PostedAlertLog.deadline(farExpiry));
    }

    @Test
    public void pruneKeepsTwentyNineDayOldWithNoExpiry() {
        PostedAlertLog.Entry e = entry("ok", NOW - 29 * DAY, 0);
        List<PostedAlertLog.Entry> kept = PostedAlertLog.prune(Arrays.asList(e), NOW);
        assertEquals(1, kept.size());
    }

    @Test
    public void serializeParseRoundTrip() {
        List<PostedAlertLog.Entry> src = Arrays.asList(
                entry("https://api.weather.gov/alerts/urn:oid:2.49.0.1.840.0.abc", NOW, NOW + DAY),
                entry("aqi-160", NOW - DAY, 0)
        );
        String raw = PostedAlertLog.serialize(src);
        List<PostedAlertLog.Entry> back = PostedAlertLog.parse(raw);
        assertEquals(2, back.size());
        assertEquals(src.get(0).id, back.get(0).id);
        assertEquals(src.get(0).postedAt, back.get(0).postedAt);
        assertEquals(src.get(0).expireAt, back.get(0).expireAt);
        assertEquals(src.get(0).notifyId, back.get(0).notifyId);
        assertEquals(src.get(1).id, back.get(1).id);
    }

    @Test
    public void parseLegacyDoesNotRenotifyAndStartsThirtyDayClock() {
        List<PostedAlertLog.Entry> e = PostedAlertLog.parseLegacy("one|two|", NOW);
        assertEquals(2, e.size());
        assertEquals("one", e.get(0).id);
        assertEquals(NOW, e.get(0).postedAt);
        assertEquals(0L, e.get(0).expireAt);
        assertEquals(PostedAlertLog.notificationIdFor("one"), e.get(0).notifyId);
        List<PostedAlertLog.Entry> still = PostedAlertLog.prune(e, NOW + 29 * DAY);
        assertEquals(2, still.size());
        assertTrue(PostedAlertLog.prune(e, NOW + PostedAlertLog.MAX_AGE_MS).isEmpty());
    }

    @Test
    public void parseIsoMillisAcceptsCommonNwsForms() {
        long z = PostedAlertLog.parseIsoMillis("2024-01-15T12:00:00Z");
        long offset = PostedAlertLog.parseIsoMillis("2024-01-15T12:00:00+00:00");
        assertTrue(z > 0);
        assertEquals(z, offset);
        long chicago = PostedAlertLog.parseIsoMillis("2024-01-15T06:00:00-06:00");
        assertEquals(z, chicago);
        long frac = PostedAlertLog.parseIsoMillis("2024-01-15T12:00:00.123Z");
        assertEquals(z, frac);
        assertEquals(0L, PostedAlertLog.parseIsoMillis(""));
        assertEquals(0L, PostedAlertLog.parseIsoMillis("not-a-date"));
    }

    @Test
    public void notificationIdIsStableAndNonZero() {
        String id = "https://api.weather.gov/alerts/urn:oid:2.49.0.1.840.0.xyz";
        int a = PostedAlertLog.notificationIdFor(id);
        int b = PostedAlertLog.notificationIdFor(id);
        assertEquals(a, b);
        assertTrue(a > 0);
        assertEquals(1, PostedAlertLog.notificationIdFor(""));
    }

    @Test
    public void removedListsDroppedEntries() {
        PostedAlertLog.Entry a = entry("a", NOW, 0);
        PostedAlertLog.Entry b = entry("b", NOW, 0);
        List<PostedAlertLog.Entry> gone = PostedAlertLog.removed(Arrays.asList(a, b), Arrays.asList(a));
        assertEquals(1, gone.size());
        assertEquals("b", gone.get(0).id);
    }

    @Test
    public void pruneHandlesNullAndEmpty() {
        assertTrue(PostedAlertLog.prune(null, NOW).isEmpty());
        assertTrue(PostedAlertLog.prune(new ArrayList<PostedAlertLog.Entry>(), NOW).isEmpty());
        assertEquals("", PostedAlertLog.serialize(null));
        assertTrue(PostedAlertLog.parse("").isEmpty());
    }
}
