package com.vocom.Journey;

import java.util.EnumMap;
import java.util.Map;

import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Food.Kind;

public final class FoodRegistry {

    private static final Map<Kind, FoodSpec> SPECS = new EnumMap<Kind, FoodSpec>(Kind.class);

    static {
        put(Kind.NOTHING, EffectType.NOTHING, 0, SpecialEffectType.NONE, null, Kind.NOTHING);

        // Existing Bonuses (10)
        put(Kind.BEEF, EffectType.BONUS, 7, Kind.BEEF);
        put(Kind.BURGER, EffectType.BONUS, 8, Kind.BURGER);
        put(Kind.CAKE, EffectType.BONUS, 8, Kind.CAKE);
        put(Kind.FRIES, EffectType.BONUS, 9, Kind.FRIES);
        put(Kind.GUMMI, EffectType.BONUS, 7, Kind.GUMMI);
        put(Kind.CHICKEN, EffectType.BONUS, 5, Kind.CHICKEN);
        put(Kind.CHOCO, EffectType.BONUS, 6, Kind.CHOCO);
        put(Kind.PIZZA, EffectType.BONUS, 6, Kind.PIZZA);
        put(Kind.SALAMI, EffectType.BONUS, 9, Kind.SALAMI);
        put(Kind.WURST, EffectType.BONUS, 10, Kind.WURST);

        // Existing Neutrals (10)
        put(Kind.ALMOND, EffectType.NEUTRAL, 1, Kind.ALMOND);
        put(Kind.BOLETUS, EffectType.NEUTRAL, 2, Kind.BOLETUS);
        put(Kind.BREAD, EffectType.NEUTRAL, 4, Kind.BREAD);
        put(Kind.EGGS, EffectType.NEUTRAL, 3, Kind.EGGS);
        put(Kind.FISH, EffectType.NEUTRAL, 1, Kind.FISH);
        put(Kind.CHEESE, EffectType.NEUTRAL, 3, Kind.CHEESE);
        put(Kind.POTATO, EffectType.NEUTRAL, 2, Kind.POTATO);
        put(Kind.RICE, EffectType.NEUTRAL, 2, Kind.RICE);
        put(Kind.SPAGHETTI, EffectType.NEUTRAL, 4, Kind.SPAGHETTI);
        put(Kind.SUSHI, EffectType.NEUTRAL, 3, Kind.SUSHI);

        // Existing Maluses (10)
        put(Kind.APPLE, EffectType.MALUS, -3, Kind.APPLE);
        put(Kind.BROCCOLI, EffectType.MALUS, -5, Kind.BROCCOLI);
        put(Kind.CABBAGE, EffectType.MALUS, -5, Kind.CABBAGE);
        put(Kind.CARROT, EffectType.MALUS, -4, Kind.CARROT);
        put(Kind.GARLIC, EffectType.MALUS, -2, Kind.GARLIC);
        put(Kind.ONION, EffectType.MALUS, -2, Kind.ONION);
        put(Kind.ORANGE, EffectType.MALUS, -1, Kind.ORANGE);
        put(Kind.PEAR, EffectType.MALUS, -1, Kind.PEAR);
        put(Kind.RADDISH, EffectType.MALUS, -4, Kind.RADDISH);
        put(Kind.TOMATO, EffectType.MALUS, -3, Kind.TOMATO);

        // Existing Specials (2)
        put(Kind.AMANITA, EffectType.SPECIAL, 10, SpecialEffectType.RUSH, "#FF44CC", Kind.AMANITA);
        put(Kind.BEER, EffectType.SPECIAL, 15, SpecialEffectType.BREW, "#C07C3B", Kind.BEER);

        // Greece
        put(Kind.GYROS, EffectType.BONUS, 9, Kind.BURGER);
        put(Kind.BAKLAVA, EffectType.BONUS, 8, Kind.CAKE);
        put(Kind.MOUSSAKA, EffectType.BONUS, 8, Kind.BEEF);
        put(Kind.OLIVES, EffectType.NEUTRAL, 2, Kind.ALMOND);
        put(Kind.OUZO, EffectType.SPECIAL, 14, SpecialEffectType.AEGEAN_MAGNET, "#68B6D8", Kind.BEER);

        // Turkey
        put(Kind.DONER_KEBAB, EffectType.BONUS, 9, Kind.BURGER);
        put(Kind.BOREK, EffectType.BONUS, 7, Kind.PIZZA);
        put(Kind.LOKUM, EffectType.BONUS, 7, Kind.GUMMI);
        put(Kind.SIMIT, EffectType.NEUTRAL, 3, Kind.BREAD);
        put(Kind.TURKISH_COFFEE, EffectType.SPECIAL, 12, SpecialEffectType.CAFFEINE_FOCUS, "#A85D32", Kind.AMANITA);

        // Georgia
        put(Kind.KHACHAPURI, EffectType.BONUS, 9, Kind.PIZZA);
        put(Kind.KHINKALI, EffectType.BONUS, 8, Kind.BEEF);
        put(Kind.CHURCHKHELA, EffectType.BONUS, 7, Kind.CHOCO);
        put(Kind.QVEVRI_WINE, EffectType.SPECIAL, 14, SpecialEffectType.SUPRA_FEAST, "#8C2D46", Kind.BEER);

        // Russia
        put(Kind.PELMENI, EffectType.BONUS, 9, Kind.BEEF);
        put(Kind.BLINI, EffectType.BONUS, 8, Kind.CAKE);
        put(Kind.PIROZHKI, EffectType.BONUS, 7, Kind.BREAD);
        put(Kind.BORSCHT, EffectType.NEUTRAL, 3, Kind.TOMATO);
        put(Kind.VODKA, EffectType.SPECIAL, 15, SpecialEffectType.IRON_STOMACH, "#5B9BD5", Kind.BEER);

        // India
        put(Kind.SAMOSA, EffectType.BONUS, 8, Kind.FRIES);
        put(Kind.BUTTER_CHICKEN, EffectType.BONUS, 9, Kind.CHICKEN);
        put(Kind.GULAB_JAMUN, EffectType.BONUS, 8, Kind.CAKE);
        put(Kind.NAAN, EffectType.NEUTRAL, 4, Kind.BREAD);
        put(Kind.CHILI_MASALA, EffectType.SPECIAL, 11, SpecialEffectType.SPICY_JETPACK, "#E85D2A", Kind.AMANITA);

        // Nepal
        put(Kind.MOMOS, EffectType.BONUS, 8, Kind.CHICKEN);
        put(Kind.SEL_ROTI, EffectType.BONUS, 7, Kind.CAKE);
        put(Kind.DAL_BHAT, EffectType.NEUTRAL, 4, Kind.RICE);
        put(Kind.YAK_BUTTER_TEA, EffectType.SPECIAL, 14, SpecialEffectType.CLOUD_CUSHION, "#D9A441", Kind.BEER);

        // China
        put(Kind.BAOZI, EffectType.BONUS, 8, Kind.BREAD);
        put(Kind.PEKING_DUCK, EffectType.BONUS, 10, Kind.CHICKEN);
        put(Kind.MOONCAKE, EffectType.BONUS, 8, Kind.CAKE);
        put(Kind.SPRING_ROLLS, EffectType.BONUS, 7, Kind.FRIES);
        put(Kind.BAIJIU, EffectType.SPECIAL, 11, SpecialEffectType.DRAGON_ROCKET, "#C93B3B", Kind.AMANITA);

        // South Korea
        put(Kind.TTEOKBOKKI, EffectType.BONUS, 8, Kind.WURST);
        put(Kind.CORN_DOG, EffectType.BONUS, 9, Kind.WURST);
        put(Kind.HOTTEOK, EffectType.BONUS, 8, Kind.CAKE);
        put(Kind.SOJU, EffectType.SPECIAL, 14, SpecialEffectType.NEON_COMBO, "#4EA874", Kind.BEER);

        // Japan
        put(Kind.RAMEN, EffectType.BONUS, 10, Kind.SPAGHETTI);
        put(Kind.TEMPURA, EffectType.BONUS, 8, Kind.FRIES);
        put(Kind.TAKOYAKI, EffectType.BONUS, 8, Kind.FISH);
        put(Kind.MOCHI, EffectType.BONUS, 7, Kind.GUMMI);
        put(Kind.ONIGIRI, EffectType.NEUTRAL, 3, Kind.RICE);
        put(Kind.SAKE, EffectType.SPECIAL, 15, SpecialEffectType.ZEN_BLOSSOM, "#F2B6C6", Kind.BEER);
    }

    private FoodRegistry() {
    }

    private static void put(Kind kind, EffectType effectType, int lardEffect, Kind fallbackKind) {
        put(kind, effectType, lardEffect, SpecialEffectType.NONE, null, fallbackKind);
    }

    private static void put(Kind kind, EffectType effectType, int lardEffect,
                            SpecialEffectType specialEffectType, String specialTintHex, Kind fallbackKind) {
        SPECS.put(kind, new FoodSpec(kind, formatDisplayName(kind), effectType, lardEffect, specialEffectType, specialTintHex, fallbackKind));
    }

    private static String formatDisplayName(Kind kind) {
        switch (kind) {
            case NOTHING:
                return "";
            case GUMMI:
                return "GUMMY BEARS";
            case CHOCO:
                return "CHOCOLATE";
            case WURST:
                return "SAUSAGE";
            case BOLETUS:
                return "MUSHROOM";
            case ALMOND:
                return "ALMONDS";
            case RADDISH:
                return "RADISH";
            default:
                return kind.name().replace('_', ' ');
        }
    }

    public static FoodSpec get(Kind kind) {
        FoodSpec spec = SPECS.get(kind);
        return spec != null ? spec : SPECS.get(Kind.NOTHING);
    }

}
