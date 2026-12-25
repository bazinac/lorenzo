package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.InputHandler;
import com.vocom.Helpers.TweenTimeline;
import com.vocom.Lorenzo.LorenzoGame;

public class CreditsScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;

    private final LorenzoGame game;
    private TweenTimeline timeline;
    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;
    private final OrthographicCamera cam;
    private final Viewport viewport;

    private final BitmapFont fontBox, versionBox, hiscoreBox;
    private final String main, ver, hiscore;

    public CreditsScreen(LorenzoGame game) {
        this.game = game;

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new FitViewport(GAME_WIDTH, GAME_HEIGHT, cam);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

        Gdx.input.setInputProcessor(new InputHandler(this, viewport));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);

        fontBox = game.getAssets().fontUpheavalRed;
        fontBox.getData().setScale(1f);
        fontBox.setColor(1, 1, 1, 0);

        hiscoreBox = game.getAssets().fontUpheavalGray;
        hiscoreBox.getData().setScale(1f);
        hiscoreBox.setColor(1, 1, 1, 0);

        versionBox = game.getAssets().fontUpheavalGray;
        versionBox.getData().setScale(1f);
        versionBox.setColor(1, 1, 1, 0);

        main = "DEV:\n"
                + "  Vojtech Bazinac\n\n"
                + "MUSIC:\n"
                + "  Kevin MacLeod (incompetech.com)\n"
                + "  Licensed under CC-BY 4.0\n"
                + "  Klankbeeld\n\n"
                + "ART & PHOTOS:\n"
                + "  Wikimedia Commons / CC0 contributors\n\n"
                + "SPECIAL THANKS:\n"
                + "  Kilobolt\n\n"
                + "(c) Vojtech Bazinac, 2014-2026";

        ver = "build: " + GameAssets.BUILD_VERSION;
        hiscore = "highscore: " + game.getPrefs().getHighScore();

        setupTimeline();
    }

    @Override
    public void show() {
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
    }

    private void setupTimeline() {
        timeline = new TweenTimeline()
                .parallel(
                        TweenTimeline.fadeFont(fontBox, 1f, 2f, Interpolation.sineIn),
                        TweenTimeline.fadeFont(hiscoreBox, 1f, 2f, Interpolation.sineIn),
                        TweenTimeline.fadeFont(versionBox, 1f, 2f, Interpolation.sineIn)
                )
                .delay(5f)
                .call(new Runnable() {
                    @Override
                    public void run() {
                        game.setScreen(new MenuScreen(game));
                    }
                });
    }

    @Override
    public void render(float delta) {
        timeline.update(delta);
        Gdx.gl.glClearColor(1, 1, 1, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        // BG
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(0, 0, GAME_WIDTH, GAME_HEIGHT);
        shapeRenderer.end();

        batcher.begin();
        fontBox.draw(batcher, main, 20, 40);
        hiscoreBox.draw(batcher, hiscore, 20, GAME_HEIGHT * 0.75f);
        versionBox.draw(batcher, ver, 20, GAME_HEIGHT * 0.85f);
        batcher.end();
    }

    public void skipCredits() {
        game.setScreen(new MenuScreen(game));
    }

    public void returnToMenu() {
        game.setScreen(new MenuScreen(game));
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
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }

}
