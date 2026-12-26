package com.vocom.Journey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.vocom.GameObjects.Cplatform.PlatformType;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.Journey.FoodSpawner.PairPlacement;

class FoodSpawnerTest {

    @Test
    void shuffleBagProducesConsistentCalorieWindowsAndNoDoubleMalus() {
        JourneyConfig journey = JourneyConfig.createDefault();
        CountryConfig russia = journey.getCountry(4);
        FoodSpawner spawner = new FoodSpawner(new Random(99L));

        int windows = 200;
        double[] positiveTotals = new double[windows];

        for (int w = 0; w < windows; w++) {
            double posSum = 0.0;
            for (int k = 0; k < 10; k++) {
                int floor = russia.startFloor + (k % 10);
                PairPlacement pair = spawner.nextPair(russia, floor, 400f, 1200f, 400f, russia.platformWidth,
                        russia.platformGap, false, false, false);

                FoodSpec onSpec = FoodRegistry.get(pair.onPlatform.kind);
                FoodSpec airSpec = FoodRegistry.get(pair.aerial.kind);

                assertFalse(onSpec.effectType == EffectType.MALUS && airSpec.effectType == EffectType.MALUS,
                        "Must never pair simultaneous on-platform and aerial malus");

                if (onSpec.lardEffect > 0 && onSpec.effectType != EffectType.SPECIAL) posSum += onSpec.lardEffect;
                if (airSpec.lardEffect > 0 && airSpec.effectType != EffectType.SPECIAL) posSum += airSpec.lardEffect;
            }
            positiveTotals[w] = posSum;
        }

        double mean = 0.0;
        for (double v : positiveTotals) mean += v;
        mean /= windows;
        double var = 0.0;
        for (double v : positiveTotals) var += (v - mean) * (v - mean);
        double std = Math.sqrt(var / windows);
        double cv = std / mean;

        assertTrue(cv < 0.15, "Expected tight calorie CV (< 15%), got " + (cv * 100.0) + "%");
    }

    @Test
    void borderBreatherNeverSpawnsMalus() {
        JourneyConfig journey = JourneyConfig.createDefault();
        CountryConfig japan = journey.getCountry(9);
        FoodSpawner spawner = new FoodSpawner(new Random(7L));

        for (int i = 0; i < 50; i++) {
            PairPlacement pair = spawner.nextPair(japan, 500, 400f, 1200f, 400f, 320, 320, true, true, false);
            assertTrue(FoodRegistry.get(pair.onPlatform.kind).effectType != EffectType.MALUS);
            assertTrue(FoodRegistry.get(pair.aerial.kind).effectType != EffectType.MALUS);
        }
    }

    @Test
    void activeSpecialSuppressesNewSpecialSpawns() {
        JourneyConfig journey = JourneyConfig.createDefault();
        CountryConfig czechia = journey.getCountry(0);
        FoodSpawner spawner = new FoodSpawner(new Random(2026L));

        int specialsWhileActive = 0;
        for (int i = 0; i < 50; i++) {
            PairPlacement pair = spawner.nextPair(czechia, i + 1, 400f, 1200f, 400f, 215, 240, false, false, true);
            if (FoodRegistry.get(pair.onPlatform.kind).effectType == EffectType.SPECIAL) specialsWhileActive++;
            if (FoodRegistry.get(pair.aerial.kind).effectType == EffectType.SPECIAL) specialsWhileActive++;
        }
        assertEquals(0, specialsWhileActive);
    }

    @Test
    void noSpecialFoodSpawnsInPreTransitionBufferAcrossAllCountries() {
        JourneyConfig journey = JourneyConfig.createDefault();
        int maxSafeFloorInCountry = JourneyConfig.FLOORS_PER_COUNTRY - FoodSpawner.PRE_TRANSITION_SPECIAL_BUFFER;

        for (long seed = 1L; seed <= 5L; seed++) {
            FoodSpawner spawner = new FoodSpawner(new Random(seed * 31L));
            int totalSpecials = 0;
            for (int floor = 1; floor <= JourneyConfig.TOTAL_FLOORS; floor++) {
                CountryConfig cfg = journey.getCountryForFloor(floor);
                int floorInCountry = ((floor - 1) % JourneyConfig.FLOORS_PER_COUNTRY) + 1;
                boolean breather = (floorInCountry == 1 || floorInCountry == JourneyConfig.FLOORS_PER_COUNTRY);
                PairPlacement pair = spawner.nextPair(cfg, floor, 400f, 1200f, 400f,
                        cfg.platformWidth, cfg.platformGap, breather, floor >= 498, false);

                boolean onSpecial = FoodRegistry.get(pair.onPlatform.kind).effectType == EffectType.SPECIAL;
                boolean airSpecial = FoodRegistry.get(pair.aerial.kind).effectType == EffectType.SPECIAL;
                if (floorInCountry > maxSafeFloorInCountry) {
                    assertFalse(onSpecial, "Special spawned on platform near transition at floor " + floor);
                    assertFalse(airSpecial, "Special spawned in air near transition at floor " + floor);
                }
                if (onSpecial) totalSpecials++;
                if (airSpecial) totalSpecials++;
            }
            assertTrue(totalSpecials >= 10, "Expected specials to still spawn in safe zones, got " + totalSpecials);
        }
    }

    @Test
    void fakeNeverSpawnsSpecialOnPlatformAndBounceCrumbleNarrowNeverSpawnMalusOnPlatform() {
        JourneyConfig journey = JourneyConfig.createDefault();
        CountryConfig japan = journey.getCountry(9);
        FoodSpawner spawner = new FoodSpawner(new Random(31415L));

        int consecutiveDry = 0;
        for (int i = 0; i < 200; i++) {
            int floor = japan.startFloor + (i % 40);
            PairPlacement fakePair = spawner.nextPair(japan, floor, 400f, 1200f, 400f,
                    100, 300, false, false, false, PlatformType.FAKE);
            assertTrue(FoodRegistry.get(fakePair.onPlatform.kind).effectType != EffectType.SPECIAL,
                    "FAKE platform must never spawn SPECIAL on-platform");

            PairPlacement bouncePair = spawner.nextPair(japan, floor, 400f, 1200f, 400f,
                    102, 405, false, false, false, PlatformType.BOUNCE);
            assertTrue(FoodRegistry.get(bouncePair.onPlatform.kind).effectType != EffectType.MALUS,
                    "BOUNCE platform must never spawn MALUS on-platform");

            PairPlacement crumblePair = spawner.nextPair(japan, floor, 400f, 1200f, 400f,
                    102, 405, false, false, false, PlatformType.CRUMBLE);
            assertTrue(FoodRegistry.get(crumblePair.onPlatform.kind).effectType != EffectType.MALUS,
                    "CRUMBLE platform must never spawn MALUS on-platform");

            PairPlacement narrowPair = spawner.nextPair(japan, floor, 400f, 1200f, 400f,
                    80, 405, false, false, false, PlatformType.NORMAL);
            assertTrue(FoodRegistry.get(narrowPair.onPlatform.kind).effectType != EffectType.MALUS,
                    "Narrow platform must never spawn MALUS on-platform");
        }

        // Cross-bag deterministic drought guard on standard NORMAL clouds in Japan
        spawner.reset();
        for (int i = 0; i < 200; i++) {
            int floor = japan.startFloor + (i % 40);
            PairPlacement pair = spawner.nextPair(japan, floor, 400f, 1200f, 400f,
                    japan.platformWidth, japan.platformGap, false, false, false, PlatformType.NORMAL);
            EffectType eff = FoodRegistry.get(pair.onPlatform.kind).effectType;
            if (eff == EffectType.BONUS || eff == EffectType.NEUTRAL || eff == EffectType.SPECIAL) {
                consecutiveDry = 0;
            } else {
                consecutiveDry++;
                assertTrue(consecutiveDry <= 3, "Dry streak exceeded 3 at step " + i + ": " + consecutiveDry);
            }
        }
    }

}
