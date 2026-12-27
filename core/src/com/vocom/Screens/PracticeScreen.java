package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.GameWorld.CountryFlagRenderer;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.UiText;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.UI.Button;

/**
 * Dedicated Country Practice submenu showing all 10 countries in a 5x2 grid.
 * Players can start practice runs only from countries they have already reached.
 */
public class PracticeScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;
    private static final int COLS = 5;
    private static final int ROWS = 2;

    private final LorenzoGame game;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private final JourneyConfig journey = JourneyConfig.createDefault();

    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final Vector2 touchPoint = new Vector2();
    private final GlyphLayout glyphLayout = new GlyphLayout();

    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;
    private Button backButton;

    private float safeLeft = 0f;
    private float safeRight = 0f;
    private int lastInsetVersion = -1;
    private int lastWidth = 0;
    private int lastHeight = 0;

    public static boolean isCountryUnlocked(int countryIndex, int furthestCountry) {
        return countryIndex >= 0 && countryIndex <= furthestCountry;
    }

    public PracticeScreen(LorenzoGame game) {
        this.game = game;
        this.assets = game.getAssets();
        this.prefs = game.getPrefs();

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                int wx = (int) touchPoint.x;
                int wy = (int) touchPoint.y;

                if (backButton != null && (backButton.isTouchDown(wx, wy) || backButton.isClicked(wx, wy))) {
                    PracticeScreen.this.game.setScreen(new MenuScreen(PracticeScreen.this.game));
                    return true;
                }

                int hit = findCardAt(wx, wy);
                if (hit >= 0 && isCountryUnlocked(hit, prefs.getFurthestCountry())) {
                    PracticeScreen.this.game.setScreen(new GameScreen(PracticeScreen.this.game, hit));
                    return true;
                }
                return true;
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                int wx = (int) touchPoint.x;
                int wy = (int) touchPoint.y;
                if (backButton != null) {
                    backButton.isTouchUp(wx, wy);
                }
                return false;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.BACK) {
                    PracticeScreen.this.game.setScreen(new MenuScreen(PracticeScreen.this.game));
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    public void show() {
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
        backButton = new Button(0, 0, 220f, 54f, assets.buttonUp, assets.buttonDown);
        layoutButtons();
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, true);
        float worldW = viewport.getWorldWidth();
        safeLeft = UiText.safeInsetLeft(worldW, viewport.getScreenWidth());
        safeRight = UiText.safeInsetRight(worldW, viewport.getScreenWidth());
        lastWidth = width;
        lastHeight = height;
        lastInsetVersion = UiText.getHardwareInsetVersion();
        cam.position.set(worldW * 0.5f, GAME_HEIGHT * 0.5f, 0f);
        cam.update();
        layoutButtons();
    }

    private void layoutButtons() {
        if (backButton == null) {
            return;
        }
        float worldW = viewport.getWorldWidth();
        float center = safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        backButton.setBounds(center - 110f, GAME_HEIGHT - 78f, 220f, 54f);
    }

    private float gridLeft() {
        return safeLeft + 34f;
    }

    private float gridUsableW() {
        return viewport.getWorldWidth() - safeLeft - safeRight - 68f;
    }

    private float cardWidth() {
        return (gridUsableW() - (COLS - 1) * 14f) / COLS;
    }

    private float cardHeight() {
        return 222f;
    }

    private float gridTop() {
        return 132f;
    }

    private int findCardAt(float wx, float wy) {
        float ml = gridLeft();
        float cw = cardWidth();
        float ch = cardHeight();
        float gt = gridTop();
        for (int i = 0; i < journey.getCountryCount(); i++) {
            int col = i % COLS;
            int row = i / COLS;
            float cx = ml + col * (cw + 14f);
            float cy = gt + row * (ch + 18f);
            if (wx >= cx && wx <= cx + cw && wy >= cy && wy <= cy + ch) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void render(float delta) {
        if (lastInsetVersion != UiText.getHardwareInsetVersion() && lastWidth > 0 && lastHeight > 0) {
            updateLayout(lastWidth, lastHeight);
        }
        float worldW = viewport.getWorldWidth();
        int furthest = prefs.getFurthestCountry();

        Gdx.gl.glClearColor(0.10f, 0.14f, 0.22f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        float ml = gridLeft();
        float cw = cardWidth();
        float ch = cardHeight();
        float gt = gridTop();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        for (int i = 0; i < journey.getCountryCount(); i++) {
            CountryConfig cfg = journey.getCountry(i);
            boolean unlocked = isCountryUnlocked(i, furthest);
            int col = i % COLS;
            int row = i / COLS;
            float cx = ml + col * (cw + 14f);
            float cy = gt + row * (ch + 18f);

            shapeRenderer.setColor(
                    unlocked ? 0.14f : 0.08f,
                    unlocked ? 0.20f : 0.10f,
                    unlocked ? 0.30f : 0.15f,
                    unlocked ? 0.96f : 0.72f
            );
            shapeRenderer.rect(cx, cy, cw, ch);

            if (unlocked) {
                shapeRenderer.setColor(1f, 0.85f, 0.30f, 0.95f);
                shapeRenderer.rect(cx, cy, cw, 5f);
            } else {
                shapeRenderer.setColor(0.32f, 0.36f, 0.44f, 0.65f);
                shapeRenderer.rect(cx, cy, cw, 4f);
            }

            float flagW = Math.min(108f, cw - 36f);
            float flagH = flagW * 0.66f;
            float fx = cx + (cw - flagW) * 0.5f;
            float fy = cy + 30f;
            shapeRenderer.setColor(0f, 0f, 0f, 0.45f);
            shapeRenderer.rect(fx - 2f, fy - 2f, flagW + 4f, flagH + 4f);
            CountryFlagRenderer.drawFlag(shapeRenderer, cfg.id, fx, fy, flagW, flagH, unlocked ? 1f : 0.28f);
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();

        BitmapFont display = assets.fontDisplay;
        BitmapFont ui = assets.fontUi;
        float center = safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        UiText.drawFitCentered(batcher, display, glyphLayout, L10n.t("practice.title"), center, 24f, worldW - 80f, 0.84f,
                UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, true);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("practice.subtitle"), center, 82f, worldW - 80f, 0.54f,
                0.85f, 0.92f, 1f, 1f, true);

        for (int i = 0; i < journey.getCountryCount(); i++) {
            CountryConfig cfg = journey.getCountry(i);
            boolean unlocked = isCountryUnlocked(i, furthest);
            int col = i % COLS;
            int row = i / COLS;
            float cx = ml + col * (cw + 14f);
            float cy = gt + row * (ch + 18f);
            float cardCenter = cx + cw * 0.5f;
            int startKm = (cfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR;

            UiText.drawFitCentered(batcher, ui, glyphLayout, (i + 1) + ". " + L10n.countryNameUi(cfg),
                    cardCenter, cy + 120f, cw - 16f, 0.58f,
                    unlocked ? 1f : 0.55f, unlocked ? 1f : 0.58f, unlocked ? 1f : 0.66f, 1f, true);

            if (unlocked) {
                UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.tf("practice.start_fmt", startKm),
                        cardCenter, cy + 156f, cw - 16f, 0.48f, 0.78f, 0.90f, 1f, 1f, true);
                if (i == 0) {
                    UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("practice.full_run"),
                            cardCenter, cy + 184f, cw - 16f, 0.50f,
                            UiText.MINT_R, UiText.MINT_G, UiText.MINT_B, 1f, true);
                } else {
                    int pBest = prefs.getPracticeBestKm(i);
                    String bestLabel = pBest > 0 ? L10n.tf("practice.best_fmt", pBest) : L10n.t("practice.tap_to_play");
                    UiText.drawFitCentered(batcher, ui, glyphLayout, bestLabel,
                            cardCenter, cy + 184f, cw - 16f, 0.48f,
                            UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, true);
                }
            } else {
                UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("practice.locked"),
                        cardCenter, cy + 156f, cw - 16f, 0.52f,
                        UiText.CORAL_R, UiText.CORAL_G, UiText.CORAL_B, 1f, true);
                UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.tf("practice.reach_fmt", startKm),
                        cardCenter, cy + 184f, cw - 16f, 0.46f, 0.68f, 0.72f, 0.80f, 1f, true);
            }
        }

        backButton.draw(batcher);
        UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("practice.back"), backButton, 0.60f);

        batcher.end();
    }

    @Override
    public void resize(int width, int height) {
        updateLayout(width, height);
    }

    @Override
    public void hide() {
        assets.fontDisplay.getData().setScale(1f);
        assets.fontDisplay.setColor(Color.WHITE);
        assets.fontUi.getData().setScale(1f);
        assets.fontUi.setColor(Color.WHITE);
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void dispose() {
        hide();
        if (batcher != null) batcher.dispose();
        if (shapeRenderer != null) shapeRenderer.dispose();
    }

}
