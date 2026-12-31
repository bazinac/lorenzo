package com.vocom.GameWorld;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import com.vocom.GameObjects.Cplatform;
import com.vocom.GameObjects.Cplatform.PlatformType;
import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Lorenzo;
import com.vocom.GameObjects.ScrollHandler;
import com.vocom.Helpers.GameAudio;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.LeaderboardService;
import com.vocom.Helpers.SoundController;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.FoodRegistry;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Journey.RunStats;
import com.vocom.Journey.SpecialEffectType;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.Screens.LeaderboardScreen;
import com.vocom.Screens.MenuScreen;
import com.vocom.Screens.VictoryScreen;

public class GameWorld {

    public interface VictoryListener {
        void onVictory(RunStats stats);
    }

    public enum GameState {
        READY, RUNNING, PAUSED, RESUMING, GAMEOVER, HIGHSCORE, VICTORY
    }

    public enum DeathReason {
        NONE, FELL, OUT_OF_LARD
    }

    private final Lorenzo lorenzo;
    private final ScrollHandler scroller;
    private final JourneyConfig journey;
    private GameState currentState;
    private DeathReason deathReason = DeathReason.NONE;
    private final GameAudio sound;
    private final GamePrefs prefs;
    private final LeaderboardService leaderboard;
    private final Runnable onReturnToMenu;
    private final Runnable onOpenLeaderboards;
    private final VictoryListener onVictory;
    private final int startCountryIndex;

    public int gameWidth;
    public int gameHeight;

    private boolean specialTriggered = false;
    private SpecialEffectType activeSpecialType = SpecialEffectType.NONE;
    private String activeSpecialTintHex;
    private String activeSpecialSourceName = "";
    private float specialDuration = 10f;
    private float specialTimer = 0f;
    private boolean spicyRescueAvailable = false;
    private int specialComboCount = 0;

    public static final float COUNTRY_TRANSITION_DURATION = 2.6f;
    public static final float COUNTRY_MUSIC_FADE_SECONDS = 2.6f;
    public static final float BANNER_DURATION = 3.2f;
    public static final float BORDER_FADE_DURATION = 0.72f;
    public static final float EATEN_TOAST_DURATION = 1.35f;
    public static final float RESUME_COUNTDOWN_DURATION = 1.5f;
    public static final float GAMEOVER_BUTTON_LOCK = 0.45f;
    public static final int CLEAN_STREAK_STEP = 4;
    public static final int CLEAN_STREAK_REWARD = 4;
    public static final int LOW_LARD_THRESHOLD = 20;

    private int floorsCleared = 0;
    private int currentCountryIndex = 0;
    private int previousCountryIndex = 0;
    private int pendingPreloadCountryIndex = -1;
    private float countryTransitionProgress = 1f;
    private float bannerTimer = BANNER_DURATION;
    private float borderFadeTimer = 0f;
    private float readyTime = 0f;
    private float resumeCountdownTimer = 0f;
    private float gameOverElapsed = 0f;
    private float lowLardBeepTimer = 0f;

    private String lastEatenText = "";
    private EffectType lastEatenEffectType = EffectType.NOTHING;
    private float lastEatenTimer = 0f;
    private float lastEatenX = 0f;
    private float lastEatenY = 0f;

    private int foodsEaten = 0;
    private int malusesEaten = 0;
    private int specialsTriggered = 0;
    private int cleanLandingStreak = 0;
    private float runElapsedSeconds = 0f;

    private boolean landingDustPending = false;
    private float landingDustX = 0f;
    private float landingDustY = 0f;

    private final List<Food> pickedBuffer = new ArrayList<Food>(4);
    private final Set<PlatformType> hintedPlatformTypes = EnumSet.noneOf(PlatformType.class);

    public GameWorld(int gameWidth, int gameHeight, final LorenzoGame game) {
        this(gameWidth, gameHeight, game, 0);
    }

    public GameWorld(int gameWidth, int gameHeight, final LorenzoGame game, int startCountryIndex) {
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
                },
                startCountryIndex,
                game.getLeaderboardService(),
                new Runnable() {
                    @Override
                    public void run() {
                        game.setScreen(new LeaderboardScreen(game, true));
                    }
                }
        );
    }

    public GameWorld(int gameWidth, int gameHeight, GameAudio sound, GamePrefs prefs, Runnable onReturnToMenu) {
        this(gameWidth, gameHeight, JourneyConfig.createDefault(), new Random(42L), sound, prefs, onReturnToMenu, null, 0, LeaderboardService.NOOP, null);
    }

    public GameWorld(int gameWidth, int gameHeight, JourneyConfig journey, Random rng,
                     GameAudio sound, GamePrefs prefs, Runnable onReturnToMenu, VictoryListener onVictory) {
        this(gameWidth, gameHeight, journey, rng, sound, prefs, onReturnToMenu, onVictory, 0, LeaderboardService.NOOP, null);
    }

    public GameWorld(int gameWidth, int gameHeight, JourneyConfig journey, Random rng,
                     GameAudio sound, GamePrefs prefs, Runnable onReturnToMenu, VictoryListener onVictory,
                     int startCountryIndex) {
        this(gameWidth, gameHeight, journey, rng, sound, prefs, onReturnToMenu, onVictory, startCountryIndex, LeaderboardService.NOOP, null);
    }

    public GameWorld(int gameWidth, int gameHeight, JourneyConfig journey, Random rng,
                     GameAudio sound, GamePrefs prefs, Runnable onReturnToMenu, VictoryListener onVictory,
                     int startCountryIndex, LeaderboardService leaderboard) {
        this(gameWidth, gameHeight, journey, rng, sound, prefs, onReturnToMenu, onVictory, startCountryIndex, leaderboard, null);
    }

    public GameWorld(int gameWidth, int gameHeight, JourneyConfig journey, Random rng,
                     GameAudio sound, GamePrefs prefs, Runnable onReturnToMenu, VictoryListener onVictory,
                     int startCountryIndex, LeaderboardService leaderboard, Runnable onOpenLeaderboards) {
        this.gameHeight = gameHeight;
        this.gameWidth = gameWidth;
        this.journey = journey;
        this.sound = sound;
        this.prefs = prefs;
        this.leaderboard = leaderboard != null ? leaderboard : LeaderboardService.NOOP;
        this.onReturnToMenu = onReturnToMenu;
        this.onOpenLeaderboards = onOpenLeaderboards;
        this.onVictory = onVictory;
        this.startCountryIndex = Math.max(0, Math.min(journey.getCountryCount() - 1, startCountryIndex));
        this.currentCountryIndex = this.startCountryIndex;
        this.previousCountryIndex = this.startCountryIndex;
        this.floorsCleared = this.startCountryIndex * JourneyConfig.FLOORS_PER_COUNTRY;

        CountryConfig first = journey.getCountry(this.startCountryIndex);
        sound.startCountryMusic(first.musicPath);
        preloadCountryAudio(this.startCountryIndex);

        scroller = new ScrollHandler(this, journey, rng, this.startCountryIndex);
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
            case RESUMING:
                updateResuming(delta);
                break;
            case RUNNING:
                updateRunning(delta);
                break;
            case GAMEOVER:
            case HIGHSCORE:
                gameOverElapsed += Math.max(0f, delta);
                break;
            default:
                break;
        }
    }

    private void updateReady(float delta) {
        readyTime += Math.max(0f, delta);
        lorenzo.updateReady(readyTime);
        sound.update(0f);
    }

    private void updatePaused(float delta) {
        lorenzo.updatePaused(delta);
    }

    private void updateResuming(float delta) {
        resumeCountdownTimer -= Math.max(0f, delta);
        if (resumeCountdownTimer <= 0f) {
            resumeCountdownTimer = 0f;
            resume();
        }
    }

    public void onPlayerTap() {
        if (currentState == GameState.READY) {
            start();
            lorenzo.onClick();
        } else if (currentState == GameState.RUNNING) {
            if (!lorenzo.isLanded()
                    && lorenzo.getCoyoteTimer() <= 0f
                    && lorenzo.getVelocityY() > 0f
                    && scroller.isAboutToLand(lorenzo, 22f)) {
                lorenzo.bufferJump();
            } else {
                lorenzo.onClick();
            }
        }
    }

    public void updateRunning(float delta) {
        if (delta > 0.12f) {
            delta = 0.12f;
        }
        if (delta <= 0f) {
            return;
        }

        // Update audio crossfade & async loader once per frame (not per 20ms physics sub-step)
        sound.update(delta);

        // Sub-step simulation at <= 20ms to guarantee zero tunneling on frame drops
        float remaining = delta;
        while (remaining > 0.0001f && currentState == GameState.RUNNING && lorenzo.isAlive()) {
            float step = Math.min(remaining, 0.020f);
            stepRunning(step);
            remaining -= step;
        }
    }

    private void stepRunning(float delta) {
        runElapsedSeconds += delta;

        if (countryTransitionProgress < 1f) {
            countryTransitionProgress = Math.min(1f, countryTransitionProgress + delta / COUNTRY_TRANSITION_DURATION);
        }
        if (countryTransitionProgress >= 1f && pendingPreloadCountryIndex >= 0) {
            preloadCountryAudio(pendingPreloadCountryIndex);
            if (pendingPreloadCountryIndex >= 2) {
                unloadCountryAudio(pendingPreloadCountryIndex - 2);
            }
            pendingPreloadCountryIndex = -1;
        }
        if (bannerTimer > 0f) {
            bannerTimer = Math.max(0f, bannerTimer - delta);
        }
        if (borderFadeTimer > 0f) {
            borderFadeTimer = Math.max(0f, borderFadeTimer - delta);
        }
        if (lastEatenTimer > 0f) {
            lastEatenTimer = Math.max(0f, lastEatenTimer - delta);
            if (lastEatenTimer == 0f) {
                lastEatenText = "";
                lastEatenEffectType = EffectType.NOTHING;
            }
        }

        lorenzo.update(delta);
        scroller.update(delta);

        if (specialTriggered) {
            specialTimer -= delta;
            if (activeSpecialType == SpecialEffectType.AEGEAN_MAGNET) {
                scroller.applyFoodMagnet(lorenzo, delta, 240f, 320f, true);
            } else if (activeSpecialType == SpecialEffectType.ZEN_BLOSSOM) {
                scroller.applyFoodMagnet(lorenzo, delta, 220f, 280f, false);
            } else if (activeSpecialType == SpecialEffectType.SPICY_JETPACK && spicyRescueAvailable
                    && lorenzo.getY() > gameHeight - lorenzo.getHeight() - 18f) {
                spicyRescueAvailable = false;
                lorenzo.clampBottom(gameHeight - lorenzo.getHeight() - 18f);
                lorenzo.boostUp(-320f);
                lorenzo.grantUndersideImmunity(0.40f);
                sound.playBounceSound();
                setToast(L10n.t("toast.spicy_rescue"), EffectType.SPECIAL);
            } else if (activeSpecialType == SpecialEffectType.DRAGON_ROCKET
                    && lorenzo.getY() > gameHeight - lorenzo.getHeight() - 12f) {
                lorenzo.clampBottom(gameHeight - lorenzo.getHeight() - 12f);
                lorenzo.boostUp(-210f);
                sound.playFlySound();
            }
            if (specialTimer <= 0f) {
                clearAllSpecialEffects();
            }
        }

        checkPlatformCollisions();
        checkFirstEncounterHints();

        // Collect all overlapping foods in one frame BEFORE death check so last-moment pickups can save Lorenzo
        scroller.collectPickedFoods(lorenzo, pickedBuffer);
        for (int i = 0; i < pickedBuffer.size(); i++) {
            processPickedFood(pickedBuffer.get(i));
        }

        Cplatform cleared = scroller.pollClearedPlatform(lorenzo);
        if (cleared != null) {
            onFloorCleared(cleared);
        }

        if (!lorenzo.isAlive() || currentState != GameState.RUNNING) {
            return;
        }

        // Low-lard heartbeat cue
        if (lorenzo.getLardLevel() > 0 && lorenzo.getLardLevel() <= LOW_LARD_THRESHOLD && !lorenzo.isFreeJumpMode()) {
            lowLardBeepTimer -= delta;
            if (lowLardBeepTimer <= 0f) {
                lowLardBeepTimer = 1.6f;
                sound.playLowLardSound();
            }
        } else {
            lowLardBeepTimer = 0.25f;
        }

        if (lorenzo.getY() > this.gameHeight) {
            lorenzo.setSunken(true);
        }

        // Death check after physics, collisions, and pickups
        if (lorenzo.isLardDepleted() || lorenzo.isSunken()) {
            triggerGameOver();
        }
    }

    private void checkPlatformCollisions() {
        Cplatform[] platforms = scroller.getPlatforms();
        char state = '0';
        Cplatform hitPlatform = null;
        for (int i = 0; i < platforms.length; i++) {
            Cplatform p = platforms[i];
            boolean wasCrumbling = p.isCrumbling();
            boolean wasDissolved = p.isDissolved();

            char res = p.isCrashedBy(lorenzo);

            if (!wasCrumbling && p.isCrumbling()) {
                sound.playCrumbleSound();
            }
            if (!wasDissolved && p.isDissolved()) {
                sound.playFakePoofSound();
            }

            if (res != '0') {
                state = res;
                hitPlatform = p;
                break;
            }
        }

        switch (state) {
            case 'L':
                if (lorenzo.land()) {
                    landingDustPending = true;
                    landingDustX = lorenzo.getX() + lorenzo.getWidth() * 0.5f;
                    landingDustY = lorenzo.getLandingPad().y + lorenzo.getLandingPad().height;
                }
                if (hitPlatform != null && hitPlatform.getFloorNumber() > 0 && !hitPlatform.isLandedOn()) {
                    hitPlatform.setLandedOn(true);
                    onRealCloudLanding();
                }
                break;
            case 'J':
                float effGrav = lorenzo.getBaseGravity() * lorenzo.getGravityMultiplier();
                lorenzo.boostUp(Cplatform.bounceVelocityForGravity(effGrav));
                sound.playBounceSound();
                if (hitPlatform != null && hitPlatform.getFloorNumber() > 0 && !hitPlatform.isLandedOn()) {
                    hitPlatform.setLandedOn(true);
                    onRealCloudLanding();
                }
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
    }

    private void onRealCloudLanding() {
        cleanLandingStreak++;
        if (!lorenzo.isFreeJumpMode() && cleanLandingStreak > 0 && cleanLandingStreak % CLEAN_STREAK_STEP == 0) {
            lorenzo.changeFat(CLEAN_STREAK_REWARD, false);
            sound.playBonusSound();
            if (lastEatenTimer <= 0.1f) {
                setToast(L10n.tf("toast.landing_streak_fmt", CLEAN_STREAK_REWARD), EffectType.BONUS);
            }
        }
    }

    private void checkFirstEncounterHints() {
        if (lastEatenTimer > 0f || bannerTimer > 0f) {
            return;
        }
        Cplatform[] platforms = scroller.getPlatforms();
        float lx = lorenzo.getX();
        for (int i = 0; i < platforms.length; i++) {
            Cplatform p = platforms[i];
            PlatformType type = p.getType();
            if (type == PlatformType.NORMAL || hintedPlatformTypes.contains(type)) {
                continue;
            }
            float dist = p.getX() - lx;
            if (dist > 80f && dist < 520f) {
                hintedPlatformTypes.add(type);
                switch (type) {
                    case BOUNCE:
                        setToast(L10n.t("toast.hint_bounce"), EffectType.BONUS);
                        break;
                    case CRUMBLE:
                        setToast(L10n.t("toast.hint_crumble"), EffectType.NEUTRAL);
                        break;
                    case MOVING:
                        setToast(L10n.t("toast.hint_moving"), EffectType.NEUTRAL);
                        break;
                    case FAKE:
                        setToast(L10n.t("toast.hint_fake"), EffectType.MALUS);
                        break;
                    default:
                        break;
                }
                return;
            }
        }
    }

    private void processPickedFood(Food pickedFood) {
        foodsEaten++;
        prefs.markFoodDiscovered(pickedFood.getKind());
        EffectType eff = pickedFood.getEffectType();
        int effectiveLard = pickedFood.getLardEffect();
        String toastSuffix = "";
        EffectType toastEffect = eff;

        if (eff == EffectType.BONUS || eff == EffectType.NEUTRAL) {
            if (activeSpecialType == SpecialEffectType.SUPRA_FEAST) {
                effectiveLard *= 2;
                toastSuffix = " (2X)";
            } else if (activeSpecialType == SpecialEffectType.DRAGON_ROCKET) {
                effectiveLard += 2;
                toastSuffix = " (+2)";
            } else if (activeSpecialType == SpecialEffectType.NEON_COMBO) {
                specialComboCount++;
                int bonus = Math.min(8, specialComboCount * 2);
                effectiveLard += bonus;
                toastSuffix = " (X" + specialComboCount + ")";
            }
            sound.playBonusSound();
        } else if (eff == EffectType.MALUS) {
            if (activeSpecialType == SpecialEffectType.IRON_STOMACH) {
                effectiveLard = 3;
                toastSuffix = L10n.t("toast.smash");
                toastEffect = EffectType.BONUS;
                sound.playBonusSound();
            } else if (activeSpecialType == SpecialEffectType.SUPRA_FEAST
                    || activeSpecialType == SpecialEffectType.ZEN_BLOSSOM) {
                effectiveLard = 0;
                toastSuffix = L10n.t("toast.safe");
                toastEffect = EffectType.NEUTRAL;
                sound.playBonusSound();
            } else {
                malusesEaten++;
                cleanLandingStreak = 0;
                if (activeSpecialType == SpecialEffectType.NEON_COMBO) {
                    specialComboCount = 0;
                }
                sound.playMalusSound();
            }
        } else if (eff == EffectType.SPECIAL) {
            specialsTriggered++;
            activeSpecialSourceName = L10n.foodName(pickedFood.getKind());
            toastSuffix = "!";
            handleSpecialEffect(pickedFood.getSpecialEffectType(), pickedFood.getSpecialTintHex());
            sound.playSpecialSound();
        }

        lorenzo.changeFat(effectiveLard, false);
        recordEatenFood(L10n.foodName(pickedFood.getKind()), effectiveLard, toastEffect, toastSuffix);
    }

    private void onFloorCleared() {
        onFloorCleared(null);
    }

    private void onFloorCleared(Cplatform cleared) {
        floorsCleared++;
        if (!isPracticeRun()) {
            prefs.setFurthestFloor(floorsCleared);
        }

        if (cleared != null && cleared.getType() != PlatformType.FAKE && !cleared.isLandedOn()) {
            cleanLandingStreak = 0;
        }

        if (floorsCleared >= JourneyConfig.TOTAL_FLOORS) {
            triggerVictory();
            return;
        }

        int newCountryIdx = Math.min(journey.getCountryCount() - 1, floorsCleared / JourneyConfig.FLOORS_PER_COUNTRY);
        if (newCountryIdx != currentCountryIndex) {
            if (specialTriggered) {
                clearAllSpecialEffects(false);
            }
            previousCountryIndex = currentCountryIndex;
            currentCountryIndex = newCountryIdx;
            countryTransitionProgress = 0f;
            bannerTimer = BANNER_DURATION;
            borderFadeTimer = BORDER_FADE_DURATION;
            if (!isPracticeRun()) {
                prefs.setFurthestCountry(currentCountryIndex);
            }

            CountryConfig cfg = getCurrentCountry();
            lorenzo.setBaseGravity(cfg.gravity);
            scroller.scrollSpeed = cfg.scrollSpeed;
            scroller.resetScrollSpeedForAll();
            sound.crossfadeCountryMusic(cfg.musicPath, COUNTRY_MUSIC_FADE_SECONDS);
            sound.playBorderSound();
            pendingPreloadCountryIndex = currentCountryIndex;
        }
    }

    private void triggerGameOver() {
        deathReason = lorenzo.isSunken() ? DeathReason.FELL : DeathReason.OUT_OF_LARD;
        gameOverElapsed = 0f;
        lorenzo.die();
        clearAllSpecialEffects();
        borderFadeTimer = 0f;
        scroller.stop();
        sound.playDeathSound();

        int km = getDistanceKm();
        if (isPracticeRun()) {
            prefs.setPracticeBestKm(startCountryIndex, km);
            prefs.flushIfDirty();
            currentState = GameState.GAMEOVER;
            return;
        }
        prefs.setLastScore(km);
        if (km > prefs.getHighScore()) {
            prefs.setHighScore(km);
            currentState = GameState.HIGHSCORE;
        } else {
            currentState = GameState.GAMEOVER;
        }
        prefs.flushIfDirty();
        if (km > 0) {
            leaderboard.submitDistanceKm(km);
        }
    }

    private void triggerVictory() {
        currentState = GameState.VICTORY;
        clearAllSpecialEffects();
        borderFadeTimer = 0f;
        scroller.stop();
        lorenzo.die();
        sound.stopAllMusic();
        sound.playBonusSound();

        int km = JourneyConfig.TOTAL_KM;
        boolean isNewHigh = false;
        if (isPracticeRun()) {
            prefs.setPracticeBestKm(startCountryIndex, km);
            prefs.flushIfDirty();
        } else {
            isNewHigh = km > prefs.getHighScore();
            prefs.setLastScore(km);
            if (isNewHigh) {
                prefs.setHighScore(km);
            }
            prefs.setFurthestCountry(journey.getCountryCount() - 1);
            prefs.setFurthestFloor(JourneyConfig.TOTAL_FLOORS);
            prefs.incrementVictories();
            long durationMs = Math.max(1L, Math.round(runElapsedSeconds * 1000.0));
            prefs.recordVictoryTimeMs(durationMs);
            leaderboard.submitDistanceKm(km);
            leaderboard.submitVictoryTimeMs(durationMs);
        }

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
        specialDuration = effectType.durationSeconds > 0f ? effectType.durationSeconds : 10f;
        specialTimer = specialDuration;
        spicyRescueAvailable = (effectType == SpecialEffectType.SPICY_JETPACK);
        specialComboCount = 0;
        scroller.setPlatformWidthMultiplier(1f, lorenzo);
        lorenzo.resetGains();
        lorenzo.resetAirFlapStreak();
        lorenzo.setFreeJumpMode(effectType == SpecialEffectType.BREW
                || effectType == SpecialEffectType.RUSH
                || effectType == SpecialEffectType.SPICY_JETPACK
                || effectType == SpecialEffectType.DRAGON_ROCKET);

        switch (effectType) {
            case RUSH:
                sound.stopBeerMusic();
                sound.playAmanitaMusic();
                lorenzo.setGravityMultiplier(0.85f);
                break;
            case BREW:
                sound.stopAmanitaMusic();
                sound.playBeerMusic();
                lorenzo.setFlyGain(-300);
                lorenzo.setJumpGain(-320);
                break;
            case AEGEAN_MAGNET:
                sound.playSpecialMusic(effectType.musicPath);
                lorenzo.setGravityMultiplier(0.88f);
                break;
            case CAFFEINE_FOCUS:
                sound.playSpecialMusic(effectType.musicPath);
                lorenzo.setGravityMultiplier(0.95f);
                lorenzo.setJumpGain(-235);
                lorenzo.setFlyGain(-255);
                break;
            case SUPRA_FEAST:
                sound.playSpecialMusic(effectType.musicPath);
                break;
            case IRON_STOMACH:
                sound.playSpecialMusic(effectType.musicPath);
                lorenzo.setGravityMultiplier(0.72f);
                break;
            case SPICY_JETPACK:
                sound.playSpecialMusic(effectType.musicPath);
                lorenzo.setGravityMultiplier(0.90f);
                lorenzo.setFlyGain(-285);
                lorenzo.setJumpGain(-260);
                break;
            case CLOUD_CUSHION:
                sound.playSpecialMusic(effectType.musicPath);
                lorenzo.setGravityMultiplier(0.64f);
                scroller.setPlatformWidthMultiplier(1.35f, lorenzo);
                break;
            case DRAGON_ROCKET:
                sound.playSpecialMusic(effectType.musicPath);
                lorenzo.setGravityMultiplier(0.80f);
                break;
            case NEON_COMBO:
                sound.playSpecialMusic(effectType.musicPath);
                break;
            case ZEN_BLOSSOM:
                sound.playSpecialMusic(effectType.musicPath);
                lorenzo.setGravityMultiplier(0.85f);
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
                scroller.scrollSpeed = Math.max(-420, Math.round(baseSpeed * 1.15f));
                break;
            case BREW:
                scroller.scrollSpeed = Math.round(baseSpeed * 0.82f);
                break;
            case AEGEAN_MAGNET:
            case SUPRA_FEAST:
                scroller.scrollSpeed = Math.round(baseSpeed * 0.95f);
                break;
            case CAFFEINE_FOCUS:
                scroller.scrollSpeed = Math.round(baseSpeed * 0.75f);
                break;
            case IRON_STOMACH:
            case CLOUD_CUSHION:
                scroller.scrollSpeed = Math.round(baseSpeed * 0.92f);
                break;
            case SPICY_JETPACK:
                scroller.scrollSpeed = Math.max(-430, Math.round(baseSpeed * 1.18f));
                break;
            case DRAGON_ROCKET:
                scroller.scrollSpeed = Math.max(-460, Math.round(baseSpeed * 1.28f));
                break;
            case NEON_COMBO:
                scroller.scrollSpeed = Math.round(baseSpeed * 0.90f);
                break;
            case ZEN_BLOSSOM:
                scroller.scrollSpeed = Math.round(baseSpeed * 0.82f);
                break;
            default:
                scroller.scrollSpeed = baseSpeed;
                break;
        }
        scroller.resetScrollSpeedForAll();
    }

    public boolean isLeaderboardSupported() {
        return leaderboard.isSupported();
    }

    public void returnToMenu() {
        cleanupBeforeLeavingScreen();
        if (onReturnToMenu != null) {
            onReturnToMenu.run();
        }
    }

    public void openLeaderboards() {
        cleanupBeforeLeavingScreen();
        if (onOpenLeaderboards != null) {
            onOpenLeaderboards.run();
        }
    }

    private void cleanupBeforeLeavingScreen() {
        specialTimer = 0f;
        specialTriggered = false;
        spicyRescueAvailable = false;
        specialComboCount = 0;
        activeSpecialType = SpecialEffectType.NONE;
        activeSpecialTintHex = null;
        activeSpecialSourceName = "";
        scroller.setPlatformWidthMultiplier(1f);
        prefs.flushIfDirty();
        sound.stopAllMusic();
    }

    private void clearAllSpecialEffects() {
        clearAllSpecialEffects(true);
    }

    private void clearAllSpecialEffects(boolean resumeCountryMusic) {
        specialTimer = 0f;
        specialTriggered = false;
        spicyRescueAvailable = false;
        specialComboCount = 0;
        activeSpecialType = SpecialEffectType.NONE;
        activeSpecialTintHex = null;
        activeSpecialSourceName = "";

        sound.stopSpecialMusic();
        sound.stopBeerMusic();
        sound.stopAmanitaMusic();
        if (resumeCountryMusic && currentState == GameState.RUNNING) {
            sound.startBalticLevity();
        }

        lorenzo.resetGains();
        lorenzo.resetAirFlapStreak();
        scroller.setPlatformWidthMultiplier(1f, lorenzo);
        scroller.scrollSpeed = getCurrentCountry().scrollSpeed;
        scroller.resetScrollSpeedForAll();
    }

    public void start() {
        currentState = GameState.RUNNING;
        bannerTimer = BANNER_DURATION;
    }

    public void paused() {
        currentState = GameState.PAUSED;
        resumeCountdownTimer = 0f;
        scroller.stop();
        lorenzo.pause();
        prefs.flushIfDirty();
        sound.pauseAllMusic();
    }

    public void startResumeCountdown() {
        if (currentState == GameState.PAUSED) {
            currentState = GameState.RESUMING;
            resumeCountdownTimer = RESUME_COUNTDOWN_DURATION;
        }
    }

    public void resume() {
        resumeCountdownTimer = 0f;
        scroller.go();
        lorenzo.resume();
        currentState = GameState.RUNNING;
        sound.resumeAllMusic();
    }

    public void onAppPause() {
        prefs.flushIfDirty();
        if (currentState == GameState.RUNNING || currentState == GameState.RESUMING) {
            paused();
        } else {
            sound.pauseAllMusic();
        }
    }

    public void onAppResume() {
        if (currentState != GameState.PAUSED && currentState != GameState.RESUMING) {
            sound.resumeAllMusic();
        }
    }

    public void ready() {
        currentState = GameState.READY;
    }

    public void restart() {
        clearAllSpecialEffects(false);
        deathReason = DeathReason.NONE;
        gameOverElapsed = 0f;
        resumeCountdownTimer = 0f;
        lowLardBeepTimer = 0f;
        cleanLandingStreak = 0;
        readyTime = 0f;
        landingDustPending = false;
        hintedPlatformTypes.clear();

        floorsCleared = startCountryIndex * JourneyConfig.FLOORS_PER_COUNTRY;
        currentCountryIndex = startCountryIndex;
        previousCountryIndex = startCountryIndex;
        pendingPreloadCountryIndex = -1;
        countryTransitionProgress = 1f;
        bannerTimer = BANNER_DURATION;
        borderFadeTimer = 0f;
        lastEatenText = "";
        lastEatenEffectType = EffectType.NOTHING;
        lastEatenTimer = 0f;
        foodsEaten = 0;
        malusesEaten = 0;
        specialsTriggered = 0;
        runElapsedSeconds = 0f;

        CountryConfig first = journey.getCountry(startCountryIndex);
        lorenzo.setBaseGravity(first.gravity);
        lorenzo.onRestart();
        scroller.onRestart(startCountryIndex);

        currentState = GameState.READY;
        sound.startCountryMusic(first.musicPath);
        preloadCountryAudio(startCountryIndex);
    }

    private void preloadCountryAudio(int countryIndex) {
        CountryConfig curr = journey.getCountry(countryIndex);
        for (com.vocom.GameObjects.Food.Kind k : curr.specialPool) {
            SpecialEffectType spec = FoodRegistry.get(k).specialEffectType;
            if (spec != null && spec.musicPath != null) {
                sound.preloadMusic(spec.musicPath);
            }
        }
        if (countryIndex + 1 < journey.getCountryCount()) {
            CountryConfig next = journey.getCountry(countryIndex + 1);
            sound.preloadMusic(next.musicPath);
            for (com.vocom.GameObjects.Food.Kind k : next.specialPool) {
                SpecialEffectType spec = FoodRegistry.get(k).specialEffectType;
                if (spec != null && spec.musicPath != null) {
                    sound.preloadMusic(spec.musicPath);
                }
            }
        }
    }

    private void unloadCountryAudio(int countryIndex) {
        if (countryIndex < 0 || countryIndex >= journey.getCountryCount()) {
            return;
        }
        CountryConfig old = journey.getCountry(countryIndex);
        sound.unloadMusic(old.musicPath);
        for (com.vocom.GameObjects.Food.Kind k : old.specialPool) {
            SpecialEffectType spec = FoodRegistry.get(k).specialEffectType;
            if (spec != null && spec.musicPath != null) {
                sound.unloadMusic(spec.musicPath);
            }
        }
    }

    public void addFloorsForTest(int count) {
        for (int i = 0; i < count; i++) {
            onFloorCleared();
            if (currentState == GameState.VICTORY) {
                break;
            }
        }
    }

    public boolean consumeLandingDustEvent() {
        if (landingDustPending) {
            landingDustPending = false;
            return true;
        }
        return false;
    }

    public float getLandingDustX() {
        return landingDustX;
    }

    public float getLandingDustY() {
        return landingDustY;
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

    public int getStartCountryIndex() {
        return startCountryIndex;
    }

    public boolean isPracticeRun() {
        return startCountryIndex > 0;
    }

    public float getCountryTransitionProgress() {
        return countryTransitionProgress;
    }

    public float getBannerTimer() {
        return bannerTimer;
    }

    public float getBorderFadeTimer() {
        return borderFadeTimer;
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

    public int getCleanLandingStreak() {
        return cleanLandingStreak;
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

    public String getActiveSpecialSourceName() {
        return activeSpecialSourceName;
    }

    public float getSpecialTimer() {
        return specialTimer;
    }

    public float getSpecialDuration() {
        return specialDuration;
    }

    public int getSpecialComboCount() {
        return specialComboCount;
    }

    public boolean isSpicyRescueAvailable() {
        return spicyRescueAvailable;
    }

    public DeathReason getDeathReason() {
        return deathReason;
    }

    public boolean isGameOverButtonLocked() {
        return (currentState == GameState.GAMEOVER || currentState == GameState.HIGHSCORE)
                && gameOverElapsed < GAMEOVER_BUTTON_LOCK;
    }

    public int getResumeCountdownDigit() {
        if (currentState != GameState.RESUMING) {
            return 0;
        }
        return Math.max(1, (int) Math.ceil((resumeCountdownTimer / RESUME_COUNTDOWN_DURATION) * 3f));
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

    public boolean isResuming() {
        return currentState == GameState.RESUMING;
    }

    public int getLvl() {
        return currentCountryIndex;
    }

    private void recordEatenFood(String name, int lard, EffectType effectType, String suffix) {
        String deltaText = lard > 0 ? ("+" + lard) : String.valueOf(lard);
        lastEatenText = (name.isEmpty() ? "" : name + " ") + deltaText + suffix;
        lastEatenEffectType = effectType;
        lastEatenTimer = EATEN_TOAST_DURATION;
        lastEatenX = lorenzo.getX() + lorenzo.getWidth() * 0.5f;
        lastEatenY = lorenzo.getY() - 14f;
    }

    private void setToast(String text, EffectType effectType) {
        lastEatenText = text;
        lastEatenEffectType = effectType;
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
