package com.vocom.Journey;

public final class RunStats {
    public final int floorsCleared;
    public final int distanceKm;
    public final int countriesCleared;
    public final int foodsEaten;
    public final int malusesEaten;
    public final int specialsTriggered;
    public final int finalLard;
    public final float durationSeconds;
    public final boolean isNewHighScore;
    public final int bestDistanceKm;

    public RunStats(
            int floorsCleared, int distanceKm, int countriesCleared,
            int foodsEaten, int malusesEaten, int specialsTriggered,
            int finalLard, float durationSeconds,
            boolean isNewHighScore, int bestDistanceKm
    ) {
        this.floorsCleared = floorsCleared;
        this.distanceKm = distanceKm;
        this.countriesCleared = countriesCleared;
        this.foodsEaten = foodsEaten;
        this.malusesEaten = malusesEaten;
        this.specialsTriggered = specialsTriggered;
        this.finalLard = finalLard;
        this.durationSeconds = durationSeconds;
        this.isNewHighScore = isNewHighScore;
        this.bestDistanceKm = bestDistanceKm;
    }
}
