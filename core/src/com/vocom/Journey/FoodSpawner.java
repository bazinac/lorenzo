package com.vocom.Journey;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Food.Kind;

public class FoodSpawner {

    public static final class FoodPlacement {
        public final float x;
        public final float y;
        public final Kind kind;

        public FoodPlacement(float x, float y, Kind kind) {
            this.x = x;
            this.y = y;
            this.kind = kind;
        }
    }

    public static final class PairPlacement {
        public final FoodPlacement onPlatform;
        public final FoodPlacement aerial;

        public PairPlacement(FoodPlacement onPlatform, FoodPlacement aerial) {
            this.onPlatform = onPlatform;
            this.aerial = aerial;
        }
    }

    public static final int PRE_TRANSITION_SPECIAL_BUFFER = 8;

    private static final int BAG_SIZE = 10;
    private static final float FOOD_HALF = Food.BODY_WIDTH / 2f;

    private final Random rng;
    private int activeCountryIndex = -1;

    private final List<EffectType> onPlatBag = new ArrayList<EffectType>(BAG_SIZE);
    private final List<EffectType> aerialBag = new ArrayList<EffectType>(BAG_SIZE);
    private int bagCursor = 0;

    private final Map<EffectType, List<Kind>> decks = new EnumMap<EffectType, List<Kind>>(EffectType.class);

    // Deterministic special pacing across the 5 ten-platform segments of a country.
    private int segmentIndex = -1;
    private int specialsRemainingInCountry = 0;
    private final boolean[] segmentHasSpecial = new boolean[5];
    private boolean specialPending = false;
    private int platformsSinceLastSpecial = 100;

    public FoodSpawner(Random rng) {
        this.rng = rng;
        decks.put(EffectType.BONUS, new ArrayList<Kind>());
        decks.put(EffectType.NEUTRAL, new ArrayList<Kind>());
        decks.put(EffectType.MALUS, new ArrayList<Kind>());
        decks.put(EffectType.SPECIAL, new ArrayList<Kind>());
    }

    public void reset() {
        activeCountryIndex = -1;
        onPlatBag.clear();
        aerialBag.clear();
        bagCursor = 0;
        segmentIndex = -1;
        specialsRemainingInCountry = 0;
        specialPending = false;
        platformsSinceLastSpecial = 100;
        for (List<Kind> deck : decks.values()) {
            deck.clear();
        }
    }

    public PairPlacement nextPair(CountryConfig cfg, int floorNumber,
                                  float prevY, float platX, float platY, int platWidth, int gap,
                                  boolean isBorderBreather, boolean isFinalApproach,
                                  boolean specialCurrentlyActive) {
        if (cfg.index != activeCountryIndex) {
            initCountry(cfg);
        }

        if (bagCursor >= onPlatBag.size()) {
            refillBags(cfg);
        }

        EffectType onType = onPlatBag.get(bagCursor);
        EffectType airType = aerialBag.get(bagCursor);
        bagCursor++;

        // Avoid pairing simultaneous on-platform and aerial maluses on the same platform.
        if (onType == EffectType.MALUS && airType == EffectType.MALUS) {
            airType = EffectType.NOTHING;
        }

        // Keep border breathers and the final approach free of maluses.
        if (isBorderBreather || isFinalApproach) {
            if (onType == EffectType.MALUS) {
                onType = EffectType.BONUS;
            }
            if (airType == EffectType.MALUS) {
                airType = EffectType.NOTHING;
            }
        }

        int floorInCountry = ((Math.max(1, floorNumber) - 1) % JourneyConfig.FLOORS_PER_COUNTRY) + 1;
        boolean preTransitionZone = floorInCountry > (JourneyConfig.FLOORS_PER_COUNTRY - PRE_TRANSITION_SPECIAL_BUFFER);
        if (preTransitionZone) {
            specialPending = false;
        }

        // Deterministic special pacing (at most 1 per 10-platform segment, >= 8 platforms apart,
        // never overlapping active, and never in the pre-transition buffer before a country border).
        if (!isBorderBreather && !isFinalApproach && !preTransitionZone
                && specialPending && !specialCurrentlyActive
                && platformsSinceLastSpecial >= 8) {
            if (onType == EffectType.NOTHING) {
                onType = EffectType.SPECIAL;
                specialPending = false;
                platformsSinceLastSpecial = 0;
            } else if (airType == EffectType.NOTHING) {
                airType = EffectType.SPECIAL;
                specialPending = false;
                platformsSinceLastSpecial = 0;
            }
        }

        platformsSinceLastSpecial++;

        Kind onKind = drawKind(cfg, onType);
        Kind airKind = drawKind(cfg, airType);

        // Placement: offset on-platform MALUS slightly past center so dodging takes sharp timing or a flap.
        float onX;
        if (onType == EffectType.MALUS) {
            onX = platX + platWidth * 0.55f - FOOD_HALF;
            float maxX = platX + platWidth - Food.BODY_WIDTH;
            if (onX > maxX) onX = maxX;
            if (onX < platX) onX = platX;
        } else {
            onX = platX + (platWidth - Food.BODY_WIDTH) / 2f;
        }
        float onY = platY - Food.BODY_HEIGHT;

        // Aerial food sits in the gap preceding this platform along a reachable arc.
        float airX = platX - (gap / 2f) - FOOD_HALF;
        float midY = 0.5f * (prevY + platY);
        float arcOffset;
        if (airType == EffectType.MALUS) {
            arcOffset = 25f + rng.nextFloat() * 50f;
        } else {
            arcOffset = 55f + rng.nextFloat() * 60f;
        }
        float airY = clamp(midY - arcOffset - FOOD_HALF, 95f, 560f);

        return new PairPlacement(
                new FoodPlacement(onX, onY, onKind),
                new FoodPlacement(airX, airY, airKind)
        );
    }

    private void initCountry(CountryConfig cfg) {
        activeCountryIndex = cfg.index;
        segmentIndex = -1;
        specialPending = false;
        specialsRemainingInCountry = cfg.specialsPer50;

        for (List<Kind> deck : decks.values()) {
            deck.clear();
        }

        // Pre-pick which of the first 4 ten-platform segments (floors 1-40) receive a special token,
        // leaving the final segment before every country border completely free of special effects.
        for (int i = 0; i < 5; i++) {
            segmentHasSpecial[i] = false;
        }
        List<Integer> segments = new ArrayList<Integer>(4);
        for (int i = 0; i < 4; i++) {
            segments.add(i);
        }
        Collections.shuffle(segments, rng);
        for (int i = 0; i < Math.min(cfg.specialsPer50, 4); i++) {
            segmentHasSpecial[segments.get(i)] = true;
        }

        refillBags(cfg);
    }

    private void refillBags(CountryConfig cfg) {
        onPlatBag.clear();
        aerialBag.clear();
        bagCursor = 0;
        segmentIndex++;

        fillBag(onPlatBag, cfg.onPlatBonus, cfg.onPlatNeutral, cfg.onPlatMalus, cfg.onPlatEmpty);
        fillBag(aerialBag, cfg.aerialBonus, cfg.aerialNeutral, cfg.aerialMalus, cfg.aerialEmpty);

        // Enforce max 2 consecutive EMPTY/MALUS on platforms to prevent starvation droughts.
        shuffleWithDroughtGuard(onPlatBag);
        Collections.shuffle(aerialBag, rng);

        // Prevent simultaneous on-platform and aerial MALUS by swapping aerial MALUS slots when possible.
        for (int i = 0; i < BAG_SIZE; i++) {
            if (onPlatBag.get(i) == EffectType.MALUS && aerialBag.get(i) == EffectType.MALUS) {
                for (int j = 0; j < BAG_SIZE; j++) {
                    if (aerialBag.get(j) != EffectType.MALUS && onPlatBag.get(j) != EffectType.MALUS) {
                        Collections.swap(aerialBag, i, j);
                        break;
                    }
                }
            }
        }

        if (segmentIndex >= 0 && segmentIndex < 5 && segmentHasSpecial[segmentIndex] && specialsRemainingInCountry > 0) {
            specialPending = true;
            specialsRemainingInCountry--;
        }
    }

    private void fillBag(List<EffectType> bag, int bonus, int neutral, int malus, int empty) {
        for (int i = 0; i < bonus; i++) bag.add(EffectType.BONUS);
        for (int i = 0; i < neutral; i++) bag.add(EffectType.NEUTRAL);
        for (int i = 0; i < malus; i++) bag.add(EffectType.MALUS);
        for (int i = 0; i < empty; i++) bag.add(EffectType.NOTHING);
        while (bag.size() < BAG_SIZE) bag.add(EffectType.NOTHING);
    }

    private void shuffleWithDroughtGuard(List<EffectType> bag) {
        for (int attempt = 0; attempt < 25; attempt++) {
            Collections.shuffle(bag, rng);
            if (maxConsecutiveDry(bag) <= 3) {
                return;
            }
        }
    }

    private int maxConsecutiveDry(List<EffectType> bag) {
        int best = 0;
        int run = 0;
        for (EffectType t : bag) {
            if (t == EffectType.NOTHING || t == EffectType.MALUS) {
                run++;
                if (run > best) best = run;
            } else {
                run = 0;
            }
        }
        return best;
    }

    private Kind drawKind(CountryConfig cfg, EffectType type) {
        if (type == EffectType.NOTHING) {
            return Kind.NOTHING;
        }
        List<Kind> deck = decks.get(type);
        if (deck.isEmpty()) {
            List<Kind> source;
            switch (type) {
                case BONUS: source = cfg.bonusPool; break;
                case NEUTRAL: source = cfg.neutralPool; break;
                case MALUS: source = cfg.malusPool; break;
                case SPECIAL: source = cfg.specialPool; break;
                default: return Kind.NOTHING;
            }
            if (source == null || source.isEmpty()) {
                return Kind.NOTHING;
            }
            deck.addAll(source);
            Collections.shuffle(deck, rng);
        }
        return deck.remove(deck.size() - 1);
    }

    private static float clamp(float value, float min, float max) {
        if (value < min) return min;
        if (value > max) return max;
        return value;
    }

}
