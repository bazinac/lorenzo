package com.vocom.Screens;

import aurelienribon.tweenengine.BaseTween;
import aurelienribon.tweenengine.Timeline;
import aurelienribon.tweenengine.Tween;
import aurelienribon.tweenengine.TweenCallback;
import aurelienribon.tweenengine.TweenEquations;
import aurelienribon.tweenengine.TweenManager;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL30;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.AssetLoader;
import com.vocom.Helpers.InputHandler;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.TweenAccessors.BitmapFontAccessor;

public class CreditsScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;

    private LorenzoGame game;
    private TweenManager manager;
    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;
    private OrthographicCamera cam;
    private Viewport viewport;

    private BitmapFont fontBox, versionBox, hiscoreBox;
    private String main, ver, hiscore;

    public CreditsScreen(LorenzoGame game) {
        this.game = game;

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new FitViewport(GAME_WIDTH, GAME_HEIGHT, cam);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

        Gdx.input.setInputProcessor(new InputHandler(this, viewport));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);

        fontBox = AssetLoader.fontUpheavalRed;
        fontBox.getData().setScale(1f);
        fontBox.setColor(1, 1, 1, 0);

        hiscoreBox = AssetLoader.fontUpheavalGray;
        hiscoreBox.getData().setScale(1f);
        hiscoreBox.setColor(1, 1, 1, 0);

        versionBox = AssetLoader.fontUpheavalGray;
        versionBox.getData().setScale(1f);
        versionBox.setColor(1, 1, 1, 0);

        main = "DEV:      \t\t\tVojtech Bazinac\n\n\n"
                + "MUSIC: \t  \t\t\tKevin MacLeod, Klankbeeld\n\n\n"
                + "SPECIAL THANKS TO: \tKilobolt\n\n\n\n\n"
                + "(c) Vojtech Bazinac, 2014";

        ver = "build: " + AssetLoader.build;
        hiscore = "highscore: " + AssetLoader.getHighScore();

        setupTween();
    }

    @Override
    public void show() {
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
    }

    private void setupTween() {
        Tween.registerAccessor(BitmapFont.class, new BitmapFontAccessor());
        manager = new TweenManager();

        TweenCallback cbFinal = new TweenCallback() {
            @Override
            public void onEvent(int type, BaseTween<?> source) {
                game.setScreen(new MenuScreen(game));
            }
        };

        Timeline.createSequence()
                .beginParallel()
                .push(Tween.to(fontBox, BitmapFontAccessor.ALPHA, 2f).target(1).ease(TweenEquations.easeInSine))
                .push(Tween.to(hiscoreBox, BitmapFontAccessor.ALPHA, 2f).target(1).ease(TweenEquations.easeInSine))
                .push(Tween.to(versionBox, BitmapFontAccessor.ALPHA, 2f).target(1).ease(TweenEquations.easeInSine))
                .end()
                .pushPause(5f)
                .push(Tween.call(cbFinal))
                .start(manager);
    }

    @Override
    public void render(float delta) {
        manager.update(delta);
        Gdx.gl.glClearColor(1, 1, 1, 1);
        Gdx.gl.glClear(GL30.GL_COLOR_BUFFER_BIT);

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
