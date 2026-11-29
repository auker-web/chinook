package com.novatool.flipweather.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RadarZoomTest {
    @Test public void maxIsTheLastZoomRainViewerServes() {
        assertEquals(7, RadarZoom.MAX);
        assertTrue(RadarZoom.MIN < RadarZoom.DEFAULT && RadarZoom.DEFAULT <= RadarZoom.MAX);
    }

    @Test public void zoomingInNeverPassesMax() {
        int z = RadarZoom.DEFAULT;
        for (int i = 0; i < 20; i++) z = RadarZoom.apply(z, 1);
        assertEquals(RadarZoom.MAX, z);
    }

    @Test public void zoomingOutNeverPassesMin() {
        int z = RadarZoom.DEFAULT;
        for (int i = 0; i < 20; i++) z = RadarZoom.apply(z, -1);
        assertEquals(RadarZoom.MIN, z);
    }

    @Test public void clampFixesOutOfRangeValues() {
        assertEquals(RadarZoom.MAX, RadarZoom.clamp(11));
        assertEquals(RadarZoom.MAX, RadarZoom.clamp(8));
        assertEquals(RadarZoom.MIN, RadarZoom.clamp(0));
    }

    @Test public void limitMessageOnlyAtTheLimit() {
        assertNull(RadarZoom.limitMessage(6, 1));
        assertNotNull(RadarZoom.limitMessage(7, 1));
        assertTrue(RadarZoom.limitMessage(7, 1).contains("Z7"));
        assertNull(RadarZoom.limitMessage(3, -1));
        assertNotNull(RadarZoom.limitMessage(2, -1));
        assertNull(RadarZoom.limitMessage(7, -1));   // zooming out from max is fine
        assertNull(RadarZoom.limitMessage(2, 1));
    }

    @Test public void atLimitMatchesApply() {
        for (int z = RadarZoom.MIN; z <= RadarZoom.MAX; z++) {
            for (int delta : new int[]{-1, 1}) {
                assertEquals(RadarZoom.apply(z, delta) == z, RadarZoom.atLimit(z, delta));
            }
        }
        assertFalse(RadarZoom.atLimit(5, 0));
    }

    @Test public void statusTag() {
        assertEquals(" MAX", RadarZoom.statusTag(7));
        assertEquals(" MIN", RadarZoom.statusTag(2));
        assertEquals("", RadarZoom.statusTag(5));
    }
}
