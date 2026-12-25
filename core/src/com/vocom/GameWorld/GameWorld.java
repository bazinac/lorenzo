package com.vocom.GameWorld;

import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Food.Kind;
import com.vocom.GameObjects.Lorenzo;
import com.vocom.GameObjects.ScrollHandler;
import com.vocom.Helpers.GameAudio;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.SoundController;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.Screens.MenuScreen;

public class GameWorld {

    private final Lorenzo lorenzo;
    private final ScrollHandler scroller;
    private GameState currentState;
    private final GameAudio sound;
    private final GamePrefs prefs;
    private final Runnable onReturnToMenu;

    public int gameWidth;
    public int gameHeight;

    private boolean specialTriggered = false;
    private String specialBgColor;
    private static final float SPECIAL_DURATION = 11f;
    private float specialTimer = 0f;

    public enum GameState {
        READY, RUNNING, PAUSED, GAMEOVER, HIGHSCORE
    }

    private int score = 0;
    private int phantomScore = 0;
    private int lvl = 0;
    public static final int BASE_SCROLL_SPEED = -225;
    public static final int MAX_LEVEL = 15;
    public static final int LEVEL_SPEED_INCREMENT = 10;

    public GameWorld(int gameWidth, int gameHeight, final LorenzoGame game) {
        this(
                gameWidth,
                gameHeight,
                new SoundController(game.getAssets(), game.getPrefs().isSoundEnabled()),
                game.getPrefs(),
                new Runnable() {
                    @Override
                    public void run() {
                        game.setScreen(new MenuScreen(game));
                    }
                }
        );
    }

    public GameWorld(int gameWidth, int gameHeight, GameAudio sound, GamePrefs prefs, Runnable onReturnToMenu) {
        this.gameHeight = gameHeight;
        this.gameWidth = gameWidth;
        this.sound = sound;
        this.prefs = prefs;
        this.onReturnToMenu = onReturnToMenu;

        sound.startBalticLevity();

        scroller = new ScrollHandler(this);
        lorenzo = new Lorenzo(10, (gameHeight / 2) - 118, 95, 125, sound);

        currentState = GameState.READY;
    }

    private int getCurrentBaseScrollSpeed() {
        return BASE_SCROLL_SPEED - (LEVEL_SPEED_INCREMENT * lvl);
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
        // Delta cap, kdyby se to sekalo
        if (delta > .15f) {
            delta = .15f;
        }

        if (lorenzo.getY() > this.gameHeight) {
            lorenzo.setSunken(true);
        }

        // death check
        if (lorenzo.isAlive()) {
            if (lorenzo.isLardDepleted() || lorenzo.isSunken()) {
                lorenzo.die();
                clearAllSpecialEffects();
                scroller.stop();
                sound.playDeathSound();
                currentState = GameState.GAMEOVER;

                prefs.setLastScore(score);
                if (score > prefs.getHighScore()) {
                    prefs.setHighScore(score);
                    currentState = GameState.HIGHSCORE;
                }
            }
        }

        lorenzo.update(delta);
        scroller.update(delta);

        // check for crash and for score increment, or pickup
        if (lorenzo.isAlive()) {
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
                if (pickedFood.getEffectType() == EffectType.BONUS || pickedFood.getEffectType() == EffectType.NEUTRAL) {
                    sound.playBonusSound();
                }
                if (pickedFood.getEffectType() == EffectType.MALUS) {
                    sound.playMalusSound();
                }
                if (pickedFood.getEffectType() == EffectType.SPECIAL) {
                    specialTriggered = true;
                    handleSpecialEffect(pickedFood.getKind());
                }
                lorenzo.changeFat(pickedFood.getLardEffect());
            }

            if (scroller.checkForScoreIncreasement(lorenzo)) {
                addScore(1);
            }

            // check for scroll speed update
            if (phantomScore > 19) {
                if (lvl < MAX_LEVEL) {
                    lvl++;
                    if (!specialTriggered) {
                        scroller.scrollSpeed = getCurrentBaseScrollSpeed();
                        scroller.resetScrollSpeedForAll();
                    }
                }
                phantomScore = 0;
            }
        }
    }

    private void handleSpecialEffect(Kind knd) {
        switch (knd) {
            case AMANITA:
                sound.stopBeerMusic();
                sound.playAmanitaMusic();
                this.specialBgColor = "PINK+PURPLE+GREEN";
                scroller.scrollSpeed = getCurrentBaseScrollSpeed() - 100;
                scroller.resetScrollSpeedForAll();
                lorenzo.resetGains();
                lorenzo.setFreeJumpMode(true);
                specialTimer = SPECIAL_DURATION;
                break;
            case BEER:
                sound.stopAmanitaMusic();
                sound.playBeerMusic();
                this.specialBgColor = "BEER";
                scroller.scrollSpeed = getCurrentBaseScrollSpeed() + 50;
                scroller.resetScrollSpeedForAll();
                lorenzo.setFlyGain(-300);
                lorenzo.setJumpGain(-320);
                lorenzo.setFreeJumpMode(true);
                specialTimer = SPECIAL_DURATION;
                break;
            default:
                break;
        }
    }

    public void returnToMenu() {
        specialTimer = 0f;
        specialTriggered = false;
        sound.stopBalticLevity();
        sound.stopBeerMusic();
        sound.stopAmanitaMusic();
        if (onReturnToMenu != null) {
            onReturnToMenu.run();
        }
    }

    public Lorenzo getLorenzo() {
        return lorenzo;
    }

    public ScrollHandler getScroller() {
        return scroller;
    }

    public int getScore() {
        return score;
    }

    public boolean isHighScore() {
        return currentState == GameState.HIGHSCORE;
    }

    public void addScore(int increment) {
        score += increment;
        phantomScore += increment;
    }

    public void start() {
        currentState = GameState.RUNNING;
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
        if (specialTriggered) {
            clearAllSpecialEffects();
        }
        score = 0;
        phantomScore = 0;
        lvl = 0;

        currentState = GameState.READY;
        lorenzo.onRestart();
        scroller.onRestart();
        clearSpecialBgColor();
        sound.startBalticLevity();
    }

    private void clearAllSpecialEffects() {
        specialTimer = 0f;
        specialTriggered = false;

        sound.stopBeerMusic();
        sound.stopAmanitaMusic();
        if (currentState == GameState.RUNNING) {
            sound.startBalticLevity();
        }

        lorenzo.resetGains();
        scroller.scrollSpeed = getCurrentBaseScrollSpeed();
        scroller.resetScrollSpeedForAll();
        clearSpecialBgColor();
    }

    public boolean isGameOver() {
        return currentState == GameState.GAMEOVER;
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

    public String getSpecialBgColor() {
        return this.specialBgColor;
    }

    public void clearSpecialBgColor() {
        this.specialBgColor = null;
    }

    public int getLvl() {
        return lvl;
    }

}
