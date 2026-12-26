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
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.SoundController;
import com.vocom.Helpers.TweenTimeline;
import com.vocom.Journey.RunStats;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.UI.Button;

/**
 * Japan Victory Ending: "The Geisha Piggy Paradise" (PG cartoon slapstick gag).
 * Beat 1: Arrival outside the Oink-Ya Geisha Parlor with collage geisha piggies.
 * Beat 2: Shoji paper doors slide shut ("DO NOT DISTURB"), shake with floating <3 hearts & "OINK!" gags.
 * Beat 3: Mission Accomplished summary card with Play Again & Menu buttons.
 */
public class VictoryScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;
    private static final float BTN_SCALE = 1.3f;
    private static final int PETAL_COUNT = 26;
    private static final int HEART_COUNT = 10;

    private final LorenzoGame game;
    private final GameAssets assets;
    private final SoundController sound;
    private final RunStats stats;

    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final Vector2 touchPoint = new Vector2();
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private float viewLeft = 0f;

    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;
    private TweenTimeline timeline;

    private Sprite japanBg;
    private Button playAgainButton;
    private Button menuButton;

    private int beat = 0; // 0 = arrival, 1 = shoji doors closed & shaking, 2 = stats summary
    private float runTime = 0f;
    private float doorCloseProgress = 0f;

    private final Random rng = new Random();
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
        setupTimeline();
        sound.startCountryMusic("data/music_japan.mp3");
        sound.playBorderSound();

        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                int wx = (int) touchPoint.x;
                int wy = (int) touchPoint.y;

                if (beat < 2) {
                    advanceBeat();
                    return true;
                }
                if (playAgainButton != null && (playAgainButton.isTouchDown(wx, wy) || playAgainButton.isClicked(wx, wy))) {
                    sound.stopAllMusic();
                    VictoryScreen.this.game.setScreen(new GameScreen(VictoryScreen.this.game));
                    return true;
                }
                if (menuButton != null && (menuButton.isTouchDown(wx, wy) || menuButton.isClicked(wx, wy))) {
                    sound.stopAllMusic();
                    VictoryScreen.this.game.setScreen(new MenuScreen(VictoryScreen.this.game));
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
                if (playAgainButton != null) playAgainButton.isTouchUp(wx, wy);
                if (menuButton != null) menuButton.isTouchUp(wx, wy);
                return false;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.BACK) {
                    sound.stopAllMusic();
                    VictoryScreen.this.game.setScreen(new MenuScreen(VictoryScreen.this.game));
                    return true;
                }
                return false;
            }
        });
    }

    private void advanceBeat() {
        beat++;
        if (beat == 1) {
            doorCloseProgress = 1f;
            sound.playOinkSound();
        } else if (beat == 2) {
            sound.playOinkSound();
        }
    }

    private void initParticles() {
        for (int i = 0; i < PETAL_COUNT; i++) {
            petalX[i] = rng.nextFloat() * GAME_WIDTH;
            petalY[i] = rng.nextFloat() * GAME_HEIGHT;
            petalSpeed[i] = 35f + rng.nextFloat() * 45f;
        }
        for (int i = 0; i < HEART_COUNT; i++) {
            heartX[i] = 280f + rng.nextFloat() * 400f;
            heartY[i] = 260f + rng.nextFloat() * 200f;
            heartSpeed[i] = 45f + rng.nextFloat() * 40f;
        }
    }

    private void setupTimeline() {
        timeline = new TweenTimeline()
                .delay(4.2f)
                .call(new Runnable() {
                    @Override
                    public void run() {
                        if (beat < 1) {
                            beat = 1;
                            sound.playOinkSound();
                        }
                    }
                })
                .delay(4.5f)
                .call(new Runnable() {
                    @Override
                    public void run() {
                        if (beat < 2) {
                            beat = 2;
                            sound.playOinkSound();
                        }
                    }
                });
    }

    @Override
    public void show() {
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();

        japanBg = new Sprite(assets.japan);
        float btnW = assets.buttonUp.getRegionWidth() * BTN_SCALE;
        float btnH = assets.buttonUp.getRegionHeight() * BTN_SCALE;
        playAgainButton = new Button(GAME_WIDTH / 2f - btnW - 22f, 598f, btnW, btnH, assets.buttonUp, assets.buttonDown);
        menuButton = new Button(GAME_WIDTH / 2f + 22f, 598f, btnW, btnH, assets.buttonUp, assets.buttonDown);
        layoutBackground();
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, false);
        float worldW = viewport.getWorldWidth();
        viewLeft = (GAME_WIDTH - worldW) * 0.5f;
        cam.position.set(GAME_WIDTH * 0.5f, GAME_HEIGHT * 0.5f, 0f);
        cam.update();
        layoutBackground();
    }

    private void layoutBackground() {
        if (japanBg == null) {
            return;
        }
        float worldW = viewport.getWorldWidth();
        float scale = Math.max(worldW / japanBg.getRegionWidth(), GAME_HEIGHT / japanBg.getRegionHeight());
        float bgW = japanBg.getRegionWidth() * scale;
        float bgH = japanBg.getRegionHeight() * scale;
        japanBg.setBounds(viewLeft + (worldW - bgW) * 0.5f, (GAME_HEIGHT - bgH) * 0.5f, bgW, bgH);
    }

    private void restoreFonts() {
        assets.fontUpheaval.getData().setScale(1f);
        assets.fontUpheaval.setColor(Color.WHITE);
        assets.fontUpheavalRed.getData().setScale(1f);
        assets.fontUpheavalRed.setColor(Color.WHITE);
        assets.fontUpheavalGreen.getData().setScale(1f);
        assets.fontUpheavalGreen.setColor(Color.WHITE);
        assets.fontUpheavalGray.getData().setScale(1f);
        assets.fontUpheavalGray.setColor(Color.WHITE);
    }

    private void drawCentered(BitmapFont font, String text, float y) {
        glyphLayout.setText(font, text);
        font.draw(batcher, text, (GAME_WIDTH - glyphLayout.width) * 0.5f, y);
    }

    private void drawButtonLabel(BitmapFont font, String text, Button btn) {
        glyphLayout.setText(font, text);
        float tx = btn.getX() + (btn.getWidth() - glyphLayout.width) * 0.5f;
        float ty = btn.getY() + (btn.getHeight() - glyphLayout.height) * 0.5f;
        font.setColor(0f, 0f, 0f, 0.45f);
        font.draw(batcher, text, tx + 2f, ty + 2f);
        font.setColor(Color.WHITE);
        font.draw(batcher, text, tx, ty);
    }

    @Override
    public void render(float delta) {
        runTime += delta;
        timeline.update(delta);
        if (beat == 1 && doorCloseProgress < 1f) {
            doorCloseProgress = Math.min(1f, doorCloseProgress + delta * 1.8f);
        }

        Gdx.gl.glClearColor(0.91f, 0.71f, 0.78f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        batcher.setProjectionMatrix(cam.combined);
        shapeRenderer.setProjectionMatrix(cam.combined);

        // Background castle photo
        batcher.begin();
        japanBg.draw(batcher);
        batcher.end();

        // Falling sakura petals
        drawSakuraPetals(delta);

        if (beat == 0) {
            drawArrivalBeat();
        } else if (beat == 1) {
            drawShojiDoorBeat(delta);
        } else {
            drawSummaryBeat();
        }
    }

    private void drawSakuraPetals(float delta) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(1f, 0.80f, 0.88f, 0.85f);
        float worldW = viewport.getWorldWidth();
        for (int i = 0; i < PETAL_COUNT; i++) {
            petalY[i] += petalSpeed[i] * delta;
            petalX[i] -= 30f * delta;
            if (petalY[i] > GAME_HEIGHT) {
                petalY[i] = -8f;
                petalX[i] = viewLeft + rng.nextFloat() * worldW;
            }
            if (petalX[i] < viewLeft - 10f) {
                petalX[i] = viewLeft + worldW + 8f;
            }
            shapeRenderer.rect(petalX[i], petalY[i], 8f, 5f);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawArrivalBeat() {
        // Parlor awning & warm lanterns
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.32f, 0.14f, 0.16f, 0.92f);
        shapeRenderer.rect(190f, 150f, 580f, 380f);
        shapeRenderer.setColor(0.85f, 0.22f, 0.30f, 1f);
        shapeRenderer.rect(160f, 130f, 640f, 56f);
        // Glowing paper lanterns
        shapeRenderer.setColor(1f, 0.35f, 0.40f, 1f);
        shapeRenderer.circle(235f, 225f, 24f, 14);
        shapeRenderer.circle(725f, 225f, 24f, 14);
        // Pink kimono fans / robes for geisha piggies (collage humor!)
        shapeRenderer.setColor(0.95f, 0.42f, 0.62f, 1f);
        shapeRenderer.triangle(620f, 435f, 580f, 385f, 645f, 395f);
        shapeRenderer.triangle(510f, 445f, 470f, 395f, 535f, 405f);
        shapeRenderer.end();

        // Dark translucent caption scrim over bright Japan photo
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.06f, 0.04f, 0.10f, 0.72f);
        shapeRenderer.rect(120f, 540f, 720f, 152f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        float bob = (float) Math.sin(runTime * 6f) * 6f;
        batcher.begin();
        // Lorenzo struts in from left; two geisha piggies greet from right (horizontally flipped)
        batcher.draw(assets.lorenzoRunAnim.getKeyFrame(runTime), 270f, 360f + bob, 96f, 124f);
        batcher.draw(assets.lorenzo, 640f, 365f - bob, -96f, 124f);
        batcher.draw(assets.lorenzo, 745f, 355f + bob, -96f, 124f);

        assets.fontUpheaval.setColor(1f, 0.95f, 0.85f, 1f);
        assets.fontUpheaval.getData().setScale(1.45f);
        drawCentered(assets.fontUpheaval, "OINK-YA GEISHA PARLOR", 142f);
        assets.fontUpheaval.getData().setScale(1.25f);
        drawCentered(assets.fontUpheaval, "9,000 KM FLOWN! AT LAST - JAPAN!", 556f);
        drawCentered(assets.fontUpheaval, "EASTERN REALM OF MASSIVE PIG RESPECT!", 598f);
        assets.fontUpheaval.getData().setScale(1.1f);
        drawCentered(assets.fontUpheaval, "(TAP TO CONTINUE)", 660f);
        assets.fontUpheaval.getData().setScale(1f);
        assets.fontUpheaval.setColor(Color.WHITE);
        batcher.end();
    }

    private void drawShojiDoorBeat(float delta) {
        float t = Interpolation.pow2Out.apply(doorCloseProgress);
        float shakeX = (doorCloseProgress >= 0.99f) ? (float) Math.sin(runTime * 38f) * 7f : 0f;
        float shakeY = (doorCloseProgress >= 0.99f) ? (float) Math.cos(runTime * 44f) * 4f : 0f;

        float doorW = 290f * t;
        float leftX = 190f + shakeX;
        float rightX = 770f - doorW + shakeX;
        float topY = 150f + shakeY;

        shapeRenderer.begin(ShapeType.Filled);
        // Parlor warm interior glow behind doors
        shapeRenderer.setColor(1f, 0.60f, 0.68f, 1f);
        shapeRenderer.rect(190f + shakeX, topY, 580f, 380f);
        // Sliding shoji washi paper panels
        shapeRenderer.setColor(0.98f, 0.94f, 0.86f, 0.97f);
        shapeRenderer.rect(leftX, topY, doorW, 380f);
        shapeRenderer.rect(rightX, topY, doorW, 380f);
        // Wood lattice frames
        shapeRenderer.setColor(0.32f, 0.18f, 0.10f, 1f);
        shapeRenderer.rect(160f + shakeX, 130f + shakeY, 640f, 40f);
        for (int row = 0; row <= 4; row++) {
            float ry = topY + row * 95f;
            shapeRenderer.rect(leftX, ry, doorW, 6f);
            shapeRenderer.rect(rightX, ry, doorW, 6f);
        }
        shapeRenderer.rect(leftX + doorW - 6f, topY, 6f, 380f);
        shapeRenderer.rect(rightX, topY, 6f, 380f);
        // "DO NOT DISTURB" hanging tag
        shapeRenderer.setColor(0.86f, 0.20f, 0.25f, 1f);
        shapeRenderer.rect(405f + shakeX, 270f + shakeY, 150f, 118f);
        shapeRenderer.end();

        // Dark translucent caption scrim over bottom captions
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.06f, 0.04f, 0.10f, 0.72f);
        shapeRenderer.rect(190f, 540f, 580f, 150f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        // Floating "<3" hearts and cheeky captions
        assets.fontUpheavalRed.getData().setScale(1.55f);
        for (int i = 0; i < HEART_COUNT; i++) {
            heartY[i] -= heartSpeed[i] * delta;
            if (heartY[i] < 60f) {
                heartY[i] = 430f + rng.nextFloat() * 70f;
                heartX[i] = 240f + rng.nextFloat() * 480f;
            }
            assets.fontUpheavalRed.draw(batcher, "<3", heartX[i], heartY[i]);
        }
        assets.fontUpheavalRed.getData().setScale(1f);

        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.getData().setScale(1.1f);
        glyphLayout.setText(assets.fontUpheaval, "DO NOT");
        assets.fontUpheaval.draw(batcher, "DO NOT", 480f - glyphLayout.width * 0.5f + shakeX, 294f + shakeY);
        glyphLayout.setText(assets.fontUpheaval, "DISTURB!");
        assets.fontUpheaval.draw(batcher, "DISTURB!", 480f - glyphLayout.width * 0.5f + shakeX, 334f + shakeY);

        int phase = ((int) (runTime * 3.5f)) % 3;
        String oink = phase == 0 ? "OINK!!" : (phase == 1 ? "OINK! OINK!" : "SQUEAL!!");
        assets.fontUpheaval.getData().setScale(1.85f);
        glyphLayout.setText(assets.fontUpheaval, oink);
        assets.fontUpheaval.draw(batcher, oink, (GAME_WIDTH - glyphLayout.width) * 0.5f - shakeX, 552f);
        assets.fontUpheaval.getData().setScale(1.1f);
        drawCentered(assets.fontUpheaval, "(TAP TO CONTINUE)", 660f);
        assets.fontUpheaval.getData().setScale(1f);
        batcher.end();
    }

    private void drawSummaryBeat() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.08f, 0.05f, 0.10f, 0.84f);
        shapeRenderer.rect(100f, 62f, 760f, 504f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        int mins = (int) (stats.durationSeconds / 60f);
        int secs = ((int) stats.durationSeconds) % 60;
        String timeStr = mins + "M " + (secs < 10 ? "0" : "") + secs + "S";

        batcher.begin();
        assets.fontUpheaval.setColor(1f, 0.88f, 0.45f, 1f);
        assets.fontUpheaval.getData().setScale(1.65f);
        drawCentered(assets.fontUpheaval, "MISSION ACCOMPLISHED!", 90f);
        assets.fontUpheaval.setColor(Color.WHITE);
        assets.fontUpheaval.getData().setScale(1.2f);
        drawCentered(assets.fontUpheaval, "LORENZO NEVER LOOKED BACK.", 148f);

        assets.fontUpheaval.getData().setScale(1.3f);
        assets.fontUpheaval.draw(batcher, "DISTANCE:   " + stats.distanceKm + " / 9000 KM", 150f, 214f);
        assets.fontUpheaval.draw(batcher, "COUNTRIES:  " + stats.countriesCleared + " / 10", 150f, 262f);
        assets.fontUpheaval.draw(batcher, "FOODS:      " + stats.foodsEaten + " (VEG: " + stats.malusesEaten + ")", 150f, 310f);
        assets.fontUpheaval.draw(batcher, "SPECIALS:   " + stats.specialsTriggered, 150f, 358f);
        assets.fontUpheaval.draw(batcher, "FINAL LARD: " + stats.finalLard, 150f, 406f);
        assets.fontUpheaval.draw(batcher, "TIME:       " + timeStr, 150f, 454f);
        if (stats.isNewHighScore) {
            assets.fontUpheavalGreen.getData().setScale(1.35f);
            drawCentered(assets.fontUpheavalGreen, "NEW BEST: " + stats.bestDistanceKm + " KM!", 506f);
            assets.fontUpheavalGreen.getData().setScale(1f);
        }

        playAgainButton.draw(batcher);
        menuButton.draw(batcher);
        assets.fontUpheavalGray.getData().setScale(1.45f);
        drawButtonLabel(assets.fontUpheavalGray, "PLAY AGAIN", playAgainButton);
        drawButtonLabel(assets.fontUpheavalGray, "MENU", menuButton);
        assets.fontUpheavalGray.getData().setScale(1f);

        assets.fontUpheaval.getData().setScale(1f);
        batcher.end();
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
