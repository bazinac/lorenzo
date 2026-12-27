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
import com.vocom.GameObjects.Food;
import com.vocom.GameWorld.CountryFlagRenderer;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.SoundController;
import com.vocom.Helpers.UiText;
import com.vocom.Lorenzo.LorenzoGame;

/**
 * Animated 6-beat comic story (~26s total, tap to advance) preserving the full
 * Lorenzo origin story, followed by the visual 3-panel HOW TO PLAY tutorial.
 */
public class IntroScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;

    private static final int BEAT_FARM = 0;
    private static final int BEAT_MUTATION = 1;
    private static final int BEAT_INSTINCTS = 2;
    private static final int BEAT_ESCAPE = 3;
    private static final int BEAT_JOURNEY = 4;
    private static final int BEAT_JAPAN = 5;
    private static final int BEAT_TUTORIAL = 6;
    private static final int TOTAL_BEATS = 7;

    public enum Mode {
        FIRST_LAUNCH,
        FIRST_PLAY,
        STORY_ONLY,
        TUTORIAL_ONLY
    }

    private static final float INPUT_GUARD_SEC = 0.35f;

    private static final float[] BEAT_DURATIONS = { 6.8f, 6.8f, 5.6f, 5.6f, 5.8f, 6.2f };

    private static final int RAIN_COUNT = 26;
    private static final int PETAL_COUNT = 26;
    private static final int PUFF_COUNT = 10;

    public static final String[] UI_STRINGS = {
        "SWINERY IN LETY",
        "SAD LIFE WITH TRAGIC HISTORY.",
        "PIGGIES HERE HAVE NO FUTURE.",
        "EVEN THE RAINBOW HAS NO COLOR.",
        "MUTATION C.2284DEL4",
        "ONE PIG, LORENZO, HAS A CHANCE",
        "FOR A BETTER LIFE. RARE MUTATION",
        "C.2284DEL4 GAVE HIM REAL WINGS!",
        "C.2284DEL4!",
        "SWINISH INSTINCTS",
        "DRIVEN BY HIS SWINISH INSTINCTS,",
        "OUR HERO WAITS PATIENTLY",
        "FOR HIS CHANCE TO ESCAPE...",
        "CLEAR SKIES AT DAWN",
        "ONE CLEAR MORNING,",
        "HE SPREADS HIS LITTLE WINGS",
        "AND HIS JOURNEY BEGINS!",
        "9,000 KM AHEAD",
        "QUITE A LOT FOR A LITTLE",
        "GRUNTY AERONAUT! 10 COUNTRIES",
        "TO CROSS. DESTINATION IS...",
        "???",
        "JAPAN!",
        "THE EASTERN REALM WHERE",
        "THEY TREAT PIGS WITH",
        "MASSIVE RESPECT!",
        "HOW TO PLAY",
        "TUTORIAL",
        "SKIP >>",
        "TAP TO ADVANCE",
        "QUICK GUIDE BEFORE TAKEOFF",
        "1. JUMP & FLAP",
        "JUMP!",
        "TAP CLOUD: FREE JUMP",
        "AIR TAP: FLAP (-3, -4, -5...)",
        "LAND TO RESET COST!",
        "2. EAT FAT = FUEL!",
        "EAT FAT = +LARD!",
        "DODGE VEG = -LARD!",
        "0 LARD = GAME OVER!",
        "3. CLOUDS & DRINKS",
        "DRINKS = POWER-UPS!",
        "GOLD ^: FREE BOUNCE",
        "CRACKED: JUMP FAST",
        "PURPLE ?: FAKE!",
        "4 LANDINGS = +4 LARD",
        "REPLAY STORY",
        "WATCH STORY",
        "LET'S FLY!",
        "GOT IT!"
    };

    private final LorenzoGame game;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private final SoundController sound;
    private final Mode mode;

    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final Vector2 touchPoint = new Vector2();
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private final TextureRegion lardFill = new TextureRegion();
    private final Random rng = new Random(1337L);

    private final Rectangle howToRect = new Rectangle();
    private final Rectangle skipRect = new Rectangle();
    private final Rectangle replayRect = new Rectangle();
    private final Rectangle startRect = new Rectangle();

    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;

    private float viewLeft = 0f;
    private float safeLeft = 0f;
    private float safeRight = 0f;
    private int lastInsetVersion = -1;
    private int lastWidth = 0;
    private int lastHeight = 0;

    private int beat = BEAT_FARM;
    private float beatTime = 0f;
    private float runTime = 0f;

    private final float[] rainX = new float[RAIN_COUNT];
    private final float[] rainY = new float[RAIN_COUNT];
    private final float[] rainSpeed = new float[RAIN_COUNT];

    private final float[] petalX = new float[PETAL_COUNT];
    private final float[] petalY = new float[PETAL_COUNT];
    private final float[] petalSpeed = new float[PETAL_COUNT];

    public IntroScreen(LorenzoGame game, boolean introOnly) {
        this(game, introOnly ? Mode.STORY_ONLY : Mode.FIRST_PLAY);
    }

    public IntroScreen(LorenzoGame game, boolean introOnly, boolean startAtTutorial) {
        this(game, startAtTutorial ? Mode.TUTORIAL_ONLY : (introOnly ? Mode.STORY_ONLY : Mode.FIRST_PLAY));
    }

    public IntroScreen(LorenzoGame game, Mode mode) {
        this.game = game;
        this.assets = game.getAssets();
        this.prefs = game.getPrefs();
        this.mode = mode != null ? mode : Mode.FIRST_PLAY;
        this.beat = (this.mode == Mode.TUTORIAL_ONLY) ? BEAT_TUTORIAL : BEAT_FARM;

        sound = new SoundController(assets, prefs.isSoundEnabled());
        sound.startLittleFaith();

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        initParticles();
        installInput();
    }

    private void initParticles() {
        for (int i = 0; i < RAIN_COUNT; i++) {
            rainX[i] = rng.nextFloat() * 1400f - 200f;
            rainY[i] = rng.nextFloat() * GAME_HEIGHT;
            rainSpeed[i] = 480f + rng.nextFloat() * 240f;
        }
        for (int i = 0; i < PETAL_COUNT; i++) {
            petalX[i] = rng.nextFloat() * 1400f - 200f;
            petalY[i] = rng.nextFloat() * GAME_HEIGHT;
            petalSpeed[i] = 45f + rng.nextFloat() * 55f;
        }
    }

    private void installInput() {
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (runTime < INPUT_GUARD_SEC) {
                    return true;
                }
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                float wx = touchPoint.x;
                float wy = touchPoint.y;

                if (beat < BEAT_TUTORIAL) {
                    if (skipRect.contains(wx, wy)) {
                        skipIntro();
                        return true;
                    }
                    if (howToRect.contains(wx, wy)) {
                        jumpToBeat(BEAT_TUTORIAL);
                        return true;
                    }
                    advanceBeat();
                    return true;
                }

                if (replayRect.contains(wx, wy)) {
                    jumpToBeat(BEAT_FARM);
                    return true;
                }
                if (startRect.contains(wx, wy)) {
                    prefs.setIntroPlayed(true);
                    finishIntro();
                    return true;
                }
                return true;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (runTime < INPUT_GUARD_SEC) {
                    return true;
                }
                if (keycode == Input.Keys.BACK) {
                    returnToMenu();
                    return true;
                }
                if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER) {
                    if (beat < BEAT_TUTORIAL) {
                        advanceBeat();
                    } else {
                        prefs.setIntroPlayed(true);
                        finishIntro();
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private void advanceBeat() {
        if (beat < BEAT_JAPAN) {
            jumpToBeat(beat + 1);
        } else if (beat == BEAT_JAPAN) {
            if (mode == Mode.STORY_ONLY) {
                prefs.setIntroPlayed(true);
                finishIntro();
            } else {
                jumpToBeat(BEAT_TUTORIAL);
            }
        }
    }

    private void jumpToBeat(int targetBeat) {
        beat = targetBeat;
        beatTime = 0f;
        if (beat == BEAT_FARM || beat == BEAT_MUTATION || beat == BEAT_TUTORIAL) {
            sound.playOinkSound();
        } else if (beat == BEAT_ESCAPE) {
            sound.playFlySound();
        } else if (beat == BEAT_JAPAN) {
            sound.playBonusSound();
        }
    }

    private void finishIntro() {
        sound.stopLittleFaith();
        restoreFonts();
        if (mode == Mode.FIRST_PLAY) {
            game.setScreen(new GameScreen(game));
        } else {
            game.setScreen(new MenuScreen(game));
        }
    }

    public void skipIntro() {
        prefs.setIntroPlayed(true);
        finishIntro();
    }

    public void returnToMenu() {
        if (mode == Mode.FIRST_LAUNCH) {
            prefs.setIntroPlayed(true);
        }
        sound.stopLittleFaith();
        restoreFonts();
        game.setScreen(new MenuScreen(game));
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
        howToRect.set(skipRect.x - 178f, 20f, 166f, 44f);

        float usableCenter = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        replayRect.set(usableCenter - 266f, GAME_HEIGHT - 84f, 232f, 58f);
        startRect.set(usableCenter - 12f, GAME_HEIGHT - 84f, 278f, 58f);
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

        if (beat < BEAT_TUTORIAL && beatTime >= BEAT_DURATIONS[beat]) {
            advanceBeat();
        }

        Gdx.gl.glClearColor(0.10f, 0.14f, 0.22f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        switch (beat) {
            case BEAT_FARM:
                drawBeatFarm(delta);
                break;
            case BEAT_MUTATION:
                drawBeatMutation();
                break;
            case BEAT_INSTINCTS:
                drawBeatInstincts();
                break;
            case BEAT_ESCAPE:
                drawBeatEscape();
                break;
            case BEAT_JOURNEY:
                drawBeatJourney();
                break;
            case BEAT_JAPAN:
                drawBeatJapan(delta);
                break;
            default:
                drawBeatTutorial();
                break;
        }

        if (beat < BEAT_TUTORIAL) {
            drawStoryChrome();
        }
    }

    private void drawBeatFarm(float delta) {
        float worldW = viewport.getWorldWidth();
        float p = clamp01(beatTime / BEAT_DURATIONS[BEAT_FARM]);
        float zoom = 1.0f + 0.08f * p;

        // Moody grey sky + colorless rainbow + Lety farm backdrop
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.50f, 0.54f, 0.59f, 1f);
        shapeRenderer.rect(viewLeft, 0f, worldW, GAME_HEIGHT);
        shapeRenderer.end();

        batcher.begin();
        batcher.enableBlending();
        drawCoverRegion(assets.rainbow, zoom, 0f, 0.62f);
        drawBottomCoverRegion(assets.farm, zoom, 0f);
        batcher.end();

        // Drifting rain streaks for gloomy mood
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.86f, 0.92f, 1f, 0.36f);
        for (int i = 0; i < RAIN_COUNT; i++) {
            rainY[i] += rainSpeed[i] * delta;
            rainX[i] -= 120f * delta;
            if (rainY[i] > GAME_HEIGHT + 24f) {
                rainY[i] = -24f;
                rainX[i] = viewLeft + rng.nextFloat() * (worldW + 160f);
            }
            shapeRenderer.rectLine(rainX[i], rainY[i], rainX[i] - 6f, rainY[i] + 22f, 2f);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Gloomy Lorenzo shuffling slowly in the rain, gazing upward
        float centerX = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float shuffleX = centerX - 100f + (float) Math.sin(runTime * 0.9f) * 80f;
        float bob = (float) Math.abs(Math.sin(runTime * 2.2f)) * 4f;
        float lorY = GAME_HEIGHT - 224f + bob;
        float tilt = (float) Math.sin(runTime * 1.6f) * 4f;

        batcher.begin();
        batcher.enableBlending();
        batcher.draw(assets.lorenzo, shuffleX, lorY, 56f, 72f, 112f, 144f, 1f, 1f, tilt);
        batcher.end();

        drawStoryBanner(L10n.t("intro.farm.title"),
                L10n.t("intro.farm.l1"),
                L10n.t("intro.farm.l2"),
                L10n.t("intro.farm.l3"),
                0.86f, 0.90f, 0.96f);
    }

    private void drawBeatMutation() {
        float worldW = viewport.getWorldWidth();
        float p = clamp01(beatTime / BEAT_DURATIONS[BEAT_MUTATION]);
        float zoom = 1.06f + 0.06f * p;

        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.46f, 0.50f, 0.58f, 1f);
        shapeRenderer.rect(viewLeft, 0f, worldW, GAME_HEIGHT);
        shapeRenderer.end();

        batcher.begin();
        batcher.enableBlending();
        drawCoverRegion(assets.rainbow, zoom, -10f * p, 0.72f);
        drawBottomCoverRegion(assets.farm, zoom, -10f * p);
        batcher.end();

        float centerX = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float hopPhase = beatTime % 1.3f;
        boolean hopping = hopPhase > 0.55f;
        float hopY = hopping ? (float) Math.sin(((hopPhase - 0.55f) / 0.75f) * Math.PI) * 52f : 0f;
        float lorX = centerX - 110f;
        float lorY = GAME_HEIGHT - 220f - hopY;
        float auraPulse = 1f + 0.14f * (float) Math.sin(runTime * 7f);

        // Pulsing golden mutation aura + tiny golden sparkle dots
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(1f, 0.86f, 0.28f, 0.20f);
        shapeRenderer.circle(lorX + 60f, lorY + 70f, 118f * auraPulse, 32);
        shapeRenderer.setColor(1f, 0.92f, 0.42f, 0.34f);
        shapeRenderer.circle(lorX + 60f, lorY + 70f, 80f * auraPulse, 28);
        for (int i = 0; i < 8; i++) {
            float ang = runTime * 2.2f + i * 0.7854f;
            float dist = 90f + 16f * (float) Math.sin(runTime * 4f + i);
            shapeRenderer.setColor(1f, 0.96f, 0.62f, 0.88f);
            shapeRenderer.circle(lorX + 60f + (float) Math.cos(ang) * dist,
                    lorY + 70f + (float) Math.sin(ang) * dist * 0.75f, 5f, 10);
        }

        // Speech puff "C.2284DEL4!" beside Lorenzo (clear of top story card)
        float puffAlpha = beatTime > 0.45f ? clamp01((beatTime - 0.45f) / 0.3f) : 0f;
        if (puffAlpha > 0f) {
            shapeRenderer.setColor(1f, 1f, 1f, 0.95f * puffAlpha);
            shapeRenderer.circle(lorX + 150f, lorY + 34f, 34f, 20);
            shapeRenderer.rect(lorX + 150f, lorY, 178f, 68f);
            shapeRenderer.circle(lorX + 328f, lorY + 34f, 34f, 20);
            shapeRenderer.triangle(lorX + 114f, lorY + 52f, lorX + 152f, lorY + 34f, lorX + 148f, lorY + 62f);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        TextureRegion frame = hopping ? assets.lorenzoFlyAnim.getKeyFrame(runTime) : assets.lorenzo;
        batcher.begin();
        batcher.enableBlending();
        batcher.draw(frame, lorX, lorY, 60f, 78f, 120f, 156f, 1f, 1f, hopping ? -8f : 0f);
        if (puffAlpha > 0f) {
            String puff = L10n.t("intro.mut.puff");
            UiText.drawFitCentered(batcher, assets.fontDisplay, glyphLayout, puff,
                    lorX + 239f, lorY + 20f, 240f, 0.58f,
                    UiText.CORAL_R, UiText.CORAL_G, UiText.CORAL_B, puffAlpha, false);
        }
        batcher.end();

        drawStoryBanner(L10n.t("intro.mut.title"),
                L10n.t("intro.mut.l1"),
                L10n.t("intro.mut.l2"),
                L10n.t("intro.mut.l3"),
                1f, 0.88f, 0.36f);
    }

    private void drawBeatInstincts() {
        float worldW = viewport.getWorldWidth();
        float p = clamp01(beatTime / BEAT_DURATIONS[BEAT_INSTINCTS]);
        float warmT = Interpolation.sine.apply(p);

        // Overcast sky gently warming toward dawn
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(
                lerp(0.48f, 0.72f, warmT),
                lerp(0.52f, 0.62f, warmT),
                lerp(0.60f, 0.66f, warmT),
                1f
        );
        shapeRenderer.rect(viewLeft, 0f, worldW, GAME_HEIGHT);
        shapeRenderer.end();

        batcher.begin();
        batcher.enableBlending();
        drawCoverRegion(assets.rainbow, 1.04f, 0f, 0.68f + 0.25f * warmT);
        drawBottomCoverRegion(assets.farm, 1.04f, 0f);
        batcher.end();

        // Warm morning sun glow peeking above horizon
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        float sunX = viewLeft + worldW * 0.74f;
        float sunY = lerp(GAME_HEIGHT - 120f, GAME_HEIGHT - 270f, warmT);
        shapeRenderer.setColor(1f, 0.88f, 0.45f, 0.26f + 0.16f * warmT);
        shapeRenderer.circle(sunX, sunY, 140f, 32);
        shapeRenderer.setColor(1f, 0.94f, 0.62f, 0.44f);
        shapeRenderer.circle(sunX, sunY, 72f, 28);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Lorenzo pacing eagerly back and forth with quick ready hops
        float centerX = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float paceX = centerX - 58f + (float) Math.sin(runTime * 2.5f) * 190f;
        float hopPhase = beatTime % 1.05f;
        boolean hopping = hopPhase > 0.72f;
        float hopY = hopping ? (float) Math.sin(((hopPhase - 0.72f) / 0.33f) * Math.PI) * 44f : 0f;
        float lorY = GAME_HEIGHT - 224f - hopY;
        TextureRegion frame = hopping ? assets.lorenzoFlyAnim.getKeyFrame(runTime) : assets.lorenzoRunAnim.getKeyFrame(runTime);
        float facing = (float) Math.cos(runTime * 2.5f) >= 0f ? 1f : -1f;

        batcher.begin();
        batcher.enableBlending();
        batcher.draw(frame, paceX + (facing < 0f ? 116f : 0f), lorY, 58f, 74f, 116f * facing, 148f, 1f, 1f, hopping ? -8f * facing : 0f);
        batcher.end();

        drawStoryBanner(L10n.t("intro.inst.title"),
                L10n.t("intro.inst.l1"),
                L10n.t("intro.inst.l2"),
                L10n.t("intro.inst.l3"),
                1f, 0.80f, 0.44f);
    }

    private void drawBeatEscape() {
        float worldW = viewport.getWorldWidth();
        float p = clamp01(beatTime / BEAT_DURATIONS[BEAT_ESCAPE]);
        float skyT = Interpolation.sineOut.apply(p);

        // Sky brightens from dawn slate to bright sunlit blue
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(
                lerp(0.56f, 0.30f, skyT),
                lerp(0.60f, 0.68f, skyT),
                lerp(0.68f, 0.94f, skyT),
                1f
        );
        shapeRenderer.rect(viewLeft, 0f, worldW, GAME_HEIGHT);
        shapeRenderer.end();

        // Farm drops swiftly away below
        batcher.begin();
        batcher.enableBlending();
        float farmDrop = p * 280f;
        float farmScale = Math.max(worldW / assets.farm.getRegionWidth(), 0f);
        float fw = assets.farm.getRegionWidth() * farmScale;
        float fh = assets.farm.getRegionHeight() * farmScale;
        batcher.setColor(1f, 1f, 1f, Math.max(0f, 1f - p * 0.88f));
        batcher.draw(assets.farm, viewLeft - p * 140f, GAME_HEIGHT - fh + farmDrop, fw, fh);
        batcher.setColor(Color.WHITE);
        batcher.end();

        // Dynamic speed lines
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(1f, 1f, 1f, 0.40f);
        for (int i = 0; i < 8; i++) {
            float ly = 160f + i * 68f;
            float lx = viewLeft + worldW - (((runTime * 960f + i * 210f)) % (worldW + 240f));
            shapeRenderer.rect(lx, ly, 120f, 4f);
        }

        // Soaring Lorenzo diagonal position + trailing cloud puffs
        float startX = viewLeft + safeLeft + 90f;
        float endX = viewLeft + worldW - safeRight - 220f;
        float lorX = lerp(startX, endX, Interpolation.pow2Out.apply(p));
        float lorY = lerp(GAME_HEIGHT - 225f, 350f, Interpolation.sineOut.apply(p))
                + (float) Math.sin(runTime * 11f) * 14f;

        for (int i = 0; i < PUFF_COUNT; i++) {
            float back = (i + 1) * 34f;
            float px = lorX + 20f - back * 0.92f;
            float py = lorY + 84f + back * 0.28f + (float) Math.sin(runTime * 8f + i) * 7f;
            float rad = 22f - i * 1.4f;
            if (rad > 2f) {
                shapeRenderer.setColor(1f, 1f, 1f, Math.max(0f, 0.72f - i * 0.07f));
                shapeRenderer.circle(px, py, rad, 14);
            }
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();
        TextureRegion fly = assets.lorenzoFlyAnim.getKeyFrame(runTime);
        batcher.draw(fly, lorX, lorY, 64f, 84f, 128f, 168f, 1f, 1f, -16f);
        batcher.end();

        drawStoryBanner(L10n.t("intro.esc.title"),
                L10n.t("intro.esc.l1"),
                L10n.t("intro.esc.l2"),
                L10n.t("intro.esc.l3"),
                0.55f, 1f, 0.72f);
    }

    private void drawBeatJourney() {
        float worldW = viewport.getWorldWidth();
        float p = clamp01(beatTime / BEAT_DURATIONS[BEAT_JOURNEY]);
        float usableCenter = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;

        // Crisp high-altitude sky
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.28f, 0.58f, 0.88f, 1f);
        shapeRenderer.rect(viewLeft, 0f, worldW, GAME_HEIGHT);
        shapeRenderer.end();

        // Drifting 3-slice clouds scrolling past beneath Lorenzo
        batcher.begin();
        batcher.enableBlending();
        for (int i = 0; i < 6; i++) {
            float cw = 150f + (i % 3) * 45f;
            float speed = 150f + (i % 3) * 55f;
            float cx = viewLeft + worldW + 100f - (((runTime * speed + i * 270f)) % (worldW + 320f));
            float cy = 220f + (i % 3) * 145f;
            drawThreeSliceCloud(cx, cy, cw, 31f);
        }

        // Soaring Lorenzo cleanly below caption card
        float bob = (float) Math.sin(runTime * 6f) * 10f;
        float lorX = usableCenter - 250f + p * 80f;
        float lorY = 344f + bob;
        batcher.draw(assets.lorenzoFlyAnim.getKeyFrame(runTime), lorX, lorY, 50f, 65f, 100f, 130f, 1f, 1f, -8f);
        batcher.end();

        // Mystery route strip: CZ -> golden dashed arc -> pulsing "???"
        float stripW = Math.min(680f, worldW - safeLeft - safeRight - 80f);
        float stripH = 152f;
        float stripX = usableCenter - stripW * 0.5f;
        float stripY = 474f;
        float flagW = 96f;
        float flagH = 64f;
        float czX = stripX + 42f;
        float qX = stripX + stripW - flagW - 42f;
        float flagY = stripY + 56f;
        float arcStartX = czX + flagW + 14f;
        float arcEndX = qX - 14f;
        float pulse = 0.55f + 0.45f * (float) Math.abs(Math.sin(runTime * 6f));

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.06f, 0.08f, 0.16f, 0.78f);
        shapeRenderer.rect(stripX, stripY, stripW, stripH);
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 0.92f);
        shapeRenderer.rect(stripX, stripY, stripW, 4f);
        shapeRenderer.rect(stripX, stripY + stripH - 4f, stripW, 4f);

        int dots = 12;
        for (int i = 0; i <= dots; i++) {
            float t = i / (float) dots;
            float dx = lerp(arcStartX, arcEndX, t);
            float dy = flagY + 34f - (float) Math.sin(t * Math.PI) * 58f;
            shapeRenderer.setColor(1f, 0.88f, 0.36f, t <= p * 0.92f ? 0.98f : 0.34f);
            shapeRenderer.circle(dx, dy, 5f, 10);
        }

        shapeRenderer.setColor(0f, 0f, 0f, 0.50f);
        shapeRenderer.rect(czX - 3f, flagY - 3f, flagW + 6f, flagH + 6f);
        CountryFlagRenderer.drawFlag(shapeRenderer, "czechia", czX, flagY, flagW, flagH, 1f);

        // Pulsing mystery destination box
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 0.70f + 0.30f * pulse);
        shapeRenderer.rect(qX - 3f, flagY - 3f, flagW + 6f, flagH + 6f);
        shapeRenderer.setColor(0.16f, 0.20f, 0.32f, 0.96f);
        shapeRenderer.rect(qX, flagY, flagW, flagH);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, "CZ",
                czX + flagW * 0.5f, flagY + flagH + 10f, flagW, 0.52f, 1f, 1f, 1f, 1f, true);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, L10n.t("intro.jour.strip"),
                usableCenter, stripY + 14f, stripW - 40f, 0.56f,
                UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, true);
        UiText.drawFitInRect(batcher, assets.fontDisplay, glyphLayout, L10n.t("intro.jour.mystery"),
                qX, flagY, flagW, flagH, 6f, 0.78f,
                UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        batcher.end();

        drawStoryBanner(L10n.t("intro.jour.title"),
                L10n.t("intro.jour.l1"),
                L10n.t("intro.jour.l2"),
                L10n.t("intro.jour.l3"),
                1f, 0.90f, 0.38f);
    }

    private void drawBeatJapan(float delta) {
        float worldW = viewport.getWorldWidth();
        float p = clamp01(beatTime / BEAT_DURATIONS[BEAT_JAPAN]);
        float zoom = 1.0f + 0.07f * p;
        float panX = (p - 0.5f) * 36f;

        batcher.begin();
        batcher.enableBlending();
        drawCoverRegion(assets.japan, zoom, panX, 1f);
        batcher.end();

        // Falling sakura petals across full viewport width
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(1f, 0.80f, 0.88f, 0.88f);
        for (int i = 0; i < PETAL_COUNT; i++) {
            petalY[i] += petalSpeed[i] * delta;
            petalX[i] -= 42f * delta;
            if (petalY[i] > GAME_HEIGHT + 12f) {
                petalY[i] = -12f;
                petalX[i] = viewLeft + rng.nextFloat() * worldW;
            }
            if (petalX[i] < viewLeft - 14f) {
                petalX[i] = viewLeft + worldW + 14f;
            }
            shapeRenderer.rect(petalX[i], petalY[i], 9f, 5f);
        }

        // Translucent dark route panel connecting Czechia -> Japan flags
        float usableCenter = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float stripW = Math.min(680f, worldW - safeLeft - safeRight - 80f);
        float stripH = 166f;
        float stripX = usableCenter - stripW * 0.5f;
        float stripY = 456f;
        shapeRenderer.setColor(0.06f, 0.07f, 0.14f, 0.72f);
        shapeRenderer.rect(stripX, stripY, stripW, stripH);
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 0.90f);
        shapeRenderer.rect(stripX, stripY, stripW, 4f);
        shapeRenderer.rect(stripX, stripY + stripH - 4f, stripW, 4f);

        float flagW = 102f;
        float flagH = 68f;
        float czX = stripX + 42f;
        float jpX = stripX + stripW - flagW - 42f;
        float flagY = stripY + 62f;

        // Golden dashed flight arc
        float arcStartX = czX + flagW + 14f;
        float arcEndX = jpX - 14f;
        int dots = 12;
        for (int i = 0; i <= dots; i++) {
            float t = i / (float) dots;
            float dx = lerp(arcStartX, arcEndX, t);
            float dy = flagY + 34f - (float) Math.sin(t * Math.PI) * 58f;
            shapeRenderer.setColor(1f, 0.88f, 0.36f, t <= p ? 0.98f : 0.36f);
            shapeRenderer.circle(dx, dy, 5f, 10);
        }

        shapeRenderer.setColor(0f, 0f, 0f, 0.5f);
        shapeRenderer.rect(czX - 3f, flagY - 3f, flagW + 6f, flagH + 6f);
        shapeRenderer.rect(jpX - 3f, flagY - 3f, flagW + 6f, flagH + 6f);
        CountryFlagRenderer.drawFlag(shapeRenderer, "czechia", czX, flagY, flagW, flagH, 1f);
        CountryFlagRenderer.drawFlag(shapeRenderer, "japan", jpX, flagY, flagW, flagH, 1f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Mini Lorenzo soaring along the flight arc
        float lorT = Interpolation.sine.apply(p);
        float lx = lerp(arcStartX, arcEndX, lorT) - 34f;
        float ly = flagY - 18f - (float) Math.sin(lorT * Math.PI) * 58f;

        batcher.begin();
        batcher.enableBlending();
        batcher.draw(assets.lorenzoFlyAnim.getKeyFrame(runTime), lx, ly, 34f, 44f, 68f, 88f, 1f, 1f, -8f);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, "CZ",
                czX + flagW * 0.5f, flagY + flagH + 10f, flagW, 0.52f, 1f, 1f, 1f, 1f, true);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, "JP",
                jpX + flagW * 0.5f, flagY + flagH + 10f, flagW, 0.52f, 1f, 0.82f, 0.90f, 1f, true);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, L10n.t("intro.jour.strip"),
                usableCenter, stripY + 14f, stripW - 40f, 0.56f,
                UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, true);
        batcher.end();

        drawStoryBanner(L10n.t("intro.jp.title"),
                L10n.t("intro.jp.l1"),
                L10n.t("intro.jp.l2"),
                L10n.t("intro.jp.l3"),
                1f, 0.78f, 0.88f);
    }

    private void drawThreeSliceCloud(float x, float y, float width, float height) {
        float capW = Math.min(40f, width * 0.4f);
        float midW = Math.max(0f, width - 2f * capW);
        batcher.draw(assets.cloudLeft, x, y, capW, height);
        if (midW > 0f) {
            batcher.draw(assets.cloudMid, x + capW, y, midW, height);
        }
        batcher.draw(assets.cloudRight, x + capW + midW, y, capW, height);
    }

    private void drawStoryBanner(String title, String line1, String line2, String line3, float r, float g, float b) {
        float worldW = viewport.getWorldWidth();
        float centerX = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        float cardW = Math.min(1100f, worldW - safeLeft - safeRight - 36f);
        float cardH = 248f;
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
        // Live reading progress bar along bottom edge of card
        shapeRenderer.setColor(0.20f, 0.24f, 0.34f, 0.88f);
        shapeRenderer.rect(cardX, cardY + cardH - 6f, cardW, 6f);
        shapeRenderer.setColor(r, g, b, 0.96f);
        shapeRenderer.rect(cardX, cardY + cardH - 6f, cardW * progress, 6f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();
        UiText.drawFitCentered(batcher, assets.fontDisplay, glyphLayout, title, centerX, cardY + 22f, maxTextW, 0.92f, r, g, b, 1f, false);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, line1, centerX, cardY + 98f, maxTextW, 0.74f, UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 1f, true);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, line2, centerX, cardY + 146f, maxTextW, 0.74f, UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 1f, true);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, line3, centerX, cardY + 194f, maxTextW, 0.74f, 1f, 0.94f, 0.76f, 1f, true);
        batcher.end();
    }

    private void drawStoryChrome() {
        float worldW = viewport.getWorldWidth();
        float center = viewLeft + safeLeft + (worldW - safeLeft - safeRight) * 0.5f;
        int visibleDots = (mode == Mode.STORY_ONLY) ? 6 : TOTAL_BEATS;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        // Top-right pills: HOW TO PLAY / TUTORIAL + SKIP >>
        UiText.drawRoundedPill(shapeRenderer, howToRect.x, howToRect.y, howToRect.width, howToRect.height,
                0.08f, 0.24f, 0.42f, 0.94f, 0.42f, 0.88f, 1f, 0.95f);
        UiText.drawRoundedPill(shapeRenderer, skipRect.x, skipRect.y, skipRect.width, skipRect.height,
                0.08f, 0.12f, 0.22f, 0.94f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.95f);

        // Bottom progress bar scrim + dots
        float dotsY = GAME_HEIGHT - 42f;
        float dotSpacing = 26f;
        float dotsStartX = center - ((visibleDots - 1) * dotSpacing) * 0.5f;
        shapeRenderer.setColor(UiText.CARD_BG_R, UiText.CARD_BG_G, UiText.CARD_BG_B, 0.88f);
        UiText.fillRoundRect(shapeRenderer, center - 175f, GAME_HEIGHT - 84f, 350f, 70f, 12f);
        for (int i = 0; i < visibleDots; i++) {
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

        String topRightLabel = (mode == Mode.STORY_ONLY) ? L10n.t("intro.chrome.tutorial") : L10n.t("intro.chrome.how_to");
        batcher.begin();
        batcher.enableBlending();
        UiText.drawFitInRect(batcher, assets.fontUi, glyphLayout, topRightLabel, howToRect, 10f, 0.50f, 1f, 1f, 1f, 1f, false);
        UiText.drawFitInRect(batcher, assets.fontUi, glyphLayout, L10n.t("intro.chrome.skip"), skipRect, 10f, 0.50f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        UiText.drawFitCentered(batcher, assets.fontUi, glyphLayout, L10n.t("intro.chrome.advance"), center, GAME_HEIGHT - 74f, 320f, 0.50f,
                UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 1f, false);
        batcher.end();
    }

    private void drawBeatTutorial() {
        float worldW = viewport.getWorldWidth();
        float usableLeft = viewLeft + safeLeft + 36f;
        float usableW = worldW - safeLeft - safeRight - 72f;
        float center = usableLeft + usableW * 0.5f;

        float gap = 18f;
        float cardW = (usableW - 2f * gap) / 3f;
        float cardH = 476f;
        float cardY = 112f;
        float c1x = usableLeft;
        float c2x = usableLeft + cardW + gap;
        float c3x = usableLeft + 2f * (cardW + gap);

        // Background gradient feel + 3 cards
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.08f, 0.12f, 0.21f, 1f);
        shapeRenderer.rect(viewLeft, 0f, worldW, GAME_HEIGHT);

        drawCardFrame(c1x, cardY, cardW, cardH, 1f, 0.84f, 0.28f);
        drawCardFrame(c2x, cardY, cardW, cardH, 0.42f, 0.95f, 0.56f);
        drawCardFrame(c3x, cardY, cardW, cardH, 0.38f, 0.88f, 0.98f);

        // Card 1 mini sky box
        float animBoxY = cardY + 54f;
        float animBoxH = 186f;
        shapeRenderer.setColor(0.28f, 0.52f, 0.72f, 0.90f);
        shapeRenderer.rect(c1x + 14f, animBoxY, cardW - 28f, animBoxH);

        // Card 2 good/bad divider boxes
        float goodBoxY = cardY + 54f;
        float goodBoxH = 156f;
        shapeRenderer.setColor(0.11f, 0.26f, 0.18f, 0.88f);
        shapeRenderer.rect(c2x + 14f, goodBoxY, cardW - 28f, goodBoxH);
        float badBoxY = cardY + 226f;
        float badBoxH = 156f;
        shapeRenderer.setColor(0.29f, 0.12f, 0.14f, 0.88f);
        shapeRenderer.rect(c2x + 14f, badBoxY, cardW - 28f, badBoxH);

        // Card 3 drink spotlight box + 3 mini cloud swatches + streak bonus callout
        shapeRenderer.setColor(0.26f, 0.21f, 0.10f, 0.88f);
        shapeRenderer.rect(c3x + 14f, cardY + 54f, cardW - 28f, 132f);

        float swatchX = c3x + 18f;
        float swatchW = 74f;
        float swatchH = 26f;
        float row1Y = cardY + 202f;
        float row2Y = cardY + 264f;
        float row3Y = cardY + 326f;

        // Gold bounce cloud swatch
        float sw1Y = row1Y + 12f;
        shapeRenderer.setColor(1f, 0.80f, 0.18f, 1f);
        shapeRenderer.rect(swatchX, sw1Y, swatchW, swatchH);
        shapeRenderer.setColor(1f, 0.97f, 0.55f, 1f);
        float scx = swatchX + swatchW * 0.5f;
        shapeRenderer.rectLine(scx - 11f, sw1Y + 12f, scx, sw1Y + 2f, 3f);
        shapeRenderer.rectLine(scx, sw1Y + 2f, scx + 11f, sw1Y + 12f, 3f);

        // Cracked storm cloud swatch
        float sw2Y = row2Y + 12f;
        shapeRenderer.setColor(0.52f, 0.50f, 0.62f, 1f);
        shapeRenderer.rect(swatchX, sw2Y, swatchW, swatchH);
        shapeRenderer.setColor(0.14f, 0.10f, 0.20f, 1f);
        shapeRenderer.rectLine(swatchX + 16f, sw2Y + 4f, swatchX + 30f, sw2Y + 20f, 2.5f);
        shapeRenderer.rectLine(swatchX + 30f, sw2Y + 20f, swatchX + 46f, sw2Y + 6f, 2.5f);
        shapeRenderer.rectLine(swatchX + 46f, sw2Y + 6f, swatchX + 60f, sw2Y + 20f, 2.5f);

        // Fake mirage cloud swatch
        float sw3Y = row3Y + 12f;
        shapeRenderer.setColor(0.76f, 0.62f, 0.98f, 0.48f);
        shapeRenderer.rect(swatchX, sw3Y, swatchW, swatchH);
        shapeRenderer.setColor(0.92f, 0.78f, 1f, 0.92f);
        for (float dx = 2f; dx + 13f <= swatchW; dx += 18f) {
            shapeRenderer.rect(swatchX + dx, sw3Y, 12f, 2.5f);
            shapeRenderer.rect(swatchX + dx, sw3Y + swatchH - 2.5f, 12f, 2.5f);
        }

        // Streak bonus highlight box
        shapeRenderer.setColor(0.10f, 0.25f, 0.18f, 0.85f);
        UiText.fillRoundRect(shapeRenderer, c3x + 14f, cardY + 392f, cardW - 28f, 68f, 8f);

        // Bottom CTA buttons
        drawPillRect(replayRect, 0.18f, 0.24f, 0.36f, 0.96f, 0.70f, 0.80f, 0.95f);
        drawPillRect(startRect, 0.14f, 0.52f, 0.28f, 0.98f, 0.50f, 1f, 0.66f);

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Card 1 live jump+flap animation
        float cycle = runTime % 2.4f;
        float caX = c1x + 28f;
        float cbX = c1x + cardW - 108f;
        float cloudY = animBoxY + animBoxH - 42f;
        float lorX;
        float lorY;
        boolean animFlying = false;
        String popText = null;
        boolean popGood = true;
        if (cycle < 0.45f) {
            lorX = caX + 8f;
            lorY = cloudY - 70f;
        } else if (cycle < 1.10f) {
            float t = (cycle - 0.45f) / 0.65f;
            lorX = lerp(caX + 8f, (caX + cbX) * 0.5f - 8f, t);
            lorY = cloudY - 70f - (float) Math.sin(t * Math.PI * 0.85f) * 34f;
            popText = L10n.t("intro.tut.jump");
            popGood = true;
        } else if (cycle < 1.85f) {
            float t = (cycle - 1.10f) / 0.75f;
            lorX = lerp((caX + cbX) * 0.5f - 8f, cbX + 8f, t);
            lorY = cloudY - 86f - (float) Math.sin(t * Math.PI) * 16f + t * 16f;
            animFlying = true;
            popText = "-3";
            popGood = false;
        } else {
            lorX = cbX + 8f;
            lorY = cloudY - 70f;
        }

        // Card 2 animated mini Lard Jar fill
        float jarPulse = 0.55f + 0.35f * (0.5f + 0.5f * (float) Math.sin(runTime * 3.0f));
        int srcH = 120;
        int lvl = Math.max(12, Math.min(srcH, Math.round(jarPulse * srcH)));
        float jarScale = 0.84f;
        float jw = assets.lardEmpty.getRegionWidth() * jarScale;
        float jh = assets.lardEmpty.getRegionHeight() * jarScale;
        float jx = c2x + cardW - jw - 22f;
        float jy = goodBoxY + (goodBoxH - jh) * 0.5f;

        batcher.begin();
        batcher.enableBlending();

        BitmapFont display = assets.fontDisplay;
        BitmapFont ui = assets.fontUi;

        // Header
        UiText.drawFitCentered(batcher, display, glyphLayout, L10n.t("intro.tut.title"), center, 16f, usableW, 0.86f,
                UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.subtitle"), center, 72f, usableW, 0.56f,
                0.84f, 0.92f, 1f, 1f, true);

        // Card Titles
        UiText.drawFitCentered(batcher, display, glyphLayout, L10n.t("intro.tut.c1_title"), c1x + cardW * 0.5f, cardY + 18f, cardW - 22f, 0.50f,
                UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        UiText.drawFitCentered(batcher, display, glyphLayout, L10n.t("intro.tut.c2_title"), c2x + cardW * 0.5f, cardY + 18f, cardW - 22f, 0.50f,
                UiText.MINT_R, UiText.MINT_G, UiText.MINT_B, 1f, false);
        UiText.drawFitCentered(batcher, display, glyphLayout, L10n.t("intro.tut.c3_title"), c3x + cardW * 0.5f, cardY + 18f, cardW - 22f, 0.50f,
                0.48f, 0.92f, 1f, 1f, false);

        // Card 1 sprites
        batcher.draw(assets.cplatform, caX, cloudY, 80f, 24f);
        batcher.draw(assets.cplatform, cbX, cloudY, 80f, 24f);
        TextureRegion pFrame = animFlying
                ? assets.lorenzoFlyAnim.getKeyFrame(runTime)
                : (cycle < 0.45f || cycle >= 1.85f ? assets.lorenzoRunAnim.getKeyFrame(runTime) : assets.lorenzo);
        batcher.draw(pFrame, lorX, lorY, 58f, 74f);
        if (popText != null) {
            float popY = Math.max(animBoxY + 8f, lorY - 24f);
            UiText.drawFitCentered(batcher, display, glyphLayout, popText, lorX + 29f, popY, 120f, 0.48f,
                    popGood ? UiText.MINT_R : UiText.CORAL_R,
                    popGood ? UiText.MINT_G : UiText.CORAL_G,
                    popGood ? UiText.MINT_B : UiText.CORAL_B, 1f, false);
        }

        // Card 1 structured Headline + Explanation rows
        float c1Center = c1x + cardW * 0.5f;
        float c1MaxW = cardW - 32f;
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c1_l1"), c1Center, cardY + 260f, c1MaxW, 0.48f, UiText.MINT_R, UiText.MINT_G, UiText.MINT_B, 1f, true);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c1_l1_sub"), c1Center, cardY + 288f, c1MaxW, 0.42f, 0.863f, 0.902f, 0.961f, 1f, false);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c1_l2"), c1Center, cardY + 328f, c1MaxW, 0.48f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, true);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c1_l2_sub"), c1Center, cardY + 356f, c1MaxW, 0.42f, 0.863f, 0.902f, 0.961f, 1f, false);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c1_l3"), c1Center, cardY + 396f, c1MaxW, 0.48f, UiText.SKY_R, UiText.SKY_G, UiText.SKY_B, 1f, true);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c1_l3_sub"), c1Center, cardY + 424f, c1MaxW, 0.42f, 0.863f, 0.902f, 0.961f, 1f, false);

        // Card 2 sprites: fat foods + live lard jar
        float foodSize = Math.min(52f, Math.max(38f, (cardW - jw - 68f) / 3f));
        float foodGap = 6f;
        float row1FoodY = goodBoxY + 18f;
        drawFoodOrNull(Food.Kind.BURGER, c2x + 20f, row1FoodY, foodSize);
        drawFoodOrNull(Food.Kind.WURST, c2x + 20f + (foodSize + foodGap), row1FoodY, foodSize);
        drawFoodOrNull(Food.Kind.PIZZA, c2x + 20f + 2f * (foodSize + foodGap), row1FoodY, foodSize);
        batcher.draw(assets.lardEmpty, jx, jy, jw, jh);
        lardFill.setTexture(assets.lardFull.getTexture());
        lardFill.setRegion(74, srcH - lvl, 74, lvl);
        lardFill.flip(false, true);
        batcher.draw(lardFill, jx, jy + jh - lvl * jarScale, jw, lvl * jarScale);
        float c2GoodMaxW = cardW - jw - 48f;
        UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("intro.tut.c2_good"), c2x + 24f, goodBoxY + 88f, c2GoodMaxW, 0.48f, UiText.MINT_R, UiText.MINT_G, UiText.MINT_B, 1f, true);
        UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("intro.tut.c2_good_sub"), c2x + 24f, goodBoxY + 116f, c2GoodMaxW, 0.42f, 0.863f, 0.902f, 0.961f, 1f, false);

        // Card 2 bad foods (centered in box)
        float badImgY = badBoxY + 14f;
        float badSize = 54f;
        float badStartX = c2x + (cardW - (badSize * 2f + 22f)) * 0.5f;
        drawFoodOrNull(Food.Kind.BROCCOLI, badStartX, badImgY, badSize);
        drawFoodOrNull(Food.Kind.CARROT, badStartX + badSize + 22f, badImgY, badSize);
        float c2Center = c2x + cardW * 0.5f;
        float c2BadMaxW = cardW - 44f;
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c2_bad"), c2Center, badBoxY + 86f, c2BadMaxW, 0.48f, UiText.CORAL_R, UiText.CORAL_G, UiText.CORAL_B, 1f, true);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c2_bad_sub"), c2Center, badBoxY + 114f, c2BadMaxW, 0.42f, 0.863f, 0.902f, 0.961f, 1f, false);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c2_zero"), c2Center, cardY + 400f, cardW - 28f, 0.48f, 1f, 0.42f, 0.38f, 1f, true);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c2_zero_sub"), c2Center, cardY + 428f, cardW - 28f, 0.42f, 0.863f, 0.902f, 0.961f, 1f, false);

        // Card 3 drink cutouts + structured cloud swatch rows + streak callout
        float c3Center = c3x + cardW * 0.5f;
        float drinkSize = 54f;
        drawFoodOrNull(Food.Kind.BEER, c3Center - drinkSize - 14f, cardY + 62f, drinkSize);
        drawFoodOrNull(Food.Kind.SAKE, c3Center + 14f, cardY + 62f, drinkSize);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_drinks"), c3Center, cardY + 124f, cardW - 36f, 0.48f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, true);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_drinks_sub"), c3Center, cardY + 150f, cardW - 36f, 0.42f, 0.863f, 0.902f, 0.961f, 1f, false);

        UiText.drawFitInRect(batcher, display, glyphLayout, "?", swatchX, sw3Y, swatchW, swatchH, 4f, 0.46f, 1f, 0.92f, 1f, 1f, false);
        float textX = swatchX + swatchW + 12f;
        float textMaxW = (c3x + cardW - 14f) - textX;
        UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_gold"), textX, row1Y, textMaxW, 0.46f, 1f, 0.88f, 0.34f, 1f, true);
        UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_gold_sub"), textX, row1Y + 25f, textMaxW, 0.40f, 0.863f, 0.902f, 0.961f, 1f, false);
        UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_crack"), textX, row2Y, textMaxW, 0.46f, 0.90f, 0.88f, 0.96f, 1f, true);
        UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_crack_sub"), textX, row2Y + 25f, textMaxW, 0.40f, 0.863f, 0.902f, 0.961f, 1f, false);
        UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_fake"), textX, row3Y, textMaxW, 0.46f, 0.88f, 0.72f, 1f, 1f, true);
        UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_fake_sub"), textX, row3Y + 25f, textMaxW, 0.40f, 0.863f, 0.902f, 0.961f, 1f, false);

        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_streak"), c3Center, cardY + 402f, cardW - 40f, 0.46f, UiText.MINT_R, UiText.MINT_G, UiText.MINT_B, 1f, true);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("intro.tut.c3_streak_sub"), c3Center, cardY + 429f, cardW - 40f, 0.40f, 0.863f, 0.902f, 0.961f, 1f, false);

        // Bottom button labels
        String replayLabel = (mode == Mode.TUTORIAL_ONLY) ? L10n.t("intro.tut.watch_story") : L10n.t("intro.tut.replay_story");
        UiText.drawFitInRect(batcher, ui, glyphLayout, replayLabel, replayRect, 12f, 0.58f, 1f, 1f, 1f, 1f, false);
        String startLabel = (mode == Mode.FIRST_PLAY) ? L10n.t("intro.tut.lets_fly") : L10n.t("intro.tut.got_it");
        UiText.drawFitInRect(batcher, ui, glyphLayout, startLabel, startRect, 12f, 0.64f, 1f, 1f, 1f, 1f, false);

        restoreFonts();
        batcher.end();

        // Crisp red X slashes over Broccoli and Carrot (drawn on top of Card 2 food sprites)
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.98f, 0.24f, 0.22f, 0.90f);
        drawSlashX(badStartX, badImgY, badSize);
        drawSlashX(badStartX + badSize + 22f, badImgY, badSize);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawSlashX(float x, float y, float size) {
        shapeRenderer.rectLine(x + 8f, y + 8f, x + size - 8f, y + size - 8f, 5f);
        shapeRenderer.rectLine(x + size - 8f, y + 8f, x + 8f, y + size - 8f, 5f);
    }

    private void drawFoodOrNull(Food.Kind kind, float x, float y, float size) {
        TextureRegion reg = assets.getFoodRegion(kind);
        if (reg != null) {
            batcher.draw(reg, x, y, size, size);
        }
    }

    private void drawCardFrame(float x, float y, float w, float h, float r, float g, float b) {
        shapeRenderer.setColor(0f, 0f, 0f, 0.35f);
        shapeRenderer.rect(x + 4f, y + 6f, w, h);
        shapeRenderer.setColor(0.13f, 0.17f, 0.28f, 0.96f);
        shapeRenderer.rect(x, y, w, h);
        shapeRenderer.setColor(r, g, b, 0.96f);
        shapeRenderer.rect(x, y, w, 6f);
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

    private void drawBottomCoverRegion(TextureRegion reg, float zoom, float panX) {
        float worldW = viewport.getWorldWidth();
        float scale = Math.max(worldW / reg.getRegionWidth(), 0f) * zoom;
        float w = reg.getRegionWidth() * scale;
        float h = reg.getRegionHeight() * scale;
        batcher.draw(reg, viewLeft + (worldW - w) * 0.5f + panX, GAME_HEIGHT - h, w, h);
    }

    private void drawFitLeft(BitmapFont font, String text, float x, float y, float maxW,
                             float scale, float r, float g, float b) {
        font.getData().setScale(scale);
        glyphLayout.setText(font, text);
        if (glyphLayout.width > maxW && maxW > 1f) {
            font.getData().setScale(scale * (maxW / glyphLayout.width));
            glyphLayout.setText(font, text);
        }
        font.setColor(0f, 0f, 0f, 0.58f);
        font.draw(batcher, text, x + 2f, y + 2f);
        font.setColor(r, g, b, 1f);
        font.draw(batcher, text, x, y);
    }

    private void drawFitCentered(BitmapFont font, String text, float centerX, float y, float maxW,
                                 float scale, float r, float g, float b) {
        drawFitCenteredShadow(font, text, centerX, y, maxW, scale, r, g, b, 2f);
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

    private void drawCentered(BitmapFont font, String text, float centerX, float y,
                              float r, float g, float b) {
        glyphLayout.setText(font, text);
        float x = centerX - glyphLayout.width * 0.5f;
        font.setColor(0f, 0f, 0f, 0.58f);
        font.draw(batcher, text, x + 1.5f, y + 1.5f);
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
        restoreFonts();
        if (batcher != null) {
            batcher.dispose();
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }

}
