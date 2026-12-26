package com.vocom.Journey;

public enum SpecialEffectType {
    NONE("", "", 0f, null),
    BREW("BEER BOUNCE", "BIG JUMPS + FREE FLY", 12.0f, "data/drunken.mp3"),
    RUSH("AMANITA RUSH", "TURBO + FREE FLY", 10.5f, "data/pigfair.mp3"),
    AEGEAN_MAGNET("AEGEAN MAGNET", "FOOD MAGNET!", 13.0f, "data/special_ouzo.mp3"),
    CAFFEINE_FOCUS("CAFFEINE FOCUS", "SLOW-MO + CRISP JUMP", 13.0f, "data/special_coffee.mp3"),
    SUPRA_FEAST("2X SUPRA FEAST", "2X FOOD + SAFE VEG", 12.0f, "data/special_wine.mp3"),
    IRON_STOMACH("IRON STOMACH", "VEG = +3 LARD!", 12.0f, "data/special_vodka.mp3"),
    SPICY_JETPACK("SPICY JETPACK", "FLAME FLY + 1 SAVER", 11.0f, "data/special_chili.mp3"),
    CLOUD_CUSHION("CLOUD CUSHION", "WIDE CLOUDS + FLOAT", 12.0f, "data/special_tea.mp3"),
    DRAGON_ROCKET("DRAGON ROCKET", "NO FALL + TURBO", 10.5f, "data/special_baijiu.mp3"),
    NEON_COMBO("NEON COMBO", "COMBO BONUS!", 13.0f, "data/special_soju.mp3"),
    ZEN_BLOSSOM("ZEN BLOSSOM", "SLOW-MO + MAGNET", 13.0f, "data/special_sake.mp3");

    public final String label;
    public final String hint;
    public final float durationSeconds;
    public final String musicPath;

    SpecialEffectType(String label, String hint, float durationSeconds, String musicPath) {
        this.label = label;
        this.hint = hint;
        this.durationSeconds = durationSeconds;
        this.musicPath = musicPath;
    }
}
