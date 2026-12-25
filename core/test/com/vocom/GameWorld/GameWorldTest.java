package com.vocom.GameWorld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Preferences;
import com.vocom.GameObjects.ScrollHandler;
import com.vocom.Helpers.GameAudio;
import com.vocom.Helpers.GamePrefs;

class GameWorldTest {

    private RecordingAudio audio;
    private GamePrefs prefs;
    private GameWorld world;
    private boolean returnedToMenu;

    @BeforeEach
    void setUp() {
        audio = new RecordingAudio();
        prefs = new GamePrefs(new InMemoryPreferences());
        returnedToMenu = false;
        world = new GameWorld(960, 720, audio, prefs, () -> returnedToMenu = true);
    }

    @Test
    void difficultyProgressionMakesScrollSpeedFaster() {
        world.start();
        assertEquals(GameWorld.BASE_SCROLL_SPEED, world.getScroller().scrollSpeed);

        world.addScore(20);
        world.update(0.016f);

        assertEquals(1, world.getLvl());
        assertEquals(GameWorld.BASE_SCROLL_SPEED - GameWorld.LEVEL_SPEED_INCREMENT, world.getScroller().scrollSpeed);
    }

    @Test
    void gameOverPersistsScoresAndStopsUpdatingPhysics() {
        world.start();
        world.addScore(42);
        world.getLorenzo().setLardDepleted(true);

        world.update(0.016f);
        assertTrue(world.isHighScore());
        assertEquals(42, prefs.getLastScore());
        assertEquals(42, prefs.getHighScore());
        assertEquals(1, audio.deathSounds);

        float xAfterDeath = world.getScroller().getPlatform1().getX();
        world.update(0.1f);
        assertEquals(xAfterDeath, world.getScroller().getPlatform1().getX(), 0.001f);
    }

    @Test
    void pauseResumeAndRestartManageStateCleanly() {
        world.start();
        world.addScore(25);
        world.update(0.016f);
        assertEquals(1, world.getLvl());

        world.paused();
        assertTrue(world.isPaused());
        assertFalse(world.isRunning());

        world.resume();
        assertTrue(world.isRunning());

        world.restart();
        assertTrue(world.isReady());
        assertEquals(0, world.getScore());
        assertEquals(0, world.getLvl());
        assertEquals(GameWorld.BASE_SCROLL_SPEED, world.getScroller().scrollSpeed);
        assertEquals(10f, world.getLorenzo().getX(), 0.001f);
        assertEquals(242f, world.getLorenzo().getY(), 0.001f);
    }

    @Test
    void returnToMenuStopsMusicAndInvokesCallback() {
        world.start();
        world.returnToMenu();
        assertTrue(returnedToMenu);
        assertTrue(audio.balticStopped);
    }

    @Test
    void scrollHandlerCooldownAllowsSpecialsAgainAfterFourteenSeconds() {
        ScrollHandler scroller = world.getScroller();
        scroller.triggerSpecialCooldown();
        assertFalse(scroller.getFood1().isSpecialsAllowed());

        scroller.update(13.0f);
        assertFalse(scroller.getFood1().isSpecialsAllowed());

        scroller.update(1.1f);
        assertTrue(scroller.getFood1().isSpecialsAllowed());
    }

    private static class RecordingAudio implements GameAudio {
        int deathSounds = 0;
        boolean balticStopped = false;

        @Override public void startBalticLevity() {}
        @Override public void stopBalticLevity() { balticStopped = true; }
        @Override public void startLittleFaith() {}
        @Override public void stopLittleFaith() {}
        @Override public void playBeerMusic() {}
        @Override public void stopBeerMusic() {}
        @Override public void playAmanitaMusic() {}
        @Override public void stopAmanitaMusic() {}
        @Override public void playFlySound() {}
        @Override public void playDeathSound() { deathSounds++; }
        @Override public void playBonusSound() {}
        @Override public void playMalusSound() {}
    }

    private static class InMemoryPreferences implements Preferences {
        private final Map<String, Object> data = new HashMap<String, Object>();

        @Override public Preferences putBoolean(String key, boolean val) { data.put(key, val); return this; }
        @Override public Preferences putInteger(String key, int val) { data.put(key, val); return this; }
        @Override public Preferences putLong(String key, long val) { data.put(key, val); return this; }
        @Override public Preferences putFloat(String key, float val) { data.put(key, val); return this; }
        @Override public Preferences putString(String key, String val) { data.put(key, val); return this; }
        @Override public Preferences put(Map<String, ?> vals) { data.putAll(vals); return this; }
        @Override public boolean getBoolean(String key) { return getBoolean(key, false); }
        @Override public int getInteger(String key) { return getInteger(key, 0); }
        @Override public long getLong(String key) { return getLong(key, 0L); }
        @Override public float getFloat(String key) { return getFloat(key, 0f); }
        @Override public String getString(String key) { return getString(key, ""); }
        @Override public boolean getBoolean(String key, boolean defValue) { return data.containsKey(key) ? (Boolean) data.get(key) : defValue; }
        @Override public int getInteger(String key, int defValue) { return data.containsKey(key) ? (Integer) data.get(key) : defValue; }
        @Override public long getLong(String key, long defValue) { return data.containsKey(key) ? (Long) data.get(key) : defValue; }
        @Override public float getFloat(String key, float defValue) { return data.containsKey(key) ? (Float) data.get(key) : defValue; }
        @Override public String getString(String key, String defValue) { return data.containsKey(key) ? (String) data.get(key) : defValue; }
        @Override public Map<String, ?> get() { return data; }
        @Override public boolean contains(String key) { return data.containsKey(key); }
        @Override public void clear() { data.clear(); }
        @Override public void remove(String key) { data.remove(key); }
        @Override public void flush() {}
    }

}
