package com.vocom.Screens;

import aurelienribon.tweenengine.BaseTween;
import aurelienribon.tweenengine.Timeline;
import aurelienribon.tweenengine.Tween;
import aurelienribon.tweenengine.TweenCallback;
import aurelienribon.tweenengine.TweenEquations;
import aurelienribon.tweenengine.TweenManager;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL30;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.AssetLoader;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.TweenAccessors.SpriteAccessor;

public class SplashScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;

    private TweenManager manager;
    private SpriteBatch batcher;
    private OrthographicCamera cam;
    private Viewport viewport;
    private Sprite vocomLogo;
    private Sprite bazinacLogo;
    private LorenzoGame game;

    public SplashScreen(LorenzoGame game) {
        this.game = game;
        cam = new OrthographicCamera();
        cam.setToOrtho(false, GAME_WIDTH, GAME_HEIGHT);
        viewport = new FitViewport(GAME_WIDTH, GAME_HEIGHT, cam);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    @Override
    public void show() {
        vocomLogo = new Sprite(AssetLoader.vocomLogo);
        vocomLogo.setColor(1, 1, 1, 0);

        bazinacLogo = new Sprite(AssetLoader.bazinacLogo);
        bazinacLogo.setColor(1, 1, 1, 0);

        float desiredWidth = GAME_WIDTH * .6f;
        float scale = desiredWidth / vocomLogo.getWidth();

        vocomLogo.setBounds(
                (GAME_WIDTH / 2) - (vocomLogo.getWidth() * scale / 2),
                (GAME_HEIGHT / 2) - (vocomLogo.getHeight() * scale / 2),
                vocomLogo.getWidth() * scale,
                vocomLogo.getHeight() * scale
        );
        bazinacLogo.setBounds(
                (GAME_WIDTH / 2) - (bazinacLogo.getWidth() * scale / 2),
                (GAME_HEIGHT / 2) - (bazinacLogo.getHeight() * scale / 2),
                bazinacLogo.getWidth() * scale,
                bazinacLogo.getHeight() * scale
        );

        setupTween();
        batcher = new SpriteBatch();
    }

    private void setupTween() {
        Tween.registerAccessor(Sprite.class, new SpriteAccessor());
        manager = new TweenManager();

        TweenCallback cbFinal = new TweenCallback() {
            @Override
            public void onEvent(int type, BaseTween<?> source) {
                game.setScreen(new MenuScreen(game));
            }
        };

        Timeline.createSequence()
                .push(Tween.to(vocomLogo, SpriteAccessor.ALPHA, 1f).target(1).ease(TweenEquations.easeInSine))
                .pushPause(2f)
                .beginParallel()
                .push(Tween.to(vocomLogo, SpriteAccessor.ALPHA, 0.5f).target(0).ease(TweenEquations.easeInSine))
                .push(Tween.to(bazinacLogo, SpriteAccessor.ALPHA, 2f).target(1).ease(TweenEquations.easeInCirc))
                .end()
                .pushPause(3f)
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
        batcher.setProjectionMatrix(cam.combined);
        batcher.begin();
        vocomLogo.draw(batcher);
        bazinacLogo.draw(batcher);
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

}
