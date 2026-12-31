package com.vocom.Screens;

import java.util.Random;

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
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.GameWorld.CountryFlagRenderer;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.SoundController;
import com.vocom.Helpers.UiText;
import com.vocom.Journey.RunStats;
import com.vocom.Lorenzo.LorenzoGame;

/**
 * Japan Victory Ending: "The Geisha Piggy Paradise" (PG cartoon slapstick gag).
 * Styled to match IntroScreen with big centered caption cards, live reading progress bars,
 * Ken Burns backdrop, widescreen safe-area layout, and a Victory Certificate summary.
 */
public class VictoryScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;

    private static final int BEAT_ARRIVAL = 0;
    private static final int BEAT_SHOJI = 1;
    private static final int BEAT_SUMMARY = 2;
    private static final int TOTAL_BEATS = 3;

    private static final float[] BEAT_DURATIONS = { 5.8f, 6.2f };

    private static final int PETAL_COUNT = 28;
    private static final int HEART_COUNT = 14;

    public static final String[] UI_STRINGS = {
        "TOUCHDOWN IN JAPAN!",
        "9,000 KM FLOWN! 10 COUNTRIES CLEARED!",
        "WELCOME TO OINK-YA GEISHA PARLOR...",
        "OINK-YA",
        "PIGGY PARADISE!",
        "THE SHOJI DOORS SLIDE SHUT...",
        "OINK!! OINK!!",
        "SQUEAL!! <3",
        "MASSIVE RESPECT!!",
        "DO NOT",
        "DISTURB!",
        "SKIP >>",
        "TAP TO ADVANCE",
        "MISSION ACCOMPLISHED!",
        "LORENZO NEVER LOOKED BACK.",
        "DISTANCE:",
        "COUNTRIES:",
        "TIME:",
        "FOODS:",
        "SPECIALS:",
        "FINAL LARD:",
        "NEW BEST:",
        "BEST:",
        "PLAY AGAIN",
        "LEADERBOARDS",
        "MENU"
    };

    private final LorenzoGame game;
    private final GameAssets assets;
    private final SoundController sound;
    private final RunStats stats;

    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final Vector2 touchPoint = new Vector2();
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private final Random rng = new Random(2026L);

    private final Rectangle skipRect = new Rectangle();
    private final Rectangle playAgainRect = new Rectangle();
    private final Rectangle leaderboardRect = new Rectangle();
    private final Rectangle menuRect = new Rectangle();

    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;

    private float viewLeft = 0f;
    private float safeLeft = 0f;
    private float safeRight = 0f;
    private int lastInsetVersion = -1;
    private int lastWidth = 0;
    private int lastHeight = 0;

    private int beat = BEAT_ARRIVAL;
    private float beatTime = 0f;
    private float runTime = 0f;
    private float doorCloseProgress = 0f;
    private boolean doorSlamPlayed = false;

    private final float[] petalX = new float[PETAL_COUNT];
    private final float[] petalY = new float[PETAL_COUNT];
    private final float[] petalSpeed = new float[PETAL_COUNT];

    private final float[] heartX = new float[HEART_COUNT];
    private final float[] heartY = new float[HEART_COUNT];
    private final float[] heartSpeed = new float[HEART_COUNT];

    public VictoryScreen(LorenzoGame game, RunStats stats) {
        this.game = game;
        this.assets = game.getAssets();
        this.sound = new SoundController(assets, game.getPrefs().isSoundEnabled());
        this.stats = stats;

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        initParticles();
        sound.startCountryMusic("data/music_japan.mp3");
        sound.playBorderSound();

        installInput();
    }

    private void initParticles() {
        for (int i = 0; i < PETAL_COUNT; i++) {
            petalX[i] = rng.nextFloat() * 1400f - 200f;
            petalY[i] = rng.nextFloat() * GAME_HEIGHT;
            petalSpeed[i] = 42f + rng.nextFloat() * 52f;
        }
        for (int i = 0; i < HEART_COUNT; i++) {
            heartX[i] = (rng.nextFloat() - 0.5f) * 520f;
            heartY[i] = rng.nextFloat() * 320f;
            heartSpeed[i] = 52f + rng.nextFloat() * 48f;
        }
    }

    private void installInput() {
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                float wx = touchPoint.x;
                float wy = touchPoint.y;

                if (beat < BEAT_SUMMARY) {
                    if (skipRect.contains(wx, wy)) {
                        jumpToBeat(BEAT_SUMMARY);
                        return true;
                    }
                    advanceBeat();
                    return true;
                }

                if (playAgainRect.contains(wx, wy)) {
                    sound.stopAllMusic();
                    VictoryScreen.this.game.setScreen(new GameScreen(VictoryScreen.this.game));
                    return true;
                }
                if (isLeaderboardSupported() && leaderboardRect.contains(wx, wy)) {
                    sound.stopAllMusic();
                    VictoryScreen.this.game.setScreen(new LeaderboardScreen(VictoryScreen.this.game, true));
                    return true;
                }
                if (menuRect.contains(wx, wy)) {
                    sound.stopAllMusic();
                    VictoryScreen.this.game.setScreen(new MenuScreen(VictoryScreen.this.game));
                    return true;
                }
                return true;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.BACK) {
                    sound.stopAllMusic();
                    VictoryScreen.this.game.setScreen(new MenuScreen(VictoryScreen.this.game));
                    return true;
                }
                if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER) {
                    if (beat < BEAT_SUMMARY) {
                        advanceBeat();
                    } else {
                        sound.stopAllMusic();
                        VictoryScreen.this.game.setScreen(new GameScreen(VictoryScreen.this.game));
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private boolean isLeaderboardSupported() {
        return game.getLeaderboardService().isSupported();
    }

    private void advanceBeat() {
        if (beat < BEAT_SUMMARY) {
            jumpToBeat(beat + 1);
        }
    }

    private void jumpToBeat(int targetBeat) {
        beat = targetBeat;
        beatTime = 0f;
        if (beat == BEAT_SHOJI) {
            doorCloseProgress = 0f;
            doorSlamPlayed = false;
            sound.playOinkSound();
        } else if (beat == BEAT_SUMMARY) {
            doorCloseProgress = 1f;
            sound.playBonusSound();
        }
    }

    @Override
    public void show() {
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
        layoutButtons();
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, false);
        float worldW = viewport.getWorldWidth();
        safeLeft = UiText.safeInsetLeft(worldW, viewport.getScreenWidth());
        safeRight = UiText.safeInsetRight(worldW, viewport.getScreenWidth());
        lastWidth = width;
        lastHeight = height;
        lastInsetVersion = UiText.getHardwareInsetVersion();
        viewLeft = (GAME_WIDTH - worldW) * 0.5f;
        cam.position.set(GAME_WIDTH * 0.5f, GAME_HEIGHT * 0.5f, 0f);
        cam.update();
        layoutButtons();
    }

    private void layoutButtons() {
        float worldW = viewport.getWorldWidth();
        float rightEdge = viewLeft + worldW - safeRight;
        skipRect.set(rightEdge - 158f, 20f, 124f, 44f);

        float center = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float btnY = GAME_HEIGHT - 92f;
        float btnH = 58f;
        float gap = 18f;
        if (isLeaderboardSupported()) {
            float wPlay = 240f;
            float wLb = 248f;
            float wMenu = 184f;
            float totalW = wPlay + wLb + wMenu + 2f * gap;
            float x = center - totalW * 0.5f;
            playAgainRect.set(x, btnY, wPlay, btnH);
            leaderboardRect.set(x + wPlay + gap, btnY, wLb, btnH);
            menuRect.set(x + wPlay + wLb + 2f * gap, btnY, wMenu, btnH);
        } else {
            float wPlay = 264f;
            float wMenu = 220f;
            float totalW = wPlay + wMenu + gap;
            float x = center - totalW * 0.5f;
            playAgainRect.set(x, btnY, wPlay, btnH);
            leaderboardRect.set(0f, 0f, 0f, 0f);
            menuRect.set(x + wPlay + gap, btnY, wMenu, btnH);
        }
    }

    private void restoreFonts() {
        assets.fontDisplay.getData().setScale(1f);
        assets.fontDisplay.setColor(Color.WHITE);
        assets.fontUi.getData().setScale(1f);
        assets.fontUi.setColor(Color.WHITE);
    }

    @Override
    public void render(float delta) {
        if (lastInsetVersion != UiText.getHardwareInsetVersion() && lastWidth > 0 && lastHeight > 0) {
            updateLayout(lastWidth, lastHeight);
        }
        runTime += delta;
        beatTime += delta;

        if (beat < BEAT_SUMMARY && beatTime >= BEAT_DURATIONS[beat]) {
            advanceBeat();
        }
        if (beat == BEAT_SHOJI && doorCloseProgress < 1f) {
            doorCloseProgress = Math.min(1f, doorCloseProgress + delta * 1.45f);
            if (doorCloseProgress >= 1f && !doorSlamPlayed) {
                doorSlamPlayed = true;
                sound.playOinkSound();
            }
        }

        Gdx.gl.glClearColor(0.91f, 0.71f, 0.78f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        // Full-bleed Ken Burns Japan backdrop
        float zoom = 1.02f + 0.05f * (float) (0.5 + 0.5 * Math.sin(runTime * 0.35f));
        float panX = (float) Math.sin(runTime * 0.28f) * 20f;
        batcher.begin();
        batcher.enableBlending();
        drawCoverRegion(assets.japan, zoom, panX, 1f);
        batcher.end();

        // Falling sakura petals across full viewport width
        drawSakuraPetals(delta);

        if (beat == BEAT_ARRIVAL) {
            drawArrivalBeat();
            drawStoryChrome();
        } else if (beat == BEAT_SHOJI) {
            drawShojiBeat(delta);
            drawStoryChrome();
        } else {
            drawSummaryBeat();
        }
    }

    private void drawSakuraPetals(float delta) {
        float worldW = viewport.getWorldWidth();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(1f, 0.80f, 0.88f, 0.86f);
        for (int i = 0; i < PETAL_COUNT; i++) {
            petalY[i] += petalSpeed[i] * delta;
            petalX[i] -= 38f * delta;
            if (petalY[i] > GAME_HEIGHT + 12f) {
                petalY[i] = -12f;
                petalX[i] = viewLeft + rng.nextFloat() * worldW;
            }
            if (petalX[i] < viewLeft - 14f) {
                petalX[i] = viewLeft + worldW + 14f;
            }
            shapeRenderer.rect(petalX[i], petalY[i], 9f, 5f);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawArrivalBeat() {
        float worldW = viewport.getWorldWidth();
        float centerX = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float parlorW = 580f;
        float parlorH = 270f;
        float px = centerX - parlorW * 0.5f;
        float py = 354f;
        float sway = (float) Math.sin(runTime * 3.2f) * 5f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        // Parlor shadow + warm wooden interior
        shapeRenderer.setColor(0f, 0f, 0f, 0.42f);
        shapeRenderer.rect(px + 6f, py + 8f, parlorW, parlorH);
        shapeRenderer.setColor(0.32f, 0.14f, 0.16f, 0.94f);
        shapeRenderer.rect(px, py, parlorW, parlorH);
        // Crimson curved-style roof awning + gold trim
        shapeRenderer.setColor(0.84f, 0.19f, 0.27f, 1f);
        shapeRenderer.rect(px - 32f, py - 24f, parlorW + 64f, 50f);
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 1f);
        shapeRenderer.rect(px - 32f, py + 24f, parlorW + 64f, 4f);
        // Wooden porch floor
        shapeRenderer.setColor(0.46f, 0.26f, 0.15f, 1f);
        shapeRenderer.rect(px - 10f, py + parlorH - 22f, parlorW + 20f, 22f);
        // Hanging gold sign plaque
        shapeRenderer.setColor(0.14f, 0.08f, 0.10f, 0.96f);
        shapeRenderer.rect(centerX - 106f, py - 18f, 212f, 38f);
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 1f);
        shapeRenderer.rect(centerX - 106f, py + 18f, 212f, 3f);
        // Glowing red paper lanterns swaying gently
        shapeRenderer.setColor(1f, 0.42f, 0.36f, 0.30f);
        shapeRenderer.circle(px + 42f + sway, py + 76f, 36f, 18);
        shapeRenderer.circle(px + parlorW - 42f - sway, py + 76f, 36f, 18);
        shapeRenderer.setColor(1f, 0.28f, 0.32f, 1f);
        shapeRenderer.circle(px + 42f + sway, py + 76f, 22f, 16);
        shapeRenderer.circle(px + parlorW - 42f - sway, py + 76f, 22f, 16);
        shapeRenderer.setColor(1f, 0.86f, 0.34f, 1f);
        shapeRenderer.rect(px + 34f + sway, py + 52f, 16f, 4f);
        shapeRenderer.rect(px + 34f + sway, py + 96f, 16f, 4f);
        shapeRenderer.rect(px + parlorW - 50f - sway, py + 52f, 16f, 4f);
        shapeRenderer.rect(px + parlorW - 50f - sway, py + 96f, 16f, 4f);

        // Pink kimono robes & animated folding fans for the two geisha piggies
        float fanWave = (float) Math.sin(runTime * 5f) * 8f;
        shapeRenderer.setColor(0.96f, 0.44f, 0.66f, 1f);
        shapeRenderer.triangle(px + 364f, py + 186f, px + 322f, py + 144f + fanWave, px + 382f, py + 150f + fanWave);
        shapeRenderer.triangle(px + 474f, py + 182f, px + 432f, py + 140f - fanWave, px + 492f, py + 146f - fanWave);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Strutting Lorenzo approaching two welcoming geisha piggies
        float walkT = Interpolation.sine.apply(clamp01(beatTime / 2.8f));
        float lorX = lerp(px + 54f, px + 168f, walkT);
        float bob = (float) Math.abs(Math.sin(runTime * 7f)) * 8f;
        TextureRegion lorFrame = walkT < 0.99f ? assets.lorenzoRunAnim.getKeyFrame(runTime) : assets.lorenzo;

        batcher.begin();
        batcher.enableBlending();
        batcher.draw(lorFrame, lorX, py + 130f - bob, 94f, 122f);
        batcher.draw(assets.lorenzo, px + 412f, py + 132f + bob * 0.6f, -94f, 122f);
        batcher.draw(assets.lorenzo, px + 522f, py + 128f - bob * 0.6f, -94f, 122f);
        UiText.drawFitInRect(batcher, assets.fontDisplay, glyphLayout, L10n.t("victory.parlor_sign"),
                centerX - 106f, py - 18f, 212f, 38f, 8f, 0.56f,
                UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        batcher.end();

        drawTopCard(L10n.t("victory.arr.title"),
                L10n.t("victory.arr.l1"),
                L10n.t("victory.arr.l2"),
                1f, 0.80f, 0.88f);
    }

    private void drawShojiBeat(float delta) {
        float worldW = viewport.getWorldWidth();
        float centerX = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float t = Interpolation.pow2Out.apply(doorCloseProgress);
        boolean shaking = doorCloseProgress >= 0.99f;
        float shakeX = shaking ? (float) Math.sin(runTime * 40f) * 7.5f : 0f;
        float shakeY = shaking ? (float) Math.cos(runTime * 46f) * 4.5f : 0f;

        float parlorW = 580f;
        float parlorH = 274f;
        float px = centerX - parlorW * 0.5f + shakeX;
        float py = 350f + shakeY;
        float doorW = (parlorW * 0.5f) * t;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        // Parlor shadow + warm glowing interior behind doors
        shapeRenderer.setColor(0f, 0f, 0f, 0.42f);
        shapeRenderer.rect(px + 6f, py + 8f, parlorW, parlorH);
        shapeRenderer.setColor(1f, 0.62f, 0.72f, 1f);
        shapeRenderer.rect(px, py, parlorW, parlorH);
        // Sliding washi paper shoji doors
        shapeRenderer.setColor(0.98f, 0.94f, 0.86f, 0.98f);
        shapeRenderer.rect(px, py, doorW, parlorH);
        shapeRenderer.rect(px + parlorW - doorW, py, doorW, parlorH);
        // Wood lattice frames
        shapeRenderer.setColor(0.32f, 0.18f, 0.10f, 1f);
        shapeRenderer.rect(px - 32f, py - 24f, parlorW + 64f, 44f);
        for (int row = 0; row <= 4; row++) {
            float ry = py + row * (parlorH / 4f);
            shapeRenderer.rect(px, ry, doorW, 5f);
            shapeRenderer.rect(px + parlorW - doorW, ry, doorW, 5f);
        }
        shapeRenderer.rect(px + doorW - 6f, py, 6f, parlorH);
        shapeRenderer.rect(px + parlorW - doorW, py, 6f, parlorH);
        // Crimson & gold "DO NOT DISTURB!" hanging plaque
        float tagW = 186f;
        float tagH = 104f;
        float tagX = centerX - tagW * 0.5f + shakeX;
        float tagY = py + 84f + shakeY;
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 1f);
        shapeRenderer.rect(tagX - 3f, tagY - 3f, tagW + 6f, tagH + 6f);
        shapeRenderer.setColor(0.84f, 0.18f, 0.24f, 1f);
        shapeRenderer.rect(tagX, tagY, tagW, tagH);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();
        // Rising "<3" hearts from behind parlor roof
        assets.fontDisplay.getData().setScale(0.76f);
        assets.fontDisplay.setColor(1f, 0.32f, 0.44f, 0.96f);
        for (int i = 0; i < HEART_COUNT; i++) {
            heartY[i] -= heartSpeed[i] * delta;
            if (heartY[i] < 0f) {
                heartY[i] = 280f + rng.nextFloat() * 70f;
                heartX[i] = (rng.nextFloat() - 0.5f) * 520f;
            }
            float hy = py + 120f - (280f - heartY[i]);
            if (hy > 296f && hy < GAME_HEIGHT - 84f) {
                assets.fontDisplay.draw(batcher, "<3", centerX + heartX[i], hy);
            }
        }
        assets.fontDisplay.setColor(Color.WHITE);
        assets.fontDisplay.getData().setScale(1f);

        UiText.drawFitCentered(batcher, assets.fontDisplay, glyphLayout, L10n.t("victory.shoji.dnd1"), centerX + shakeX, tagY + 14f, tagW - 18f, 0.56f, 1f, 1f, 1f, 1f, false);
        UiText.drawFitCentered(batcher, assets.fontDisplay, glyphLayout, L10n.t("victory.shoji.dnd2"), centerX + shakeX, tagY + 54f, tagW - 18f, 0.56f, 1f, 0.90f, 0.42f, 1f, false);
        batcher.end();

        int phase = ((int) (runTime * 2.6f)) % 3;
        String gag = phase == 0 ? L10n.t("victory.shoji.gag1") : (phase == 1 ? L10n.t("victory.shoji.gag2") : L10n.t("victory.shoji.gag3"));
        drawTopCard(L10n.t("victory.shoji.title"),
                L10n.t("victory.shoji.l1"),
                gag,
                1f, 0.44f, 0.58f);
    }

    private void drawSummaryBeat() {
        float worldW = viewport.getWorldWidth();
        float centerX = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float safeW = worldW - safeLeft - safeRight;
        float cardW = Math.min(920f, safeW - 48f);
        float cardH = 496f;
        float cardX = centerX - cardW * 0.5f;
        float cardY = 82f;
        float headerH = 82f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        // Backdrop scrim
        shapeRenderer.setColor(0.05f, 0.06f, 0.12f, 0.58f);
        shapeRenderer.rect(viewLeft, 0f, worldW, GAME_HEIGHT);

        // Victory Certificate card shadow + navy body
        shapeRenderer.setColor(0f, 0f, 0f, 0.48f);
        shapeRenderer.rect(cardX + 6f, cardY + 8f, cardW, cardH);
        shapeRenderer.setColor(0.10f, 0.14f, 0.23f, 0.96f);
        shapeRenderer.rect(cardX, cardY, cardW, cardH);

        // Burgundy + gold header bar
        shapeRenderer.setColor(0.48f, 0.10f, 0.18f, 1f);
        shapeRenderer.rect(cardX, cardY, cardW, headerH);
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 1f);
        shapeRenderer.rect(cardX, cardY + headerH - 4f, cardW, 4f);
        shapeRenderer.rect(cardX, cardY + cardH - 4f, cardW, 4f);

        // CZ & JP flags flanking header
        float flagW = 72f;
        float flagH = 48f;
        float flagY = cardY + (headerH - flagH) * 0.5f - 2f;
        shapeRenderer.setColor(0f, 0f, 0f, 0.50f);
        shapeRenderer.rect(cardX + 22f, flagY - 2f, flagW + 4f, flagH + 4f);
        shapeRenderer.rect(cardX + cardW - flagW - 26f, flagY - 2f, flagW + 4f, flagH + 4f);
        CountryFlagRenderer.drawFlag(shapeRenderer, "czechia", cardX + 24f, flagY, flagW, flagH, 1f);
        CountryFlagRenderer.drawFlag(shapeRenderer, "japan", cardX + cardW - flagW - 24f, flagY, flagW, flagH, 1f);

        // Subtle divider inside stats grid
        shapeRenderer.setColor(0.24f, 0.30f, 0.44f, 0.72f);
        shapeRenderer.rect(centerX - 1f, cardY + 158f, 2f, 210f);

        // Highlight badge behind BEST / NEW BEST
        shapeRenderer.setColor(stats.isNewHighScore ? 0.14f : 0.16f, stats.isNewHighScore ? 0.34f : 0.22f, stats.isNewHighScore ? 0.22f : 0.32f, 0.92f);
        shapeRenderer.rect(cardX + 42f, cardY + 394f, cardW - 84f, 62f);
        shapeRenderer.setColor(stats.isNewHighScore ? 0.48f : 1f, stats.isNewHighScore ? 1f : 0.84f, stats.isNewHighScore ? 0.62f : 0.30f, 0.92f);
        shapeRenderer.rect(cardX + 42f, cardY + 394f, cardW - 84f, 3f);
        shapeRenderer.rect(cardX + 42f, cardY + 453f, cardW - 84f, 3f);

        // Bottom CTA pill buttons
        drawPillRect(playAgainRect, 0.14f, 0.52f, 0.28f, 0.98f, 0.50f, 1f, 0.66f);
        if (isLeaderboardSupported()) {
            drawPillRect(leaderboardRect, 0.18f, 0.25f, 0.38f, 0.98f, 1f, 0.84f, 0.30f);
        }
        drawPillRect(menuRect, 0.18f, 0.22f, 0.32f, 0.96f, 0.72f, 0.80f, 0.95f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        int mins = (int) (stats.durationSeconds / 60f);
        int secs = ((int) stats.durationSeconds) % 60;
        String timeStr = mins + "m " + (secs < 10 ? "0" : "") + secs + "s";
        float colW = (cardW - 108f) * 0.5f;
        float col1X = cardX + 38f;
        float col2X = centerX + 26f;
        float hover = (float) Math.sin(runTime * 5f) * 6f;

        batcher.begin();
        batcher.enableBlending();
        BitmapFont display = assets.fontDisplay;
        BitmapFont ui = assets.fontUi;
        UiText.drawFitCentered(batcher, display, glyphLayout, L10n.t("victory.sum.title"), centerX, cardY + 20f,
                cardW - 220f, 0.82f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("victory.sum.sub"), centerX, cardY + 102f,
                cardW - 60f, 0.64f, 0.92f, 0.95f, 1f, 1f, true);

        // Left column stats
        drawStatLine(L10n.t("victory.sum.distance"), stats.distanceKm + " / 9000 km", col1X, cardY + 168f, colW, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B);
        drawStatLine(L10n.t("victory.sum.countries"), stats.countriesCleared + " / 10", col1X, cardY + 236f, colW, 1f, 1f, 1f);
        drawStatLine(L10n.t("victory.sum.time"), timeStr, col1X, cardY + 304f, colW, UiText.SKY_R, UiText.SKY_G, UiText.SKY_B);

        // Right column stats
        drawStatLine(L10n.t("victory.sum.foods"), stats.foodsEaten + " (" + L10n.t("victory.sum.veg") + ": " + stats.malusesEaten + ")", col2X, cardY + 168f, colW, UiText.MINT_R, UiText.MINT_G, UiText.MINT_B);
        drawStatLine(L10n.t("victory.sum.specials"), String.valueOf(stats.specialsTriggered), col2X, cardY + 236f, colW, 1f, 0.80f, 0.88f);
        drawStatLine(L10n.t("victory.sum.final_lard"), String.valueOf(stats.finalLard), col2X, cardY + 304f, colW, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B);

        // Best / New Best banner
        if (stats.isNewHighScore) {
            UiText.drawFitCentered(batcher, display, glyphLayout, L10n.tf("victory.sum.new_best_fmt", stats.bestDistanceKm),
                    centerX, cardY + 404f, cardW - 120f, 0.68f, UiText.MINT_R, UiText.MINT_G, UiText.MINT_B, 1f, false);
        } else {
            UiText.drawFitCentered(batcher, display, glyphLayout, L10n.tf("victory.sum.best_fmt", stats.bestDistanceKm),
                    centerX, cardY + 404f, cardW - 120f, 0.64f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        }

        // Celebratory mini Lorenzo hovering near top-right corner of certificate
        batcher.draw(assets.lorenzoFlyAnim.getKeyFrame(runTime), cardX + cardW - 96f, cardY - 46f + hover, 68f, 88f);

        // Action buttons
        UiText.drawFitInRect(batcher, ui, glyphLayout, L10n.t("victory.sum.play_again"), playAgainRect, 12f, 0.60f, 1f, 1f, 1f, 1f, false);
        if (isLeaderboardSupported()) {
            UiText.drawFitInRect(batcher, ui, glyphLayout, L10n.t("victory.sum.leaderboards"), leaderboardRect, 12f, 0.54f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        }
        UiText.drawFitInRect(batcher, ui, glyphLayout, L10n.t("victory.sum.menu"), menuRect, 12f, 0.60f, 1f, 1f, 1f, 1f, false);
        restoreFonts();
        batcher.end();
    }

    private void drawStatLine(String label, String value, float x, float y, float maxW, float vr, float vg, float vb) {
        String text = label + " " + value;
        UiText.drawFitLeft(batcher, assets.fontUi, glyphLayout, text, x, y, maxW, 0.62f, vr, vg, vb, 1f, true);
    }

    private void drawTopCard(String title, String line1, String line2, float r, float g, float b) {
        float worldW = viewport.getWorldWidth();
        float centerX = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float cardW = Math.min(1060f, worldW - safeLeft - safeRight - 36f);
        float cardH = 228f;
        float cardX = centerX - cardW * 0.5f;
        float cardY = 76f;
        float maxTextW = cardW - 44f;
        float progress = (beat >= 0 && beat < BEAT_DURATIONS.length)
                ? clamp01(beatTime / BEAT_DURATIONS[beat])
                : 1f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0f, 0f, 0f, 0.45f);
        shapeRenderer.rect(cardX + 4f, cardY + 6f, cardW, cardH);
        shapeRenderer.setColor(UiText.CARD_BG_R, UiText.CARD_BG_G, UiText.CARD_BG_B, UiText.CARD_BG_A);
        shapeRenderer.rect(cardX, cardY, cardW, cardH);
        shapeRenderer.setColor(r, g, b, 0.96f);
        shapeRenderer.rect(cardX, cardY, cardW, 5f);
        // Live reading progress bar along bottom edge
        shapeRenderer.setColor(0.20f, 0.24f, 0.34f, 0.88f);
        shapeRenderer.rect(cardX, cardY + cardH - 6f, cardW, 6f);
        shapeRenderer.setColor(r, g, b, 0.96f);
        shapeRenderer.rect(cardX, cardY + cardH - 6f, cardW * progress, 6f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();
        UiText.drawFitCentered(batcher, assets.fontDisplay, glyphLayout, title, centerX, cardY + 24f, maxTextW, 0.92f, r, g, b, 1f, false);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, line1, centerX, cardY + 102f, maxTextW, 0.74f, UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 1f, true);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, line2, centerX, cardY + 158f, maxTextW, 0.74f, 1f, 0.92f, 0.72f, 1f, true);
        batcher.end();
    }

    private void drawStoryChrome() {
        float worldW = viewport.getWorldWidth();
        float center = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        UiText.drawRoundedPill(shapeRenderer, skipRect.x, skipRect.y, skipRect.width, skipRect.height,
                0.08f, 0.12f, 0.22f, 0.94f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.95f);

        float dotsY = GAME_HEIGHT - 42f;
        float dotSpacing = 28f;
        float dotsStartX = center - ((TOTAL_BEATS - 1) * dotSpacing) * 0.5f;
        shapeRenderer.setColor(UiText.CARD_BG_R, UiText.CARD_BG_G, UiText.CARD_BG_B, 0.88f);
        UiText.fillRoundRect(shapeRenderer, center - 175f, GAME_HEIGHT - 84f, 350f, 70f, 12f);
        for (int i = 0; i < TOTAL_BEATS; i++) {
            float dx = dotsStartX + i * dotSpacing;
            if (i == beat) {
                shapeRenderer.setColor(1f, 0.86f, 0.30f, 1f);
                shapeRenderer.circle(dx, dotsY + 12f, 8f, 14);
            } else if (i < beat) {
                shapeRenderer.setColor(0.45f, 0.94f, 0.58f, 0.95f);
                shapeRenderer.circle(dx, dotsY + 12f, 6f, 12);
            } else {
                shapeRenderer.setColor(0.55f, 0.60f, 0.70f, 0.80f);
                shapeRenderer.circle(dx, dotsY + 12f, 6f, 12);
            }
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();
        UiText.drawFitInRect(batcher, assets.fontUi, glyphLayout, L10n.t("intro.chrome.skip"), skipRect, 10f, 0.50f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, L10n.t("intro.chrome.advance"), center, GAME_HEIGHT - 74f, 320f, 0.50f,
                UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 1f, false);
        batcher.end();
    }

    private void drawPillRect(Rectangle rect, float r, float g, float b, float a,
                              float br, float bg, float bb) {
        shapeRenderer.setColor(br, bg, bb, 0.96f);
        shapeRenderer.rect(rect.x - 2f, rect.y - 2f, rect.width + 4f, rect.height + 4f);
        shapeRenderer.setColor(r, g, b, a);
        shapeRenderer.rect(rect.x, rect.y, rect.width, rect.height);
    }

    private void drawCoverRegion(TextureRegion reg, float zoom, float panX, float alpha) {
        float worldW = viewport.getWorldWidth();
        float scale = Math.max(worldW / reg.getRegionWidth(), GAME_HEIGHT / reg.getRegionHeight()) * zoom;
        float w = reg.getRegionWidth() * scale;
        float h = reg.getRegionHeight() * scale;
        batcher.setColor(1f, 1f, 1f, alpha);
        batcher.draw(reg, viewLeft + (worldW - w) * 0.5f + panX, (GAME_HEIGHT - h) * 0.5f, w, h);
        batcher.setColor(Color.WHITE);
    }

    private void drawFitCenteredShadow(BitmapFont font, String text, float centerX, float y, float maxW,
                                       float scale, float r, float g, float b, float shadowOffset) {
        font.getData().setScale(scale);
        glyphLayout.setText(font, text);
        if (glyphLayout.width > maxW && maxW > 1f) {
            font.getData().setScale(scale * (maxW / glyphLayout.width));
            glyphLayout.setText(font, text);
        }
        float x = centerX - glyphLayout.width * 0.5f;
        font.setColor(0f, 0f, 0f, 0.68f);
        font.draw(batcher, text, x + shadowOffset, y + shadowOffset);
        font.setColor(r, g, b, 1f);
        font.draw(batcher, text, x, y);
    }

    private void drawFitInRect(BitmapFont font, String text, Rectangle rect,
                               float scale, float r, float g, float b) {
        font.getData().setScale(scale);
        glyphLayout.setText(font, text);
        float maxW = rect.width - 20f;
        if (glyphLayout.width > maxW && maxW > 1f) {
            font.getData().setScale(scale * (maxW / glyphLayout.width));
            glyphLayout.setText(font, text);
        }
        float tx = rect.x + (rect.width - glyphLayout.width) * 0.5f;
        float ty = rect.y + (rect.height - glyphLayout.height) * 0.5f;
        font.setColor(0f, 0f, 0f, 0.55f);
        font.draw(batcher, text, tx + 1.5f, ty + 1.5f);
        font.setColor(r, g, b, 1f);
        font.draw(batcher, text, tx, ty);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }

    @Override
    public void resize(int width, int height) {
        updateLayout(width, height);
    }

    @Override
    public void hide() {
        sound.stopAllMusic();
        restoreFonts();
    }

    @Override
    public void pause() {
        sound.pauseAllMusic();
    }

    @Override
    public void resume() {
        sound.resumeAllMusic();
    }

    @Override
    public void dispose() {
        sound.stopAllMusic();
        restoreFonts();
        if (batcher != null) batcher.dispose();
        if (shapeRenderer != null) shapeRenderer.dispose();
    }

}
