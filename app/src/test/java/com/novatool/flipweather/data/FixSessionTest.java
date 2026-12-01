package com.novatool.flipweather.data;

import static org.junit.Assert.*;

import org.junit.Test;

import com.novatool.flipweather.data.FixSession.Action;
import com.novatool.flipweather.data.FixSession.TimeoutAction;

public class FixSessionTest {
    private static final long FRESH = 5_000L, STALE = 24L * 3600 * 1000;

    @Test public void staleSavedFixIsIgnoredSoWeKeepWaiting() {
        FixSession s = new FixSession();
        assertEquals(Action.IGNORE, s.onFix(STALE, 50f, false));   // the Abbotsford bug
        assertFalse(s.hasDelivered());
        assertFalse(s.isDone());
    }

    @Test public void quickNetworkFixIsUsedAtOnceThenGpsUpgrades() {
        FixSession s = new FixSession();
        assertEquals(Action.DELIVER, s.onFix(FRESH, 1800f, false));
        assertFalse(s.isDone());                                   // still listening for GPS
        assertEquals(Action.UPGRADE_AND_STOP, s.onFix(FRESH, 12f, true));
        assertTrue(s.isDone());
        assertEquals(Action.IGNORE, s.onFix(FRESH, 5f, true));     // nothing after finish
    }

    @Test public void gpsFirstFinishesImmediately() {
        FixSession s = new FixSession();
        assertEquals(Action.DELIVER_AND_STOP, s.onFix(FRESH, 15f, true));
        assertTrue(s.isDone());
    }

    @Test public void accurateNetworkFixFinishesImmediately() {
        assertEquals(Action.DELIVER_AND_STOP, new FixSession().onFix(FRESH, 120f, false));
    }

    @Test public void timeoutWithNoFixReportsErrorAndEndsTheSession() {
        FixSession s = new FixSession();
        assertEquals(TimeoutAction.REPORT_ERROR, s.onTimeout());
        assertTrue(s.isDone());
        assertEquals(Action.IGNORE, s.onFix(FRESH, 10f, true));    // late fix after timeout
        assertEquals(TimeoutAction.NOTHING, s.onTimeout());        // fires once
    }

    @Test public void timeoutAfterAFixIsSilent() {
        FixSession s = new FixSession();
        s.onFix(FRESH, 2000f, false);
        assertEquals(TimeoutAction.NOTHING, s.onTimeout());
        assertTrue(s.isDone());
    }

    @Test public void cancelledSessionNeverDeliversOrErrors() {
        FixSession s = new FixSession();
        s.cancel();
        assertEquals(Action.IGNORE, s.onFix(FRESH, 10f, true));
        assertEquals(TimeoutAction.NOTHING, s.onTimeout());
    }

    @Test public void eachPressIsIndependentOfThePreviousOne() {
        FixSession first = new FixSession();
        assertEquals(Action.DELIVER_AND_STOP, first.onFix(FRESH, 10f, true));
        // second press during the same app run starts clean: not "done", not "delivered"
        FixSession second = new FixSession();
        assertFalse(second.isDone());
        assertFalse(second.hasDelivered());
        assertEquals(Action.DELIVER_AND_STOP, second.onFix(FRESH, 10f, true));
    }
}
