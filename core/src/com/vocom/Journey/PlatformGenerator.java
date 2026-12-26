package com.vocom.Journey;

import java.util.Random;

import com.vocom.GameObjects.Cplatform.PlatformType;

public class PlatformGenerator {

    public static final int FINAL_LANDING_WIDTH = 320;
    public static final int FINAL_APPROACH_FLOOR = 497;
    public static final int FINAL_APPROACH_MAX_UP = 90;
    public static final int FINAL_APPROACH_MAX_DOWN = 120;
    public static final float MIN_BOUNCE_Y = 320f;

    public static final class PlatformSpec {
        public final int gap;
        public final float y;
        public final int width;
        public final int floorNumber;
        public final boolean borderBreather;
        public final boolean finalApproach;
        public final PlatformType type;
        public final float moveAmplitude;
        public final float moveSpeed;
        public final float movePhase;
        public final boolean wideChasm;

        public PlatformSpec(int gap, float y, int width, int floorNumber,
                            boolean borderBreather, boolean finalApproach) {
            this(gap, y, width, floorNumber, borderBreather, finalApproach,
                    PlatformType.NORMAL, 0f, 0f, 0f, false);
        }

        public PlatformSpec(int gap, float y, int width, int floorNumber,
                            boolean borderBreather, boolean finalApproach,
                            PlatformType type, float moveAmplitude, float moveSpeed,
                            float movePhase, boolean wideChasm) {
            this.gap = gap;
            this.y = y;
            this.width = width;
            this.floorNumber = floorNumber;
            this.borderBreather = borderBreather;
            this.finalApproach = finalApproach;
            this.type = type != null ? type : PlatformType.NORMAL;
            this.moveAmplitude = moveAmplitude;
            this.moveSpeed = moveSpeed;
            this.movePhase = movePhase;
            this.wideChasm = wideChasm;
        }
    }

    private final Random rng;

    private PlatformType lastType = PlatformType.NORMAL;
    private boolean lastGapWasWide = false;
    private int stairRemaining = 0;
    private boolean stairUp = true;
    private int crumbleChainRemaining = 0;
    private float lastSolidY = 360f;
    private int lastSolidWidth = 162;
    private int lastGap = 280;
    private boolean hasSolidAnchor = false;

    public PlatformGenerator(Random rng) {
        this.rng = rng;
    }

    public void reset() {
        lastType = PlatformType.NORMAL;
        lastGapWasWide = false;
        stairRemaining = 0;
        stairUp = true;
        crumbleChainRemaining = 0;
        lastSolidY = 360f;
        lastSolidWidth = 162;
        lastGap = 280;
        hasSolidAnchor = false;
    }

    public PlatformSpec nextPlatform(CountryConfig cfg, int floorNumber, float prevY) {
        boolean isFinal = floorNumber >= JourneyConfig.TOTAL_FLOORS;
        boolean isBorder = floorNumber > 0 && floorNumber % JourneyConfig.FLOORS_PER_COUNTRY == 0;
        boolean isFinalApproach = floorNumber >= FINAL_APPROACH_FLOOR;

        float anchorY = (lastType == PlatformType.FAKE && hasSolidAnchor) ? lastSolidY : prevY;
        float anchorWidth = hasSolidAnchor ? lastSolidWidth : cfg.platformWidth;
        float center = 0.5f * (cfg.yMin + cfg.yMax);

        // Border breathers, final approach, and final landing stay fair NORMAL clouds
        if (isFinal || isBorder || isFinalApproach) {
            int width;
            if (isFinal) {
                width = FINAL_LANDING_WIDTH;
            } else if (isBorder) {
                width = Math.round(cfg.platformWidth * 1.25f);
            } else {
                width = cfg.platformWidth;
            }

            float nextY;
            if (isBorder) {
                float targetY = clamp(anchorY, center - 40f, center + 40f);
                nextY = clamp(targetY, anchorY - cfg.maxUp, anchorY + cfg.maxDown);
            } else {
                nextY = pickVerticalY(cfg, anchorY, FINAL_APPROACH_MAX_UP, FINAL_APPROACH_MAX_DOWN, 30f, false);
            }
            nextY = clamp(nextY, cfg.yMin, cfg.yMax);

            lastType = PlatformType.NORMAL;
            lastGapWasWide = false;
            stairRemaining = 0;
            crumbleChainRemaining = 0;
            lastSolidY = nextY;
            lastSolidWidth = width;
            lastGap = cfg.platformGap;
            hasSolidAnchor = true;
            return new PlatformSpec(cfg.platformGap, nextY, width, floorNumber, isBorder, isFinalApproach,
                    PlatformType.NORMAL, 0f, 0f, 0f, false);
        }

        int idx = cfg.index;
        PlatformType prevType = lastType;
        boolean prevWide = lastGapWasWide;
        float speed = Math.abs(cfg.scrollSpeed);

        // 1. Select platform type ramping monotonically through Japan (idx == 9 is peak)
        PlatformType type;
        boolean forcedCrumbleChain = false;
        if (prevType == PlatformType.FAKE) {
            type = rng.nextFloat() < 0.15f ? PlatformType.BOUNCE : PlatformType.NORMAL;
        } else if (crumbleChainRemaining > 0) {
            type = PlatformType.CRUMBLE;
            crumbleChainRemaining--;
            forcedCrumbleChain = true;
        } else {
            float crumbleProb = idx == 0 ? 0f : (0.10f + (idx - 1) * 0.025f);
            float movingProb = idx < 2 ? 0f : (0.11f + (idx - 2) * 0.018f);
            float fakeProb = (idx < 3 || prevWide || prevType == PlatformType.BOUNCE)
                    ? 0f
                    : (0.07f + (idx - 3) * 0.015f);
            float bounceProb = idx == 0 ? 0.08f : 0.09f;

            float roll = rng.nextFloat();
            if (roll < crumbleProb) {
                type = PlatformType.CRUMBLE;
                if (idx >= 3 && rng.nextFloat() < 0.28f) {
                    crumbleChainRemaining = (idx >= 7 && rng.nextFloat() < 0.35f) ? 2 : 1;
                }
            } else if (roll < crumbleProb + movingProb) {
                type = PlatformType.MOVING;
            } else if (roll < crumbleProb + movingProb + fakeProb) {
                type = PlatformType.FAKE;
            } else if (roll < crumbleProb + movingProb + fakeProb + bounceProb) {
                type = PlatformType.BOUNCE;
            } else {
                type = PlatformType.NORMAL;
            }
        }

        // 2. Dynamic gap profile
        int gap;
        boolean wideChasm = false;
        if (prevType == PlatformType.FAKE) {
            gap = Math.max(185, Math.round(cfg.platformGap * 0.78f));
        } else if (type == PlatformType.FAKE) {
            gap = Math.max(185, Math.round(cfg.platformGap * 0.72f));
        } else if (forcedCrumbleChain) {
            gap = Math.max(185, Math.round(cfg.platformGap * (0.82f + rng.nextFloat() * 0.08f)));
        } else if (prevType == PlatformType.BOUNCE) {
            wideChasm = true;
            gap = Math.round(cfg.platformGap * (1.40f + rng.nextFloat() * 0.14f));
        } else {
            float wideProb = prevWide ? 0f : (0.08f + idx * 0.024f);
            float gapRoll = rng.nextFloat();
            if (gapRoll < wideProb) {
                wideChasm = true;
                gap = Math.round(cfg.platformGap * (1.28f + rng.nextFloat() * 0.20f));
            } else if (gapRoll < wideProb + 0.22f) {
                gap = Math.max(185, Math.round(cfg.platformGap * (0.78f + rng.nextFloat() * 0.10f)));
            } else {
                gap = Math.round(cfg.platformGap * (0.93f + rng.nextFloat() * 0.14f));
            }
        }

        // 3. Dynamic width profile
        int width;
        if (type == PlatformType.FAKE) {
            width = Math.min(110, Math.max(78, Math.round(cfg.platformWidth * 0.85f)));
        } else {
            float narrowProb = (type == PlatformType.CRUMBLE && idx < 4)
                    ? 0f
                    : (0.06f + idx * 0.022f);
            float wRoll = rng.nextFloat();
            if (wRoll < narrowProb) {
                width = Math.max(78, Math.round(cfg.platformWidth * (0.70f + rng.nextFloat() * 0.10f)));
            } else if (wRoll < narrowProb + 0.18f) {
                width = Math.round(cfg.platformWidth * (1.16f + rng.nextFloat() * 0.14f));
            } else {
                width = Math.max(80, Math.round(cfg.platformWidth * (0.93f + rng.nextFloat() * 0.14f)));
            }
        }

        // 4. Physics-coupled climb & drop caps so EVERY transition is genuinely winnable
        float effectiveSpan = (prevType == PlatformType.FAKE) ? (gap + lastGap) : gap;
        float tAvail = Math.max(0.35f, (effectiveSpan + anchorWidth * 0.35f - 45f) / speed);
        int safeMaxUp = Math.min(cfg.maxUp, Math.max(60, Math.round(0.72f * 215f * tAvail)));

        float tWin = Math.max(0.40f, (effectiveSpan + width) / speed);
        int safeMaxDown = Math.min(cfg.maxDown, Math.max(70, Math.round(0.5f * cfg.gravity * (0.82f * tWin) * (0.82f * tWin))));

        float minStep = 55f + idx * 4.5f;

        // 5. Vertical elevation & set-pieces
        float nextY;
        if (prevType == PlatformType.BOUNCE) {
            float roomUp = Math.max(0f, anchorY - cfg.yMin);
            if (roomUp >= 60f) {
                float step = Math.min(roomUp, Math.min(safeMaxUp, cfg.maxUp * (0.55f + rng.nextFloat() * 0.38f)));
                nextY = anchorY - step;
            } else {
                nextY = pickVerticalY(cfg, anchorY, safeMaxUp, safeMaxDown, minStep, true);
            }
            stairRemaining = 0;
        } else {
            nextY = pickVerticalY(cfg, anchorY, safeMaxUp, safeMaxDown, minStep, true);
        }

        // Eliminate downhill ballistic dead-zones so transitions stay landable via jump or walk-off
        if (type != PlatformType.FAKE && prevType != PlatformType.BOUNCE && nextY > anchorY) {
            float dy = nextY - anchorY;
            float rideBack = (prevType == PlatformType.CRUMBLE)
                    ? Math.min(anchorWidth * 0.45f, 0.16f * speed)
                    : anchorWidth * 0.80f;
            float tMaxJump = (effectiveSpan + rideBack + width + 12f) / speed;
            float maxJumpDrop = -210f * tMaxJump + 0.5f * cfg.gravity * tMaxJump * tMaxJump;
            float tMinWalk = Math.max(0.05f, (effectiveSpan - 20f) / speed);
            float minWalkDrop = 0.5f * cfg.gravity * tMinWalk * tMinWalk;
            if (maxJumpDrop < minWalkDrop + 26f && dy > maxJumpDrop - 12f && dy < minWalkDrop + 16f) {
                float minAllowedY = Math.max(cfg.yMin, anchorY - safeMaxUp);
                float maxAllowedY = Math.min(cfg.yMax, anchorY + safeMaxDown);
                if (maxJumpDrop > 45f) {
                    nextY = clamp(anchorY + Math.max(40f, maxJumpDrop - 18f), minAllowedY, maxAllowedY);
                } else if (anchorY + minWalkDrop + 20f <= maxAllowedY) {
                    nextY = anchorY + minWalkDrop + 20f;
                } else {
                    nextY = clamp(anchorY - Math.min(safeMaxUp, 70f), minAllowedY, maxAllowedY);
                }
            }
        }

        // Keep BOUNCE clouds below MIN_BOUNCE_Y so apex never slams the ceiling
        if (type == PlatformType.BOUNCE && nextY < MIN_BOUNCE_Y) {
            float maxReachableY = Math.min(cfg.yMax, anchorY + safeMaxDown);
            if (maxReachableY >= MIN_BOUNCE_Y) {
                nextY = MIN_BOUNCE_Y + rng.nextFloat() * Math.min(40f, maxReachableY - MIN_BOUNCE_Y);
            } else {
                type = PlatformType.NORMAL;
            }
        }

        // Moving clouds: capped peak speed (< 168 px/s) and oscillation strictly inside safe bounds
        float moveAmplitude = 0f;
        float moveSpeed = 0f;
        float movePhase = 0f;
        if (type == PlatformType.MOVING) {
            moveAmplitude = 40f + idx * 2.2f;
            moveSpeed = 1.9f + idx * 0.10f;
            float envMin = Math.max(cfg.yMin, anchorY - safeMaxUp) + moveAmplitude;
            float envMax = Math.min(cfg.yMax, anchorY + safeMaxDown) - moveAmplitude;
            if (envMin <= envMax) {
                movePhase = rng.nextFloat() * (float) (Math.PI * 2.0);
                nextY = clamp(nextY, envMin, envMax);
            } else {
                // Not enough safe vertical room for oscillation; keep as a solid NORMAL cloud
                type = PlatformType.NORMAL;
                moveAmplitude = 0f;
                moveSpeed = 0f;
            }
        }

        nextY = clamp(nextY, cfg.yMin, cfg.yMax);

        if (type != PlatformType.FAKE) {
            lastSolidY = nextY;
            lastSolidWidth = width;
            hasSolidAnchor = true;
        }
        lastType = type;
        lastGapWasWide = wideChasm;
        lastGap = gap;

        return new PlatformSpec(gap, nextY, width, floorNumber, false, false,
                type, moveAmplitude, moveSpeed, movePhase, wideChasm);
    }

    private float pickVerticalY(CountryConfig cfg, float prevY, int maxUp, int maxDown,
                                float minStep, boolean allowStaircases) {
        float roomUp = Math.max(0f, prevY - cfg.yMin);
        float roomDown = Math.max(0f, cfg.yMax - prevY);
        float maxUpRoom = Math.min(maxUp, roomUp);
        float maxDownRoom = Math.min(maxDown, roomDown);

        boolean goUp;
        if (allowStaircases && stairRemaining > 0) {
            if ((stairUp && maxUpRoom < minStep + 10f) || (!stairUp && maxDownRoom < minStep + 10f)) {
                stairRemaining = 0;
                goUp = maxUpRoom >= maxDownRoom;
            } else {
                goUp = stairUp;
                stairRemaining--;
            }
        } else {
            if (maxUpRoom < minStep + 10f && maxDownRoom >= minStep + 10f) {
                goUp = false;
            } else if (maxDownRoom < minStep + 10f && maxUpRoom >= minStep + 10f) {
                goUp = true;
            } else {
                float total = Math.max(1f, roomUp + roomDown);
                float probUp = roomUp / total;
                goUp = rng.nextFloat() < probUp;
            }

            if (allowStaircases && rng.nextFloat() < 0.18f) {
                if (goUp && roomUp > 240f && maxUpRoom >= minStep) {
                    stairRemaining = 1;
                    stairUp = true;
                } else if (!goUp && roomDown > 240f && maxDownRoom >= minStep) {
                    stairRemaining = 1;
                    stairUp = false;
                }
            }
        }

        if (goUp) {
            float lo = Math.min(minStep, maxUpRoom);
            float step = lo + rng.nextFloat() * Math.max(0f, maxUpRoom - lo);
            return prevY - step;
        } else {
            float lo = Math.min(minStep, maxDownRoom);
            float step = lo + rng.nextFloat() * Math.max(0f, maxDownRoom - lo);
            return prevY + step;
        }
    }

    private static float clamp(float value, float min, float max) {
        if (value < min) return min;
        if (value > max) return max;
        return value;
    }

}
