package com.vocom.Helpers;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.vocom.GameObjects.Food;

public class GamePrefs {

    private static final String PREFS_NAME = "LorenzoPrefs";
    private static final String KEY_HIGH_SCORE = "highScore";
    private static final String KEY_LAST_SCORE = "lastScore";
    private static final String KEY_SOUND = "sound";
    private static final String KEY_INTRO_PLAYED = "introPlayed";
    private static final String KEY_FURTHEST_COUNTRY = "furthestCountry";
    private static final String KEY_FURTHEST_FLOOR = "furthestFloor";
    private static final String KEY_VICTORIES = "victoriesCount";
    private static final String KEY_BEST_VICTORY_TIME_MS = "bestVictoryTimeMs";
    private static final String KEY_DISCOVERED_FOODS = "discoveredFoods";
    private static final String KEY_PRACTICE_BEST_PREFIX = "practiceBest_";
    private static final String KEY_LANGUAGE = "language";
    public static final String LANG_EN = "en";
    public static final String LANG_CS = "cs";

    private final Preferences prefs;
    private final Set<String> discoveredFoods = new HashSet<String>();
    private boolean dirty = false;

    public GamePrefs(Preferences prefs) {
        this.prefs = prefs;
        boolean changed = false;
        if (!prefs.contains(KEY_HIGH_SCORE)) {
            prefs.putInteger(KEY_HIGH_SCORE, 0);
            changed = true;
        }
        if (!prefs.contains(KEY_SOUND)) {
            prefs.putBoolean(KEY_SOUND, true);
            changed = true;
        }
        if (!prefs.contains(KEY_INTRO_PLAYED)) {
            prefs.putBoolean(KEY_INTRO_PLAYED, false);
            changed = true;
        }
        if (!prefs.contains(KEY_FURTHEST_COUNTRY)) {
            prefs.putInteger(KEY_FURTHEST_COUNTRY, 0);
            changed = true;
        }
        if (!prefs.contains(KEY_FURTHEST_FLOOR)) {
            prefs.putInteger(KEY_FURTHEST_FLOOR, 0);
            changed = true;
        }
        if (!prefs.contains(KEY_VICTORIES)) {
            prefs.putInteger(KEY_VICTORIES, 0);
            changed = true;
        }
        if (!prefs.contains(KEY_LANGUAGE)) {
            prefs.putString(KEY_LANGUAGE, detectDefaultLanguage());
            changed = true;
        }
        if (changed) {
            prefs.flush();
        }
        loadDiscoveredFoods();
    }

    private void loadDiscoveredFoods() {
        String raw = prefs.getString(KEY_DISCOVERED_FOODS, "");
        if (raw == null || raw.isEmpty()) {
            return;
        }
        String[] parts = raw.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                discoveredFoods.add(trimmed);
            }
        }
    }

    public static GamePrefs loadDefault() {
        return new GamePrefs(Gdx.app.getPreferences(PREFS_NAME));
    }

    public void flushIfDirty() {
        if (dirty) {
            dirty = false;
            prefs.flush();
        }
    }

    public int getHighScore() {
        return prefs.getInteger(KEY_HIGH_SCORE, 0);
    }

    public void setHighScore(int val) {
        prefs.putInteger(KEY_HIGH_SCORE, val);
        dirty = false;
        prefs.flush();
    }

    public int getLastScore() {
        return prefs.getInteger(KEY_LAST_SCORE, 0);
    }

    public void setLastScore(int val) {
        prefs.putInteger(KEY_LAST_SCORE, val);
        dirty = false;
        prefs.flush();
    }

    public boolean isSoundEnabled() {
        return prefs.getBoolean(KEY_SOUND, true);
    }

    public void setSoundEnabled(boolean enabled) {
        prefs.putBoolean(KEY_SOUND, enabled);
        dirty = false;
        prefs.flush();
    }

    public boolean isIntroPlayed() {
        return prefs.getBoolean(KEY_INTRO_PLAYED, false);
    }

    public void setIntroPlayed(boolean played) {
        prefs.putBoolean(KEY_INTRO_PLAYED, played);
        dirty = false;
        prefs.flush();
    }

    public int getFurthestCountry() {
        return prefs.getInteger(KEY_FURTHEST_COUNTRY, 0);
    }

    public void setFurthestCountry(int countryIndex) {
        if (countryIndex > getFurthestCountry()) {
            prefs.putInteger(KEY_FURTHEST_COUNTRY, countryIndex);
            dirty = true;
        }
    }

    public int getFurthestFloor() {
        return prefs.getInteger(KEY_FURTHEST_FLOOR, 0);
    }

    public void setFurthestFloor(int floor) {
        if (floor > getFurthestFloor()) {
            prefs.putInteger(KEY_FURTHEST_FLOOR, floor);
            dirty = true;
        }
    }

    public int getVictoriesCount() {
        return prefs.getInteger(KEY_VICTORIES, 0);
    }

    public void incrementVictories() {
        prefs.putInteger(KEY_VICTORIES, getVictoriesCount() + 1);
        dirty = false;
        prefs.flush();
    }

    public long getBestVictoryTimeMs() {
        return prefs.getLong(KEY_BEST_VICTORY_TIME_MS, 0L);
    }

    public boolean recordVictoryTimeMs(long durationMs) {
        if (durationMs <= 0L) {
            return false;
        }
        long current = getBestVictoryTimeMs();
        if (current <= 0L || durationMs < current) {
            prefs.putLong(KEY_BEST_VICTORY_TIME_MS, durationMs);
            dirty = false;
            prefs.flush();
            return true;
        }
        return false;
    }

    public void markFoodDiscovered(Food.Kind kind) {
        if (kind == null || kind == Food.Kind.NOTHING) {
            return;
        }
        if (discoveredFoods.add(kind.name())) {
            StringBuilder sb = new StringBuilder();
            for (String name : discoveredFoods) {
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(name);
            }
            prefs.putString(KEY_DISCOVERED_FOODS, sb.toString());
            dirty = true;
        }
    }

    public boolean isFoodDiscovered(Food.Kind kind) {
        return kind != null && discoveredFoods.contains(kind.name());
    }

    public int getDiscoveredFoodCount() {
        return discoveredFoods.size();
    }

    public int getPracticeBestKm(int startCountry) {
        return prefs.getInteger(KEY_PRACTICE_BEST_PREFIX + startCountry, 0);
    }

    public void setPracticeBestKm(int startCountry, int km) {
        if (km > getPracticeBestKm(startCountry)) {
            prefs.putInteger(KEY_PRACTICE_BEST_PREFIX + startCountry, km);
            dirty = false;
            prefs.flush();
        }
    }

    private static String detectDefaultLanguage() {
        String lang = Locale.getDefault().getLanguage();
        if (lang != null && lang.toLowerCase(Locale.ROOT).startsWith("cs")) {
            return LANG_CS;
        }
        return LANG_EN;
    }

    public String getLanguage() {
        String val = prefs.getString(KEY_LANGUAGE, LANG_EN);
        return LANG_CS.equals(val) ? LANG_CS : LANG_EN;
    }

    public void setLanguage(String language) {
        String normalized = LANG_CS.equals(language) ? LANG_CS : LANG_EN;
        prefs.putString(KEY_LANGUAGE, normalized);
        dirty = false;
        prefs.flush();
    }

    public boolean isCzech() {
        return LANG_CS.equals(getLanguage());
    }

}
