package com.vocom.Journey;

import java.util.Random;

public class PlatformGenerator {

    public static final int FINAL_LANDING_WIDTH = 320;
    public static final int FINAL_APPROACH_FLOOR = 495;
    public static final int FINAL_APPROACH_MAX_UP = 90;
    public static final int FINAL_APPROACH_MAX_DOWN = 120;

    public static final class PlatformSpec {
        public final int gap;
        public final float y;
        public final int width;
        public final int floorNumber;
        public final boolean borderBreather;
        public final boolean finalApproach;

        public PlatformSpec(int gap, float y, int width, int floorNumber,
                            boolean borderBreather, boolean finalApproach) {
            this.gap = gap;
            this.y = y;
            this.width = width;
            this.floorNumber = floorNumber;
            this.borderBreather = borderBreather;
            this.finalApproach = finalApproach;
        }
    }

    private final Random rng;

    public PlatformGenerator(Random rng) {
        this.rng = rng;
    }

    public PlatformSpec nextPlatform(CountryConfig cfg, int floorNumber, float prevY) {
        boolean isFinal = floorNumber >= JourneyConfig.TOTAL_FLOORS;
        boolean isBorder = floorNumber > 0 && floorNumber % JourneyConfig.FLOORS_PER_COUNTRY == 0;
        boolean isFinalApproach = floorNumber >= FINAL_APPROACH_FLOOR;

        int width;
        if (isFinal) {
            width = FINAL_LANDING_WIDTH;
        } else if (isBorder) {
            width = Math.round(cfg.platformWidth * 1.25f);
        } else {
            width = cfg.platformWidth;
        }

        float center = 0.5f * (cfg.yMin + cfg.yMax);
        float nextY;
        if (isBorder) {
            float targetY = clamp(prevY, center - 40f, center + 40f);
            nextY = clamp(targetY, prevY - cfg.maxUp, prevY + cfg.maxDown);
        } else {
            int maxUp = isFinalApproach ? FINAL_APPROACH_MAX_UP : cfg.maxUp;
            int maxDown = isFinalApproach ? FINAL_APPROACH_MAX_DOWN : cfg.maxDown;
            float minStep = isFinalApproach ? 30f : (65f + cfg.index * 3.5f);

            float roomUp = Math.max(0f, prevY - cfg.yMin);
            float roomDown = Math.max(0f, cfg.yMax - prevY);

            boolean goUp;
            if (roomUp < minStep + 10f) {
                goUp = false;
            } else if (roomDown < minStep + 10f) {
                goUp = true;
            } else {
                // Favor whichever side has more open sky so flights sweep dramatically up & down
                float probUp = roomUp / (roomUp + roomDown);
                goUp = rng.nextFloat() < probUp;
            }

            if (goUp) {
                float maxStep = Math.min(maxUp, roomUp);
                float lo = Math.min(minStep, maxStep);
                float step = lo + rng.nextFloat() * Math.max(0f, maxStep - lo);
                nextY = prevY - step;
            } else {
                float maxStep = Math.min(maxDown, roomDown);
                float lo = Math.min(minStep, maxStep);
                float step = lo + rng.nextFloat() * Math.max(0f, maxStep - lo);
                nextY = prevY + step;
            }
        }

        nextY = clamp(nextY, cfg.yMin, cfg.yMax);
        return new PlatformSpec(cfg.platformGap, nextY, width, floorNumber, isBorder, isFinalApproach);
    }

    private static float clamp(float value, float min, float max) {
        if (value < min) return min;
        if (value > max) return max;
        return value;
    }

}
