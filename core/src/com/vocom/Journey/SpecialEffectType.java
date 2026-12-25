package com.vocom.Journey;

public enum SpecialEffectType {
    NONE("", 0f, null),
    BREW("BEER BOUNCE", 10f, "data/drunken.mp3"),
    RUSH("AMANITA RUSH", 10f, "data/pigfair.mp3"),
    AEGEAN_MAGNET("AEGEAN MAGNET", 10f, "data/special_ouzo.mp3"),
    CAFFEINE_FOCUS("CAFFEINE FOCUS", 9.5f, "data/special_coffee.mp3"),
    SUPRA_FEAST("2X SUPRA FEAST", 10f, "data/special_wine.mp3"),
    IRON_STOMACH("IRON STOMACH", 10f, "data/special_vodka.mp3"),
    SPICY_JETPACK("SPICY JETPACK", 9f, "data/special_chili.mp3"),
    CLOUD_CUSHION("CLOUD CUSHION", 10f, "data/special_tea.mp3"),
    DRAGON_ROCKET("DRAGON ROCKET", 7.5f, "data/special_baijiu.mp3"),
    NEON_COMBO("NEON COMBO", 10f, "data/special_soju.mp3"),
    ZEN_BLOSSOM("ZEN BLOSSOM", 10f, "data/special_sake.mp3");

    public final String label;
    public final float durationSeconds;
    public final String musicPath;

    SpecialEffectType(String label, float durationSeconds, String musicPath) {
        this.label = label;
        this.durationSeconds = durationSeconds;
        this.musicPath = musicPath;
    }
}
