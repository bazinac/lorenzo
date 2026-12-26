package com.vocom.GameWorld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Preferences;
import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Food.Kind;
import com.vocom.Helpers.GameAudio;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Journey.RunStats;
import com.vocom.Journey.SpecialEffectType;

class GameWorldTest {

    private RecordingAudio audio;
    private GamePrefs prefs;
    private GameWorld world;
    private boolean returnedToMenu;
    private RunStats victoryStats;

    @BeforeEach
    void setUp() {
        audio = new RecordingAudio();
        prefs = new GamePrefs(new InMemoryPreferences());
        returnedToMenu = false;
        victoryStats = null;
        world = new GameWorld(
                960, 720,
                JourneyConfig.createDefault(),
                new Random(42L),
                audio,
                prefs,
                () -> returnedToMenu = true,
                stats -> victoryStats = stats
        );
    }

    @Test
    void frameOneDoesNotAwardFreeFloor() {
        world.start();
        world.update(0.016f);
        assertEquals(0, world.getFloorsCleared());
        assertEquals(0, world.getDistanceKm());
    }

    @Test
    void crossingFiftyFloorsAdvancesToGreeceAndUpdatesPhysics() {
        assertEquals("data/baltic_levity.mp3", audio.startedCountryMusic);
        world.start();
        int initialSpeed = world.getScroller().scrollSpeed;
        float initialGravity = world.getLorenzo().getBaseGravity();

        world.addFloorsForTest(50);

        assertEquals(1, world.getCurrentCountryIndex());
        assertEquals("GREECE", world.getCurrentCountry().displayName);
        assertEquals(900, world.getDistanceKm());
        assertTrue(world.getScroller().scrollSpeed < initialSpeed);
        assertTrue(world.getLorenzo().getBaseGravity() > initialGravity);
        assertEquals(1, prefs.getFurthestCountry());
        assertEquals("data/music_greece.mp3", audio.lastCrossfadeMusic);
        assertEquals(GameWorld.COUNTRY_MUSIC_FADE_SECONDS, audio.lastCrossfadeSeconds, 0.001f);
        assertEquals(1, audio.crossfadeCalls);
    }

    @Test
    void russiaVodkaSpecialTriggersIronStomachEffect() {
        world.start();
        world.addFloorsForTest(200);
        assertEquals("RUSSIA", world.getCurrentCountry().displayName);

        world.handleSpecialEffect(SpecialEffectType.IRON_STOMACH, "#5B9BD5");
        assertTrue(world.isSpecialActive());
        assertEquals(SpecialEffectType.IRON_STOMACH, world.getActiveSpecialType());
        assertTrue(world.getLorenzo().isFreeJumpMode());
        assertEquals(0.72f, world.getLorenzo().getGravityMultiplier(), 0.001f);
        assertEquals(Math.round(world.getCurrentCountry().scrollSpeed * 0.92f), world.getScroller().scrollSpeed);
        assertEquals("data/special_vodka.mp3", audio.lastSpecialMusic);

        // Eating a malus during IRON_STOMACH smashes it for +3 lard instead of damage
        clearAllFoods();
        int lardBefore = world.getLorenzo().getLardLevel();
        Food malus = world.getScroller().getOnPlatformFoods()[0];
        malus.spawn(world.getLorenzo().getX() + 10f, world.getLorenzo().getY() + 10f, 0f, Kind.BROCCOLI);
        world.update(0.016f);
        assertEquals(Math.min(120, lardBefore + 3), world.getLorenzo().getLardLevel());
        assertTrue(world.getLastEatenText().contains("SMASH!"));
    }

    @Test
    void regionalSpecialsExecuteUniqueMechanicsAndCustomMusic() {
        world.start();

        // 1. CAFFEINE_FOCUS: 0.75x bullet-time + custom music
        int baseSpeed = world.getCurrentCountry().scrollSpeed;
        world.handleSpecialEffect(SpecialEffectType.CAFFEINE_FOCUS, "#A85D32");
        assertEquals(Math.round(baseSpeed * 0.75f), world.getScroller().scrollSpeed);
        assertEquals("data/special_coffee.mp3", audio.lastSpecialMusic);

        // 2. CLOUD_CUSHION: expands platform width by 1.35x and restores cleanly
        int origBaseWidth = world.getScroller().getPlatforms()[1].getBaseWidth();
        world.handleSpecialEffect(SpecialEffectType.CLOUD_CUSHION, "#D9A441");
        assertEquals(Math.round(origBaseWidth * 1.35f), world.getScroller().getPlatforms()[1].getWidth());
        assertEquals("data/special_tea.mp3", audio.lastSpecialMusic);

        // 3. SUPRA_FEAST: doubles bonus lard and neutralizes malus
        clearAllFoods();
        world.getLorenzo().setLardLevel(50);
        world.handleSpecialEffect(SpecialEffectType.SUPRA_FEAST, "#8C2D46");
        assertEquals(origBaseWidth, world.getScroller().getPlatforms()[1].getWidth());
        world.getScroller().getOnPlatformFoods()[0].spawn(
                world.getLorenzo().getX() + 10f, world.getLorenzo().getY() + 10f, 0f, Kind.KHACHAPURI);
        world.update(0.016f);
        assertEquals(50 + 18, world.getLorenzo().getLardLevel());
        assertTrue(world.getLastEatenText().contains("(2X)"));

        // Malus becomes +0 SAFE
        world.getScroller().getOnPlatformFoods()[0].spawn(
                world.getLorenzo().getX() + 10f, world.getLorenzo().getY() + 10f, 0f, Kind.BROCCOLI);
        world.update(0.016f);
        assertEquals(68, world.getLorenzo().getLardLevel());
        assertTrue(world.getLastEatenText().contains("SAFE"));

        // 4. NEON_COMBO: stacks bonus lard on consecutive good pickups and resets on malus
        clearAllFoods();
        world.getLorenzo().setLardLevel(40);
        world.handleSpecialEffect(SpecialEffectType.NEON_COMBO, "#4EA874");
        world.getScroller().getOnPlatformFoods()[0].spawn(
                world.getLorenzo().getX() + 10f, world.getLorenzo().getY() + 10f, 0f, Kind.BEEF); // 7 + 2 = 9
        world.update(0.016f);
        assertEquals(1, world.getSpecialComboCount());
        assertEquals(49, world.getLorenzo().getLardLevel());
        world.getScroller().getOnPlatformFoods()[0].spawn(
                world.getLorenzo().getX() + 10f, world.getLorenzo().getY() + 10f, 0f, Kind.BEEF); // 7 + 4 = 11
        world.update(0.016f);
        assertEquals(2, world.getSpecialComboCount());
        assertEquals(60, world.getLorenzo().getLardLevel());
        world.getScroller().getOnPlatformFoods()[0].spawn(
                world.getLorenzo().getX() + 10f, world.getLorenzo().getY() + 10f, 0f, Kind.BROCCOLI);
        world.update(0.016f);
        assertEquals(0, world.getSpecialComboCount());

        // 5. AEGEAN_MAGNET: pulls nearby bonus food closer toward Lorenzo
        clearAllFoods();
        world.handleSpecialEffect(SpecialEffectType.AEGEAN_MAGNET, "#68B6D8");
        Food bonus = world.getScroller().getAerialFoods()[0];
        bonus.spawn(world.getLorenzo().getX() + 160f, world.getLorenzo().getY() + 20f, 0f, Kind.GYROS);
        float startX = bonus.getX();
        world.update(0.05f);
        assertTrue(bonus.getX() < startX, "Expected AEGEAN_MAGNET to pull GYROS closer");

        // 6. ZEN_BLOSSOM: slows to 0.82x and plays custom sake music
        world.handleSpecialEffect(SpecialEffectType.ZEN_BLOSSOM, "#F2B6C6");
        assertEquals(Math.round(baseSpeed * 0.82f), world.getScroller().scrollSpeed);
        assertEquals("data/special_sake.mp3", audio.lastSpecialMusic);
    }

    private void clearAllFoods() {
        for (int i = 0; i < world.getScroller().getOnPlatformFoods().length; i++) {
            world.getScroller().getOnPlatformFoods()[i].forceNothing();
            world.getScroller().getAerialFoods()[i].forceNothing();
        }
    }

    @Test
    void reachingFloorFiveHundredTriggersVictoryAndPersistsStats() {
        world.start();
        world.addFloorsForTest(500);

        assertTrue(world.isVictory());
        assertNotNull(victoryStats);
        assertEquals(500, victoryStats.floorsCleared);
        assertEquals(9000, victoryStats.distanceKm);
        assertEquals(10, victoryStats.countriesCleared);
        assertEquals(1, prefs.getVictoriesCount());
        assertEquals(9000, prefs.getHighScore());
        assertEquals(9, prefs.getFurthestCountry());
        assertTrue(audio.allMusicStopped);
        assertEquals(1, audio.stopAllMusicCalls);
    }

    @Test
    void gameOverPersistsDistanceKmAndStopsUpdatingPhysics() {
        world.start();
        world.addFloorsForTest(10); // 180 km
        world.getLorenzo().setLardDepleted(true);

        world.update(0.016f);
        assertTrue(world.isHighScore());
        assertEquals(180, prefs.getLastScore());
        assertEquals(180, prefs.getHighScore());
        assertEquals(1, audio.deathSounds);

        float xAfterDeath = world.getScroller().getPlatforms()[1].getX();
        world.update(0.1f);
        assertEquals(xAfterDeath, world.getScroller().getPlatforms()[1].getX(), 0.001f);
    }

    @Test
    void pauseResumeAndRestartManageStateCleanly() {
        world.start();
        world.addFloorsForTest(60);
        assertEquals(1, world.getCurrentCountryIndex());

        world.paused();
        assertTrue(world.isPaused());
        assertFalse(world.isRunning());

        world.resume();
        assertTrue(world.isRunning());

        world.restart();
        assertTrue(world.isReady());
        assertEquals(0, world.getFloorsCleared());
        assertEquals(0, world.getCurrentCountryIndex());
        assertEquals(world.getJourney().getCountry(0).scrollSpeed, world.getScroller().scrollSpeed);
        assertEquals(10f, world.getLorenzo().getX(), 0.001f);
        assertEquals(242f, world.getLorenzo().getY(), 0.001f);
    }

    @Test
    void returnToMenuStopsMusicAndInvokesCallback() {
        world.start();
        world.returnToMenu();
        assertTrue(returnedToMenu);
        assertTrue(audio.allMusicStopped);
    }

    @Test
    void runningUpdatesAudioCrossfadeAndRestartResetsCountryMusic() {
        world.start();
        world.update(0.05f);
        assertEquals(1, audio.updateCalls);
        assertEquals(0.05f, audio.updatedDeltaSum, 0.001f);

        world.addFloorsForTest(50);
        assertEquals("data/music_greece.mp3", audio.lastCrossfadeMusic);

        audio.startedCountryMusic = null;
        world.restart();
        assertEquals("data/baltic_levity.mp3", audio.startedCountryMusic);
    }

    @Test
    void eatingFoodRecordsDisplayNameToastAndClearsAfterDurationOrRestart() {
        world.start();
        for (int i = 0; i < world.getScroller().getOnPlatformFoods().length; i++) {
            world.getScroller().getOnPlatformFoods()[i].forceNothing();
            world.getScroller().getAerialFoods()[i].forceNothing();
        }
        Food food = world.getScroller().getOnPlatformFoods()[0];
        food.spawn(
                world.getLorenzo().getX() + 10f,
                world.getLorenzo().getY() + 10f,
                0f,
                Kind.KHACHAPURI
        );

        world.update(0.016f);
        assertEquals("KHACHAPURI +9", world.getLastEatenText());
        assertEquals(EffectType.BONUS, world.getLastEatenEffectType());
        assertTrue(world.getLastEatenTimer() > 0f);
        // Raw Lorenzo floating message is suppressed so it does not overlap the toast
        assertTrue(world.getLorenzo().getMsg() == null || world.getLorenzo().getMsg().isEmpty());

        for (int i = 0; i < 15; i++) {
            world.update(0.1f);
        }
        assertEquals("", world.getLastEatenText());
        assertEquals(0f, world.getLastEatenTimer(), 0.001f);

        // Also check SPECIAL formatting and restart reset
        food.spawn(
                world.getLorenzo().getX() + 10f,
                world.getLorenzo().getY() + 10f,
                0f,
                Kind.VODKA
        );
        world.update(0.016f);
        assertEquals("VODKA +15!", world.getLastEatenText());
        assertEquals(EffectType.SPECIAL, world.getLastEatenEffectType());

        world.restart();
        assertEquals("", world.getLastEatenText());
        assertEquals(EffectType.NOTHING, world.getLastEatenEffectType());
        assertEquals(0f, world.getLastEatenTimer(), 0.001f);
    }

    @Test
    void appPauseNeverRestartsMusicAndPausesInAllStates() {
        // READY state pauses music
        world.onAppPause();
        assertEquals(1, audio.pauseAllMusicCalls);
        assertEquals(0, audio.startBalticCalls);

        // RUNNING with active special transitions to PAUSED and pauses music WITHOUT restarting country music
        world.onAppResume();
        assertEquals(1, audio.resumeAllMusicCalls);
        world.start();
        world.handleSpecialEffect(SpecialEffectType.IRON_STOMACH, "#5B9BD5");
        world.onAppPause();
        assertTrue(world.isPaused());
        assertFalse(world.isSpecialActive());
        assertEquals(2, audio.pauseAllMusicCalls);
        assertEquals(0, audio.startBalticCalls);

        // App resume while in Pause menu does NOT resume music yet
        world.onAppResume();
        assertEquals(1, audio.resumeAllMusicCalls);

        // Explicit Resume restarts gameplay and country music
        world.resume();
        assertTrue(world.isRunning());
        assertEquals(2, audio.resumeAllMusicCalls);
        assertEquals(1, audio.startBalticCalls);

        // GAMEOVER state also pauses music
        world.getLorenzo().setLardDepleted(true);
        world.update(0.016f);
        assertTrue(world.isGameOver() || world.isHighScore());
        world.onAppPause();
        assertEquals(3, audio.pauseAllMusicCalls);
    }

    @Test
    void crossingCountryBorderImmediatelyEndsActiveSpecialAndStartsBorderFade() {
        world.start();
        world.handleSpecialEffect(SpecialEffectType.BREW, "#C07C3B");
        assertTrue(world.isSpecialActive());
        assertTrue(world.getLorenzo().isFreeJumpMode());

        // Advance to floor 50 -> Greece border
        world.addFloorsForTest(50);

        assertEquals(1, world.getCurrentCountryIndex());
        assertEquals("GREECE", world.getCurrentCountry().displayName);
        assertFalse(world.isSpecialActive());
        assertEquals(SpecialEffectType.NONE, world.getActiveSpecialType());
        assertFalse(world.getLorenzo().isFreeJumpMode());
        assertEquals(1f, world.getLorenzo().getGravityMultiplier(), 0.001f);
        assertEquals(world.getCurrentCountry().scrollSpeed, world.getScroller().scrollSpeed);
        assertTrue(audio.beerMusicStopped);
        assertTrue(audio.amanitaMusicStopped);
        assertEquals("data/music_greece.mp3", audio.lastCrossfadeMusic);
        assertEquals(GameWorld.BORDER_FADE_DURATION, world.getBorderFadeTimer(), 0.001f);

        // Ensure border fade decays cleanly back to 0
        for (int i = 0; i < 20; i++) {
            world.update(0.1f);
        }
        assertEquals(0f, world.getBorderFadeTimer(), 0.001f);
    }

    private static class RecordingAudio implements GameAudio {
        int deathSounds = 0;
        boolean balticStopped = false;
        boolean allMusicStopped = false;
        boolean beerMusicStopped = false;
        boolean amanitaMusicStopped = false;
        boolean specialMusicStopped = false;
        String lastSpecialMusic = null;
        int stopAllMusicCalls = 0;
        int pauseAllMusicCalls = 0;
        int resumeAllMusicCalls = 0;
        int startBalticCalls = 0;
        String startedCountryMusic = null;
        String lastCrossfadeMusic = null;
        float lastCrossfadeSeconds = -1f;
        int crossfadeCalls = 0;
        int updateCalls = 0;
        float updatedDeltaSum = 0f;

        @Override public void startCountryMusic(String musicPath) { startedCountryMusic = musicPath; }
        @Override public void crossfadeCountryMusic(String musicPath, float fadeSeconds) {
            lastCrossfadeMusic = musicPath;
            lastCrossfadeSeconds = fadeSeconds;
            crossfadeCalls++;
        }
        @Override public void preloadMusic(String musicPath) {}
        @Override public void update(float delta) {
            updateCalls++;
            updatedDeltaSum += delta;
        }
        @Override public void pauseAllMusic() { pauseAllMusicCalls++; }
        @Override public void resumeAllMusic() { resumeAllMusicCalls++; }
        @Override public void stopAllMusic() {
            allMusicStopped = true;
            stopAllMusicCalls++;
        }
        @Override public void startBalticLevity() { startBalticCalls++; }
        @Override public void stopBalticLevity() { balticStopped = true; }
        @Override public void startLittleFaith() {}
        @Override public void stopLittleFaith() {}
        @Override public void playBeerMusic() {}
        @Override public void stopBeerMusic() { beerMusicStopped = true; }
        @Override public void playAmanitaMusic() {}
        @Override public void stopAmanitaMusic() { amanitaMusicStopped = true; }
        @Override public void playSpecialMusic(String musicPath) { lastSpecialMusic = musicPath; }
        @Override public void stopSpecialMusic() { specialMusicStopped = true; }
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
