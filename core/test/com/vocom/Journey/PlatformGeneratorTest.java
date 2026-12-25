package com.vocom.Journey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.vocom.Journey.PlatformGenerator.PlatformSpec;

class PlatformGeneratorTest {

    @Test
    void tenThousandPlatformsStayWithinReachabilityAndVerticalVarietyBounds() {
        JourneyConfig journey = JourneyConfig.createDefault();
        PlatformGenerator gen = new PlatformGenerator(new Random(12345L));

        for (CountryConfig cfg : journey.getCountries()) {
            float prevY = 0.5f * (cfg.yMin + cfg.yMax);
            float minSeen = prevY;
            float maxSeen = prevY;
            double absDeltaSum = 0.0;
            int samples = 1000;

            for (int i = 0; i < samples; i++) {
                int floor = cfg.startFloor + (i % JourneyConfig.FLOORS_PER_COUNTRY);
                PlatformSpec spec = gen.nextPlatform(cfg, floor, prevY);

                assertTrue(spec.y >= cfg.yMin && spec.y <= cfg.yMax,
                        "Y out of bounds in " + cfg.displayName + ": " + spec.y);
                assertTrue(prevY - spec.y <= cfg.maxUp + 0.01f,
                        "Up step exceeded maxUp in " + cfg.displayName + ": " + (prevY - spec.y));
                assertTrue(spec.y - prevY <= cfg.maxDown + 0.01f,
                        "Down step exceeded maxDown in " + cfg.displayName + ": " + (spec.y - prevY));

                if (floor == JourneyConfig.TOTAL_FLOORS) {
                    assertEquals(PlatformGenerator.FINAL_LANDING_WIDTH, spec.width);
                    assertTrue(spec.borderBreather);
                } else if (floor % JourneyConfig.FLOORS_PER_COUNTRY == 0) {
                    assertEquals(Math.round(cfg.platformWidth * 1.25f), spec.width);
                    assertTrue(spec.borderBreather);
                } else {
                    assertEquals(cfg.platformWidth, spec.width);
                }

                if (spec.y < minSeen) minSeen = spec.y;
                if (spec.y > maxSeen) maxSeen = spec.y;
                absDeltaSum += Math.abs(spec.y - prevY);
                prevY = spec.y;
            }

            double avgDelta = absDeltaSum / samples;
            assertTrue((maxSeen - minSeen) >= 320f,
                    "Expected wide vertical spread in " + cfg.displayName + ", got " + (maxSeen - minSeen));
            assertTrue(avgDelta >= 75.0,
                    "Expected dramatic vertical steps in " + cfg.displayName + ", got avg " + avgDelta);
        }
    }

}
