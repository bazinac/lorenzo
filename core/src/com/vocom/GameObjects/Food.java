package com.vocom.GameObjects;

import com.badlogic.gdx.math.Circle;
import com.badlogic.gdx.math.Intersector;
import com.vocom.Journey.FoodRegistry;
import com.vocom.Journey.FoodSpec;
import com.vocom.Journey.SpecialEffectType;

public class Food extends Scrollable {

    public static final int BODY_WIDTH = 75;
    public static final int BODY_HEIGHT = 75;
    public static final float MALUS_RADIUS = 26f;

    private final Circle body;

    public enum Kind {
        NOTHING,
        // Existing 32
        ALMOND, AMANITA, APPLE, BEEF, BEER, BOLETUS, BREAD, BROCCOLI, BURGER, CABBAGE, CAKE,
        CARROT, EGGS, FISH, FRIES, CHEESE, GARLIC, GUMMI, CHICKEN, CHOCO, ONION, ORANGE, PEAR,
        PIZZA, POTATO, RADDISH, RICE, SALAMI, SPAGHETTI, SUSHI, TOMATO, WURST,
        // Greece
        GYROS, BAKLAVA, MOUSSAKA, OLIVES, OUZO,
        // Turkey
        DONER_KEBAB, BOREK, LOKUM, SIMIT, TURKISH_COFFEE,
        // Georgia
        KHACHAPURI, KHINKALI, CHURCHKHELA, QVEVRI_WINE,
        // Russia
        PELMENI, BLINI, PIROZHKI, BORSCHT, VODKA,
        // India
        SAMOSA, BUTTER_CHICKEN, GULAB_JAMUN, NAAN, CHILI_MASALA,
        // Nepal
        MOMOS, SEL_ROTI, DAL_BHAT, YAK_BUTTER_TEA,
        // China
        BAOZI, PEKING_DUCK, MOONCAKE, SPRING_ROLLS, BAIJIU,
        // South Korea
        TTEOKBOKKI, CORN_DOG, HOTTEOK, SOJU,
        // Japan
        RAMEN, TEMPURA, TAKOYAKI, MOCHI, ONIGIRI, SAKE
    }

    public enum EffectType {
        BONUS, MALUS, NEUTRAL, SPECIAL, NOTHING
    }

    public enum PlaceType {
        ONPLATFORM, AERIAL
    }

    private Kind kind = Kind.NOTHING;
    private EffectType effectType = EffectType.NOTHING;
    private PlaceType placeType;
    private SpecialEffectType specialEffectType = SpecialEffectType.NONE;
    private String specialTintHex;
    private int lardEffect;
    private boolean isVisible;

    public Food(float x, float y, float scrollSpeed, PlaceType placeType) {
        super(x, y, BODY_WIDTH, BODY_HEIGHT, scrollSpeed);
        this.body = new Circle();
        this.placeType = placeType;
        forceNothing();
    }

    public Food(Food another) {
        super(another.position.x, another.position.y, BODY_WIDTH, BODY_HEIGHT, 0);
        this.body = new Circle(another.body);
        this.kind = another.kind;
        this.effectType = another.effectType;
        this.placeType = another.placeType;
        this.specialEffectType = another.specialEffectType;
        this.specialTintHex = another.specialTintHex;
        this.lardEffect = another.lardEffect;
        this.isVisible = another.isVisible;
    }

    private float radiusForEffect() {
        return effectType == EffectType.MALUS ? MALUS_RADIUS : (BODY_WIDTH / 2f);
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        body.set(position.x + BODY_WIDTH / 2f, position.y + BODY_HEIGHT / 2f, radiusForEffect());
    }

    public void spawn(float x, float y, float scrollSpeed, Kind kind) {
        position.set(x, y);
        velocity.set(scrollSpeed, 0f);
        isScrolledLeft = false;

        if (kind == null || kind == Kind.NOTHING) {
            forceNothing();
            return;
        }
        FoodSpec spec = FoodRegistry.get(kind);
        this.kind = spec.kind;
        this.effectType = spec.effectType;
        this.lardEffect = spec.lardEffect;
        this.specialEffectType = spec.specialEffectType;
        this.specialTintHex = spec.specialTintHex;
        this.isVisible = spec.effectType != EffectType.NOTHING;
        body.set(position.x + BODY_WIDTH / 2f, position.y + BODY_HEIGHT / 2f, radiusForEffect());
    }

    public void resetScrollSpeed(int scrollSpeed) {
        velocity.set(scrollSpeed, 0f);
    }

    public void nudge(float dx, float dy) {
        position.add(dx, dy);
        body.set(position.x + BODY_WIDTH / 2f, position.y + BODY_HEIGHT / 2f, radiusForEffect());
    }

    public Food isCrashedBy(Lorenzo lor) {
        if (this.kind != Kind.NOTHING && isVisible) {
            if (position.x < (lor.getBoundingCircle().x + lor.getBoundingCircle().radius)) {
                if (Intersector.overlaps(lor.getBoundingCircle(), body)) {
                    return new Food(this);
                }
            }
        }
        return null;
    }

    public void forceNothing() {
        this.kind = Kind.NOTHING;
        this.effectType = EffectType.NOTHING;
        this.specialEffectType = SpecialEffectType.NONE;
        this.specialTintHex = null;
        this.isVisible = false;
        this.lardEffect = 0;
    }

    public Circle getBoundingCircle() {
        return body;
    }

    public boolean isVisible() {
        return isVisible;
    }

    public Kind getKind() {
        return kind;
    }

    public String getDisplayName() {
        return FoodRegistry.get(kind).displayName;
    }

    public EffectType getEffectType() {
        return effectType;
    }

    public PlaceType getPlaceType() {
        return placeType;
    }

    public int getLardEffect() {
        return lardEffect;
    }

    public SpecialEffectType getSpecialEffectType() {
        return specialEffectType;
    }

    public String getSpecialTintHex() {
        return specialTintHex;
    }

}
