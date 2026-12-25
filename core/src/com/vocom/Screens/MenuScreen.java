package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.InputHandler;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.UI.Button;

public class MenuScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;

    private SpriteBatch batcher;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final LorenzoGame game;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private TextureRegion buttonDown, buttonUp;
    private Sprite sprite;

    private Button playButton, exitButton, introButton, muteButton, infoButton;

    public MenuScreen(LorenzoGame g) {
        this.game = g;
        this.assets = g.getAssets();
        this.prefs = g.getPrefs();

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new FitViewport(GAME_WIDTH, GAME_HEIGHT, cam);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

        Gdx.input.setInputProcessor(new InputHandler(this, prefs, viewport));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
    }

    @Override
    public void show() {
        initAssets();

        playButton = new Button(GAME_WIDTH - buttonUp.getRegionWidth() - 30, buttonUp.getRegionHeight() + 50, buttonUp.getRegionWidth(), buttonUp.getRegionHeight(), buttonUp, buttonDown);
        introButton = new Button(GAME_WIDTH - buttonUp.getRegionWidth() - 30, 2 * buttonUp.getRegionHeight() + 75, buttonUp.getRegionWidth(), buttonUp.getRegionHeight(), buttonUp, buttonDown);
        muteButton = new Button(GAME_WIDTH - buttonUp.getRegionWidth() - 30, 3 * buttonUp.getRegionHeight() + 100, buttonUp.getRegionWidth(), buttonUp.getRegionHeight(), buttonUp, buttonDown);
        infoButton = new Button(GAME_WIDTH - buttonUp.getRegionWidth() - 30, 4 * buttonUp.getRegionHeight() + 125, buttonUp.getRegionWidth(), buttonUp.getRegionHeight(), buttonUp, buttonDown);
        exitButton = new Button(GAME_WIDTH - buttonUp.getRegionWidth() - 30, 5 * buttonUp.getRegionHeight() + 150, buttonUp.getRegionWidth(), buttonUp.getRegionHeight(), buttonUp, buttonDown);

        sprite.setBounds(0, 0, GAME_WIDTH, GAME_HEIGHT);

        batcher = new SpriteBatch();
    }

    public void startNewGame() {
        if (!prefs.isIntroPlayed()) {
            game.setScreen(new IntroScreen(game, false));
        } else {
            game.setScreen(new GameScreen(game));
        }
    }

    public void playIntro() {
        game.setScreen(new IntroScreen(game, true));
    }

    public void playCredits() {
        game.setScreen(new CreditsScreen(game));
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(1, 1, 1, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        cam.update();
        batcher.setProjectionMatrix(cam.combined);
        batcher.begin();
        sprite.draw(batcher);

        playButton.draw(batcher);
        introButton.draw(batcher);
        exitButton.draw(batcher);
        muteButton.draw(batcher);
        infoButton.draw(batcher);

        assets.fontUpheavalGray.setColor(1, 1, 1, 1);
        assets.fontUpheavalGray.draw(batcher, "PLAY", playButton.getX() + playButton.getWidth() / 2 - 50, playButton.getY() + 15);
        assets.fontUpheavalGray.draw(batcher, "INTRO", introButton.getX() + introButton.getWidth() / 2 - 50, introButton.getY() + 15);
        assets.fontUpheavalGray.draw(batcher, "INFO", infoButton.getX() + infoButton.getWidth() / 2 - 50, infoButton.getY() + 15);
        assets.fontUpheavalGray.draw(batcher, "EXIT", exitButton.getX() + exitButton.getWidth() / 2 - 50, exitButton.getY() + 15);

        String muteButString = prefs.isSoundEnabled() ? "SOUND: ON" : "SOUND: OFF";
        assets.fontUpheavalGray.draw(batcher, muteButString, muteButton.getX() + muteButton.getWidth() / 2 - 50, muteButton.getY() + 15);

        batcher.end();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void dispose() {
        if (batcher != null) {
            batcher.dispose();
        }
    }

    private void initAssets() {
        buttonDown = assets.buttonDown;
        buttonUp = assets.buttonUp;
        sprite = new Sprite(assets.gameLogo);
    }

    public Button getPlayButton() {
        return playButton;
    }

    public Button getExitButton() {
        return exitButton;
    }

    public Button getIntroButton() {
        return introButton;
    }

    public Button getInfoButton() {
        return infoButton;
    }

    public Button getMuteButton() {
        return muteButton;
    }

}
