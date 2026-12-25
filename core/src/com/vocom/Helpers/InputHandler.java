package com.vocom.Helpers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.GameObjects.Lorenzo;
import com.vocom.GameWorld.GameRenderer;
import com.vocom.GameWorld.GameWorld;
import com.vocom.Screens.CreditsScreen;
import com.vocom.Screens.IntroScreen;
import com.vocom.Screens.MenuScreen;
import com.vocom.UI.Button;

public class InputHandler implements InputProcessor {

    private Lorenzo myLorenzo;
    private GameWorld myWorld;
    private MenuScreen menu;
    private IntroScreen intro;
    private CreditsScreen credits;
    private GameRenderer rend;
    private GamePrefs prefs;

    private int clickCntr = 0;

    private final Viewport viewport;
    private final Vector2 touchPoint = new Vector2();

    public InputHandler(GameWorld myWorld, GameRenderer rend, Viewport viewport) {
        this.menu = null;
        this.intro = null;
        this.credits = null;
        this.myWorld = myWorld;
        this.rend = rend;
        this.myLorenzo = myWorld.getLorenzo();
        this.viewport = viewport;
    }

    public InputHandler(MenuScreen menu, GamePrefs prefs, Viewport viewport) {
        this.menu = menu;
        this.prefs = prefs;
        this.viewport = viewport;
    }

    public InputHandler(IntroScreen intro, Viewport viewport) {
        this.intro = intro;
        this.viewport = viewport;
    }

    public InputHandler(CreditsScreen credits, Viewport viewport) {
        this.credits = credits;
        this.viewport = viewport;
    }

    private void unproject(int screenX, int screenY) {
        touchPoint.set(screenX, screenY);
        viewport.unproject(touchPoint);
    }

    private boolean isButtonDown(Button btn, int x, int y) {
        return btn != null && (btn.isTouchDown(x, y) || btn.isClicked(x, y));
    }

    private void releaseButton(Button btn, int x, int y) {
        if (btn != null) {
            btn.isTouchUp(x, y);
        }
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        unproject(screenX, screenY);
        int worldX = (int) touchPoint.x;
        int worldY = (int) touchPoint.y;

        if (menu != null) {
            if (isButtonDown(menu.getPlayButton(), worldX, worldY)) {
                menu.startNewGame();
            }
            if (isButtonDown(menu.getExitButton(), worldX, worldY)) {
                Gdx.app.exit();
            }
            if (isButtonDown(menu.getIntroButton(), worldX, worldY)) {
                menu.playIntro();
            }
            if (isButtonDown(menu.getInfoButton(), worldX, worldY)) {
                menu.playCredits();
            }
            if (isButtonDown(menu.getMuteButton(), worldX, worldY)) {
                prefs.setSoundEnabled(!prefs.isSoundEnabled());
            }
        } else if (intro != null) {
            clickCntr++;
            if (clickCntr > 5) {
                intro.skipIntro();
            }
        } else if (credits != null) {
            clickCntr++;
            if (clickCntr > 5) {
                credits.skipCredits();
            }
        } else {
            if (myWorld.isHighScore() || myWorld.isGameOver()) {
                if (isButtonDown(rend.getAgainButton(), worldX, worldY)) {
                    myWorld.restart();
                } else if (isButtonDown(rend.getExitButton(), worldX, worldY)) {
                    myWorld.returnToMenu();
                }
            } else if (myWorld.isPaused()) {
                if (isButtonDown(rend.getResumeButton(), worldX, worldY)) {
                    myWorld.resume();
                } else if (isButtonDown(rend.getExitButton(), worldX, worldY)) {
                    myWorld.returnToMenu();
                }
            } else if (myWorld.isReady()) {
                myWorld.start();
                myLorenzo.onClick();
            } else if (myWorld.isRunning()) {
                Button pauseBtn = rend.getPauseButton();
                if (pauseBtn != null && pauseBtn.isTouchDown(worldX, worldY)) {
                    myWorld.paused();
                } else {
                    myLorenzo.onClick();
                }
            }
        }
        return true;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        unproject(screenX, screenY);
        int worldX = (int) touchPoint.x;
        int worldY = (int) touchPoint.y;

        if (menu != null) {
            releaseButton(menu.getPlayButton(), worldX, worldY);
            releaseButton(menu.getExitButton(), worldX, worldY);
            releaseButton(menu.getIntroButton(), worldX, worldY);
            releaseButton(menu.getInfoButton(), worldX, worldY);
            releaseButton(menu.getMuteButton(), worldX, worldY);
        } else if (intro != null || credits != null) {
            return false;
        } else {
            if (myWorld.isHighScore() || myWorld.isGameOver()) {
                releaseButton(rend.getAgainButton(), worldX, worldY);
                releaseButton(rend.getExitButton(), worldX, worldY);
            }
            if (myWorld.isPaused()) {
                releaseButton(rend.getResumeButton(), worldX, worldY);
                releaseButton(rend.getExitButton(), worldX, worldY);
            }
            releaseButton(rend.getPauseButton(), worldX, worldY);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Keys.SPACE) {
            if (myWorld != null) {
                if (myWorld.isReady()) {
                    myWorld.start();
                }
                myLorenzo.onClick();
            }
        } else if (keycode == Keys.BACK) {
            if (menu != null) Gdx.app.exit();
            if (credits != null) credits.returnToMenu();
            if (intro != null) intro.returnToMenu();
            if (myWorld != null) myWorld.returnToMenu();
        }
        return false;
    }

    @Override
    public boolean keyUp(int keycode) {
        return false;
    }

    @Override
    public boolean keyTyped(char character) {
        return false;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        return false;
    }

    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        return false;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        return false;
    }

}
