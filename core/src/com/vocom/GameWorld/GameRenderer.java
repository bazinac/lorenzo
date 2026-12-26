package com.vocom.GameWorld;

import java.util.Random;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.GameObjects.Cplatform;
import com.vocom.GameObjects.Cplatform.PlatformType;
import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Lorenzo;
import com.vocom.GameObjects.Lorenzo.MessageType;
import com.vocom.GameObjects.ScrollHandler;
import com.vocom.GameWorld.GameWorld.DeathReason;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.L10n;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.CountryConfig.AmbientParticles;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Journey.SpecialEffectType;
import com.vocom.UI.Button;

public class GameRenderer {

    private static final int PARTICLE_COUNT = 28;
    private static final int DUST_COUNT = 16;
    private static final float CLOUD_CAP_W = 40f;

    private final GameWorld myWorld;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final ShapeRenderer shapeRenderer;
    private final SpriteBatch batcher;

    private static final float BASE_W = 960f;
    private static final float MAX_W = 2000f;
    private static final float TB = 1.6f;
    private static final float HS = 1.3f;
    private static final float MENU_BTN_S = 1.45f;
    private static final float PAUSE_SIZE = 82f;

    private static final float HUD_MARGIN_X = 56f;
    private static final float HUD_TOP = 30f;
    private static final float HUD_LEFT = 22f;
    private static final float FLAG_W = 72f;
    private static final float FLAG_H = 48f;
    private static final float BANNER_FLAG_Y = 128f;
    private static final float BANNER_TEXT_Y = 246f;

    private int gameWidth;
    private float viewLeft = 0f;
    private float safeLeft = 0f;
    private float safeRight = 0f;
    private final int gameHeight;
    private final int midY;

    private final Random r = new Random();

    private Lorenzo lorenzo;
    private ScrollHandler scroller;

    private TextureRegion lr, cloudLeft, cloudMid, cloudRight, lardE, lardF;
    private TextureRegion buttonDown, buttonUp, buttonSmallDown, buttonSmallUp;

    private Button againButton, exitButton, pauseButton, resumeButton, restartButton;
    private final TextureRegion lardFill = new TextureRegion();
    private final Color transitionColor = new Color();
    private final Color skyColor = new Color();
    private final Color specialColor = new Color();
    private final Color cloudTint = new Color();
    private final GlyphLayout glyphLayout = new GlyphLayout();

    private Animation<TextureRegion> lorenzoRunAnim, lorenzoFlyAnim;

    private float horizonScrollX = 0f;
    private float transitionElapsed = 0f;
    private float transitionDuration = 0.5f;
    private float transitionAlpha = 0f;

    // Zero-GC ambient particle pool (snow / sakura)
    private final float[] pX = new float[PARTICLE_COUNT];
    private final float[] pY = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pSize = new float[PARTICLE_COUNT];

    // Zero-GC landing dust puff pool
    private final float[] dustX = new float[DUST_COUNT];
    private final float[] dustY = new float[DUST_COUNT];
    private final float[] dustVx = new float[DUST_COUNT];
    private final float[] dustVy = new float[DUST_COUNT];
    private final float[] dustLife = new float[DUST_COUNT];

    public GameRenderer(GameWorld world, GameAssets assets, GamePrefs prefs, int gameWidth, int gameHeight) {
        this.myWorld = world;
        this.assets = assets;
        this.prefs = prefs;

        this.gameWidth = gameWidth;
        this.gameHeight = gameHeight;
        this.midY = gameHeight / 2;

        cam = new OrthographicCamera();
        cam.setToOrtho(true, gameWidth, gameHeight);
        viewport = new ExtendViewport(gameWidth, gameHeight, MAX_W, gameHeight, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();

        initGameObjects();
        initAssets();
        initButtons();
        initParticles();
        prepareFonts();

        prepareTransition(255, 255, 255, 0.5f);
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i] = viewLeft + r.nextFloat() * gameWidth;
            pY[i] = r.nextFloat() * gameHeight;
            pSpeed[i] = 35f + r.nextFloat() * 55f;
            pSize[i] = 3f + r.nextFloat() * 4f;
        }
    }

    private void spawnLandingDust(float cx, float cy) {
        int spawned = 0;
        for (int i = 0; i < DUST_COUNT && spawned < 6; i++) {
            if (dustLife[i] <= 0f) {
                float dir = (spawned % 2 == 0) ? -1f : 1f;
                dustX[i] = cx + dir * (6f + r.nextFloat() * 14f);
                dustY[i] = cy - 2f;
                dustVx[i] = dir * (40f + r.nextFloat() * 55f);
                dustVy[i] = -(25f + r.nextFloat() * 45f);
                dustLife[i] = 0.28f + r.nextFloat() * 0.14f;
                spawned++;
            }
        }
    }

    private void initButtons() {
        float btnW = buttonUp.getRegionWidth() * MENU_BTN_S;
        float btnH = buttonUp.getRegionHeight() * MENU_BTN_S;
        float btnX = viewLeft + (gameWidth - btnW) / 2f;

        resumeButton = new Button(btnX, 200f, btnW, btnH, buttonUp, buttonDown);
        restartButton = new Button(btnX, 200f + btnH + 22f, btnW, btnH, buttonUp, buttonDown);
        againButton = new Button(btnX, 405f, btnW, btnH, buttonUp, buttonDown);
        exitButton = new Button(btnX, 405f + btnH + 22f, btnW, btnH, buttonUp, buttonDown);

        float jw = lardE.getRegionWidth() * HS;
        float jh = lardE.getRegionHeight() * HS;
        float px = jarX() + (jw - PAUSE_SIZE) * 0.5f;
        float py = HUD_TOP + jh + 18f;
        pauseButton = new Button(px, py, PAUSE_SIZE, PAUSE_SIZE, buttonSmallUp, buttonSmallDown);
    }

    public void resize(int width, int height) {
        updateLayout(width, height);
        if (lardE != null && buttonUp != null) {
            initButtons();
        }
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, false);
        float worldW = viewport.getWorldWidth();
        float scale = viewport.getScreenWidth() / worldW;
        safeLeft = scale > 0 ? Gdx.graphics.getSafeInsetLeft() / scale : 0f;
        safeRight = scale > 0 ? Gdx.graphics.getSafeInsetRight() / scale : 0f;
        gameWidth = Math.round(worldW);
        viewLeft = -safeLeft;
        cam.position.set(viewLeft + worldW / 2f, gameHeight / 2f, 0f);
        cam.update();
    }

    private float hudRight() {
        return viewLeft + gameWidth - safeRight - HUD_MARGIN_X;
    }

    public void restoreFonts() {
        assets.fontUpheaval.getData().setScale(1f);
        assets.fontUpheavalGray.getData().setScale(1f);
        assets.fontUpheavalRed.getData().setScale(1f);
        assets.fontUpheavalGreen.getData().setScale(1f);
    }

    private void drawLabelCentered(BitmapFont font, String text, Button b) {
        float prevScaleX = font.getData().scaleX;
        float prevScaleY = font.getData().scaleY;
        glyphLayout.setText(font, text);
        float maxW = b.getWidth() - 36f;
        if (glyphLayout.width > maxW && maxW > 1f) {
            float shrink = maxW / glyphLayout.width;
            font.getData().setScale(prevScaleX * shrink, prevScaleY * shrink);
            glyphLayout.setText(font, text);
        }
        float tx = b.getX() + (b.getWidth() - glyphLayout.width) / 2f;
        float ty = b.getY() + (b.getHeight() - glyphLayout.height) / 2f;
        font.setColor(0f, 0f, 0f, 0.45f);
        font.draw(batcher, text, tx + 2f, ty + 2f);
        font.setColor(1f, 1f, 1f, 1f);
        font.draw(batcher, text, tx, ty);
        font.getData().setScale(prevScaleX, prevScaleY);
    }

    public Viewport getViewport() {
        return viewport;
    }

    public void dispose() {
        batcher.dispose();
        shapeRenderer.dispose();
    }

    public void render(float delta, float runTime) {
        Gdx.gl.glClearColor(0, 0, 0, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        if (myWorld.consumeLandingDustEvent()) {
            spawnLandingDust(myWorld.getLandingDustX(), myWorld.getLandingDustY());
        }

        CountryConfig prevCfg = myWorld.getPreviousCountry();
        CountryConfig currCfg = myWorld.getCurrentCountry();
        float transT = smoothstep(myWorld.getCountryTransitionProgress());

        // 1. Sky background
        updateSkyColor(prevCfg, currCfg, transT, runTime);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(skyColor);
        shapeRenderer.rect(viewLeft, 0, gameWidth, gameHeight);
        shapeRenderer.end();

        if (myWorld.isRunning()) {
            horizonScrollX += (-scroller.scrollSpeed * currCfg.horizonParallax) * delta;
            if (horizonScrollX >= BASE_W) {
                horizonScrollX -= BASE_W;
            }
            if (horizonScrollX < 0f) {
                horizonScrollX += BASE_W;
            }
        }

        // 2. Horizons
        batcher.begin();
        batcher.enableBlending();
        drawHorizons(prevCfg, currCfg, transT);
        batcher.end();

        // Subtle atmospheric mist scrim over bottom horizon so clouds/foods pop clearly
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(skyColor.r, skyColor.g, skyColor.b, 0.22f);
        shapeRenderer.rect(viewLeft, gameHeight - 240f, gameWidth, 240f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // 3. Clouds
        batcher.begin();
        batcher.enableBlending();
        drawPlatforms(currCfg, runTime);
        batcher.end();

        // 4. Platform overlays (cracks, track dots, bounce chevrons, dashed mirage) & Cloud Cushion glow
        drawPlatformOverlays(runTime);

        // 5. Food sprites (clean silhouettes, no circles)
        if (!myWorld.isReady()) {
            batcher.begin();
            batcher.enableBlending();
            drawFood();
            batcher.end();
        }

        // 7. Special FX (Lorenzo aura, speed lines, rescue trampoline, magnet tethers) & landing dust
        if (myWorld.isRunning()) {
            if (myWorld.isSpecialActive()) {
                drawSpecialVisualFx(runTime);
            }
            drawLandingDust(delta);
        }

        // 8. Lorenzo + world toasts & messages (strictly in front of clouds & foods!)
        batcher.begin();
        batcher.enableBlending();
        if (myWorld.isRunning() || myWorld.isResuming()) {
            drawLorenzo(runTime);
            drawLorenzosMsg();
            drawEatenFoodToast();
        } else if (myWorld.isReady()) {
            drawLorenzoReady();
        } else if (myWorld.isPaused()) {
            drawLorenzoPaused();
            drawLorenzosMsg();
            drawEatenFoodToast();
        } else if (myWorld.isGameOver() || myWorld.isHighScore()) {
            drawLorenzoReady();
        }
        batcher.end();

        // 9. Ambient particles (bounded across viewLeft..viewLeft+gameWidth)
        if (myWorld.isRunning()) {
            AmbientParticles activeParticles = currCfg.ambientParticles;
            float particleSpeedMult = 1f;
            if (myWorld.isSpecialActive()) {
                SpecialEffectType st = myWorld.getActiveSpecialType();
                if (st == SpecialEffectType.IRON_STOMACH) {
                    activeParticles = AmbientParticles.SNOW;
                    particleSpeedMult = 1.9f;
                } else if (st == SpecialEffectType.ZEN_BLOSSOM) {
                    activeParticles = AmbientParticles.SAKURA;
                    particleSpeedMult = 2.0f;
                }
            }
            if (activeParticles != AmbientParticles.NONE) {
                drawAmbientParticles(delta, activeParticles, particleSpeedMult);
            }
        }

        // 10. Border fade + Country Banner (subtle & readable)
        boolean showBorderFade = myWorld.isRunning() && myWorld.getBorderFadeTimer() > 0f;
        boolean showBanner = (myWorld.isReady()) || (myWorld.isRunning() && myWorld.getBannerTimer() > 0f);
        if (showBorderFade || showBanner) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeType.Filled);
            if (showBorderFade) {
                drawBorderFadeOverlay(currCfg);
            }
            if (showBanner) {
                drawCountryBannerFlag(currCfg);
            }
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        // 11. HUD layer (always crisp on top of particles & world)
        boolean showSpecialHud = (myWorld.isRunning() || myWorld.isResuming()) && myWorld.isSpecialActive();
        drawJourneyProgressBar(currCfg);
        drawDistanceHudBackgroundAndIcon();
        if (myWorld.isRunning()) {
            drawPauseButtonVector();
        }
        if (showSpecialHud) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeType.Filled);
            drawActiveSpecialHudBar(runTime);
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        batcher.begin();
        batcher.enableBlending();
        drawLardJar(lorenzo.getLardLevel(), runTime);
        drawJourneyHud(currCfg);
        if (myWorld.isPracticeRun()) {
            drawPracticeBadge();
        }
        if (showSpecialHud) {
            drawActiveSpecialHudText(runTime);
        }
        if (showBanner) {
            drawCountryBanner(currCfg);
        }
        if (myWorld.isReady()) {
            drawReadyControlsHint();
        }
        batcher.end();

        // 12. Modal overlays (Pause / Resuming Countdown / Game Over)
        if (myWorld.isPaused()) {
            drawPauseOverlay();
        } else if (myWorld.isResuming()) {
            drawResumingOverlay();
        } else if (myWorld.isGameOver() || myWorld.isHighScore()) {
            drawGameOverOverlay(currCfg);
        }

        drawTransition(delta);
    }

    private void updateSkyColor(CountryConfig prevCfg, CountryConfig currCfg, float transT, float runTime) {
        if (myWorld.isSpecialActive()) {
            SpecialEffectType type = myWorld.getActiveSpecialType();
            if (type == SpecialEffectType.RUSH) {
                // Smooth 1.5 Hz sinusoidal psychedelic hue wave (safe, no strobe hazard!)
                float phase = runTime * 4.7f;
                skyColor.set(
                        0.60f + 0.24f * (float) Math.sin(phase),
                        0.50f + 0.24f * (float) Math.sin(phase + 2.094f),
                        0.68f + 0.22f * (float) Math.sin(phase + 4.188f),
                        1f
                );
                return;
            }
            String hex = myWorld.getActiveSpecialTintHex();
            if (hex != null) {
                parseHexColor(hex, specialColor);
                skyColor.set(specialColor);
                return;
            }
        }
        skyColor.set(
                lerp(prevCfg.skyR, currCfg.skyR, transT),
                lerp(prevCfg.skyG, currCfg.skyG, transT),
                lerp(prevCfg.skyB, currCfg.skyB, transT),
                1f
        );
    }

    private void drawHorizons(CountryConfig prevCfg, CountryConfig currCfg, float transT) {
        TextureRegion prevHorizon = assets.getHorizonRegion(prevCfg.horizonPath);
        TextureRegion currHorizon = assets.getHorizonRegion(currCfg.horizonPath);

        if (transT < 0.999f && prevHorizon != currHorizon) {
            batcher.setColor(1f, 1f, 1f, 1f - transT);
            drawTiledHorizon(prevHorizon);
            batcher.setColor(1f, 1f, 1f, transT);
            drawTiledHorizon(currHorizon);
            batcher.setColor(Color.WHITE);
        } else {
            batcher.setColor(Color.WHITE);
            drawTiledHorizon(currHorizon);
        }
    }

    private void drawTiledHorizon(TextureRegion region) {
        float y = gameHeight - region.getRegionHeight();
        float w = region.getRegionWidth();
        float x = -horizonScrollX;
        while (x > viewLeft) {
            x -= w;
        }
        float right = viewLeft + gameWidth;
        for (; x < right; x += w) {
            batcher.draw(region, x, y, w, region.getRegionHeight());
        }
    }

    private void drawLandingDust(float delta) {
        boolean any = false;
        for (int i = 0; i < DUST_COUNT; i++) {
            if (dustLife[i] > 0f) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        for (int i = 0; i < DUST_COUNT; i++) {
            if (dustLife[i] <= 0f) {
                continue;
            }
            dustLife[i] -= delta;
            dustX[i] += dustVx[i] * delta;
            dustY[i] += dustVy[i] * delta;
            float a = clamp01(dustLife[i] / 0.35f) * 0.72f;
            float rad = 4f + (1f - a) * 6f;
            shapeRenderer.setColor(1f, 1f, 1f, a);
            shapeRenderer.circle(dustX[i], dustY[i], rad, 10);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawAmbientParticles(float delta, AmbientParticles mode, float speedMult) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        if (mode == AmbientParticles.SNOW) {
            shapeRenderer.setColor(1f, 1f, 1f, 0.72f);
        } else {
            shapeRenderer.setColor(1f, 0.76f, 0.86f, 0.82f);
        }

        float right = viewLeft + gameWidth;
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pY[i] += pSpeed[i] * speedMult * delta;
            pX[i] -= (mode == AmbientParticles.SAKURA ? 95f : 55f) * speedMult * delta;
            if (pY[i] > gameHeight) {
                pY[i] = -8f;
                pX[i] = viewLeft + r.nextFloat() * gameWidth;
            }
            if (pX[i] < viewLeft - 10f) {
                pX[i] = right + 8f;
            }
            float s = pSize[i];
            if (mode == AmbientParticles.SNOW) {
                shapeRenderer.circle(pX[i], pY[i], s * 0.5f, 8);
            } else {
                shapeRenderer.rect(pX[i], pY[i], s * 1.4f, s * 0.8f);
            }
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawSpecialVisualFx(float runTime) {
        SpecialEffectType type = myWorld.getActiveSpecialType();
        float lx = lorenzo.getX() + lorenzo.getWidth() * 0.5f;
        float ly = lorenzo.getY() + lorenzo.getHeight() * 0.5f;
        float pulse = (float) Math.sin(runTime * 7f);
        float timer = myWorld.getSpecialTimer();
        float elapsed = myWorld.getSpecialDuration() - timer;
        boolean expiring = timer <= 2.0f;
        float flash = expiring ? (0.45f + 0.55f * (float) Math.abs(Math.sin(runTime * 20f))) : 1f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        if (elapsed >= 0f && elapsed < 0.40f) {
            float ft = 1f - elapsed / 0.40f;
            String hex = myWorld.getActiveSpecialTintHex();
            if (hex != null) {
                parseHexColor(hex, specialColor);
            } else {
                specialColor.set(1f, 0.85f, 0.3f, 1f);
            }
            shapeRenderer.setColor(specialColor.r, specialColor.g, specialColor.b, ft * 0.26f);
            shapeRenderer.rect(viewLeft, 0, gameWidth, 22f);
            shapeRenderer.rect(viewLeft, gameHeight - 22f, gameWidth, 22f);
            shapeRenderer.rect(viewLeft, 0, 22f, gameHeight);
            shapeRenderer.rect(viewLeft + gameWidth - 22f, 0, 22f, gameHeight);
            shapeRenderer.circle(lx, ly, 60f + (1f - ft) * 130f, 30);
        }

        if (type == SpecialEffectType.BREW) {
            for (int i = 0; i < 6; i++) {
                float bx = lx - 36f + (i * 15f) + (float) Math.sin(runTime * 5f + i) * 6f;
                float by = ly + 50f - ((runTime * 75f + i * 24f) % 120f);
                shapeRenderer.setColor(1f, 0.84f, 0.28f, 0.55f * flash);
                shapeRenderer.circle(bx, by, 5f + (i % 3) * 2.5f, 12);
            }
        } else if (type == SpecialEffectType.RUSH) {
            for (int i = 0; i < 8; i++) {
                float sy = 90f + i * 74f;
                float sx = viewLeft + gameWidth - (((runTime * 1100f + i * 240f)) % (gameWidth + 200f));
                shapeRenderer.setColor(1f, 1f, 1f, 0.38f * flash);
                shapeRenderer.rect(sx, sy, 90f, 3f);
            }
            for (int i = 0; i < 3; i++) {
                shapeRenderer.setColor(i == 0 ? 1f : 0.45f, i == 1 ? 1f : 0.35f, i == 2 ? 1f : 0.85f, (0.45f - i * 0.12f) * flash);
                shapeRenderer.circle(lx - 26f - i * 24f, ly + (float) Math.sin(runTime * 16f + i) * 8f, 18f - i * 3f, 14);
            }
        } else if (type == SpecialEffectType.AEGEAN_MAGNET) {
            shapeRenderer.setColor(0.35f, 0.90f, 1f, 0.16f * flash);
            shapeRenderer.circle(lx, ly, 96f + pulse * 10f, 32);
            drawMagnetTethers(lx, ly, 240f, 0.35f, 0.95f, 1f, flash);
        } else if (type == SpecialEffectType.CAFFEINE_FOCUS) {
            shapeRenderer.setColor(0.24f, 0.12f, 0.05f, 0.26f * flash);
            shapeRenderer.rect(viewLeft, 0, gameWidth, 16f);
            shapeRenderer.rect(viewLeft, gameHeight - 16f, gameWidth, 16f);
            shapeRenderer.rect(viewLeft, 0, 16f, gameHeight);
            shapeRenderer.rect(viewLeft + gameWidth - 16f, 0, 16f, gameHeight);
        } else if (type == SpecialEffectType.IRON_STOMACH) {
            shapeRenderer.setColor(0.65f, 0.88f, 1f, 0.32f * flash);
            shapeRenderer.circle(lx, ly, 80f + pulse * 5f, 30);
        } else if (type == SpecialEffectType.SPICY_JETPACK) {
            for (int i = 0; i < 4; i++) {
                float ox = -24f - i * 18f;
                float oy = 16f + (float) Math.sin(runTime * 18f + i) * 7f;
                shapeRenderer.setColor(1f, 0.36f + i * 0.14f, 0.08f, (0.72f - i * 0.13f) * flash);
                shapeRenderer.circle(lx + ox, ly + oy, 18f - i * 2.5f, 12);
            }
            if (myWorld.isSpicyRescueAvailable()) {
                float barAlpha = 0.55f + 0.35f * (float) Math.abs(Math.sin(runTime * 6f));
                shapeRenderer.setColor(1f, 0.42f, 0.10f, barAlpha * flash);
                shapeRenderer.rect(viewLeft, gameHeight - 16f, gameWidth, 10f);
                shapeRenderer.setColor(1f, 0.86f, 0.30f, barAlpha * 0.85f * flash);
                shapeRenderer.rect(viewLeft, gameHeight - 12f, gameWidth, 4f);
            }
        } else if (type == SpecialEffectType.CLOUD_CUSHION) {
            shapeRenderer.setColor(1f, 0.88f, 0.45f, 0.20f * flash);
            shapeRenderer.circle(lx, ly + 10f, 76f + pulse * 6f, 26);
        } else if (type == SpecialEffectType.DRAGON_ROCKET) {
            shapeRenderer.setColor(1f, 0.82f, 0.15f, 0.72f * flash);
            shapeRenderer.rect(viewLeft, gameHeight - 18f, gameWidth, 12f);
            shapeRenderer.setColor(1f, 0.28f, 0.12f, 0.55f * flash);
            shapeRenderer.rect(viewLeft, gameHeight - 24f, gameWidth, 4f);
            for (int i = 0; i < 7; i++) {
                float sy = 100f + i * 78f;
                float sx = viewLeft + gameWidth - (((runTime * 1200f + i * 260f)) % (gameWidth + 200f));
                shapeRenderer.setColor(1f, 0.86f, 0.32f, 0.36f * flash);
                shapeRenderer.rect(sx, sy, 96f, 3f);
            }
        } else if (type == SpecialEffectType.ZEN_BLOSSOM) {
            shapeRenderer.setColor(1f, 0.72f, 0.84f, 0.20f * flash);
            shapeRenderer.circle(lx, ly, 78f + pulse * 6f, 26);
            drawMagnetTethers(lx, ly, 220f, 1f, 0.72f, 0.84f, flash);
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawMagnetTethers(float lx, float ly, float radius,
                                   float rCol, float gCol, float bCol, float flash) {
        Food[] onPlat = scroller.getOnPlatformFoods();
        Food[] aerial = scroller.getAerialFoods();
        for (int i = 0; i < onPlat.length; i++) {
            drawSingleTether(onPlat[i], lx, ly, radius, rCol, gCol, bCol, flash);
            drawSingleTether(aerial[i], lx, ly, radius, rCol, gCol, bCol, flash);
        }
    }

    private void drawSingleTether(Food food, float lx, float ly, float radius,
                                  float rCol, float gCol, float bCol, float flash) {
        if (!food.isVisible()) {
            return;
        }
        EffectType eff = food.getEffectType();
        if (eff != EffectType.BONUS && eff != EffectType.NEUTRAL) {
            return;
        }
        float fx = food.getX() + Food.BODY_WIDTH * 0.5f;
        float fy = food.getY() + Food.BODY_HEIGHT * 0.5f;
        float dx = lx - fx;
        float dy = ly - fy;
        if (dx * dx + dy * dy <= radius * radius) {
            shapeRenderer.setColor(rCol, gCol, bCol, 0.48f * flash);
            shapeRenderer.rectLine(lx, ly, fx, fy, 4f);
        }
    }

    private float activeSpecialHudWidth() {
        float leftEnd = HUD_LEFT + FLAG_W + 14f + Math.min(260f, Math.max(150f, gameWidth * 0.18f)) + 14f;
        float rightStart = jarX() - 18f - getDistancePillWidth() - 14f;
        float avail = rightStart - leftEnd;
        return Math.max(220f, Math.min(410f, avail));
    }

    private float activeSpecialHudX(float barW) {
        float leftEnd = HUD_LEFT + FLAG_W + 14f + Math.min(260f, Math.max(150f, gameWidth * 0.18f)) + 14f;
        float rightStart = jarX() - 18f - getDistancePillWidth() - 14f;
        float centered = viewLeft + (gameWidth - barW) * 0.5f;
        if (centered < leftEnd) {
            centered = leftEnd;
        }
        if (centered + barW > rightStart) {
            centered = Math.max(leftEnd, rightStart - barW);
        }
        return centered;
    }

    private void drawActiveSpecialHudBar(float runTime) {
        float barW = activeSpecialHudWidth();
        float barH = 74f;
        float x = activeSpecialHudX(barW);
        float y = HUD_TOP;
        float timer = myWorld.getSpecialTimer();
        float frac = myWorld.getSpecialDuration() > 0f
                ? clamp01(timer / myWorld.getSpecialDuration())
                : 0f;
        boolean expiring = timer <= 2.0f;
        float flash = expiring ? (0.45f + 0.55f * (float) Math.abs(Math.sin(runTime * 22f))) : 1f;

        String hex = myWorld.getActiveSpecialTintHex();
        if (hex != null) {
            parseHexColor(hex, specialColor);
        } else {
            specialColor.set(1f, 0.85f, 0.3f, 1f);
        }

        if (expiring) {
            shapeRenderer.setColor(1f, 0.36f, 0.18f, 0.94f * flash);
        } else {
            shapeRenderer.setColor(specialColor.r, specialColor.g, specialColor.b, 0.92f);
        }
        shapeRenderer.rect(x - 3f, y - 3f, barW + 6f, barH + 6f);

        shapeRenderer.setColor(0.06f, 0.08f, 0.14f, 0.90f);
        shapeRenderer.rect(x, y, barW, barH);

        shapeRenderer.setColor(0.18f, 0.22f, 0.30f, 0.88f);
        shapeRenderer.rect(x + 8f, y + barH - 13f, barW - 16f, 8f);
        if (expiring) {
            shapeRenderer.setColor(1f, 0.40f, 0.20f, 0.96f * flash);
        } else {
            shapeRenderer.setColor(specialColor.r, specialColor.g, specialColor.b, 0.96f);
        }
        shapeRenderer.rect(x + 8f, y + barH - 13f, (barW - 16f) * frac, 8f);
    }

    private void drawActiveSpecialHudText(float runTime) {
        SpecialEffectType type = myWorld.getActiveSpecialType();
        if (type == SpecialEffectType.NONE) {
            return;
        }
        float barW = activeSpecialHudWidth();
        float x = activeSpecialHudX(barW);
        float y = HUD_TOP;
        float timer = myWorld.getSpecialTimer();
        boolean expiring = timer <= 2.0f;

        String title = L10n.specialLabel(type);
        if (type == SpecialEffectType.NEON_COMBO && myWorld.getSpecialComboCount() > 0) {
            title = title + " X" + myWorld.getSpecialComboCount();
        }
        String timeStr = Math.max(0, (int) Math.ceil(timer)) + "S";
        String line1 = title + "  " + timeStr;

        float maxW = barW - 22f;
        assets.fontUpheaval.getData().setScale(TB * 0.72f);
        glyphLayout.setText(assets.fontUpheaval, line1);
        if (glyphLayout.width > maxW && maxW > 1f) {
            assets.fontUpheaval.getData().setScale(TB * 0.72f * (maxW / glyphLayout.width));
            glyphLayout.setText(assets.fontUpheaval, line1);
        }
        float tx1 = x + (barW - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.70f);
        assets.fontUpheaval.draw(batcher, line1, tx1 + 2f, y + 10f);
        if (expiring) {
            float pulse = (float) Math.abs(Math.sin(runTime * 22f));
            assets.fontUpheaval.setColor(1f, 0.45f + 0.50f * pulse, 0.25f, 1f);
        } else {
            assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        }
        assets.fontUpheaval.draw(batcher, line1, tx1, y + 8f);

        String hint = L10n.specialHint(type);
        if (type == SpecialEffectType.SPICY_JETPACK && !myWorld.isSpicyRescueAvailable()) {
            hint = L10n.t("hud.spicy_saver_used");
        }
        if (hint != null && !hint.isEmpty()) {
            assets.fontUpheaval.getData().setScale(TB * 0.58f);
            glyphLayout.setText(assets.fontUpheaval, hint);
            if (glyphLayout.width > maxW && maxW > 1f) {
                assets.fontUpheaval.getData().setScale(TB * 0.58f * (maxW / glyphLayout.width));
                glyphLayout.setText(assets.fontUpheaval, hint);
            }
            float tx2 = x + (barW - glyphLayout.width) * 0.5f;
            assets.fontUpheaval.setColor(0f, 0f, 0f, 0.65f);
            assets.fontUpheaval.draw(batcher, hint, tx2 + 1.5f, y + 36f);
            assets.fontUpheaval.setColor(1f, 0.94f, 0.45f, 1f);
            assets.fontUpheaval.draw(batcher, hint, tx2, y + 34f);
        }

        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.getData().setScale(TB);
    }

    private void drawReadyControlsHint() {
        String go = L10n.t("hud.tap_to_fly");
        assets.fontUpheaval.getData().setScale(TB * 1.15f);
        glyphLayout.setText(assets.fontUpheaval, go);
        float gx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        float gy = midY + 42f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.55f);
        assets.fontUpheaval.draw(batcher, go, gx + 2.5f, gy + 2.5f);
        assets.fontUpheaval.setColor(1f, 0.94f, 0.45f, 1f);
        assets.fontUpheaval.draw(batcher, go, gx, gy);

        String sub = L10n.t("hud.ready_hint");
        assets.fontUpheaval.getData().setScale(TB * 0.68f);
        glyphLayout.setText(assets.fontUpheaval, sub);
        float maxSubW = gameWidth - 64f;
        if (glyphLayout.width > maxSubW && maxSubW > 1f) {
            assets.fontUpheaval.getData().setScale(TB * 0.68f * (maxSubW / glyphLayout.width));
            glyphLayout.setText(assets.fontUpheaval, sub);
        }
        float sx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        float sy = gy + 48f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.55f);
        assets.fontUpheaval.draw(batcher, sub, sx + 2f, sy + 2f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 0.95f);
        assets.fontUpheaval.draw(batcher, sub, sx, sy);

        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.getData().setScale(TB);
    }

    private void drawPracticeBadge() {
        String badge = L10n.t("hud.practice");
        assets.fontUpheaval.getData().setScale(TB * 0.55f);
        float bx = HUD_LEFT;
        float by = HUD_TOP + FLAG_H + 10f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.65f);
        assets.fontUpheaval.draw(batcher, badge, bx + 1.5f, by + 1.5f);
        assets.fontUpheaval.setColor(1f, 0.85f, 0.30f, 1f);
        assets.fontUpheaval.draw(batcher, badge, bx, by);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.getData().setScale(TB);
    }

    private void drawPauseOverlay() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.05f, 0.07f, 0.12f, 0.62f);
        shapeRenderer.rect(viewLeft, 0, gameWidth, gameHeight);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();
        String title = L10n.t("hud.paused");
        assets.fontUpheaval.getData().setScale(TB * 1.4f);
        glyphLayout.setText(assets.fontUpheaval, title);
        float tx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.65f);
        assets.fontUpheaval.draw(batcher, title, tx + 3f, 128f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.draw(batcher, title, tx, 125f);
        assets.fontUpheaval.getData().setScale(TB);

        resumeButton.draw(batcher);
        restartButton.draw(batcher);
        exitButton.draw(batcher);

        drawLabelCentered(assets.fontUpheavalGray, L10n.t("hud.resume"), resumeButton);
        drawLabelCentered(assets.fontUpheavalGray, L10n.t("hud.restart"), restartButton);
        drawLabelCentered(assets.fontUpheavalGray, L10n.t("hud.exit"), exitButton);
        batcher.end();
    }

    private void drawResumingOverlay() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.05f, 0.07f, 0.12f, 0.42f);
        shapeRenderer.rect(viewLeft, 0, gameWidth, gameHeight);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        String digit = String.valueOf(myWorld.getResumeCountdownDigit());
        batcher.begin();
        batcher.enableBlending();
        assets.fontUpheaval.getData().setScale(TB * 3.0f);
        glyphLayout.setText(assets.fontUpheaval, digit);
        float tx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        float ty = (gameHeight - glyphLayout.height) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.65f);
        assets.fontUpheaval.draw(batcher, digit, tx + 4f, ty + 4f);
        assets.fontUpheaval.setColor(1f, 0.90f, 0.35f, 1f);
        assets.fontUpheaval.draw(batcher, digit, tx, ty);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.getData().setScale(TB);
        batcher.end();
    }

    private void drawGameOverOverlay(CountryConfig cfg) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.05f, 0.07f, 0.12f, 0.68f);
        shapeRenderer.rect(viewLeft, 0, gameWidth, gameHeight);

        // Compact journey progress bar inside Game Over screen
        float barW = Math.min(540f, gameWidth - 100f);
        float barH = 22f;
        float bx = viewLeft + (gameWidth - barW) * 0.5f;
        float by = 324f;
        float prog = clamp01(myWorld.getFloorsCleared() / (float) JourneyConfig.TOTAL_FLOORS);
        shapeRenderer.setColor(0.18f, 0.22f, 0.30f, 0.95f);
        shapeRenderer.rect(bx, by, barW, barH);
        shapeRenderer.setColor(1f, 0.85f, 0.30f, 0.96f);
        shapeRenderer.rect(bx, by, barW * prog, barH);
        shapeRenderer.setColor(1f, 1f, 1f, 0.85f);
        for (int i = 1; i < JourneyConfig.COUNTRY_COUNT; i++) {
            shapeRenderer.rect(bx + barW * i / JourneyConfig.COUNTRY_COUNT, by, 1.5f, barH);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();

        // Explicit cause of death
        String cause = myWorld.getDeathReason() == DeathReason.OUT_OF_LARD
                ? L10n.t("hud.out_of_lard")
                : L10n.t("hud.fell_from_sky");
        assets.fontUpheavalRed.getData().setScale(TB * 1.45f);
        glyphLayout.setText(assets.fontUpheavalRed, cause);
        float maxCauseW = gameWidth - 64f;
        if (glyphLayout.width > maxCauseW && maxCauseW > 1f) {
            assets.fontUpheavalRed.getData().setScale(TB * 1.45f * (maxCauseW / glyphLayout.width));
            glyphLayout.setText(assets.fontUpheavalRed, cause);
        }
        float cx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        assets.fontUpheavalRed.setColor(0f, 0f, 0f, 0.65f);
        assets.fontUpheavalRed.draw(batcher, cause, cx + 3f, 193f);
        assets.fontUpheavalRed.setColor(1f, 0.42f, 0.36f, 1f);
        assets.fontUpheavalRed.draw(batcher, cause, cx, 190f);
        assets.fontUpheavalRed.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheavalRed.getData().setScale(TB);

        drawHiScore(cfg);

        int kmLeft = Math.max(0, JourneyConfig.TOTAL_KM - myWorld.getDistanceKm());
        String rem = myWorld.isPracticeRun()
                ? L10n.tf("hud.km_rem_practice_fmt", kmLeft)
                : L10n.tf("hud.km_rem_fmt", kmLeft);
        assets.fontUpheaval.getData().setScale(TB * 0.68f);
        glyphLayout.setText(assets.fontUpheaval, rem);
        float rx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(1f, 0.92f, 0.58f, 1f);
        assets.fontUpheaval.draw(batcher, rem, rx, 358f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.getData().setScale(TB);

        againButton.draw(batcher);
        exitButton.draw(batcher);
        drawLabelCentered(assets.fontUpheavalGray, L10n.t("hud.try_again"), againButton);
        drawLabelCentered(assets.fontUpheavalGray, L10n.t("hud.exit"), exitButton);
        batcher.end();
    }

    private float jarX() {
        return hudRight() - lardE.getRegionWidth() * HS;
    }

    private void drawLardJar(int lardLevel, float runTime) {
        boolean lowLard = lardLevel > 0 && lardLevel <= GameWorld.LOW_LARD_THRESHOLD && !lorenzo.isFreeJumpMode();
        float shakeX = lowLard ? (float) Math.sin(runTime * 38f) * 3.5f : 0f;
        float jw = lardE.getRegionWidth() * HS;
        float jh = lardE.getRegionHeight() * HS;
        float jx = jarX() + shakeX;

        if (lowLard) {
            float p = (float) Math.abs(Math.sin(runTime * 10f));
            batcher.setColor(1f, 0.45f + 0.45f * p, 0.45f + 0.45f * p, 1f);
        } else {
            batcher.setColor(Color.WHITE);
        }
        batcher.draw(lardE, jx, HUD_TOP, jw, jh);

        // Draw jar truly empty at 0 lard
        int srcH = 120;
        if (lardLevel > 0) {
            int lvl = Math.min(srcH, lardLevel);
            lardFill.setTexture(lardF.getTexture());
            lardFill.setRegion(74, srcH - lvl, 74, lvl);
            lardFill.flip(false, true);
            batcher.draw(lardFill, jx, HUD_TOP + jh - lvl * HS, jw, lvl * HS);
        }
        batcher.setColor(Color.WHITE);

        String num = String.valueOf(lardLevel);
        glyphLayout.setText(assets.fontUpheaval, num);
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.6f);
        assets.fontUpheaval.draw(batcher, num, jx + (jw - glyphLayout.width) / 2f + 2f, HUD_TOP + jh * 0.5f - glyphLayout.height / 2f + 2f);
        assets.fontUpheaval.setColor(1f, lowLard ? 0.35f : 1f, lowLard ? 0.35f : 1f, 1f);
        assets.fontUpheaval.draw(batcher, num, jx + (jw - glyphLayout.width) / 2f, HUD_TOP + jh * 0.5f - glyphLayout.height / 2f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);

        if (lorenzo.isFreeJumpMode()) {
            String freeText = L10n.t("hud.free");
            assets.fontUpheavalGreen.getData().setScale(TB * 0.52f);
            glyphLayout.setText(assets.fontUpheavalGreen, freeText);
            float fx = jx + (jw - glyphLayout.width) / 2f;
            float fy = HUD_TOP + jh * 0.72f;
            assets.fontUpheavalGreen.setColor(0f, 0f, 0f, 0.7f);
            assets.fontUpheavalGreen.draw(batcher, freeText, fx + 1.5f, fy + 1.5f);
            assets.fontUpheavalGreen.setColor(0.55f, 1f, 0.62f, 1f);
            assets.fontUpheavalGreen.draw(batcher, freeText, fx, fy);
            assets.fontUpheavalGreen.setColor(1f, 1f, 1f, 1f);
            assets.fontUpheavalGreen.getData().setScale(TB);
        }
    }

    private void drawPlatforms(CountryConfig cfg, float runTime) {
        if (myWorld.isSpecialActive() && myWorld.getActiveSpecialType() == SpecialEffectType.NEON_COMBO) {
            float flip = (float) Math.sin(myWorld.getSpecialTimer() * 8f);
            if (flip >= 0f) {
                cloudTint.set(0.95f, 0.45f, 1f, 1f);
            } else {
                cloudTint.set(1f, 0.36f, 0.72f, 1f);
            }
        } else if (myWorld.isSpecialActive() && myWorld.getActiveSpecialType() == SpecialEffectType.CLOUD_CUSHION) {
            cloudTint.set(0.95f, 0.98f, 0.78f, 1f);
        } else {
            cloudTint.set(cfg.platformTintR, cfg.platformTintG, cfg.platformTintB, 1f);
        }

        Cplatform[] platforms = scroller.getPlatforms();
        for (int i = 0; i < platforms.length; i++) {
            Cplatform p = platforms[i];
            PlatformType type = p.getType();
            float px = p.getX();
            float py = p.getY();

            if (type == PlatformType.CRUMBLE) {
                float alpha = p.isCrumbleFalling() ? 0.72f : 1f;
                if (p.isCrumbling()) {
                    float t = p.getCrumbleProgress();
                    batcher.setColor(lerp(0.58f, 0.95f, t), lerp(0.50f, 0.38f, t), lerp(0.62f, 0.24f, t), alpha);
                } else {
                    batcher.setColor(0.52f, 0.50f, 0.62f, alpha);
                }
                px += p.getShakeOffsetX();
                py += p.getShakeOffsetY();
            } else if (type == PlatformType.MOVING) {
                batcher.setColor(0.42f, 0.95f, 0.92f, 1f);
            } else if (type == PlatformType.BOUNCE) {
                batcher.setColor(1f, 0.80f, 0.18f, 1f);
                if (p.getBounceAnimTimer() > 0f) {
                    py += 5f * (p.getBounceAnimTimer() / 0.25f);
                }
            } else if (type == PlatformType.FAKE) {
                float alpha;
                if (p.isDissolved()) {
                    alpha = 0.48f * clamp01(p.getDissolveTimer() / Cplatform.DISSOLVE_DURATION);
                } else {
                    alpha = 0.38f + 0.16f * (float) Math.abs(Math.sin(runTime * 4.5f + p.getFloorNumber()));
                }
                if (alpha <= 0.02f) {
                    continue;
                }
                // Ghostly pale-violet mirage tint so it stays obvious on bright white/sky backgrounds
                batcher.setColor(0.76f, 0.62f, 0.98f, alpha);
            } else {
                batcher.setColor(cloudTint);
            }
            drawThreeSliceCloud(px, py, p.getWidth(), p.getHeight());
        }
        batcher.setColor(Color.WHITE);
    }

    private void drawPlatformOverlays(float runTime) {
        Cplatform[] platforms = scroller.getPlatforms();
        float right = viewLeft + gameWidth;
        boolean cushionActive = myWorld.isRunning()
                && myWorld.isSpecialActive()
                && myWorld.getActiveSpecialType() == SpecialEffectType.CLOUD_CUSHION;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        for (int i = 0; i < platforms.length; i++) {
            Cplatform p = platforms[i];
            float px = p.getX();
            float py = p.getY();
            float pw = p.getWidth();
            float ph = p.getHeight();
            if (px + pw < viewLeft - 40f || px > right + 40f) {
                continue;
            }
            PlatformType type = p.getType();

            // Cushion glow ONLY under solid non-falling, non-FAKE clouds
            if (cushionActive && type != PlatformType.FAKE && !p.isCrumbleFalling()) {
                shapeRenderer.setColor(1f, 0.90f, 0.42f, 0.34f);
                shapeRenderer.rect(px - 4f, py + ph - 3f, pw + 8f, 9f);
            }

            if (type == PlatformType.NORMAL) {
                continue;
            }
            float cx = px + pw * 0.5f;

            if (type == PlatformType.CRUMBLE) {
                float sx = px + p.getShakeOffsetX();
                float sy = py + p.getShakeOffsetY();
                if (p.isCrumbling()) {
                    shapeRenderer.setColor(1f, 0.45f, 0.16f, 0.96f);
                } else {
                    shapeRenderer.setColor(0.16f, 0.12f, 0.22f, 0.90f);
                }
                float x1 = sx + pw * 0.20f;
                float x2 = sx + pw * 0.37f;
                float x3 = sx + pw * 0.52f;
                float x4 = sx + pw * 0.68f;
                float x5 = sx + pw * 0.82f;
                shapeRenderer.rectLine(x1, sy + 6f, x2, sy + ph - 7f, 2.8f);
                shapeRenderer.rectLine(x2, sy + ph - 7f, x3, sy + 8f, 2.8f);
                shapeRenderer.rectLine(x3, sy + 8f, x4, sy + ph - 6f, 2.8f);
                shapeRenderer.rectLine(x4, sy + ph - 6f, x5, sy + 9f, 2.8f);

                if (p.isCrumbling() || p.isCrumbleFalling()) {
                    float drop = p.isCrumbleFalling() ? 10f : (p.getCrumbleProgress() * 14f);
                    shapeRenderer.setColor(0.55f, 0.44f, 0.56f, 0.85f);
                    shapeRenderer.rect(sx + pw * 0.28f, sy + ph + drop, 7f, 7f);
                    shapeRenderer.rect(sx + pw * 0.56f, sy + ph + drop * 1.35f + 3f, 6f, 6f);
                    shapeRenderer.rect(sx + pw * 0.74f, sy + ph + drop * 0.85f + 2f, 5f, 5f);
                }
            } else if (type == PlatformType.MOVING) {
                float amp = p.getMoveAmplitude();
                if (amp > 0f) {
                    float topY = Math.max(145f, p.getBaseY() - amp) + ph * 0.5f;
                    float botY = Math.min(665f, p.getBaseY() + amp) + ph * 0.5f;
                    shapeRenderer.setColor(0.32f, 0.96f, 0.94f, 0.52f);
                    for (float dy = topY; dy <= botY; dy += 20f) {
                        shapeRenderer.circle(cx, dy, 3.2f, 8);
                    }
                }
                shapeRenderer.setColor(0.05f, 0.30f, 0.36f, 0.92f);
                shapeRenderer.triangle(cx, py + 4f, cx - 8f, py + 13f, cx + 8f, py + 13f);
                shapeRenderer.triangle(cx, py + ph - 4f, cx - 8f, py + ph - 13f, cx + 8f, py + ph - 13f);
            } else if (type == PlatformType.BOUNCE) {
                float bounceOffset = p.getBounceAnimTimer() > 0f
                        ? (p.getBounceAnimTimer() / 0.25f) * 8f
                        : (float) Math.sin(runTime * 7f) * 2.5f;
                float topY = py - bounceOffset;
                shapeRenderer.setColor(1f, 0.96f, 0.52f, 0.96f);
                shapeRenderer.rectLine(cx - 16f, topY + 6f, cx, topY - 6f, 3.5f);
                shapeRenderer.rectLine(cx, topY - 6f, cx + 16f, topY + 6f, 3.5f);
                shapeRenderer.setColor(0.95f, 0.58f, 0.08f, 0.95f);
                shapeRenderer.rectLine(cx - 12f, topY + 18f, cx, topY + 7f, 3.5f);
                shapeRenderer.rectLine(cx, topY + 7f, cx + 12f, topY + 18f, 3.5f);

                if (p.getBounceAnimTimer() > 0f) {
                    float bt = 1f - (p.getBounceAnimTimer() / 0.25f);
                    shapeRenderer.setColor(1f, 0.90f, 0.35f, (1f - bt) * 0.65f);
                    shapeRenderer.circle(cx, py + 4f, 22f + bt * 52f, 24);
                }
            } else if (type == PlatformType.FAKE) {
                if (!p.isDissolved()) {
                    float pulse = 0.50f + 0.32f * (float) Math.abs(Math.sin(runTime * 5f + p.getFloorNumber()));
                    shapeRenderer.setColor(0.90f, 0.72f, 1f, pulse);
                    float seg = 14f;
                    float step = 22f;
                    for (float dx = 6f; dx + seg <= pw - 6f; dx += step) {
                        shapeRenderer.rect(px + dx, py, seg, 2.5f);
                        shapeRenderer.rect(px + dx, py + ph - 2.5f, seg, 2.5f);
                    }
                    shapeRenderer.rect(px + 2f, py + 6f, 2.5f, ph - 12f);
                    shapeRenderer.rect(px + pw - 4.5f, py + 6f, 2.5f, ph - 12f);
                } else if (p.getDissolveTimer() > 0f) {
                    float dt = 1f - clamp01(p.getDissolveTimer() / Cplatform.DISSOLVE_DURATION);
                    float ma = (1f - dt) * 0.55f;
                    shapeRenderer.setColor(0.92f, 0.85f, 1f, ma);
                    for (int k = 0; k < 5; k++) {
                        float mx = px + (k + 0.5f) * (pw / 5f);
                        float my = py + ph * 0.5f - dt * (18f + (k % 2) * 14f);
                        shapeRenderer.circle(mx, my, 10f + dt * 16f, 12);
                    }
                }
            }
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // Draw crisp "?" glyphs on intact FAKE mirage clouds
        batcher.begin();
        batcher.enableBlending();
        assets.fontUpheaval.getData().setScale(TB * 0.65f);
        assets.fontUpheaval.setColor(1f, 0.90f, 1f, 0.88f);
        for (int i = 0; i < platforms.length; i++) {
            Cplatform p = platforms[i];
            if (p.getType() == PlatformType.FAKE && !p.isDissolved()
                    && p.getX() + p.getWidth() >= viewLeft - 20f && p.getX() <= right + 20f) {
                glyphLayout.setText(assets.fontUpheaval, "?");
                float qx = p.getX() + (p.getWidth() - glyphLayout.width) * 0.5f;
                float qy = p.getY() + (p.getHeight() - glyphLayout.height) * 0.5f;
                assets.fontUpheaval.draw(batcher, "?", qx, qy);
            }
        }
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.getData().setScale(TB);
        batcher.end();
    }

    private void drawThreeSliceCloud(float x, float y, float width, float height) {
        float capW = Math.min(CLOUD_CAP_W, width * 0.4f);
        float midW = Math.max(0f, width - 2f * capW);
        batcher.draw(cloudLeft, x, y, capW, height);
        if (midW > 0f) {
            batcher.draw(cloudMid, x + capW, y, midW, height);
        }
        batcher.draw(cloudRight, x + capW + midW, y, capW, height);
    }

    private void drawFood() {
        Food[] onPlat = scroller.getOnPlatformFoods();
        Food[] aerial = scroller.getAerialFoods();
        for (int i = 0; i < onPlat.length; i++) {
            drawFoodItem(onPlat[i]);
            drawFoodItem(aerial[i]);
        }
    }

    private void drawFoodItem(Food food) {
        if (food.isVisible()) {
            TextureRegion region = assets.getFoodRegion(food.getKind());
            if (region != null) {
                batcher.draw(region, food.getX(), food.getY(), food.getWidth(), food.getHeight());
            }
        }
    }

    private void drawLorenzoFrame(TextureRegion region) {
        float w = lorenzo.getWidth();
        float h = lorenzo.getHeight();
        batcher.draw(region,
                lorenzo.getX(), lorenzo.getY(),
                w * 0.5f, h * 0.5f,
                w, h,
                lorenzo.getScaleX(), lorenzo.getScaleY(),
                lorenzo.getRotation());
    }

    private void drawLorenzoReady() {
        drawLorenzoFrame(lr);
    }

    private void drawLorenzoPaused() {
        drawLorenzoFrame(lr);
    }

    private void drawLorenzo(float runTime) {
        if (lorenzo.isFlying()) {
            drawLorenzoFrame(lorenzoFlyAnim.getKeyFrame(runTime));
        } else if (lorenzo.isLanded()) {
            drawLorenzoFrame(lorenzoRunAnim.getKeyFrame(runTime));
        } else {
            // Includes both isJumped() and the coyote-time window so Lorenzo NEVER blinks invisible
            drawLorenzoFrame(lr);
        }
    }

    private void drawLorenzosMsg() {
        String msg = lorenzo.getMsg();
        if (msg != null && !msg.isEmpty()) {
            int length = msg.length();
            float yOffset = myWorld.getLastEatenTimer() > 0f ? 62f : 30f;

            if (lorenzo.getMsgType() == MessageType.POSITIVE) {
                assets.fontUpheavalGreen.getData().setScale(TB * 1.1f);
                assets.fontUpheavalGreen.draw(batcher, msg, Math.max(16f, lorenzo.getX() - (5 * length)), lorenzo.getY() - yOffset);
                assets.fontUpheavalGreen.getData().setScale(TB);
            } else if (lorenzo.getMsgType() == MessageType.NEGATIVE) {
                assets.fontUpheavalRed.getData().setScale(TB * 1.1f);
                assets.fontUpheavalRed.draw(batcher, msg, Math.max(16f, lorenzo.getX() - (5 * length)), lorenzo.getY() - yOffset);
                assets.fontUpheavalRed.getData().setScale(TB);
            } else if (lorenzo.getMsgType() == MessageType.NEUTRAL) {
                assets.fontUpheavalGray.getData().setScale(TB * 1.1f);
                assets.fontUpheavalGray.draw(batcher, msg, Math.max(16f, lorenzo.getX() - (5 * length)), lorenzo.getY() - yOffset);
                assets.fontUpheavalGray.getData().setScale(TB);
            }
        }
    }

    private void drawEatenFoodToast() {
        float timer = myWorld.getLastEatenTimer();
        String text = myWorld.getLastEatenText();
        if (timer <= 0f || text == null || text.isEmpty()) {
            return;
        }

        float progress = 1f - clamp01(timer / GameWorld.EATEN_TOAST_DURATION);
        float alpha = timer < 0.45f ? clamp01(timer / 0.45f) : 1f;

        EffectType effect = myWorld.getLastEatenEffectType();
        BitmapFont font;
        float scale;
        if (effect == EffectType.SPECIAL) {
            font = assets.fontUpheavalGreen;
            scale = 0.96f;
        } else if (effect == EffectType.BONUS) {
            font = assets.fontUpheavalGreen;
            scale = 0.82f;
        } else if (effect == EffectType.MALUS) {
            font = assets.fontUpheavalRed;
            scale = 0.82f;
        } else {
            font = assets.fontUpheaval;
            scale = 0.80f;
        }

        font.getData().setScale(TB * scale);
        glyphLayout.setText(font, text);

        float x = myWorld.getLastEatenX() - glyphLayout.width * 0.5f;
        float maxX = Math.max(16f, viewLeft + gameWidth - safeRight - glyphLayout.width - 16f);
        if (x < 16f) x = 16f;
        if (x > maxX) x = maxX;
        float y = Math.max(114f, myWorld.getLastEatenY() - 42f * Interpolation.pow2Out.apply(progress));

        font.setColor(0f, 0f, 0f, alpha * 0.6f);
        font.draw(batcher, text, x + 2f, y + 2f);
        font.setColor(1f, 1f, 1f, alpha);
        font.draw(batcher, text, x, y);

        font.setColor(1f, 1f, 1f, 1f);
        font.getData().setScale(TB);
    }

    private void drawPauseButtonVector() {
        float cx = pauseButton.getX() + pauseButton.getWidth() * 0.5f;
        float cy = pauseButton.getY() + pauseButton.getHeight() * 0.5f;
        float r = pauseButton.getWidth() * 0.5f;
        boolean pressed = pauseButton.isPressed();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        shapeRenderer.setColor(0f, 0f, 0f, 0.35f);
        shapeRenderer.circle(cx + 2f, cy + 3f, r, 32);

        shapeRenderer.setColor(1f, 1f, 1f, pressed ? 0.95f : 0.85f);
        shapeRenderer.circle(cx, cy, r, 32);

        shapeRenderer.setColor(0.08f, 0.11f, 0.18f, pressed ? 0.90f : 0.72f);
        shapeRenderer.circle(cx, cy, r - 3.5f, 32);

        float barW = 10f;
        float barH = 34f;
        float gap = 11f;
        shapeRenderer.setColor(1f, 1f, 1f, 0.96f);
        shapeRenderer.rect(cx - gap * 0.5f - barW, cy - barH * 0.5f, barW, barH);
        shapeRenderer.rect(cx + gap * 0.5f, cy - barH * 0.5f, barW, barH);

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private float getDistancePillWidth() {
        String kmText = myWorld.getDistanceKm() + " KM";
        assets.fontUpheaval.getData().setScale(TB * 0.92f);
        glyphLayout.setText(assets.fontUpheaval, kmText);
        assets.fontUpheaval.getData().setScale(TB);
        return glyphLayout.width + 62f;
    }

    private void drawDistanceHudBackgroundAndIcon() {
        float jarMidY = HUD_TOP + lardE.getRegionHeight() * HS * 0.5f;
        float pillH = 50f;
        float pillW = getDistancePillWidth();
        float pillRight = jarX() - 18f;
        float pillX = pillRight - pillW;
        float pillY = jarMidY - pillH * 0.5f;
        float r = pillH * 0.5f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        shapeRenderer.setColor(0.08f, 0.11f, 0.18f, 0.68f);
        shapeRenderer.rect(pillX + r, pillY, Math.max(0f, pillW - pillH), pillH);
        shapeRenderer.circle(pillX + r, pillY + r, r, 20);
        shapeRenderer.circle(pillRight - r, pillY + r, r, 20);

        float ix = pillX + 26f;
        float iy = jarMidY;
        shapeRenderer.setColor(1f, 0.86f, 0.32f, 0.95f);
        shapeRenderer.triangle(ix + 12f, iy, ix - 9f, iy - 9f, ix - 4f, iy);
        shapeRenderer.triangle(ix + 12f, iy, ix - 4f, iy, ix - 9f, iy + 9f);
        shapeRenderer.triangle(ix - 5f, iy, ix - 12f, iy - 5f, ix - 10f, iy);
        shapeRenderer.triangle(ix - 5f, iy, ix - 10f, iy, ix - 12f, iy + 5f);

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawJourneyHud(CountryConfig cfg) {
        String km = myWorld.getDistanceKm() + " KM";
        float jarMidY = HUD_TOP + lardE.getRegionHeight() * HS * 0.5f;
        assets.fontUpheaval.getData().setScale(TB * 0.92f);
        glyphLayout.setText(assets.fontUpheaval, km);
        float x = jarX() - 36f - glyphLayout.width;
        float y = jarMidY - glyphLayout.height / 2f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.6f);
        assets.fontUpheaval.draw(batcher, km, x + 2f, y + 2f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.draw(batcher, km, x, y);
        assets.fontUpheaval.getData().setScale(TB);
    }

    private void drawJourneyProgressBar(CountryConfig cfg) {
        float barX = HUD_LEFT + FLAG_W + 14f;
        float barW = Math.min(260f, Math.max(150f, gameWidth * 0.18f));
        float barH = 18f;
        float barY = HUD_TOP + 2f + (FLAG_H - barH) / 2f;
        float progress = Math.min(1f, myWorld.getFloorsCleared() / (float) JourneyConfig.TOTAL_FLOORS);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        shapeRenderer.setColor(0f, 0f, 0f, 0.6f);
        shapeRenderer.rect(HUD_LEFT - 2f, HUD_TOP - 1f, FLAG_W + 4f, FLAG_H + 4f);
        CountryFlagRenderer.drawFlag(shapeRenderer, cfg.id, HUD_LEFT, HUD_TOP + 1f, FLAG_W, FLAG_H, 1f);

        shapeRenderer.setColor(0.1f, 0.1f, 0.14f, 0.7f);
        shapeRenderer.rect(barX, barY, barW, barH);
        shapeRenderer.setColor(1f, 0.85f, 0.3f, 0.95f);
        shapeRenderer.rect(barX, barY, barW * progress, barH);

        shapeRenderer.setColor(1f, 1f, 1f, 0.85f);
        for (int i = 1; i < JourneyConfig.COUNTRY_COUNT; i++) {
            float tx = barX + (barW * i / JourneyConfig.COUNTRY_COUNT);
            shapeRenderer.rect(tx, barY, 1.5f, barH);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private float getBannerAlpha() {
        if (myWorld.isReady()) {
            return 1f;
        }
        float timer = myWorld.getBannerTimer();
        if (timer <= 0f) {
            return 0f;
        }
        float alpha = 1f;
        if (timer < 0.6f) {
            alpha = timer / 0.6f;
        } else if (timer > GameWorld.BANNER_DURATION - 0.35f) {
            alpha = (GameWorld.BANNER_DURATION - timer) / 0.35f;
        }
        return clamp01(alpha);
    }

    private void drawCountryBanner(CountryConfig cfg) {
        float alpha = getBannerAlpha();
        if (alpha <= 0.01f) {
            return;
        }

        String title = L10n.tf("hud.country_banner_fmt", cfg.index + 1, L10n.countryName(cfg));
        String sub = L10n.countrySubtitle(cfg) + " (" + ((cfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR) + " KM)";

        assets.fontUpheaval.getData().setScale(TB * 0.8f);
        glyphLayout.setText(assets.fontUpheaval, title);
        float tx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, alpha * 0.60f);
        assets.fontUpheaval.draw(batcher, title, tx + 2f, BANNER_TEXT_Y + 2f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, alpha);
        assets.fontUpheaval.draw(batcher, title, tx, BANNER_TEXT_Y);

        assets.fontUpheaval.getData().setScale(TB * 0.6f);
        glyphLayout.setText(assets.fontUpheaval, sub);
        float sx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, alpha * 0.60f);
        assets.fontUpheaval.draw(batcher, sub, sx + 2f, BANNER_TEXT_Y + 40f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, alpha);
        assets.fontUpheaval.draw(batcher, sub, sx, BANNER_TEXT_Y + 38f);

        assets.fontUpheaval.getData().setScale(TB);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
    }

    private void drawBorderFadeOverlay(CountryConfig cfg) {
        float timer = myWorld.getBorderFadeTimer();
        if (timer <= 0f) {
            return;
        }
        float t = 1f - clamp01(timer / GameWorld.BORDER_FADE_DURATION);
        // Gentle 0.25 peak wash so platforms stay visible during transitions
        float alpha = 0.25f * (float) Math.sin(t * Math.PI);

        float rCol = lerp(0.06f, cfg.skyR, 0.30f);
        float gCol = lerp(0.08f, cfg.skyG, 0.30f);
        float bCol = lerp(0.14f, cfg.skyB, 0.30f);
        shapeRenderer.setColor(rCol, gCol, bCol, clamp01(alpha));
        shapeRenderer.rect(viewLeft, 0, gameWidth, gameHeight);
    }

    private void drawCountryBannerFlag(CountryConfig cfg) {
        float alpha = getBannerAlpha();
        if (alpha <= 0.01f) {
            return;
        }
        float pop = 1f;
        if (!myWorld.isReady()) {
            float elapsed = GameWorld.BANNER_DURATION - myWorld.getBannerTimer();
            pop = elapsed < 0.35f
                    ? 0.90f + 0.10f * Interpolation.pow2Out.apply(elapsed / 0.35f)
                    : 1f;
        }
        float w = 160f * pop;
        float h = 102f * pop;
        float x = viewLeft + (gameWidth - w) * 0.5f;
        float y = BANNER_FLAG_Y + (102f - h) * 0.5f;
        CountryFlagRenderer.drawFlag(shapeRenderer, cfg.id, x, y, w, h, alpha);
    }

    private void drawHiScore(CountryConfig cfg) {
        String t;
        if (myWorld.isPracticeRun()) {
            int best = prefs.getPracticeBestKm(myWorld.getStartCountryIndex());
            t = L10n.tf("hud.score_practice_fmt", myWorld.getDistanceKm(), L10n.countryName(cfg), best);
        } else if (myWorld.isHighScore()) {
            t = L10n.tf("hud.score_new_record_fmt", prefs.getHighScore(), L10n.countryName(cfg));
        } else {
            t = L10n.tf("hud.score_normal_fmt", prefs.getLastScore(), L10n.countryName(cfg), prefs.getHighScore());
        }

        float scale = TB * 0.9f;
        assets.fontUpheaval.getData().setScale(scale);
        glyphLayout.setText(assets.fontUpheaval, t);
        float maxW = gameWidth - 64f;
        if (glyphLayout.width > maxW && maxW > 1f) {
            scale *= maxW / glyphLayout.width;
            assets.fontUpheaval.getData().setScale(scale);
            glyphLayout.setText(assets.fontUpheaval, t);
        }
        float x = viewLeft + (gameWidth - glyphLayout.width) / 2f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.65f);
        assets.fontUpheaval.draw(batcher, t, x + 2f, 267f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.draw(batcher, t, x, 265f);
        assets.fontUpheaval.getData().setScale(TB);
    }

    private void initGameObjects() {
        lorenzo = myWorld.getLorenzo();
        scroller = myWorld.getScroller();
    }

    private void initAssets() {
        lr = assets.lorenzo;
        cloudLeft = assets.cloudLeft;
        cloudMid = assets.cloudMid;
        cloudRight = assets.cloudRight;
        lardE = assets.lardEmpty;
        lardF = assets.lardFull;

        buttonDown = assets.buttonDown;
        buttonUp = assets.buttonUp;
        buttonSmallUp = assets.buttonSmallUp;
        buttonSmallDown = assets.buttonSmallDown;

        lorenzoRunAnim = assets.lorenzoRunAnim;
        lorenzoFlyAnim = assets.lorenzoFlyAnim;
    }

    public void prepareTransition(int r, int g, int b, float duration) {
        transitionColor.set(r / 255.0f, g / 255.0f, b / 255.0f, 1f);
        transitionDuration = Math.max(0.001f, duration);
        transitionElapsed = 0f;
        transitionAlpha = 1f;
    }

    private void drawTransition(float delta) {
        if (transitionAlpha > 0f) {
            transitionElapsed = Math.min(transitionDuration, transitionElapsed + delta);
            transitionAlpha = 1f - Interpolation.pow2Out.apply(transitionElapsed / transitionDuration);
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeType.Filled);
            shapeRenderer.setColor(transitionColor.r, transitionColor.g, transitionColor.b, transitionAlpha);
            shapeRenderer.rect(viewLeft, 0, gameWidth, gameHeight);
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
    }

    private void prepareFonts() {
        assets.fontUpheaval.getData().setScale(TB);
        assets.fontUpheavalGray.getData().setScale(TB);
        assets.fontUpheavalRed.getData().setScale(TB);
        assets.fontUpheavalGreen.getData().setScale(TB);
        assets.fontUpheavalGray.setColor(1, 1, 1, 1);
        assets.fontUpheavalGreen.setColor(1, 1, 1, 1);
        assets.fontUpheavalRed.setColor(1, 1, 1, 1);
        assets.fontUpheaval.setColor(1, 1, 1, 1);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float smoothstep(float t) {
        float c = clamp01(t);
        return c * c * (3f - 2f * c);
    }

    private static float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }

    private static void parseHexColor(String hex, Color out) {
        try {
            String clean = hex.startsWith("#") ? hex.substring(1) : hex;
            int rgb = Integer.parseInt(clean, 16);
            out.set(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1f);
        } catch (NumberFormatException e) {
            out.set(Color.ORANGE);
        }
    }

    public Button getAgainButton() {
        return againButton;
    }

    public Button getExitButton() {
        return exitButton;
    }

    public Button getPauseButton() {
        return pauseButton;
    }

    public Button getResumeButton() {
        return resumeButton;
    }

    public Button getRestartButton() {
        return restartButton;
    }

}
