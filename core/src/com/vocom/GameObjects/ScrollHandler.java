package com.vocom.GameObjects;

import java.util.List;
import java.util.Random;

import com.badlogic.gdx.math.Rectangle;
import com.vocom.GameObjects.Cplatform.PlatformType;
import com.vocom.GameObjects.Food.PlaceType;
import com.vocom.GameWorld.GameWorld;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.FoodSpawner;
import com.vocom.Journey.FoodSpawner.PairPlacement;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Journey.PlatformGenerator;
import com.vocom.Journey.PlatformGenerator.PlatformSpec;

public class ScrollHandler {

    public static final int POOL_SIZE = 10;

    private final Cplatform[] platforms = new Cplatform[POOL_SIZE];
    private final Food[] onPlatformFoods = new Food[POOL_SIZE];
    private final Food[] aerialFoods = new Food[POOL_SIZE];

    private final GameWorld gameWorld;
    private final JourneyConfig journey;
    private final PlatformGenerator platformGenerator;
    private final FoodSpawner foodSpawner;

    public int scrollSpeed;
    private float platformWidthMultiplier = 1f;
    private int nextFloorToSpawn = 1;
    private float lastSpawnedY = 360f;

    public ScrollHandler(GameWorld gameWorld, JourneyConfig journey, Random rng) {
        this(gameWorld, journey, rng, 0);
    }

    public ScrollHandler(GameWorld gameWorld, JourneyConfig journey, Random rng, int startCountryIndex) {
        this.gameWorld = gameWorld;
        this.journey = journey;
        this.platformGenerator = new PlatformGenerator(rng);
        this.foodSpawner = new FoodSpawner(rng);
        int clampedStart = Math.max(0, Math.min(journey.getCountryCount() - 1, startCountryIndex));
        this.scrollSpeed = journey.getCountry(clampedStart).scrollSpeed;

        initPool(clampedStart);
    }

    private void initPool(int startCountryIndex) {
        CountryConfig startCfg = journey.getCountry(startCountryIndex);
        float startY = gameWorld.gameHeight / 2f;
        lastSpawnedY = startY;
        nextFloorToSpawn = startCountryIndex * JourneyConfig.FLOORS_PER_COUNTRY + 1;

        // Starting cloud is already marked met so frame 1 does NOT award a free floor!
        platforms[0] = new Cplatform(0f, startY, startCfg.platformWidth, scrollSpeed, nextFloorToSpawn - 1, false);
        platforms[0].setMet(true);
        onPlatformFoods[0] = new Food(0f, 0f, scrollSpeed, PlaceType.ONPLATFORM);
        aerialFoods[0] = new Food(0f, 0f, scrollSpeed, PlaceType.AERIAL);

        float prevTailX = platforms[0].getTailX();
        for (int i = 1; i < POOL_SIZE; i++) {
            CountryConfig cfg = journey.getCountryForFloor(nextFloorToSpawn);
            PlatformSpec spec = platformGenerator.nextPlatform(cfg, nextFloorToSpawn, lastSpawnedY);
            float newX = prevTailX + spec.gap;
            platforms[i] = new Cplatform(newX, spec.y, spec.width, scrollSpeed, spec.floorNumber, spec.borderBreather,
                    spec.type, spec.moveAmplitude, spec.moveSpeed, spec.movePhase);

            onPlatformFoods[i] = new Food(0f, 0f, scrollSpeed, PlaceType.ONPLATFORM);
            aerialFoods[i] = new Food(0f, 0f, scrollSpeed, PlaceType.AERIAL);

            PairPlacement pair = foodSpawner.nextPair(
                    cfg, spec.floorNumber, lastSpawnedY, newX, spec.y, spec.width, spec.gap,
                    spec.borderBreather, spec.finalApproach, false, spec.type, spec.wideChasm
            );
            onPlatformFoods[i].spawn(pair.onPlatform.x, pair.onPlatform.y, scrollSpeed, pair.onPlatform.kind);
            aerialFoods[i].spawn(pair.aerial.x, pair.aerial.y, scrollSpeed, pair.aerial.kind);

            lastSpawnedY = spec.y;
            prevTailX = platforms[i].getX() + platforms[i].getBaseWidth();
            nextFloorToSpawn++;
        }
    }

    public void resetScrollSpeedForAll() {
        for (int i = 0; i < POOL_SIZE; i++) {
            platforms[i].resetScrollSpeed(scrollSpeed);
            onPlatformFoods[i].resetScrollSpeed(scrollSpeed);
            aerialFoods[i].resetScrollSpeed(scrollSpeed);
        }
    }

    public void update(float delta) {
        for (int i = 0; i < POOL_SIZE; i++) {
            platforms[i].update(delta);
            onPlatformFoods[i].update(delta);
            float platDeltaY = platforms[i].getLastDeltaY();
            if (platDeltaY != 0f && onPlatformFoods[i].isVisible()) {
                onPlatformFoods[i].nudge(0f, platDeltaY);
            }
            aerialFoods[i].update(delta);
        }

        for (int i = 0; i < POOL_SIZE; i++) {
            if (platforms[i].isScrolledLeft()) {
                recycleSlot(i);
            }
        }
    }

    private void recycleSlot(int idx) {
        // Use unscaled baseWidth so temporary CLOUD_CUSHION widening never balloons gaps on expiry
        float maxTailX = 0f;
        for (int j = 0; j < POOL_SIZE; j++) {
            if (j != idx) {
                float baseTail = platforms[j].getX() + platforms[j].getBaseWidth();
                if (baseTail > maxTailX) {
                    maxTailX = baseTail;
                }
            }
        }

        int floorNum = nextFloorToSpawn;
        CountryConfig cfg = journey.getCountryForFloor(floorNum);
        PlatformSpec spec = platformGenerator.nextPlatform(cfg, floorNum, lastSpawnedY);
        float newX = maxTailX + spec.gap;

        platforms[idx].reset(newX, spec.y, spec.width, scrollSpeed, spec.floorNumber, spec.borderBreather,
                spec.type, spec.moveAmplitude, spec.moveSpeed, spec.movePhase);
        if (platformWidthMultiplier != 1f && spec.type != PlatformType.FAKE) {
            platforms[idx].setWidthMultiplier(platformWidthMultiplier);
        }

        PairPlacement pair = foodSpawner.nextPair(
                cfg, spec.floorNumber, lastSpawnedY, newX, spec.y, spec.width, spec.gap,
                spec.borderBreather, spec.finalApproach, gameWorld.isSpecialActive(), spec.type, spec.wideChasm
        );
        onPlatformFoods[idx].spawn(pair.onPlatform.x, pair.onPlatform.y, scrollSpeed, pair.onPlatform.kind);
        aerialFoods[idx].spawn(pair.aerial.x, pair.aerial.y, scrollSpeed, pair.aerial.kind);

        lastSpawnedY = spec.y;
        nextFloorToSpawn++;
    }

    public void stop() {
        for (int i = 0; i < POOL_SIZE; i++) {
            platforms[i].stop();
            onPlatformFoods[i].stop();
            aerialFoods[i].stop();
        }
    }

    public void go() {
        for (int i = 0; i < POOL_SIZE; i++) {
            platforms[i].go();
            onPlatformFoods[i].go();
            aerialFoods[i].go();
        }
    }

    public char crashedIntoPlatform(Lorenzo pig) {
        for (int i = 0; i < POOL_SIZE; i++) {
            char state = platforms[i].isCrashedBy(pig);
            if (state != '0') {
                return state;
            }
        }
        return '0';
    }

    public boolean isAboutToLand(Lorenzo pig, float thresholdY) {
        Rectangle pad = pig.getLandingPad();
        float padBottom = pad.y + pad.height;
        for (int i = 0; i < POOL_SIZE; i++) {
            Cplatform p = platforms[i];
            if (p.getType() == PlatformType.FAKE || p.isCrumbleFalling()) {
                continue;
            }
            if (p.getX() < pad.x + pad.width && p.getX() + p.getWidth() > pad.x) {
                float distY = p.getY() - padBottom;
                if (distY >= -6f && distY <= thresholdY) {
                    return true;
                }
            }
        }
        return false;
    }

    public Food hasPickedUp(Lorenzo pig) {
        for (int i = 0; i < POOL_SIZE; i++) {
            Food onPickup = onPlatformFoods[i].isCrashedBy(pig);
            if (onPickup != null) {
                onPlatformFoods[i].forceNothing();
                return onPickup;
            }
            Food airPickup = aerialFoods[i].isCrashedBy(pig);
            if (airPickup != null) {
                aerialFoods[i].forceNothing();
                return airPickup;
            }
        }
        return null;
    }

    public void collectPickedFoods(Lorenzo pig, List<Food> out) {
        out.clear();
        for (int i = 0; i < POOL_SIZE; i++) {
            Food onPickup = onPlatformFoods[i].isCrashedBy(pig);
            if (onPickup != null) {
                onPlatformFoods[i].forceNothing();
                out.add(onPickup);
            }
            Food airPickup = aerialFoods[i].isCrashedBy(pig);
            if (airPickup != null) {
                aerialFoods[i].forceNothing();
                out.add(airPickup);
            }
        }
    }

    public Cplatform pollClearedPlatform(Lorenzo pig) {
        float pigRight = pig.getX() + pig.getWidth();
        for (int i = 0; i < POOL_SIZE; i++) {
            Cplatform p = platforms[i];
            if (!p.isMet() && (p.getX() + (p.getWidth() / 2f)) < pigRight) {
                p.setMet(true);
                return p;
            }
        }
        return null;
    }

    public boolean checkForScoreIncreasement(Lorenzo pig) {
        return pollClearedPlatform(pig) != null;
    }

    public void onRestart() {
        onRestart(0);
    }

    public void onRestart(int startCountryIndex) {
        foodSpawner.reset();
        platformGenerator.reset();
        platformWidthMultiplier = 1f;
        int clampedStart = Math.max(0, Math.min(journey.getCountryCount() - 1, startCountryIndex));
        CountryConfig startCfg = journey.getCountry(clampedStart);
        scrollSpeed = startCfg.scrollSpeed;

        float startY = gameWorld.gameHeight / 2f;
        lastSpawnedY = startY;
        nextFloorToSpawn = clampedStart * JourneyConfig.FLOORS_PER_COUNTRY + 1;

        platforms[0].reset(0f, startY, startCfg.platformWidth, scrollSpeed, nextFloorToSpawn - 1, false);
        platforms[0].setMet(true);
        onPlatformFoods[0].forceNothing();
        aerialFoods[0].forceNothing();

        float prevTailX = platforms[0].getTailX();
        for (int i = 1; i < POOL_SIZE; i++) {
            CountryConfig cfg = journey.getCountryForFloor(nextFloorToSpawn);
            PlatformSpec spec = platformGenerator.nextPlatform(cfg, nextFloorToSpawn, lastSpawnedY);
            float newX = prevTailX + spec.gap;
            platforms[i].reset(newX, spec.y, spec.width, scrollSpeed, spec.floorNumber, spec.borderBreather,
                    spec.type, spec.moveAmplitude, spec.moveSpeed, spec.movePhase);

            PairPlacement pair = foodSpawner.nextPair(
                    cfg, spec.floorNumber, lastSpawnedY, newX, spec.y, spec.width, spec.gap,
                    spec.borderBreather, spec.finalApproach, false, spec.type, spec.wideChasm
            );
            onPlatformFoods[i].spawn(pair.onPlatform.x, pair.onPlatform.y, scrollSpeed, pair.onPlatform.kind);
            aerialFoods[i].spawn(pair.aerial.x, pair.aerial.y, scrollSpeed, pair.aerial.kind);

            lastSpawnedY = spec.y;
            prevTailX = platforms[i].getX() + platforms[i].getBaseWidth();
            nextFloorToSpawn++;
        }
    }

    public Cplatform[] getPlatforms() {
        return platforms;
    }

    public Food[] getOnPlatformFoods() {
        return onPlatformFoods;
    }

    public Food[] getAerialFoods() {
        return aerialFoods;
    }

    public FoodSpawner getFoodSpawner() {
        return foodSpawner;
    }

    public void setPlatformWidthMultiplier(float multiplier) {
        setPlatformWidthMultiplier(multiplier, null);
    }

    public void setPlatformWidthMultiplier(float multiplier, Lorenzo avoidShrinkUnder) {
        boolean shrinking = multiplier < this.platformWidthMultiplier;
        this.platformWidthMultiplier = multiplier;
        for (int i = 0; i < POOL_SIZE; i++) {
            if (platforms[i].getType() == PlatformType.FAKE) {
                continue;
            }
            if (shrinking && avoidShrinkUnder != null && avoidShrinkUnder.isLanded()
                    && platforms[i].isSupporting(avoidShrinkUnder)) {
                continue;
            }
            platforms[i].setWidthMultiplier(multiplier);
        }
    }

    public float getPlatformWidthMultiplier() {
        return platformWidthMultiplier;
    }

    public void applyFoodMagnet(Lorenzo lor, float delta, float radius, float pullSpeed, boolean repelMalus) {
        float lx = lor.getX() + lor.getWidth() * 0.5f;
        float ly = lor.getY() + lor.getHeight() * 0.5f;
        for (int i = 0; i < POOL_SIZE; i++) {
            nudgeFoodForMagnet(onPlatformFoods[i], lx, ly, delta, radius, pullSpeed, repelMalus);
            nudgeFoodForMagnet(aerialFoods[i], lx, ly, delta, radius, pullSpeed, repelMalus);
        }
    }

    private void nudgeFoodForMagnet(Food food, float lx, float ly, float delta,
                                    float radius, float pullSpeed, boolean repelMalus) {
        if (!food.isVisible()) {
            return;
        }
        Food.EffectType eff = food.getEffectType();
        boolean attract = (eff == Food.EffectType.BONUS || eff == Food.EffectType.NEUTRAL);
        boolean repel = repelMalus && (eff == Food.EffectType.MALUS);
        if (!attract && !repel) {
            return;
        }
        float fx = food.getX() + Food.BODY_WIDTH * 0.5f;
        float fy = food.getY() + Food.BODY_HEIGHT * 0.5f;
        float dx = lx - fx;
        float dy = ly - fy;
        float distSq = dx * dx + dy * dy;
        if (distSq < 4f || distSq > radius * radius) {
            return;
        }
        float dist = (float) Math.sqrt(distSq);
        float step = pullSpeed * delta;
        if (attract) {
            float scale = Math.min(step, dist) / dist;
            food.nudge(dx * scale, dy * scale);
        } else {
            // Deflect head-on maluses vertically as well as backward so they clear Lorenzo's path
            float ny = Math.abs(dy) < 36f
                    ? (dy >= 0f ? -step * 0.85f : step * 0.85f)
                    : (-dy / dist) * step * 0.5f;
            float nx = (-dx / dist) * step * 0.25f;
            food.nudge(nx, ny);
        }
    }

}
