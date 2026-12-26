package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.TweenTimeline;
import com.vocom.Lorenzo.LorenzoGame;

public class SplashScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;

    private TweenTimeline timeline;
    private SpriteBatch batcher;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private Sprite vocomLogo;
    private Sprite bazinacLogo;
    private final LorenzoGame game;
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private boolean skipped = false;

    public SplashScreen(LorenzoGame game) {
        this.game = game;
        cam = new OrthographicCamera();
        cam.setToOrtho(false, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                goToNextScreen();
                return true;
            }

            @Override
            public boolean keyDown(int keycode) {
                goToNextScreen();
                return true;
            }
        });
    }

    private void goToNextScreen() {
        if (!skipped) {
            skipped = true;
            if (!game.getPrefs().isIntroPlayed()) {
                game.setScreen(new IntroScreen(game, IntroScreen.Mode.FIRST_LAUNCH));
            } else {
                game.setScreen(new MenuScreen(game));
            }
        }
    }

    @Override
    public void show() {
        vocomLogo = new Sprite(game.getAssets().vocomLogo);
        vocomLogo.setColor(1, 1, 1, 0);

        bazinacLogo = new Sprite(game.getAssets().bazinacLogo);
        bazinacLogo.setColor(1, 1, 1, 0);

        layoutLogos();
        setupTimeline();
        batcher = new SpriteBatch();
    }

    private void layoutLogos() {
        if (vocomLogo == null || bazinacLogo == null) {
            return;
        }
        float worldW = viewport.getWorldWidth();
        float desiredWidth = GAME_WIDTH * 0.6f;
        float scale = desiredWidth / vocomLogo.getWidth();
        float lw = vocomLogo.getWidth() * scale;
        float lh = vocomLogo.getHeight() * scale;
        float lx = (worldW - lw) * 0.5f;
        float ly = (GAME_HEIGHT - lh) * 0.5f;

        vocomLogo.setBounds(lx, ly, lw, lh);
        bazinacLogo.setBounds(lx, ly, lw, lh);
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
                        goToNextScreen();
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
        BitmapFont f = game.getAssets().fontUpheavalGray;
        String skipText = L10n.t("splash.tap_to_skip");
        f.getData().setScale(1.05f, -1.05f);
        glyphLayout.setText(f, skipText);
        f.setColor(0.35f, 0.35f, 0.40f, 0.72f);
        f.draw(batcher, skipText, (viewport.getWorldWidth() - glyphLayout.width) * 0.5f, 44f);
        f.setColor(1f, 1f, 1f, 1f);
        f.getData().setScale(1f, 1f);
        batcher.end();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
        layoutLogos();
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
