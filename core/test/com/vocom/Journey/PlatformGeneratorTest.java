package com.vocom.Journey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.vocom.GameObjects.Cplatform.PlatformType;
import com.vocom.Journey.PlatformGenerator.PlatformSpec;

class PlatformGeneratorTest {

    @Test
    void tenThousandPlatformsStayWithinReachabilityAndVerticalVarietyBounds() {
        JourneyConfig journey = JourneyConfig.createDefault();
        PlatformGenerator gen = new PlatformGenerator(new Random(12345L));

        int totalCrumble = 0;
        int totalMoving = 0;
        int totalBounce = 0;
        int totalFake = 0;
        int totalWideChasms = 0;
        int totalNarrowPerches = 0;

        for (CountryConfig cfg : journey.getCountries()) {
            gen.reset();
            float prevY = 0.5f * (cfg.yMin + cfg.yMax);
            float lastSolidY = prevY;
            float minSeen = prevY;
            float maxSeen = prevY;
            double absDeltaSum = 0.0;
            int samples = 1000;
            PlatformType prevType = PlatformType.NORMAL;

            for (int i = 0; i < samples; i++) {
                int floor = cfg.startFloor + (i % JourneyConfig.FLOORS_PER_COUNTRY);
                PlatformSpec spec = gen.nextPlatform(cfg, floor, prevY);

                assertTrue(spec.y >= cfg.yMin && spec.y <= cfg.yMax,
                        "Y out of bounds in " + cfg.displayName + ": " + spec.y);

                float anchorY = (prevType == PlatformType.FAKE) ? lastSolidY : prevY;
                assertTrue(anchorY - spec.y <= cfg.maxUp + 0.01f,
                        "Up step exceeded maxUp in " + cfg.displayName + ": " + (anchorY - spec.y));
                assertTrue(spec.y - anchorY <= cfg.maxDown + 0.01f,
                        "Down step exceeded maxDown in " + cfg.displayName + ": " + (spec.y - anchorY));

                if (floor == JourneyConfig.TOTAL_FLOORS) {
                    assertEquals(PlatformGenerator.FINAL_LANDING_WIDTH, spec.width);
                    assertTrue(spec.borderBreather);
                    assertEquals(PlatformType.NORMAL, spec.type);
                } else if (floor % JourneyConfig.FLOORS_PER_COUNTRY == 0) {
                    assertEquals(Math.round(cfg.platformWidth * 1.25f), spec.width);
                    assertTrue(spec.borderBreather);
                    assertEquals(PlatformType.NORMAL, spec.type);
                } else {
                    int maxAllowedW = Math.round(cfg.platformWidth * 1.32f);
                    assertTrue(spec.width >= 78 && spec.width <= maxAllowedW,
                            "Width out of range in " + cfg.displayName + ": " + spec.width + " (max " + maxAllowedW + ")");
                }

                if (cfg.index == 0) {
                    assertTrue(spec.type != PlatformType.CRUMBLE, "CRUMBLE must not spawn in Czechia");
                }
                if (cfg.index < 2) {
                    assertTrue(spec.type != PlatformType.MOVING, "MOVING must not spawn before Turkey");
                }
                if (cfg.index < 3) {
                    assertTrue(spec.type != PlatformType.FAKE, "FAKE must not spawn before Georgia");
                }
                if (spec.type == PlatformType.BOUNCE) {
                    assertTrue(spec.y >= PlatformGenerator.MIN_BOUNCE_Y - 0.01f,
                            "BOUNCE too high in " + cfg.displayName + ": " + spec.y);
                }
                if (spec.type == PlatformType.MOVING) {
                    assertTrue(spec.moveAmplitude * spec.moveSpeed < 180f,
                            "MOVING peak speed too fast in " + cfg.displayName);
                    assertTrue(spec.y - spec.moveAmplitude >= cfg.yMin - 0.01f,
                            "MOVING rises above yMin in " + cfg.displayName);
                    assertTrue(spec.y + spec.moveAmplitude <= cfg.yMax + 0.01f,
                            "MOVING drops below yMax in " + cfg.displayName);
                }

                assertTrue(!(prevType == PlatformType.FAKE && spec.type == PlatformType.FAKE),
                        "Must never spawn consecutive FAKE clouds in " + cfg.displayName);

                if (spec.type == PlatformType.CRUMBLE) totalCrumble++;
                if (spec.type == PlatformType.MOVING) totalMoving++;
                if (spec.type == PlatformType.BOUNCE) totalBounce++;
                if (spec.type == PlatformType.FAKE) totalFake++;
                if (spec.gap > cfg.platformGap * 1.22f) totalWideChasms++;
                if (!spec.borderBreather && spec.width < cfg.platformWidth * 0.85f) totalNarrowPerches++;

                if (spec.y < minSeen) minSeen = spec.y;
                if (spec.y > maxSeen) maxSeen = spec.y;
                absDeltaSum += Math.abs(spec.y - prevY);
                if (spec.type != PlatformType.FAKE) {
                    lastSolidY = spec.y;
                }
                prevY = spec.y;
                prevType = spec.type;
            }

            double avgDelta = absDeltaSum / samples;
            assertTrue((maxSeen - minSeen) >= 320f,
                    "Expected wide vertical spread in " + cfg.displayName + ", got " + (maxSeen - minSeen));
            assertTrue(avgDelta >= 55.0,
                    "Expected meaningful vertical variety in " + cfg.displayName + ", got avg " + avgDelta);
        }

        assertTrue(totalCrumble > 100, "Expected CRUMBLE clouds to spawn, got " + totalCrumble);
        assertTrue(totalMoving > 100, "Expected MOVING clouds to spawn, got " + totalMoving);
        assertTrue(totalBounce > 100, "Expected BOUNCE clouds to spawn, got " + totalBounce);
        assertTrue(totalFake > 100, "Expected FAKE clouds to spawn, got " + totalFake);
        assertTrue(totalWideChasms > 100, "Expected wide chasms to spawn, got " + totalWideChasms);
        assertTrue(totalNarrowPerches > 100, "Expected narrow perches to spawn, got " + totalNarrowPerches);
    }

}
