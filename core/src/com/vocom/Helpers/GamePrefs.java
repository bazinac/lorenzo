package com.vocom.Helpers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

public class GamePrefs {

    private static final String PREFS_NAME = "LorenzoPrefs";
    private static final String KEY_HIGH_SCORE = "highScore";
    private static final String KEY_LAST_SCORE = "lastScore";
    private static final String KEY_SOUND = "sound";
    private static final String KEY_INTRO_PLAYED = "introPlayed";

    private final Preferences prefs;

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
        if (changed) {
            prefs.flush();
        }
    }

    public static GamePrefs loadDefault() {
        return new GamePrefs(Gdx.app.getPreferences(PREFS_NAME));
    }

    public int getHighScore() {
        return prefs.getInteger(KEY_HIGH_SCORE, 0);
    }

    public void setHighScore(int val) {
        prefs.putInteger(KEY_HIGH_SCORE, val);
        prefs.flush();
    }

    public int getLastScore() {
        return prefs.getInteger(KEY_LAST_SCORE, 0);
    }

    public void setLastScore(int val) {
        prefs.putInteger(KEY_LAST_SCORE, val);
        prefs.flush();
    }

    public boolean isSoundEnabled() {
        return prefs.getBoolean(KEY_SOUND, true);
    }

    public void setSoundEnabled(boolean enabled) {
        prefs.putBoolean(KEY_SOUND, enabled);
        prefs.flush();
    }

    public boolean isIntroPlayed() {
        return prefs.getBoolean(KEY_INTRO_PLAYED, false);
    }

    public void setIntroPlayed(boolean played) {
        prefs.putBoolean(KEY_INTRO_PLAYED, played);
        prefs.flush();
    }

}
