package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.InputHandler;
import com.vocom.Helpers.TweenTimeline;
import com.vocom.Lorenzo.LorenzoGame;

public class CreditsScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;
    private static final float MAIN_SCALE = 1.45f;
    private static final float META_SCALE = 1.35f;

    private final LorenzoGame game;
    private TweenTimeline timeline;
    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final GlyphLayout glyphLayout = new GlyphLayout();

    private final BitmapFont fontBox, versionBox, hiscoreBox;
    private final String main, ver, hiscore;
    private float safeLeft = 0f;
    private float safeRight = 0f;

    public CreditsScreen(LorenzoGame game) {
        this.game = game;

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        Gdx.input.setInputProcessor(new InputHandler(this, viewport));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);

        fontBox = game.getAssets().fontUpheavalRed;
        fontBox.getData().setScale(MAIN_SCALE);
        fontBox.setColor(1, 1, 1, 0);

        hiscoreBox = game.getAssets().fontUpheavalGray;
        hiscoreBox.getData().setScale(META_SCALE);
        hiscoreBox.setColor(1, 1, 1, 0);

        versionBox = game.getAssets().fontUpheavalGray;
        versionBox.getData().setScale(META_SCALE);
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

        ver = "BUILD: " + GameAssets.BUILD_VERSION;
        hiscore = "HIGHSCORE: " + game.getPrefs().getHighScore() + " KM";

        setupTimeline();
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, true);
        float worldW = viewport.getWorldWidth();
        float scale = worldW > 0f ? viewport.getScreenWidth() / worldW : 0f;
        safeLeft = scale > 0f ? Gdx.graphics.getSafeInsetLeft() / scale : 0f;
        safeRight = scale > 0f ? Gdx.graphics.getSafeInsetRight() / scale : 0f;
        cam.position.set(worldW / 2f, GAME_HEIGHT / 2f, 0f);
        cam.update();
    }

    private void restoreFonts() {
        fontBox.getData().setScale(1f);
        fontBox.setColor(1f, 1f, 1f, 1f);
        hiscoreBox.getData().setScale(1f);
        hiscoreBox.setColor(1f, 1f, 1f, 1f);
        versionBox.getData().setScale(1f);
        versionBox.setColor(1f, 1f, 1f, 1f);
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

        float worldW = viewport.getWorldWidth();
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(0, 0, worldW, GAME_HEIGHT);
        shapeRenderer.end();

        batcher.begin();
        fontBox.getData().setScale(MAIN_SCALE);
        float marginX = safeLeft + 64f;
        fontBox.draw(batcher, main, marginX, 42f);

        hiscoreBox.getData().setScale(META_SCALE);
        glyphLayout.setText(hiscoreBox, hiscore);
        float metaX = Math.max(marginX, worldW - safeRight - 64f - glyphLayout.width);
        hiscoreBox.draw(batcher, hiscore, metaX, GAME_HEIGHT - 120f);

        versionBox.getData().setScale(META_SCALE);
        glyphLayout.setText(versionBox, ver);
        float verX = Math.max(marginX, worldW - safeRight - 64f - glyphLayout.width);
        versionBox.draw(batcher, ver, verX, GAME_HEIGHT - 72f);

        versionBox.getData().setScale(1.05f);
        versionBox.setColor(0.35f, 0.35f, 0.40f, 0.85f);
        versionBox.draw(batcher, "TAP TWICE TO SKIP", marginX, GAME_HEIGHT - 54f);
        versionBox.setColor(1f, 1f, 1f, 1f);
        versionBox.getData().setScale(META_SCALE);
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
        updateLayout(width, height);
    }

    @Override
    public void hide() {
        restoreFonts();
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void dispose() {
        restoreFonts();
        if (batcher != null) {
            batcher.dispose();
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }

}
