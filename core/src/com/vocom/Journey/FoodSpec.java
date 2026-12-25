package com.vocom.Journey;

import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Food.Kind;

public final class FoodSpec {
    public final Kind kind;
    public final String displayName;
    public final EffectType effectType;
    public final int lardEffect;
    public final SpecialEffectType specialEffectType;
    public final String specialTintHex;
    public final Kind fallbackKind;

    public FoodSpec(Kind kind, String displayName, EffectType effectType, int lardEffect,
                    SpecialEffectType specialEffectType, String specialTintHex, Kind fallbackKind) {
        this.kind = kind;
        this.displayName = displayName;
        this.effectType = effectType;
        this.lardEffect = lardEffect;
        this.specialEffectType = specialEffectType;
        this.specialTintHex = specialTintHex;
        this.fallbackKind = fallbackKind;
    }
}
