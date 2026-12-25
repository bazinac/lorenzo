package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.TweenTimeline;
import com.vocom.Lorenzo.LorenzoGame;

public class SplashScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;

    private TweenTimeline timeline;
    private SpriteBatch batcher;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private Sprite vocomLogo;
    private Sprite bazinacLogo;
    private final LorenzoGame game;

    public SplashScreen(LorenzoGame game) {
        this.game = game;
        cam = new OrthographicCamera();
        cam.setToOrtho(false, GAME_WIDTH, GAME_HEIGHT);
        viewport = new FitViewport(GAME_WIDTH, GAME_HEIGHT, cam);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    @Override
    public void show() {
        vocomLogo = new Sprite(game.getAssets().vocomLogo);
        vocomLogo.setColor(1, 1, 1, 0);

        bazinacLogo = new Sprite(game.getAssets().bazinacLogo);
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

        setupTimeline();
        batcher = new SpriteBatch();
    }

    private void setupTimeline() {
        timeline = new TweenTimeline()
                .add(TweenTimeline.fadeSprite(vocomLogo, 1f, 1f, Interpolation.sineIn))
                .delay(2f)
                .parallel(
                        TweenTimeline.fadeSprite(vocomLogo, 0f, 0.5f, Interpolation.sineIn),
                        TweenTimeline.fadeSprite(bazinacLogo, 1f, 2f, Interpolation.circleIn)
                )
                .delay(3f)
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
