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
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.InputHandler;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.UiText;
import com.vocom.Lorenzo.LorenzoGame;

public class CreditsScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;
    private static final float MAIN_SCALE = 0.56f;
    private static final float META_SCALE = 0.54f;
    private static final float FADE_DURATION = 1.5f;
    private static final float AUTO_CLOSE_SECONDS = 7.5f;

    private final LorenzoGame game;
    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final GlyphLayout glyphLayout = new GlyphLayout();

    private final String main, ver, hiscore;
    private float runTime = 0f;
    private boolean finished = false;
    private float safeLeft = 0f;
    private float safeRight = 0f;
    private int lastInsetVersion = -1;
    private int lastWidth = 0;
    private int lastHeight = 0;

    public CreditsScreen(LorenzoGame game) {
        this.game = game;

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        Gdx.input.setInputProcessor(new InputHandler(this, viewport));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);

        main = L10n.t("credits.main");
        ver = L10n.tf("credits.build_fmt", GameAssets.BUILD_VERSION);
        hiscore = L10n.tf("credits.highscore_fmt", game.getPrefs().getHighScore());
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, true);
        float worldW = viewport.getWorldWidth();
        safeLeft = UiText.safeInsetLeft(worldW, viewport.getScreenWidth());
        safeRight = UiText.safeInsetRight(worldW, viewport.getScreenWidth());
        lastWidth = width;
        lastHeight = height;
        lastInsetVersion = UiText.getHardwareInsetVersion();
        cam.position.set(worldW / 2f, GAME_HEIGHT / 2f, 0f);
        cam.update();
    }

    private void restoreFonts() {
        game.getAssets().fontUi.getData().setScale(1f);
        game.getAssets().fontUi.setColor(Color.WHITE);
    }

    @Override
    public void show() {
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
    }

    @Override
    public void render(float delta) {
        if (lastInsetVersion != UiText.getHardwareInsetVersion() && lastWidth > 0 && lastHeight > 0) {
            updateLayout(lastWidth, lastHeight);
        }
        runTime += delta;
        if (!finished && runTime >= AUTO_CLOSE_SECONDS) {
            finished = true;
            game.setScreen(new MenuScreen(game));
            return;
        }
        float alpha = Math.min(1f, runTime / FADE_DURATION);

        Gdx.gl.glClearColor(0.96f, 0.97f, 0.99f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        float worldW = viewport.getWorldWidth();
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.96f, 0.97f, 0.99f, 1f);
        shapeRenderer.rect(0, 0, worldW, GAME_HEIGHT);
        shapeRenderer.end();

        BitmapFont font = game.getAssets().fontUi;
        batcher.begin();
        batcher.enableBlending();
        font.getData().setScale(MAIN_SCALE);
        float marginX = safeLeft + 64f;
        font.setColor(0.118f, 0.161f, 0.231f, alpha); // #1E293B dark slate
        font.draw(batcher, main, marginX, 42f);

        font.getData().setScale(META_SCALE);
        glyphLayout.setText(font, hiscore);
        float metaX = Math.max(marginX, worldW - safeRight - 64f - glyphLayout.width);
        font.setColor(0.278f, 0.333f, 0.412f, alpha); // #475569 slate
        font.draw(batcher, hiscore, metaX, GAME_HEIGHT - 120f);

        glyphLayout.setText(font, ver);
        float verX = Math.max(marginX, worldW - safeRight - 64f - glyphLayout.width);
        font.draw(batcher, ver, verX, GAME_HEIGHT - 76f);

        font.getData().setScale(0.50f);
        font.setColor(0.39f, 0.45f, 0.55f, alpha * 0.90f);
        font.draw(batcher, L10n.t("credits.skip_hint"), marginX, GAME_HEIGHT - 54f);
        font.setColor(Color.WHITE);
        font.getData().setScale(1f);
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
