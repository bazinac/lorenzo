package com.vocom.Screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vocom.Helpers.L10n;

class LeaderboardScreenTest {

    private static final String EXTRA_CHARS = "ÁČĎÉĚÍŇÓŘŠŤÚŮÝŽáčďéěíňóřšťúůýž–—•";

    @BeforeEach
    void setUp() {
        L10n.setCzech(false);
    }

    @Test
    void formatDistanceKmGroupsThousandsWithSpaces() {
        assertEquals("0 km", LeaderboardScreen.formatDistanceKm(0L));
        assertEquals("0 km", LeaderboardScreen.formatDistanceKm(-50L));
        assertEquals("750 km", LeaderboardScreen.formatDistanceKm(750L));
        assertEquals("9 000 km", LeaderboardScreen.formatDistanceKm(9000L));
        assertEquals("12 345 km", LeaderboardScreen.formatDistanceKm(12345L));
    }

    @Test
    void formatVictoryTimeMsFormatsMinutesTenthsAndHours() {
        assertEquals("--", LeaderboardScreen.formatVictoryTimeMs(0L));
        assertEquals("--", LeaderboardScreen.formatVictoryTimeMs(-100L));
        assertEquals("0:06.0", LeaderboardScreen.formatVictoryTimeMs(5999L));
        assertEquals("1:05.0", LeaderboardScreen.formatVictoryTimeMs(65000L));
        assertEquals("8:38.2", LeaderboardScreen.formatVictoryTimeMs(518230L));
        assertEquals("1:01:01.5", LeaderboardScreen.formatVictoryTimeMs(3661500L));
    }

    @Test
    void sanitizePlayerNameKeepsCzechNormalizesLatinAndFallsBackWhenEmpty() {
        assertEquals("Vojtěch Říha", LeaderboardScreen.sanitizePlayerName("Vojtěch  Říha", 1L));
        assertEquals("José Muller", LeaderboardScreen.sanitizePlayerName("José Müller", 2L));
        assertEquals("Francois Muller", LeaderboardScreen.sanitizePlayerName("François Müller", 2L));
        assertEquals("SkyPig", LeaderboardScreen.sanitizePlayerName("SkyPig 🚀🐷 日本", 3L));

        L10n.setCzech(false);
        assertEquals("Aeronaut #4", LeaderboardScreen.sanitizePlayerName("🚀✨", 4L));
        L10n.setCzech(true);
        assertEquals("Pilot #7", LeaderboardScreen.sanitizePlayerName("   ", 7L));
    }

    @Test
    void allLeaderboardLocalizationKeysExistAndUseBakedGlyphs() {
        Map<String, String> en = L10n.getAllEnStrings();
        Map<String, String> cs = L10n.getAllCsStrings();
        int lbKeys = 0;
        for (Map.Entry<String, String> entry : en.entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith("lb.")) {
                continue;
            }
            lbKeys++;
            assertTrue(cs.containsKey(key), "Missing CS translation for " + key);
            assertAllCharsRenderable(key + " (EN)", entry.getValue());
            assertAllCharsRenderable(key + " (CS)", cs.get(key));
        }
        assertTrue(lbKeys >= 24, "Expected at least 24 lb.* localization keys, found " + lbKeys);
        assertFalse(en.get("lb.title").isEmpty());
    }

    private static void assertAllCharsRenderable(String label, String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean ok = (c >= 32 && c <= 126) || EXTRA_CHARS.indexOf(c) >= 0;
            assertTrue(ok, "Unrenderable char '" + c + "' (U+" + Integer.toHexString(c) + ") in " + label + ": " + value);
        }
    }

}
