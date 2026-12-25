package com.vocom.GameWorld;

import java.util.Random;

import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Lorenzo;
import com.vocom.GameObjects.ScrollHandler;
import com.vocom.Helpers.GameAudio;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.SoundController;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Journey.RunStats;
import com.vocom.Journey.SpecialEffectType;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.Screens.MenuScreen;
import com.vocom.Screens.VictoryScreen;

public class GameWorld {

    public interface VictoryListener {
        void onVictory(RunStats stats);
    }

    private final Lorenzo lorenzo;
    private final ScrollHandler scroller;
    private final JourneyConfig journey;
    private GameState currentState;
    private final GameAudio sound;
    private final GamePrefs prefs;
    private final Runnable onReturnToMenu;
    private final VictoryListener onVictory;

    public int gameWidth;
    public int gameHeight;

    private boolean specialTriggered = false;
    private SpecialEffectType activeSpecialType = SpecialEffectType.NONE;
    private String activeSpecialTintHex;
    private static final float SPECIAL_DURATION = 11f;
    private float specialTimer = 0f;

    public static final float COUNTRY_TRANSITION_DURATION = 2.5f;
    public static final float COUNTRY_MUSIC_FADE_SECONDS = 1.8f;
    public static final float BANNER_DURATION = 3.0f;
    public static final float EATEN_TOAST_DURATION = 1.35f;

    private int floorsCleared = 0;
    private int currentCountryIndex = 0;
    private int previousCountryIndex = 0;
    private float countryTransitionProgress = 1f;
    private float bannerTimer = BANNER_DURATION;

    private String lastEatenText = "";
    private EffectType lastEatenEffectType = EffectType.NOTHING;
    private float lastEatenTimer = 0f;
    private float lastEatenX = 0f;
    private float lastEatenY = 0f;

    private int foodsEaten = 0;
    private int malusesEaten = 0;
    private int specialsTriggered = 0;
    private float runElapsedSeconds = 0f;

    public enum GameState {
        READY, RUNNING, PAUSED, GAMEOVER, HIGHSCORE, VICTORY
    }

    public GameWorld(int gameWidth, int gameHeight, final LorenzoGame game) {
        this(
                gameWidth,
                gameHeight,
                JourneyConfig.createDefault(),
                new Random(),
                new SoundController(game.getAssets(), game.getPrefs().isSoundEnabled()),
                game.getPrefs(),
                new Runnable() {
                    @Override
                    public void run() {
                        game.setScreen(new MenuScreen(game));
                    }
                },
                new VictoryListener() {
                    @Override
                    public void onVictory(RunStats stats) {
                        game.setScreen(new VictoryScreen(game, stats));
                    }
                }
        );
    }

    public GameWorld(int gameWidth, int gameHeight, GameAudio sound, GamePrefs prefs, Runnable onReturnToMenu) {
        this(gameWidth, gameHeight, JourneyConfig.createDefault(), new Random(42L), sound, prefs, onReturnToMenu, null);
    }

    public GameWorld(int gameWidth, int gameHeight, JourneyConfig journey, Random rng,
                     GameAudio sound, GamePrefs prefs, Runnable onReturnToMenu, VictoryListener onVictory) {
        this.gameHeight = gameHeight;
        this.gameWidth = gameWidth;
        this.journey = journey;
        this.sound = sound;
        this.prefs = prefs;
        this.onReturnToMenu = onReturnToMenu;
        this.onVictory = onVictory;

        CountryConfig first = journey.getCountry(0);
        sound.startCountryMusic(first.musicPath);

        scroller = new ScrollHandler(this, journey, rng);
        lorenzo = new Lorenzo(10, (gameHeight / 2f) - 118f, 95, 125, sound);
        lorenzo.setBaseGravity(first.gravity);

        currentState = GameState.READY;
        bannerTimer = BANNER_DURATION;
    }

    public void update(float delta) {
        switch (currentState) {
            case READY:
                updateReady(delta);
                break;
            case PAUSED:
                updatePaused(delta);
                break;
            case RUNNING:
                updateRunning(delta);
                break;
            default:
                break;
        }
    }

    private void updateReady(float delta) {
        lorenzo.updateReady(delta);
    }

    private void updatePaused(float delta) {
        lorenzo.updatePaused(delta);
    }

    public void updateRunning(float delta) {
        if (delta > .15f) {
            delta = .15f;
        }

        sound.update(delta);
        runElapsedSeconds += delta;

        if (countryTransitionProgress < 1f) {
            countryTransitionProgress = Math.min(1f, countryTransitionProgress + delta / COUNTRY_TRANSITION_DURATION);
        }
        if (bannerTimer > 0f) {
            bannerTimer = Math.max(0f, bannerTimer - delta);
        }
        if (lastEatenTimer > 0f) {
            lastEatenTimer = Math.max(0f, lastEatenTimer - delta);
            if (lastEatenTimer == 0f) {
                lastEatenText = "";
                lastEatenEffectType = EffectType.NOTHING;
            }
        }

        if (lorenzo.getY() > this.gameHeight) {
            lorenzo.setSunken(true);
        }

        // death check
        if (lorenzo.isAlive()) {
            if (lorenzo.isLardDepleted() || lorenzo.isSunken()) {
                triggerGameOver();
            }
        }

        lorenzo.update(delta);
        scroller.update(delta);

        if (!lorenzo.isAlive() || currentState != GameState.RUNNING) {
            return;
        }

        if (specialTriggered) {
            specialTimer -= delta;
            if (specialTimer <= 0f) {
                clearAllSpecialEffects();
            }
        }

        char platformCrashState = scroller.crashedIntoPlatform(lorenzo);
        switch (platformCrashState) {
            case 'L':
                lorenzo.land();
                break;
            case 'B':
                lorenzo.bounceDown();
                break;
            case '0':
                lorenzo.unland();
                break;
            default:
                break;
        }

        Food pickedFood = scroller.hasPickedUp(lorenzo);
        if (pickedFood != null) {
            foodsEaten++;
            if (pickedFood.getEffectType() == EffectType.BONUS || pickedFood.getEffectType() == EffectType.NEUTRAL) {
                sound.playBonusSound();
            } else if (pickedFood.getEffectType() == EffectType.MALUS) {
                malusesEaten++;
                sound.playMalusSound();
            } else if (pickedFood.getEffectType() == EffectType.SPECIAL) {
                specialsTriggered++;
                handleSpecialEffect(pickedFood.getSpecialEffectType(), pickedFood.getSpecialTintHex());
            }
            lorenzo.changeFat(pickedFood.getLardEffect(), false);
            recordEatenFood(pickedFood);
        }

        if (scroller.checkForScoreIncreasement(lorenzo)) {
            onFloorCleared();
        }
    }

    private void onFloorCleared() {
        floorsCleared++;
        prefs.setFurthestFloor(floorsCleared);

        if (floorsCleared >= JourneyConfig.TOTAL_FLOORS) {
            triggerVictory();
            return;
        }

        int newCountryIdx = Math.min(journey.getCountryCount() - 1, floorsCleared / JourneyConfig.FLOORS_PER_COUNTRY);
        if (newCountryIdx != currentCountryIndex) {
            previousCountryIndex = currentCountryIndex;
            currentCountryIndex = newCountryIdx;
            countryTransitionProgress = 0f;
            bannerTimer = BANNER_DURATION;
            prefs.setFurthestCountry(currentCountryIndex);

            CountryConfig cfg = getCurrentCountry();
            lorenzo.setBaseGravity(cfg.gravity);
            sound.crossfadeCountryMusic(cfg.musicPath, COUNTRY_MUSIC_FADE_SECONDS);
            if (!specialTriggered) {
                scroller.scrollSpeed = cfg.scrollSpeed;
                scroller.resetScrollSpeedForAll();
            } else {
                applyActiveSpecialSpeed();
            }
        }
    }

    private void triggerGameOver() {
        lorenzo.die();
        clearAllSpecialEffects();
        scroller.stop();
        sound.playDeathSound();

        int km = getDistanceKm();
        prefs.setLastScore(km);
        if (km > prefs.getHighScore()) {
            prefs.setHighScore(km);
            currentState = GameState.HIGHSCORE;
        } else {
            currentState = GameState.GAMEOVER;
        }
    }

    private void triggerVictory() {
        currentState = GameState.VICTORY;
        clearAllSpecialEffects();
        scroller.stop();
        lorenzo.die();
        sound.stopAllMusic();
        sound.playBonusSound();

        int km = JourneyConfig.TOTAL_KM;
        boolean isNewHigh = km > prefs.getHighScore();
        prefs.setLastScore(km);
        if (isNewHigh) {
            prefs.setHighScore(km);
        }
        prefs.setFurthestCountry(journey.getCountryCount() - 1);
        prefs.setFurthestFloor(JourneyConfig.TOTAL_FLOORS);
        prefs.incrementVictories();

        if (onVictory != null) {
            onVictory.onVictory(buildRunStats(isNewHigh));
        }
    }

    public RunStats buildRunStats(boolean isNewHigh) {
        int km = Math.min(JourneyConfig.TOTAL_KM, getDistanceKm());
        return new RunStats(
                Math.min(JourneyConfig.TOTAL_FLOORS, floorsCleared),
                km,
                currentCountryIndex + 1,
                foodsEaten,
                malusesEaten,
                specialsTriggered,
                lorenzo.getLardLevel(),
                runElapsedSeconds,
                isNewHigh,
                prefs.getHighScore()
        );
    }

    public void handleSpecialEffect(SpecialEffectType effectType, String tintHex) {
        if (effectType == null || effectType == SpecialEffectType.NONE) {
            return;
        }
        specialTriggered = true;
        activeSpecialType = effectType;
        activeSpecialTintHex = tintHex;
        specialTimer = SPECIAL_DURATION;
        lorenzo.resetGains();
        lorenzo.setFreeJumpMode(true);

        switch (effectType) {
            case RUSH:
                sound.stopBeerMusic();
                sound.playAmanitaMusic();
                break;
            case BREW:
                sound.stopAmanitaMusic();
                sound.playBeerMusic();
                lorenzo.setFlyGain(-300);
                lorenzo.setJumpGain(-320);
                break;
            case WARMTH:
                sound.stopAmanitaMusic();
                sound.playBeerMusic();
                lorenzo.setGravityMultiplier(0.78f);
                break;
            default:
                break;
        }
        applyActiveSpecialSpeed();
    }

    private void applyActiveSpecialSpeed() {
        int baseSpeed = getCurrentCountry().scrollSpeed;
        switch (activeSpecialType) {
            case RUSH:
                scroller.scrollSpeed = Math.max(-400, Math.round(baseSpeed * 1.25f));
                break;
            case BREW:
                scroller.scrollSpeed = Math.round(baseSpeed * 0.82f);
                break;
            case WARMTH:
                scroller.scrollSpeed = Math.round(baseSpeed * 0.90f);
                break;
            default:
                scroller.scrollSpeed = baseSpeed;
                break;
        }
        scroller.resetScrollSpeedForAll();
    }

    public void returnToMenu() {
        specialTimer = 0f;
        specialTriggered = false;
        activeSpecialType = SpecialEffectType.NONE;
        activeSpecialTintHex = null;
        sound.stopAllMusic();
        if (onReturnToMenu != null) {
            onReturnToMenu.run();
        }
    }

    private void clearAllSpecialEffects() {
        specialTimer = 0f;
        specialTriggered = false;
        activeSpecialType = SpecialEffectType.NONE;
        activeSpecialTintHex = null;

        sound.stopBeerMusic();
        sound.stopAmanitaMusic();
        if (currentState == GameState.RUNNING) {
            sound.startBalticLevity();
        }

        lorenzo.resetGains();
        scroller.scrollSpeed = getCurrentCountry().scrollSpeed;
        scroller.resetScrollSpeedForAll();
    }

    public void start() {
        currentState = GameState.RUNNING;
        bannerTimer = BANNER_DURATION;
    }

    public void paused() {
        clearAllSpecialEffects();
        scroller.stop();
        lorenzo.pause();
        currentState = GameState.PAUSED;
    }

    public void resume() {
        scroller.go();
        lorenzo.resume();
        currentState = GameState.RUNNING;
    }

    public void ready() {
        currentState = GameState.READY;
    }

    public void restart() {
        clearAllSpecialEffects();
        floorsCleared = 0;
        currentCountryIndex = 0;
        previousCountryIndex = 0;
        countryTransitionProgress = 1f;
        bannerTimer = BANNER_DURATION;
        lastEatenText = "";
        lastEatenEffectType = EffectType.NOTHING;
        lastEatenTimer = 0f;
        foodsEaten = 0;
        malusesEaten = 0;
        specialsTriggered = 0;
        runElapsedSeconds = 0f;

        CountryConfig first = journey.getCountry(0);
        lorenzo.setBaseGravity(first.gravity);
        lorenzo.onRestart();
        scroller.onRestart();

        currentState = GameState.READY;
        sound.startCountryMusic(first.musicPath);
    }

    public void addFloorsForTest(int count) {
        for (int i = 0; i < count; i++) {
            onFloorCleared();
            if (currentState == GameState.VICTORY) {
                break;
            }
        }
    }

    public Lorenzo getLorenzo() {
        return lorenzo;
    }

    public ScrollHandler getScroller() {
        return scroller;
    }

    public JourneyConfig getJourney() {
        return journey;
    }

    public CountryConfig getCurrentCountry() {
        return journey.getCountry(currentCountryIndex);
    }

    public CountryConfig getPreviousCountry() {
        return journey.getCountry(previousCountryIndex);
    }

    public int getCurrentCountryIndex() {
        return currentCountryIndex;
    }

    public float getCountryTransitionProgress() {
        return countryTransitionProgress;
    }

    public float getBannerTimer() {
        return bannerTimer;
    }

    public int getFloorsCleared() {
        return floorsCleared;
    }

    public int getDistanceKm() {
        return floorsCleared * JourneyConfig.KM_PER_FLOOR;
    }

    public int getScore() {
        return getDistanceKm();
    }

    public boolean isSpecialActive() {
        return specialTriggered;
    }

    public SpecialEffectType getActiveSpecialType() {
        return activeSpecialType;
    }

    public String getActiveSpecialTintHex() {
        return activeSpecialTintHex;
    }

    public boolean isHighScore() {
        return currentState == GameState.HIGHSCORE;
    }

    public boolean isGameOver() {
        return currentState == GameState.GAMEOVER;
    }

    public boolean isVictory() {
        return currentState == GameState.VICTORY;
    }

    public boolean isReady() {
        return currentState == GameState.READY;
    }

    public boolean isRunning() {
        return currentState == GameState.RUNNING;
    }

    public boolean isPaused() {
        return currentState == GameState.PAUSED;
    }

    public int getLvl() {
        return currentCountryIndex;
    }

    private void recordEatenFood(Food food) {
        String name = food.getDisplayName();
        int lard = food.getLardEffect();
        String deltaText = lard > 0 ? ("+" + lard) : String.valueOf(lard);
        String suffix = food.getEffectType() == EffectType.SPECIAL ? "!" : "";
        lastEatenText = (name.isEmpty() ? "" : name + " ") + deltaText + suffix;
        lastEatenEffectType = food.getEffectType();
        lastEatenTimer = EATEN_TOAST_DURATION;
        lastEatenX = lorenzo.getX() + lorenzo.getWidth() * 0.5f;
        lastEatenY = lorenzo.getY() - 14f;
    }

    public String getLastEatenText() {
        return lastEatenText;
    }

    public EffectType getLastEatenEffectType() {
        return lastEatenEffectType;
    }

    public float getLastEatenTimer() {
        return lastEatenTimer;
    }

    public float getLastEatenX() {
        return lastEatenX;
    }

    public float getLastEatenY() {
        return lastEatenY;
    }

}
