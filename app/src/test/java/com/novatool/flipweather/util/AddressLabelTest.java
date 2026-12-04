package com.novatool.flipweather.util;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class AddressLabelTest {
    private static Map<String, String> m(String... kv) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) map.put(kv[i], kv[i + 1]);
        return map;
    }

    @Test public void zipSearchResultForEureka() {
        // Nominatim postcode search for 95501 with addressdetails=1
        assertEquals("Eureka, CA", AddressLabel.label(m(
                "city", "Eureka", "county", "Humboldt County", "state", "California",
                "ISO3166-2-lvl4", "US-CA", "postcode", "95501", "country_code", "us")));
    }

    @Test public void postcodeIsNeverTheName() {
        Map<String, String> onlyZip = m("postcode", "95501", "state", "California",
                "ISO3166-2-lvl4", "US-CA");
        assertEquals("", AddressLabel.label(onlyZip));          // caller must look further
        assertEquals("", AddressLabel.settlement(onlyZip));
        assertFalse(AddressLabel.labelOrCounty(onlyZip).contains("95501"));
    }

    @Test public void reverseLookupTown() {
        assertEquals("Withee, WI", AddressLabel.label(m(
                "town", "Withee", "county", "Clark County", "state", "Wisconsin",
                "ISO3166-2-lvl4", "US-WI", "postcode", "54498")));
    }

    @Test public void reverseLookupVillage() {
        assertEquals("Curtiss, WI", AddressLabel.label(m(
                "village", "Curtiss", "county", "Clark County", "state", "Wisconsin",
                "ISO3166-2-lvl4", "US-WI")));
    }

    @Test public void reverseLookupHamlet() {
        assertEquals("Chili, WI", AddressLabel.label(m(
                "hamlet", "Chili", "county", "Clark County", "state", "Wisconsin",
                "ISO3166-2-lvl4", "US-WI", "postcode", "54420")));
    }

    @Test public void cityBeatsTownBeatsVillageBeatsHamlet() {
        assertEquals("A, WI", AddressLabel.label(m("hamlet", "D", "village", "C", "town", "B",
                "city", "A", "ISO3166-2-lvl4", "US-WI")));
        assertEquals("B, WI", AddressLabel.label(m("hamlet", "D", "village", "C", "town", "B",
                "ISO3166-2-lvl4", "US-WI")));
        assertEquals("C, WI", AddressLabel.label(m("hamlet", "D", "village", "C",
                "ISO3166-2-lvl4", "US-WI")));
    }

    @Test public void countyIsOnlyALastResort() {
        Map<String, String> rural = m("county", "Clark County", "state", "Wisconsin",
                "ISO3166-2-lvl4", "US-WI");
        assertEquals("", AddressLabel.label(rural));
        assertEquals("Clark County, WI", AddressLabel.labelOrCounty(rural));
    }

    @Test public void fullStateNameWhenNoIsoCode() {
        assertEquals("Eureka, California", AddressLabel.label(m("city", "Eureka",
                "state", "California")));
    }

    @Test public void noStateAndBlankValues() {
        assertEquals("Eureka", AddressLabel.label(m("city", " Eureka ")));
        assertEquals("", AddressLabel.label(m("city", "  ", "town", "")));
        assertEquals("", AddressLabel.label(null));
    }

    @Test public void stateNotRepeatedWhenNameIsState() {
        assertEquals("Wisconsin", AddressLabel.label(m("city", "Wisconsin", "state", "Wisconsin")));
    }

    @Test public void wisconsinTownshipIsDetected() {
        assertTrue(AddressLabel.isCivilDivision("Town of Unity"));
        assertTrue(AddressLabel.isCivilDivision("Township of Lee"));
        assertTrue(AddressLabel.isCivilDivision("South Chicago Township"));
        assertFalse(AddressLabel.isCivilDivision("Unity"));
        assertFalse(AddressLabel.isCivilDivision("Townsend"));
        assertFalse(AddressLabel.isCivilDivision("Township"));
        assertTrue(AddressLabel.labelIsCivilDivision("Town of Sherman, WI"));
        assertFalse(AddressLabel.labelIsCivilDivision("Unity, WI"));
        assertEquals("Unity, WI", AddressLabel.withName("Town of Unity, WI", "Unity"));
        assertEquals("Unity", AddressLabel.withName("Town of Unity", "Unity"));
    }

    @Test public void townshipUnderCityKeyIsKeptOnlyAsLastResort() {
        // Nominatim files Wisconsin towns under "city": {"city": "Town of Sherman"}
        Map<String, String> onlyTownship = m("city", "Town of Sherman", "county", "Clark County",
                "state", "Wisconsin", "ISO3166-2-lvl4", "US-WI");
        assertEquals("Town of Sherman, WI", AddressLabel.label(onlyTownship));
        // ...but a real place in the same address wins over it
        assertEquals("Withee, WI", AddressLabel.label(m("city", "Town of Sherman",
                "hamlet", "Withee", "state", "Wisconsin", "ISO3166-2-lvl4", "US-WI")));
    }

    @Test public void villageOfPrefixIsDropped() {
        assertEquals("Unity, WI", AddressLabel.label(m("village", "Village of Unity",
                "state", "Wisconsin", "ISO3166-2-lvl4", "US-WI")));
    }
}
