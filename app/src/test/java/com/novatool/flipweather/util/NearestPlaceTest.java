package com.novatool.flipweather.util;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class NearestPlaceTest {
    private static NearestPlace.Candidate c(String name, String kind, double lat, double lon) {
        return new NearestPlace.Candidate(name, kind, lat, lon);
    }

    @Test public void nearestIncorporatedPlaceWins() {
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Far City", "city", 44.90, -90.10));
        l.add(c("Near Village", "village", 44.78, -90.36));
        l.add(c("Mid Town", "town", 44.80, -90.30));
        assertEquals("Near Village", NearestPlace.pick(l, 44.76, -90.38));
    }

    @Test public void incorporatedBeatsSlightlyCloserHamletThatIsNotNear() {
        // hamlet ~4.4 km away, village ~6.2 km away: not within 3 km and not 2x as far
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Tiny Hamlet", "hamlet", 44.80, -90.38));
        l.add(c("Real Village", "village", 44.816, -90.38));
        assertEquals("Real Village", NearestPlace.pick(l, 44.76, -90.38));
    }

    @Test public void incorporatedBeatsHamletThatIsFartherAway() {
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Far Hamlet", "hamlet", 44.82, -90.38));    // ~6.7 km
        l.add(c("Real Village", "village", 44.78, -90.38)); // ~2.2 km
        assertEquals("Real Village", NearestPlace.pick(l, 44.76, -90.38));
    }

    @Test public void hamletWithinThreeKmBeatsFartherIncorporatedPlace() {
        // Alloway NJ: CDP 0.8 km away, city 9.7 km away
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Alloway", "hamlet", 39.5555, -75.3590));
        l.add(c("Salem", "city", 39.5720, -75.4670));
        assertEquals("Alloway", NearestPlace.pick(l, 39.56, -75.36));
    }

    @Test public void hamletBeyondThreeKmWinsWhenIncorporatedIsMoreThanTwiceAsFar() {
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Mid Hamlet", "hamlet", 44.80, -90.38));    // ~4.4 km
        l.add(c("Far City", "city", 44.86, -90.38));        // ~11.1 km
        assertEquals("Mid Hamlet", NearestPlace.pick(l, 44.76, -90.38));
    }

    @Test public void hamletBeyondThreeKmLosesWhenIncorporatedIsLessThanTwiceAsFar() {
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Mid Hamlet", "hamlet", 44.80, -90.38));    // ~4.4 km
        l.add(c("Village", "village", 44.83, -90.38));      // ~7.8 km (1.75x)
        assertEquals("Village", NearestPlace.pick(l, 44.76, -90.38));
    }

    @Test public void closerIncorporatedPlaceBeatsHamletEvenWithinThreeKm() {
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Hamlet", "hamlet", 44.78, -90.38));        // ~2.2 km
        l.add(c("Village", "village", 44.765, -90.38));     // ~0.6 km
        assertEquals("Village", NearestPlace.pick(l, 44.76, -90.38));
    }

    @Test public void farIncorporatedPlaceIsKeptWhenNoCommunityIsNear() {
        // Town of Ohio NY: only Remsen (~24 km) in range, no CDP
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Remsen", "village", 43.3260, -75.1900));
        assertEquals("Remsen", NearestPlace.pick(l, 43.48, -74.97));
    }

    @Test public void hamletOnlyWhenNoIncorporatedPlaceInRange() {
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Tiny Hamlet", "hamlet", 44.77, -90.38));
        l.add(c("Distant City", "city", 46.5, -90.0));      // > 25 km
        assertEquals("Tiny Hamlet", NearestPlace.pick(l, 44.76, -90.38));
    }

    @Test public void nothingInRangeGivesEmpty() {
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Distant City", "city", 46.5, -90.0));
        l.add(c("Distant Hamlet", "hamlet", 44.95, -90.38)); // > 10 km
        assertEquals("", NearestPlace.pick(l, 44.76, -90.38));
        assertEquals("", NearestPlace.pick(new ArrayList<NearestPlace.Candidate>(), 44.76, -90.38));
    }

    @Test public void townshipNamedAndBlankNodesAreSkipped() {
        List<NearestPlace.Candidate> l = new ArrayList<>();
        l.add(c("Town of Sherman", "village", 44.7601, -90.3801));
        l.add(c("", "village", 44.7602, -90.3802));
        l.add(c("Greenwood", "city", 44.77, -90.32));
        assertEquals("Greenwood", NearestPlace.pick(l, 44.76, -90.38));
    }

    @Test public void distanceIsInMetres() {
        // one degree of latitude is about 111 km
        assertEquals(111195, NearestPlace.meters(44, -90, 45, -90), 200);
    }
}
