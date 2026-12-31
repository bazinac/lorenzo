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
import com.vocom.GameObjects.Cplatform;
import com.vocom.GameObjects.Cplatform.PlatformType;
import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Food.Kind;
import com.vocom.GameWorld.GameWorld.DeathReason;
import com.vocom.Helpers.GameAudio;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.LeaderboardService;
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
        L10n.setCzech(false);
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
        assertFalse(world.getLorenzo().isFreeJumpMode());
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
        assertTrue(audio.updateCalls >= 1);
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
    void appPausePreservesActiveSpecialAndPausesMusicInAllStates() {
        // READY state pauses music
        world.onAppPause();
        assertEquals(1, audio.pauseAllMusicCalls);
        assertEquals(0, audio.startBalticCalls);

        // RUNNING with active special transitions to PAUSED, pauses music, and PRESERVES active special
        world.onAppResume();
        assertEquals(1, audio.resumeAllMusicCalls);
        world.start();
        world.handleSpecialEffect(SpecialEffectType.IRON_STOMACH, "#5B9BD5");
        world.onAppPause();
        assertTrue(world.isPaused());
        assertTrue(world.isSpecialActive());
        assertEquals(SpecialEffectType.IRON_STOMACH, world.getActiveSpecialType());
        assertEquals(2, audio.pauseAllMusicCalls);
        assertEquals(0, audio.startBalticCalls);

        // App resume while in Pause menu does NOT resume music yet
        world.onAppResume();
        assertEquals(1, audio.resumeAllMusicCalls);

        // Countdown transitions cleanly back into RUNNING with active special intact
        world.startResumeCountdown();
        assertTrue(world.isResuming());
        assertEquals(3, world.getResumeCountdownDigit());
        world.update(1.6f);
        assertTrue(world.isRunning());
        assertTrue(world.isSpecialActive());
        assertEquals(2, audio.resumeAllMusicCalls);

        // GAMEOVER state also pauses music and records cause of death
        world.getLorenzo().setLardDepleted(true);
        world.update(0.016f);
        assertTrue(world.isGameOver() || world.isHighScore());
        assertEquals(DeathReason.OUT_OF_LARD, world.getDeathReason());
        assertTrue(world.isGameOverButtonLocked());
        world.update(0.5f);
        assertFalse(world.isGameOverButtonLocked());
        world.onAppPause();
        assertEquals(3, audio.pauseAllMusicCalls);
    }

    @Test
    void cleanFlightStreakPracticeModeAndFoodDiscoveryWork() {
        world.start();
        clearAllFoods();
        world.getLorenzo().setLardLevel(50);
        // Advancing floors via test helper without actually landing does NOT award streak lard
        world.addFloorsForTest(5);
        assertEquals(0, world.getCleanLandingStreak());
        assertEquals(50, world.getLorenzo().getLardLevel());

        // Real landings on distinct platforms increment streak and award +4 lard at 4 landings
        Cplatform[] plats = world.getScroller().getPlatforms();
        for (int i = 1; i <= 4; i++) {
            float lorX = world.getLorenzo().getX();
            float padBottom = world.getLorenzo().getLandingPad().y + world.getLorenzo().getLandingPad().height;
            for (int j = 0; j < plats.length; j++) {
                plats[j].reset(5000f + j * 300f, 600f, 100, 0f, j + 100, false);
            }
            plats[0].reset(lorX, padBottom - 4f, 180, 0f, i, false, PlatformType.NORMAL, 0f, 0f, 0f);
            world.getLorenzo().unland();
            world.getLorenzo().update(0.016f);
            world.update(0.016f);
        }
        assertEquals(4, world.getCleanLandingStreak());
        assertEquals(54, world.getLorenzo().getLardLevel());

        // Food discovery persists in GamePrefs
        clearAllFoods();
        Food food = world.getScroller().getOnPlatformFoods()[0];
        food.spawn(world.getLorenzo().getX() + 10f, world.getLorenzo().getY() + 10f, 0f, Kind.RAMEN);
        world.update(0.016f);
        assertTrue(prefs.isFoodDiscovered(Kind.RAMEN));
        assertEquals(1, prefs.getDiscoveredFoodCount());

        // Practice run starting at Russia (index 4) does NOT overwrite Ironman highScore
        GamePrefs practicePrefs = new GamePrefs(new InMemoryPreferences());
        practicePrefs.setHighScore(500);
        GameWorld practice = new GameWorld(
                960, 720,
                JourneyConfig.createDefault(),
                new Random(7L),
                audio,
                practicePrefs,
                () -> {},
                null,
                4
        );
        assertTrue(practice.isPracticeRun());
        assertEquals(4, practice.getCurrentCountryIndex());
        assertEquals(200, practice.getFloorsCleared());
        practice.start();
        practice.getLorenzo().setSunken(true);
        practice.update(0.016f);
        assertEquals(DeathReason.FELL, practice.getDeathReason());
        assertEquals(500, practicePrefs.getHighScore());
        assertEquals(3600, practicePrefs.getPracticeBestKm(4));
    }

    @Test
    void nonFlightSpecialsPreserveLardFlapCostWhileFlightSpecialsGrantFreeFly() {
        world.start();
        world.handleSpecialEffect(SpecialEffectType.ZEN_BLOSSOM, "#F2B6C6");
        assertTrue(world.isSpecialActive());
        assertFalse(world.getLorenzo().isFreeJumpMode());

        world.handleSpecialEffect(SpecialEffectType.BREW, "#C07C3B");
        assertTrue(world.isSpecialActive());
        assertTrue(world.getLorenzo().isFreeJumpMode());
    }

    @Test
    void blindRandomTapperCannotFinishJapanPractice() {
        for (long seed = 1L; seed <= 5L; seed++) {
            Random botRng = new Random(seed * 997L);
            GameWorld japan = new GameWorld(
                    960, 720,
                    JourneyConfig.createDefault(),
                    new Random(seed * 1337L),
                    audio,
                    new GamePrefs(new InMemoryPreferences()),
                    () -> {},
                    null,
                    9
            );
            japan.onPlayerTap();
            int ticks = 0;
            float tapCooldown = 0f;
            while (japan.isRunning() && ticks < 20000) {
                float dt = 0.016f;
                tapCooldown -= dt;
                // Sky-hover/random tapper that tries to ignore platforms completely
                if (tapCooldown <= 0f) {
                    if (japan.getLorenzo().getY() > 260f || botRng.nextFloat() < 0.25f) {
                        japan.onPlayerTap();
                    }
                    tapCooldown = 0.14f + botRng.nextFloat() * 0.26f;
                }
                japan.update(dt);
                ticks++;
            }
            assertFalse(japan.isVictory(), "Blind random tapper must not beat Japan on seed " + seed);
            assertTrue(japan.isGameOver() || japan.isHighScore(),
                    "Expected blind random tapper to die on seed " + seed);
            assertTrue(japan.getFloorsCleared() < JourneyConfig.TOTAL_FLOORS,
                    "Blind random tapper survived to final floor on seed " + seed);
        }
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

    @Test
    void specialPlatformTypesCrumbleBounceFakeAndMovingWorkProperly() {
        world.start();
        clearAllFoods();
        // Park all other platforms off-screen so only slot 0 interacts
        for (int i = 1; i < world.getScroller().getPlatforms().length; i++) {
            world.getScroller().getPlatforms()[i].reset(5000f + i * 300f, 600f, 100, 0f, i, false);
        }

        float lorX = world.getLorenzo().getX();
        float lorY = world.getLorenzo().getY();
        float padBottom = world.getLorenzo().getLandingPad().y + world.getLorenzo().getLandingPad().height;
        Cplatform p0 = world.getScroller().getPlatforms()[0];

        // 1. CRUMBLE shakes then falls away
        p0.reset(lorX, padBottom - 8f, 160, 0f, 1, false, PlatformType.CRUMBLE, 0f, 0f, 0f);
        assertEquals('L', p0.isCrashedBy(world.getLorenzo()));
        assertTrue(p0.isCrumbling());
        float crumbleStartY = p0.getY();
        for (int i = 0; i < 6; i++) {
            p0.update(0.05f);
        }
        assertTrue(p0.isCrumbleFalling());
        assertTrue(p0.getY() > crumbleStartY);
        assertEquals('0', p0.isCrashedBy(world.getLorenzo()));

        // 2. BOUNCE launches Lorenzo upward with zero lard cost and plays fly sound
        int lardBefore = world.getLorenzo().getLardLevel();
        int flyBefore = audio.flySounds;
        world.getLorenzo().bounceDown();
        padBottom = world.getLorenzo().getLandingPad().y + world.getLorenzo().getLandingPad().height;
        p0.reset(lorX, padBottom - 8f, 160, 0f, 2, false, PlatformType.BOUNCE, 0f, 0f, 0f);
        assertEquals('J', p0.isCrashedBy(world.getLorenzo()));
        assertTrue(p0.getBounceAnimTimer() > 0f);
        world.getLorenzo().boostUp(Cplatform.BOUNCE_VELOCITY);
        assertEquals(Cplatform.BOUNCE_VELOCITY, world.getLorenzo().getVelocityY(), 0.01f);
        assertEquals(lardBefore, world.getLorenzo().getLardLevel());

        // Test BOUNCE through GameWorld.update() for bounce SFX & zero lard cost
        world.getLorenzo().bounceDown();
        padBottom = world.getLorenzo().getLandingPad().y + world.getLorenzo().getLandingPad().height;
        p0.reset(lorX, padBottom - 8f, 160, 0f, 2, false, PlatformType.BOUNCE, 0f, 0f, 0f);
        int bounceBefore = audio.bounceSounds;
        world.update(0.016f);
        assertEquals(lardBefore, world.getLorenzo().getLardLevel());
        assertTrue(audio.bounceSounds > bounceBefore);
        assertTrue(world.getLorenzo().getVelocityY() < -250f);

        // 3. FAKE dissolves on touch with zero landing support
        p0.reset(lorX, lorY + 40f, 120, 0f, 3, false, PlatformType.FAKE, 0f, 0f, 0f);
        assertFalse(p0.isDissolved());
        assertEquals('0', p0.isCrashedBy(world.getLorenzo()));
        assertTrue(p0.isDissolved());
        assertTrue(p0.getDissolveTimer() > 0f);

        // 4. MOVING oscillates vertically and keeps its on-platform food attached
        p0.reset(lorX + 400f, 380f, 140, 0f, 4, false, PlatformType.MOVING, 50f, 3.0f, 0f);
        Food onFood = world.getScroller().getOnPlatformFoods()[0];
        onFood.spawn(lorX + 420f, 380f - Food.BODY_HEIGHT, 0f, Kind.BEEF);
        float foodStartY = onFood.getY();
        world.getScroller().update(0.25f);
        float platMovedDelta = p0.getY() - 380f;
        assertTrue(Math.abs(platMovedDelta) > 10f, "Expected MOVING platform to oscillate");
        assertEquals(foodStartY + platMovedDelta, onFood.getY(), 0.05f);
    }

    @Test
    void runningUpdatesAudioOncePerFrameAndDefersBorderPreload() {
        world.start();
        int initialUpdateCalls = audio.updateCalls;
        world.update(0.10f);
        assertEquals(initialUpdateCalls + 1, audio.updateCalls,
                "Expected sound.update once per frame, not per 20ms physics sub-step");
        assertEquals(0.10f, audio.updatedDeltaSum, 0.001f);

        int preloadBeforeBorder = audio.preloadCalls;
        world.addFloorsForTest(50);
        assertEquals(0f, world.getCountryTransitionProgress(), 0.001f);
        assertEquals(preloadBeforeBorder, audio.preloadCalls,
                "Expected next-country audio preload to be deferred off the border frame");

        // Advance halfway through transition -> still transitioning, still not preloaded
        clearAllFoods();
        world.getLorenzo().setFreeJumpMode(true);
        for (int i = 0; i < 12; i++) {
            if (world.getLorenzo().getY() > 300f) {
                world.getLorenzo().boostUp(-240f);
            }
            world.update(0.10f);
        }
        assertTrue(world.getCountryTransitionProgress() > 0f && world.getCountryTransitionProgress() < 1f,
                "Expected smooth partial transition progress, got " + world.getCountryTransitionProgress());
        assertEquals(preloadBeforeBorder, audio.preloadCalls,
                "Expected preload to wait until visual transition completes");

        // Advance past COUNTRY_TRANSITION_DURATION -> transition completes and preload runs
        for (int i = 0; i < 20; i++) {
            if (world.getLorenzo().getY() > 300f) {
                world.getLorenzo().boostUp(-240f);
            }
            world.update(0.10f);
        }
        assertEquals(1f, world.getCountryTransitionProgress(), 0.001f);
        assertTrue(audio.preloadCalls > preloadBeforeBorder,
                "Expected deferred preload to run after transition completes");
        assertEquals(0, audio.unloadCalls,
                "Expected crossing into country 1 not to unload country 0 yet");

        // Crossing into country 2 (Turkey) should unload country 0 after transition completes
        int unloadBeforeTurkey = audio.unloadCalls;
        world.addFloorsForTest(50);
        assertEquals(2, world.getCurrentCountryIndex());
        assertEquals(unloadBeforeTurkey, audio.unloadCalls,
                "Expected unload to be deferred until visual transition completes");
        for (int i = 0; i < 30; i++) {
            if (world.getLorenzo().getY() > 300f) {
                world.getLorenzo().boostUp(-240f);
            }
            world.update(0.10f);
        }
        assertEquals(1f, world.getCountryTransitionProgress(), 0.001f);
        assertTrue(audio.unloadCalls > unloadBeforeTurkey,
                "Expected country 0 audio to unload after finishing transition into country 2");
    }

    @Test
    void borderDipToDarkCurveAndVisualSwapAlignAtPeak() {
        float dur = GameWorld.BORDER_FADE_DURATION;

        assertEquals(0f, GameRenderer.computeBorderDarkAlpha(dur, dur), 0.001f);
        assertEquals(0f, GameRenderer.computeBorderDarkAlpha(0f, dur), 0.001f);

        float fadeOutMid = GameRenderer.computeBorderDarkAlpha(dur * (1f - 0.18f), dur);
        assertTrue(fadeOutMid > 0.2f && fadeOutMid < 0.88f,
                "Expected smooth rise during fade-out, got " + fadeOutMid);

        float peak = GameRenderer.computeBorderDarkAlpha(dur * (1f - 0.42f), dur);
        assertEquals(0.88f, peak, 0.001f);

        float fadeInMid = GameRenderer.computeBorderDarkAlpha(dur * (1f - 0.74f), dur);
        assertTrue(fadeInMid > 0.1f && fadeInMid < 0.88f,
                "Expected smooth fall during fade-in, got " + fadeInMid);

        assertEquals(0f, GameRenderer.computeVisualTransitionT(0.10f, dur * (1f - 0.20f), dur), 0.001f);
        float swapMid = GameRenderer.computeVisualTransitionT(0.15f, dur * (1f - 0.41f), dur);
        assertTrue(swapMid > 0f && swapMid < 1f,
                "Expected scene swap mid-progress during peak darkness, got " + swapMid);
        assertEquals(1f, GameRenderer.computeVisualTransitionT(0.20f, dur * (1f - 0.60f), dur), 0.001f);
        assertEquals(1f, GameRenderer.computeVisualTransitionT(0.40f, 0f, dur), 0.001f);
    }

    @Test
    void ironmanSubmitsLeaderboardsWhilePracticeDoesNot() {
        RecordingLeaderboardService lb = new RecordingLeaderboardService();

        // 1. Ironman Game Over submits distanceKm only (not victoryTimeMs)
        GameWorld ironman = new GameWorld(
                960, 720,
                JourneyConfig.createDefault(),
                new Random(11L),
                audio,
                new GamePrefs(new InMemoryPreferences()),
                () -> {},
                stats -> {},
                0,
                lb
        );
        ironman.start();
        ironman.addFloorsForTest(12); // 216 km
        ironman.getLorenzo().setLardDepleted(true);
        ironman.update(0.016f);
        assertEquals(1, lb.distanceCalls);
        assertEquals(216, lb.lastDistanceKm);
        assertEquals(0, lb.victoryTimeCalls);

        // 2. Ironman Victory submits 9000 km and victoryTimeMs > 0
        GameWorld ironmanWin = new GameWorld(
                960, 720,
                JourneyConfig.createDefault(),
                new Random(13L),
                audio,
                new GamePrefs(new InMemoryPreferences()),
                () -> {},
                stats -> {},
                0,
                lb
        );
        ironmanWin.start();
        ironmanWin.update(0.05f);
        ironmanWin.addFloorsForTest(500);
        assertTrue(ironmanWin.isVictory());
        assertEquals(2, lb.distanceCalls);
        assertEquals(JourneyConfig.TOTAL_KM, lb.lastDistanceKm);
        assertEquals(1, lb.victoryTimeCalls);
        assertTrue(lb.lastVictoryTimeMs > 0L);

        // 3. Practice Game Over submits neither
        GameWorld practiceFail = new GameWorld(
                960, 720,
                JourneyConfig.createDefault(),
                new Random(17L),
                audio,
                new GamePrefs(new InMemoryPreferences()),
                () -> {},
                stats -> {},
                5,
                lb
        );
        practiceFail.start();
        practiceFail.getLorenzo().setSunken(true);
        practiceFail.update(0.016f);
        assertEquals(2, lb.distanceCalls);
        assertEquals(1, lb.victoryTimeCalls);

        // 4. Practice Victory submits neither
        GameWorld practiceWin = new GameWorld(
                960, 720,
                JourneyConfig.createDefault(),
                new Random(19L),
                audio,
                new GamePrefs(new InMemoryPreferences()),
                () -> {},
                stats -> {},
                9,
                lb
        );
        practiceWin.start();
        practiceWin.addFloorsForTest(50);
        assertTrue(practiceWin.isVictory());
        assertEquals(2, lb.distanceCalls);
        assertEquals(1, lb.victoryTimeCalls);
    }

    @Test
    void bestVictoryTimePersistsFastestRunAndIgnoresSlowerOrInvalidValues() {
        GamePrefs victoryPrefs = new GamePrefs(new InMemoryPreferences());
        assertEquals(0L, victoryPrefs.getBestVictoryTimeMs());
        assertFalse(victoryPrefs.recordVictoryTimeMs(0L));
        assertFalse(victoryPrefs.recordVictoryTimeMs(-500L));
        assertTrue(victoryPrefs.recordVictoryTimeMs(125000L));
        assertEquals(125000L, victoryPrefs.getBestVictoryTimeMs());
        assertFalse(victoryPrefs.recordVictoryTimeMs(130000L));
        assertEquals(125000L, victoryPrefs.getBestVictoryTimeMs());
        assertTrue(victoryPrefs.recordVictoryTimeMs(98000L));
        assertEquals(98000L, victoryPrefs.getBestVictoryTimeMs());

        RecordingLeaderboardService lb = new RecordingLeaderboardService();
        GamePrefs runPrefs = new GamePrefs(new InMemoryPreferences());
        GameWorld ironmanWin = new GameWorld(
                960, 720,
                JourneyConfig.createDefault(),
                new Random(23L),
                audio,
                runPrefs,
                () -> {},
                stats -> {},
                0,
                lb
        );
        ironmanWin.start();
        ironmanWin.update(0.25f);
        ironmanWin.addFloorsForTest(500);
        assertTrue(ironmanWin.isVictory());
        assertTrue(runPrefs.getBestVictoryTimeMs() > 0L);
        assertEquals(lb.lastVictoryTimeMs, runPrefs.getBestVictoryTimeMs());
    }

    @Test
    void openLeaderboardsStopsMusicAndInvokesCallback() {
        final boolean[] opened = { false };
        RecordingLeaderboardService lb = new RecordingLeaderboardService();
        GameWorld lbWorld = new GameWorld(
                960, 720,
                JourneyConfig.createDefault(),
                new Random(29L),
                audio,
                new GamePrefs(new InMemoryPreferences()),
                () -> {},
                stats -> {},
                0,
                lb,
                () -> opened[0] = true
        );
        assertTrue(lbWorld.isLeaderboardSupported());
        lbWorld.openLeaderboards();
        assertTrue(opened[0]);
        assertTrue(audio.allMusicStopped);
    }

    private static class RecordingLeaderboardService implements LeaderboardService {
        int distanceCalls = 0;
        int lastDistanceKm = 0;
        int victoryTimeCalls = 0;
        long lastVictoryTimeMs = 0L;

        @Override public boolean isSupported() { return true; }
        @Override public boolean isConfigured() { return true; }
        @Override public void signIn() {}
        @Override public void signIn(Runnable onComplete) {
            if (onComplete != null) onComplete.run();
        }
        @Override public void submitDistanceKm(int distanceKm) {
            distanceCalls++;
            lastDistanceKm = distanceKm;
        }
        @Override public void submitVictoryTimeMs(long durationMs) {
            victoryTimeCalls++;
            lastVictoryTimeMs = durationMs;
        }
        @Override public void loadScores(Board board, TimeSpan span, boolean forceReload, LoadCallback callback) {
            if (callback != null) callback.onResult(LoadResult.notConfigured());
        }
        @Override public void showLeaderboards() {}
    }

    private static class RecordingAudio implements GameAudio {
        int deathSounds = 0;
        int flySounds = 0;
        int bounceSounds = 0;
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
        int preloadCalls = 0;
        int unloadCalls = 0;
        int updateCalls = 0;
        float updatedDeltaSum = 0f;

        @Override public void startCountryMusic(String musicPath) { startedCountryMusic = musicPath; }
        @Override public void crossfadeCountryMusic(String musicPath, float fadeSeconds) {
            lastCrossfadeMusic = musicPath;
            lastCrossfadeSeconds = fadeSeconds;
            crossfadeCalls++;
        }
        @Override public void preloadMusic(String musicPath) { preloadCalls++; }
        @Override public void unloadMusic(String musicPath) { unloadCalls++; }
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
        @Override public void playFlySound() { flySounds++; }
        @Override public void playDeathSound() { deathSounds++; }
        @Override public void playBonusSound() {}
        @Override public void playMalusSound() {}
        @Override public void playJumpSound() {}
        @Override public void playLandSound() {}
        @Override public void playBounceSound() { bounceSounds++; }
        @Override public void playCrumbleSound() {}
        @Override public void playFakePoofSound() {}
        @Override public void playBonkSound() {}
        @Override public void playSpecialSound() {}
        @Override public void playBorderSound() {}
        @Override public void playLowLardSound() {}
        @Override public void playOinkSound() {}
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
