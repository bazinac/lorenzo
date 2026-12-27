package com.vocom.Journey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Food.Kind;
import com.vocom.Helpers.L10n;
import com.vocom.Screens.AlmanacScreen;
import com.vocom.Screens.IntroScreen;
import com.vocom.Screens.PracticeScreen;
import com.vocom.Screens.VictoryScreen;

class JourneyConfigTest {

    @Test
    void defaultJourneyHasTenCountriesSpanningFiveHundredFloorsAndNineThousandKm() {
        JourneyConfig journey = JourneyConfig.createDefault();
        assertEquals(10, journey.getCountryCount());
        assertEquals(500, JourneyConfig.TOTAL_FLOORS);
        assertEquals(9000, JourneyConfig.TOTAL_KM);

        assertEquals("CZECHIA", journey.getCountry(0).displayName);
        assertEquals("GREECE", journey.getCountry(1).displayName);
        assertEquals("TURKEY", journey.getCountry(2).displayName);
        assertEquals("GEORGIA", journey.getCountry(3).displayName);
        assertEquals("RUSSIA", journey.getCountry(4).displayName);
        assertEquals("INDIA", journey.getCountry(5).displayName);
        assertEquals("NEPAL", journey.getCountry(6).displayName);
        assertEquals("CHINA", journey.getCountry(7).displayName);
        assertEquals("SOUTH KOREA", journey.getCountry(8).displayName);
        assertEquals("JAPAN", journey.getCountry(9).displayName);

        int expectedStart = 1;
        for (int i = 0; i < 10; i++) {
            CountryConfig c = journey.getCountry(i);
            assertEquals(expectedStart, c.startFloor);
            assertEquals(expectedStart + 49, c.endFloor);
            expectedStart += 50;

            assertEquals(10, c.onPlatBonus + c.onPlatNeutral + c.onPlatMalus + c.onPlatEmpty,
                    "onPlat bag must sum to 10 in " + c.displayName);
            assertEquals(10, c.aerialBonus + c.aerialNeutral + c.aerialMalus + c.aerialEmpty,
                    "aerial bag must sum to 10 in " + c.displayName);
            assertFalse(c.bonusPool.isEmpty());
            assertFalse(c.neutralPool.isEmpty());
            assertFalse(c.malusPool.isEmpty());
            assertFalse(c.specialPool.isEmpty());

            // Verify all UI strings are 7-bit printable ASCII for upheaval*.fnt
            assertAscii(c.displayName);
            assertAscii(c.bannerSubtitle);
        }

        // Verify Georgia & Russia feature signature specials without AMANITA RNG punishment
        assertFalse(journey.getCountry(3).specialPool.contains(Kind.AMANITA));
        assertTrue(journey.getCountry(4).specialPool.contains(Kind.VODKA));
        assertFalse(journey.getCountry(4).specialPool.contains(Kind.AMANITA));
        assertEquals(SpecialEffectType.IRON_STOMACH, FoodRegistry.get(Kind.VODKA).specialEffectType);

        // Verify all SpecialEffectType entries have pure-ASCII labels, hints, balanced durations, and music paths
        for (SpecialEffectType type : SpecialEffectType.values()) {
            assertNotNull(type.label);
            assertNotNull(type.hint);
            assertAscii(type.label);
            assertAscii(type.hint);
            if (type != SpecialEffectType.NONE) {
                assertFalse(type.hint.isEmpty(), "Missing hint for " + type);
                assertTrue(type.durationSeconds >= 10.5f && type.durationSeconds <= 13.0f,
                        "Expected balanced duration [10.5..13.0] for " + type + ", got " + type.durationSeconds);
                assertNotNull(type.musicPath, "Missing musicPath for " + type);
            }
        }
    }

    @Test
    void everyFoodKindHasRegistrySpecAndValidFallback() {
        for (Kind kind : Kind.values()) {
            FoodSpec spec = FoodRegistry.get(kind);
            assertNotNull(spec, "Missing FoodSpec for " + kind);
            assertNotNull(spec.fallbackKind, "Missing fallbackKind for " + kind);
            assertEquals(kind, spec.kind);
            if (kind != Kind.NOTHING) {
                assertTrue(spec.effectType != EffectType.NOTHING, "Non-NOTHING kind mapped to NOTHING: " + kind);
                assertNotNull(spec.displayName, "Missing displayName for " + kind);
                assertFalse(spec.displayName.isEmpty(), "Empty displayName for " + kind);
                assertAscii(spec.displayName);
            }
        }
    }

    @Test
    void difficultyIncreasesMonotonicallyFromCzechiaToJapan() {
        JourneyConfig journey = JourneyConfig.createDefault();
        double prevCrossTime = -1.0;
        double prevGapRatio = -1.0;
        double prevRideWindow = Double.MAX_VALUE;

        for (CountryConfig c : journey.getCountries()) {
            double speed = Math.abs(c.scrollSpeed);
            double crossTime = c.platformGap / speed;
            double gapRatio = (c.platformGap * c.gravity) / (2.0 * speed * 210.0);
            double rideWindow = c.platformWidth / speed;

            if (prevCrossTime >= 0.0) {
                assertTrue(crossTime >= prevCrossTime - 0.005,
                        "Gap crossing time shrunk in " + c.displayName + ": " + crossTime + " < " + prevCrossTime);
                assertTrue(gapRatio > prevGapRatio,
                        "Single-jump gap ratio must strictly rise in " + c.displayName + ": " + gapRatio + " <= " + prevGapRatio);
                assertTrue(rideWindow < prevRideWindow,
                        "Platform ride window must strictly tighten in " + c.displayName + ": " + rideWindow + " >= " + prevRideWindow);
            }

            prevCrossTime = crossTime;
            prevGapRatio = gapRatio;
            prevRideWindow = rideWindow;
        }
    }

    @Test
    void almanacAndPracticeUnlockOnlyCountriesAlreadyReached() {
        for (int furthest = 0; furthest < JourneyConfig.COUNTRY_COUNT; furthest++) {
            for (int c = 0; c < JourneyConfig.COUNTRY_COUNT; c++) {
                boolean expected = c <= furthest;
                assertEquals(expected, AlmanacScreen.isCountryUnlocked(c, furthest),
                        "Almanac lock mismatch for country " + c + " when furthest=" + furthest);
                assertEquals(expected, PracticeScreen.isCountryUnlocked(c, furthest),
                        "Practice lock mismatch for country " + c + " when furthest=" + furthest);
            }
            assertFalse(AlmanacScreen.isCountryUnlocked(-1, furthest));
            assertFalse(PracticeScreen.isCountryUnlocked(-1, furthest));
        }
    }

    @Test
    void flightMapWaypointsStayWithinSafeBoundsAndHaveClearSeparation() {
        assertEquals(JourneyConfig.COUNTRY_COUNT, AlmanacScreen.ROUTE_WAYPOINTS.length);
        for (int i = 0; i < AlmanacScreen.ROUTE_WAYPOINTS.length; i++) {
            float u = AlmanacScreen.ROUTE_WAYPOINTS[i][0];
            float v = AlmanacScreen.ROUTE_WAYPOINTS[i][1];
            assertTrue(u >= 0.05f && u <= 0.95f, "Waypoint u out of bounds at " + i + ": " + u);
            assertTrue(v >= 0.18f && v <= 0.70f, "Waypoint v out of bounds at " + i + ": " + v);
            if (i > 0) {
                float du = u - AlmanacScreen.ROUTE_WAYPOINTS[i - 1][0];
                float dv = v - AlmanacScreen.ROUTE_WAYPOINTS[i - 1][1];
                double dist = Math.sqrt(du * du + dv * dv);
                assertTrue(dist >= 0.06, "Consecutive waypoints too close at " + i + ": " + dist);
            }
        }
    }

    @Test
    void introUiStringsAreNonEmptyPrintableAscii() {
        assertTrue(IntroScreen.UI_STRINGS.length > 0);
        for (String s : IntroScreen.UI_STRINGS) {
            assertNotNull(s);
            assertFalse(s.isEmpty());
            assertFontSupported(s, false);
        }
    }

    @Test
    void victoryUiStringsAreNonEmptyPrintableAscii() {
        assertTrue(VictoryScreen.UI_STRINGS.length > 0);
        for (String s : VictoryScreen.UI_STRINGS) {
            assertNotNull(s);
            assertFalse(s.isEmpty());
            assertFontSupported(s, false);
        }
    }

    @Test
    void czechAndEnglishLocalizationCoverAllStringsAndGlyphs() throws IOException {
        Map<String, String> en = L10n.getAllEnStrings();
        Map<String, String> cs = L10n.getAllCsStrings();
        assertEquals(en.keySet(), cs.keySet(), "EN and CS key sets must match");
        assertFalse(en.isEmpty());

        for (Map.Entry<String, String> e : en.entrySet()) {
            assertNotNull(e.getValue(), "Null EN for " + e.getKey());
            assertFalse(e.getValue().isEmpty(), "Empty EN for " + e.getKey());
            assertFontSupported(e.getValue(), true);
        }
        for (Map.Entry<String, String> e : cs.entrySet()) {
            assertNotNull(e.getValue(), "Null CS for " + e.getKey());
            assertFalse(e.getValue().isEmpty(), "Empty CS for " + e.getKey());
            assertFontSupported(e.getValue(), true);
        }

        JourneyConfig journey = JourneyConfig.createDefault();
        Map<String, String> countryNamesCs = L10n.getAllCzechCountryNames();
        Map<String, String> countrySubsCs = L10n.getAllCzechCountrySubtitles();
        for (CountryConfig c : journey.getCountries()) {
            String cn = countryNamesCs.get(c.id);
            String sub = countrySubsCs.get(c.id);
            assertNotNull(cn, "Missing Czech country name for " + c.id);
            assertFalse(cn.isEmpty(), "Empty Czech country name for " + c.id);
            assertNotNull(sub, "Missing Czech subtitle for " + c.id);
            assertFalse(sub.isEmpty(), "Empty Czech subtitle for " + c.id);
            assertFontSupported(cn, false);
            assertFontSupported(sub, false);
        }

        Map<Kind, String> foodsCs = L10n.getAllCzechFoodNames();
        for (Kind kind : Kind.values()) {
            if (kind == Kind.NOTHING) {
                continue;
            }
            String name = foodsCs.get(kind);
            assertNotNull(name, "Missing Czech food name for " + kind);
            assertFalse(name.isEmpty(), "Empty Czech food name for " + kind);
            assertFontSupported(name, false);
        }

        Map<SpecialEffectType, String> specLabelsCs = L10n.getAllCzechSpecialLabels();
        Map<SpecialEffectType, String> specHintsCs = L10n.getAllCzechSpecialHints();
        for (SpecialEffectType type : SpecialEffectType.values()) {
            if (type == SpecialEffectType.NONE) {
                continue;
            }
            String label = specLabelsCs.get(type);
            String hint = specHintsCs.get(type);
            assertNotNull(label, "Missing Czech special label for " + type);
            assertFalse(label.isEmpty(), "Empty Czech special label for " + type);
            assertNotNull(hint, "Missing Czech special hint for " + type);
            assertFalse(hint.isEmpty(), "Empty Czech special hint for " + type);
            assertFontSupported(label, false);
            assertFontSupported(hint, false);
        }

        // Verify both Option C bitmap font .fnt descriptors contain all printable ASCII, 30 Czech diacritics, and –, —, •
        String[] fontNames = { "upheaval", "ui_roboto" };
        for (String fn : fontNames) {
            Path fntPath = resolveAsset("android/assets/data/" + fn + ".fnt");
            assertTrue(Files.exists(fntPath), "Missing font file: " + fntPath);
            Set<Integer> ids = new HashSet<Integer>();
            for (String line : Files.readAllLines(fntPath, StandardCharsets.UTF_8)) {
                if (line.startsWith("char id=")) {
                    String idStr = line.substring("char id=".length()).trim().split("\\s+")[0];
                    ids.add(Integer.parseInt(idStr));
                }
            }
            for (int c = 32; c <= 126; c++) {
                assertTrue(ids.contains(c),
                        fn + ".fnt missing ASCII char '" + (char) c + "' (id=" + c + ")");
            }
            for (int i = 0; i < CZECH_CHARS.length(); i++) {
                char ch = CZECH_CHARS.charAt(i);
                assertTrue(ids.contains((int) ch),
                        fn + ".fnt missing Czech char '" + ch + "' (id=" + (int) ch + ")");
            }
            for (int i = 0; i < EXTRA_CHARS.length(); i++) {
                char ch = EXTRA_CHARS.charAt(i);
                assertTrue(ids.contains((int) ch),
                        fn + ".fnt missing typographic char '" + ch + "' (id=" + (int) ch + ")");
            }
        }

        boolean prev = L10n.isCzech();
        try {
            L10n.setCzech(true);
            assertEquals("CZ", L10n.getLangCode());
            assertEquals("HRÁT", L10n.t("menu.play"));
            assertEquals("ČESKO", L10n.countryName(journey.getCountry(0)));
            assertEquals("PIVO", L10n.foodName(Kind.BEER));
            L10n.setCzech(false);
            assertEquals("EN", L10n.getLangCode());
            assertEquals("PLAY", L10n.t("menu.play"));
            assertEquals("CZECHIA", L10n.countryName(journey.getCountry(0)));
            assertEquals("BEER", L10n.foodName(Kind.BEER));
        } finally {
            L10n.setCzech(prev);
        }
    }

    private static final String CZECH_CHARS = "ÁČĎÉĚÍŇÓŘŠŤÚŮÝŽáčďéěíňóřšťúůýž";
    private static final String EXTRA_CHARS = "–—•";

    private Path resolveAsset(String relative) {
        Path direct = Paths.get(relative);
        if (Files.exists(direct)) {
            return direct;
        }
        return Paths.get("..").resolve(relative);
    }

    private void assertAscii(String s) {
        assertFontSupported(s, false);
    }

    private void assertFontSupported(String s, boolean allowNewline) {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            boolean ok = (ch >= 32 && ch <= 126)
                    || CZECH_CHARS.indexOf(ch) >= 0
                    || EXTRA_CHARS.indexOf(ch) >= 0
                    || (allowNewline && ch == '\n');
            assertTrue(ok, "Unsupported font char '" + ch + "' (code=" + (int) ch + ") in \"" + s + "\"");
        }
    }

}
