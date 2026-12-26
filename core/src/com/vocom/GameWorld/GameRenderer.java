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
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.GameObjects.Cplatform;
import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Lorenzo;
import com.vocom.GameObjects.Lorenzo.MessageType;
import com.vocom.GameObjects.ScrollHandler;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.CountryConfig.AmbientParticles;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Journey.SpecialEffectType;
import com.vocom.UI.Button;

public class GameRenderer {

    private static final int PARTICLE_COUNT = 28;
    private static final float CLOUD_CAP_W = 40f;

    private final GameWorld myWorld;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final ShapeRenderer shapeRenderer;
    private final SpriteBatch batcher;

    /** Design size of the world; the viewport extends horizontally on wider screens. */
    private static final float BASE_W = 960f;
    private static final float MAX_W = 2000f;
    /** Text boost: fonts are baked small (21px line) for a 720-unit tall world; phones need more. */
    private static final float TB = 1.6f;
    /** HUD icon scale. */
    private static final float HS = 1.3f;
    private static final float MENU_BTN_S = 1.45f;
    private static final float PAUSE_SIZE = 68f;

    /** Margins that keep the HUD clear of rounded screen corners. */
    private static final float HUD_MARGIN_X = 56f;
    private static final float HUD_TOP = 30f;

    private int gameWidth;
    private float viewLeft = 0f;
    private float safeLeft = 0f;
    private float safeRight = 0f;
    private final int gameHeight;
    private final int midY;

    private final Random r = new Random();

    // Game Objects
    private Lorenzo lorenzo;
    private ScrollHandler scroller;

    // Game Assets
    private TextureRegion lr, cloudLeft, cloudMid, cloudRight, lardE, lardF, scoreCoin;
    private TextureRegion buttonDown, buttonUp, buttonSmallDown, buttonSmallUp;

    private Button againButton, exitButton, pauseButton, resumeButton;
    private final TextureRegion lardFill = new TextureRegion();
    private final Color transitionColor = new Color();
    private final Color skyColor = new Color();
    private final Color specialColor = new Color();
    private final Color cloudTint = new Color();
    private final GlyphLayout glyphLayout = new GlyphLayout();

    private Animation<TextureRegion> lorenzoRunAnim, lorenzoFlyAnim;

    // Parallax horizon scroll
    private float horizonScrollX = 0f;

    // Transition fade state
    private float transitionElapsed = 0f;
    private float transitionDuration = 0.5f;
    private float transitionAlpha = 0f;

    // Zero-GC ambient particle pool (snow / sakura)
    private final float[] pX = new float[PARTICLE_COUNT];
    private final float[] pY = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pSize = new float[PARTICLE_COUNT];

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

        prepareTransition(255, 255, 255, .5f);
    }

    private void initParticles() {
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pX[i] = r.nextFloat() * gameWidth;
            pY[i] = r.nextFloat() * gameHeight;
            pSpeed[i] = 35f + r.nextFloat() * 55f;
            pSize[i] = 3f + r.nextFloat() * 4f;
        }
    }

    private void initButtons() {
        float btnW = buttonUp.getRegionWidth() * MENU_BTN_S;
        float btnH = buttonUp.getRegionHeight() * MENU_BTN_S;
        float btnX = viewLeft + (gameWidth - btnW) / 2f;

        againButton = new Button(btnX, 100f, btnW, btnH, buttonUp, buttonDown);
        resumeButton = new Button(btnX, 100f, btnW, btnH, buttonUp, buttonDown);
        exitButton = new Button(btnX, 100f + btnH + 26f, btnW, btnH, buttonUp, buttonDown);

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
        // Left edge of the screen sits at x = -safeLeft so the playfield starts at the safe area.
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

        CountryConfig prevCfg = myWorld.getPreviousCountry();
        CountryConfig currCfg = myWorld.getCurrentCountry();
        float transT = smoothstep(myWorld.getCountryTransitionProgress());

        // Sky background (lerped across border or overridden by active special)
        updateSkyColor(prevCfg, currCfg, transT);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(skyColor);
        shapeRenderer.rect(viewLeft, 0, gameWidth, gameHeight);
        shapeRenderer.end();

        // Update parallax scroll while moving
        if (myWorld.isRunning()) {
            horizonScrollX += (-scroller.scrollSpeed * currCfg.horizonParallax) * delta;
            if (horizonScrollX >= BASE_W) {
                horizonScrollX -= BASE_W;
            }
            if (horizonScrollX < 0f) {
                horizonScrollX += BASE_W;
            }
        }

        // Sprites & textures
        batcher.begin();
        batcher.enableBlending();

        drawHorizons(prevCfg, currCfg, transT);

        if (myWorld.isRunning()) {
            drawLorenzo(runTime);
            drawLorenzosMsg();
            drawEatenFoodToast();
            drawPlatforms(currCfg);
            drawFood();
            drawLardJar(lorenzo.getLardLevel());
        } else if (myWorld.isReady()) {
            drawPlatforms(currCfg);
            drawLorenzoReady(runTime);
            drawLardJar(lorenzo.getLardLevel());
            drawGoAnnouncement();
        } else if (myWorld.isPaused()) {
            drawPlatforms(currCfg);
            drawLorenzoPaused(runTime);
            drawLorenzosMsg();
            drawEatenFoodToast();
            drawFood();
            drawLardJar(lorenzo.getLardLevel());
            drawPauseMenu();
        } else if (myWorld.isGameOver() || myWorld.isHighScore()) {
            drawPlatforms(currCfg);
            drawFood();
            drawLorenzoReady(runTime);
            drawLardJar(lorenzo.getLardLevel());
            drawHiScore(currCfg);
            drawButtons();
        }

        batcher.end();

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
            if (myWorld.isSpecialActive()) {
                drawSpecialVisualFx(runTime);
            }
        }

        drawJourneyProgressBar(currCfg);
        drawDistanceHudBackgroundAndIcon();
        if (myWorld.isRunning()) {
            drawPauseButtonVector();
        }

        batcher.begin();
        batcher.enableBlending();
        drawJourneyHud(currCfg);
        batcher.end();

        boolean showBanner = (myWorld.isRunning() || myWorld.isReady()) && myWorld.getBannerTimer() > 0f;
        boolean showBorderFade = myWorld.isRunning() && myWorld.getBorderFadeTimer() > 0f;
        boolean showSpecialHud = myWorld.isRunning() && myWorld.isSpecialActive();
        if (showBorderFade || showBanner || showSpecialHud) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeType.Filled);
            if (showBorderFade) {
                drawBorderFadeOverlay(currCfg);
            }
            if (showBanner) {
                drawCountryBannerFlag(currCfg);
            }
            if (showSpecialHud) {
                drawActiveSpecialHudBar(showBanner, runTime);
            }
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        if (showBanner || showSpecialHud) {
            batcher.begin();
            batcher.enableBlending();
            if (showBanner) {
                drawCountryBanner(currCfg);
            }
            if (showSpecialHud) {
                drawActiveSpecialHudText(showBanner, runTime);
            }
            batcher.end();
        }

        drawTransition(delta);
    }

    private void updateSkyColor(CountryConfig prevCfg, CountryConfig currCfg, float transT) {
        if (myWorld.isSpecialActive()) {
            SpecialEffectType type = myWorld.getActiveSpecialType();
            if (type == SpecialEffectType.RUSH) {
                int rr = r.nextInt(3);
                if (rr == 0) {
                    skyColor.set(Color.PINK);
                } else if (rr == 1) {
                    skyColor.set(Color.PURPLE);
                } else {
                    skyColor.set(Color.GREEN);
                }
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

    private void drawAmbientParticles(float delta, AmbientParticles mode, float speedMult) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        if (mode == AmbientParticles.SNOW) {
            shapeRenderer.setColor(1f, 1f, 1f, 0.72f);
        } else {
            shapeRenderer.setColor(1f, 0.76f, 0.86f, 0.82f);
        }

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pY[i] += pSpeed[i] * speedMult * delta;
            pX[i] -= (mode == AmbientParticles.SAKURA ? 95f : 55f) * speedMult * delta;
            if (pY[i] > gameHeight) {
                pY[i] = -8f;
                pX[i] = r.nextFloat() * gameWidth;
            }
            if (pX[i] < -10f) {
                pX[i] = gameWidth + 8f;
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

        // Brief activation flash ring so picking up a special feels punchy & unmistakable
        if (elapsed >= 0f && elapsed < 0.45f) {
            float ft = 1f - elapsed / 0.45f;
            String hex = myWorld.getActiveSpecialTintHex();
            if (hex != null) {
                parseHexColor(hex, specialColor);
            } else {
                specialColor.set(1f, 0.85f, 0.3f, 1f);
            }
            shapeRenderer.setColor(specialColor.r, specialColor.g, specialColor.b, ft * 0.30f);
            shapeRenderer.rect(viewLeft, 0, gameWidth, 26f);
            shapeRenderer.rect(viewLeft, gameHeight - 26f, gameWidth, 26f);
            shapeRenderer.rect(viewLeft, 0, 26f, gameHeight);
            shapeRenderer.rect(viewLeft + gameWidth - 26f, 0, 26f, gameHeight);
            shapeRenderer.circle(lx, ly, 60f + (1f - ft) * 140f, 32);
        }

        if (type == SpecialEffectType.BREW) {
            // Golden fizzy bubbles rising + bouncy arc beneath Lorenzo
            for (int i = 0; i < 6; i++) {
                float bx = lx - 36f + (i * 15f) + (float) Math.sin(runTime * 5f + i) * 6f;
                float by = ly + 50f - ((runTime * 75f + i * 24f) % 120f);
                shapeRenderer.setColor(1f, 0.84f, 0.28f, 0.55f * flash);
                shapeRenderer.circle(bx, by, 5f + (i % 3) * 2.5f, 12);
            }
            shapeRenderer.setColor(1f, 0.78f, 0.22f, 0.42f * flash);
            shapeRenderer.rect(lx - 42f, ly + 58f + pulse * 4f, 84f, 6f);
        } else if (type == SpecialEffectType.RUSH) {
            // Fast horizontal speed lines + rainbow trail behind Lorenzo
            for (int i = 0; i < 8; i++) {
                float sy = 90f + i * 74f;
                float sx = viewLeft + gameWidth - (((runTime * 1100f + i * 240f)) % (gameWidth + 200f));
                shapeRenderer.setColor(1f, 1f, 1f, 0.42f * flash);
                shapeRenderer.rect(sx, sy, 90f, 3f);
            }
            for (int i = 0; i < 3; i++) {
                shapeRenderer.setColor(i == 0 ? 1f : 0.45f, i == 1 ? 1f : 0.35f, i == 2 ? 1f : 0.85f, (0.48f - i * 0.12f) * flash);
                shapeRenderer.circle(lx - 26f - i * 24f, ly + (float) Math.sin(runTime * 16f + i) * 8f, 18f - i * 3f, 14);
            }
        } else if (type == SpecialEffectType.AEGEAN_MAGNET) {
            shapeRenderer.setColor(0.35f, 0.90f, 1f, 0.16f * flash);
            shapeRenderer.circle(lx, ly, 96f + pulse * 10f, 32);
            shapeRenderer.setColor(0.35f, 0.90f, 1f, 0.28f * flash);
            shapeRenderer.circle(lx, ly, 66f - pulse * 6f, 28);
            drawMagnetTethersAndRings(lx, ly, 260f, 0.35f, 0.95f, 1f, true, flash);
        } else if (type == SpecialEffectType.CAFFEINE_FOCUS) {
            // Espresso frame + warm gold corner brackets + slow-mo ring
            shapeRenderer.setColor(0.24f, 0.12f, 0.05f, 0.30f * flash);
            shapeRenderer.rect(viewLeft, 0, gameWidth, 20f);
            shapeRenderer.rect(viewLeft, gameHeight - 20f, gameWidth, 20f);
            shapeRenderer.rect(viewLeft, 0, 20f, gameHeight);
            shapeRenderer.rect(viewLeft + gameWidth - 20f, 0, 20f, gameHeight);
            shapeRenderer.setColor(0.95f, 0.72f, 0.38f, 0.24f * flash);
            shapeRenderer.circle(lx, ly, 78f + pulse * 5f, 28);
        } else if (type == SpecialEffectType.SUPRA_FEAST) {
            shapeRenderer.setColor(0.92f, 0.32f, 0.48f, 0.20f * flash);
            shapeRenderer.circle(lx, ly, 76f + pulse * 7f, 28);
            // Gold halo on every good food (2X) & calm white halo on veg (safe)
            drawFoodCategoryRings(1f, 0.85f, 0.20f, 0.62f * flash, 0.95f, 0.95f, 1f, 0.38f * flash);
        } else if (type == SpecialEffectType.IRON_STOMACH) {
            // Double icy-blue shield ring on Lorenzo + glowing green-cyan smash rings on all veggies
            shapeRenderer.setColor(0.65f, 0.88f, 1f, 0.34f * flash);
            shapeRenderer.circle(lx, ly, 84f + pulse * 5f, 32);
            shapeRenderer.setColor(0.88f, 0.96f, 1f, 0.18f * flash);
            shapeRenderer.circle(lx, ly, 68f, 28);
            drawMalusTargetRings(0.22f, 1f, 0.65f, 0.68f * flash, pulse);
        } else if (type == SpecialEffectType.SPICY_JETPACK) {
            for (int i = 0; i < 4; i++) {
                float ox = -24f - i * 18f;
                float oy = 16f + (float) Math.sin(runTime * 18f + i) * 7f;
                shapeRenderer.setColor(1f, 0.36f + i * 0.14f, 0.08f, (0.72f - i * 0.13f) * flash);
                shapeRenderer.circle(lx + ox, ly + oy, 18f - i * 2.5f, 12);
            }
            // Bright orange rescue trampoline line ONLY while the 1 saver is still armed
            if (myWorld.isSpicyRescueAvailable()) {
                float barAlpha = 0.55f + 0.35f * (float) Math.abs(Math.sin(runTime * 6f));
                shapeRenderer.setColor(1f, 0.42f, 0.10f, barAlpha * flash);
                shapeRenderer.rect(viewLeft, gameHeight - 16f, gameWidth, 10f);
                shapeRenderer.setColor(1f, 0.86f, 0.30f, barAlpha * 0.85f * flash);
                shapeRenderer.rect(viewLeft, gameHeight - 12f, gameWidth, 4f);
            }
        } else if (type == SpecialEffectType.CLOUD_CUSHION) {
            shapeRenderer.setColor(1f, 0.88f, 0.45f, 0.22f * flash);
            shapeRenderer.circle(lx, ly + 10f, 80f + pulse * 6f, 28);
            // Golden cushion glow under every cloud platform
            Cplatform[] platforms = scroller.getPlatforms();
            for (int i = 0; i < platforms.length; i++) {
                Cplatform p = platforms[i];
                shapeRenderer.setColor(1f, 0.85f, 0.32f, 0.34f * flash);
                shapeRenderer.rect(p.getX() - 4f, p.getY() + p.getHeight() - 3f, p.getWidth() + 8f, 9f);
            }
            for (int i = 0; i < 6; i++) {
                float wx = viewLeft + (((i * 210f) + runTime * 40f) % gameWidth);
                float wy = gameHeight - ((runTime * 160f + i * 140f) % gameHeight);
                shapeRenderer.setColor(1f, 0.94f, 0.65f, 0.34f * flash);
                shapeRenderer.rect(wx, wy, 4f, 30f);
            }
        } else if (type == SpecialEffectType.DRAGON_ROCKET) {
            // Double golden safety-floor rail + horizontal speed lines + crimson-gold tail
            shapeRenderer.setColor(1f, 0.82f, 0.15f, 0.72f * flash);
            shapeRenderer.rect(viewLeft, gameHeight - 18f, gameWidth, 12f);
            shapeRenderer.setColor(1f, 0.28f, 0.12f, 0.55f * flash);
            shapeRenderer.rect(viewLeft, gameHeight - 24f, gameWidth, 4f);
            for (int i = 0; i < 7; i++) {
                float sy = 100f + i * 78f;
                float sx = viewLeft + gameWidth - (((runTime * 1200f + i * 260f)) % (gameWidth + 200f));
                shapeRenderer.setColor(1f, 0.86f, 0.32f, 0.38f * flash);
                shapeRenderer.rect(sx, sy, 96f, 3f);
            }
            for (int i = 0; i < 5; i++) {
                float ox = -28f - i * 20f;
                float oy = (float) Math.sin(runTime * 22f + i * 1.4f) * 10f;
                shapeRenderer.setColor(1f, i % 2 == 0 ? 0.22f : 0.82f, 0.10f, (0.76f - i * 0.11f) * flash);
                shapeRenderer.circle(lx + ox, ly + oy, 16f - i * 1.8f, 10);
            }
        } else if (type == SpecialEffectType.NEON_COMBO) {
            // Neon target rings around all good foods to highlight streak opportunities
            drawFoodCategoryRings(0.25f, 1f, 0.96f, 0.58f * flash, 1f, 0.3f, 0.45f, 0.32f * flash);
        } else if (type == SpecialEffectType.ZEN_BLOSSOM) {
            shapeRenderer.setColor(1f, 0.72f, 0.84f, 0.22f * flash);
            shapeRenderer.circle(lx, ly, 82f + pulse * 6f, 28);
            drawMagnetTethersAndRings(lx, ly, 240f, 1f, 0.72f, 0.84f, false, flash);
            drawMalusTargetRings(1f, 1f, 1f, 0.38f * flash, pulse);
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawMagnetTethersAndRings(float lx, float ly, float radius,
                                           float rCol, float gCol, float bCol,
                                           boolean repelMalus, float flash) {
        Food[] onPlat = scroller.getOnPlatformFoods();
        Food[] aerial = scroller.getAerialFoods();
        for (int i = 0; i < onPlat.length; i++) {
            drawSingleMagnetCue(onPlat[i], lx, ly, radius, rCol, gCol, bCol, repelMalus, flash);
            drawSingleMagnetCue(aerial[i], lx, ly, radius, rCol, gCol, bCol, repelMalus, flash);
        }
    }

    private void drawSingleMagnetCue(Food food, float lx, float ly, float radius,
                                     float rCol, float gCol, float bCol,
                                     boolean repelMalus, float flash) {
        if (!food.isVisible()) {
            return;
        }
        float fx = food.getX() + Food.BODY_WIDTH * 0.5f;
        float fy = food.getY() + Food.BODY_HEIGHT * 0.5f;
        float dx = lx - fx;
        float dy = ly - fy;
        if (dx * dx + dy * dy > radius * radius) {
            return;
        }
        EffectType eff = food.getEffectType();
        if (eff == EffectType.BONUS || eff == EffectType.NEUTRAL) {
            shapeRenderer.setColor(rCol, gCol, bCol, 0.48f * flash);
            shapeRenderer.rectLine(lx, ly, fx, fy, 4f);
            shapeRenderer.setColor(rCol, gCol, bCol, 0.34f * flash);
            shapeRenderer.circle(fx, fy, 42f, 20);
        } else if (repelMalus && eff == EffectType.MALUS) {
            shapeRenderer.setColor(1f, 0.28f, 0.28f, 0.32f * flash);
            shapeRenderer.circle(fx, fy, 42f, 20);
        }
    }

    private void drawFoodCategoryRings(float gr, float gg, float gb, float ga,
                                       float mr, float mg, float mb, float ma) {
        Food[] onPlat = scroller.getOnPlatformFoods();
        Food[] aerial = scroller.getAerialFoods();
        for (int i = 0; i < onPlat.length; i++) {
            drawCategoryRing(onPlat[i], gr, gg, gb, ga, mr, mg, mb, ma);
            drawCategoryRing(aerial[i], gr, gg, gb, ga, mr, mg, mb, ma);
        }
    }

    private void drawCategoryRing(Food food, float gr, float gg, float gb, float ga,
                                  float mr, float mg, float mb, float ma) {
        if (!food.isVisible()) {
            return;
        }
        float fx = food.getX() + Food.BODY_WIDTH * 0.5f;
        float fy = food.getY() + Food.BODY_HEIGHT * 0.5f;
        EffectType eff = food.getEffectType();
        if (eff == EffectType.BONUS || eff == EffectType.NEUTRAL) {
            shapeRenderer.setColor(gr, gg, gb, ga);
            shapeRenderer.circle(fx, fy, 44f, 20);
        } else if (eff == EffectType.MALUS) {
            shapeRenderer.setColor(mr, mg, mb, ma);
            shapeRenderer.circle(fx, fy, 40f, 20);
        }
    }

    private void drawMalusTargetRings(float rCol, float gCol, float bCol, float alpha, float pulse) {
        Food[] onPlat = scroller.getOnPlatformFoods();
        Food[] aerial = scroller.getAerialFoods();
        float rad = 43f + pulse * 4f;
        shapeRenderer.setColor(rCol, gCol, bCol, alpha);
        for (int i = 0; i < onPlat.length; i++) {
            if (onPlat[i].isVisible() && onPlat[i].getEffectType() == EffectType.MALUS) {
                shapeRenderer.circle(onPlat[i].getX() + Food.BODY_WIDTH * 0.5f, onPlat[i].getY() + Food.BODY_HEIGHT * 0.5f, rad, 20);
            }
            if (aerial[i].isVisible() && aerial[i].getEffectType() == EffectType.MALUS) {
                shapeRenderer.circle(aerial[i].getX() + Food.BODY_WIDTH * 0.5f, aerial[i].getY() + Food.BODY_HEIGHT * 0.5f, rad, 20);
            }
        }
    }

    private void drawActiveSpecialHudBar(boolean bannerVisible, float runTime) {
        float barW = Math.min(560f, gameWidth - 40f);
        float barH = 106f;
        float x = viewLeft + (gameWidth - barW) * 0.5f;
        float y = bannerVisible ? BANNER_BAR_Y : HUD_TOP;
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

        // Bold colored glowing border (flashes brightly during last 2 seconds)
        if (expiring) {
            shapeRenderer.setColor(1f, 0.36f, 0.18f, 0.94f * flash);
        } else {
            shapeRenderer.setColor(specialColor.r, specialColor.g, specialColor.b, 0.92f);
        }
        shapeRenderer.rect(x - 4f, y - 4f, barW + 8f, barH + 8f);

        // Dark readable card interior
        shapeRenderer.setColor(0.06f, 0.08f, 0.14f, 0.90f);
        shapeRenderer.rect(x, y, barW, barH);

        // Thick shrinking timer bar
        shapeRenderer.setColor(0.18f, 0.22f, 0.30f, 0.88f);
        shapeRenderer.rect(x + 10f, y + barH - 18f, barW - 20f, 12f);
        if (expiring) {
            shapeRenderer.setColor(1f, 0.40f, 0.20f, 0.96f * flash);
        } else {
            shapeRenderer.setColor(specialColor.r, specialColor.g, specialColor.b, 0.96f);
        }
        shapeRenderer.rect(x + 10f, y + barH - 18f, (barW - 20f) * frac, 12f);
    }

    private void drawActiveSpecialHudText(boolean bannerVisible, float runTime) {
        SpecialEffectType type = myWorld.getActiveSpecialType();
        if (type == SpecialEffectType.NONE) {
            return;
        }
        float barW = Math.min(560f, gameWidth - 40f);
        float x = viewLeft + (gameWidth - barW) * 0.5f;
        float y = bannerVisible ? BANNER_BAR_Y : HUD_TOP;
        float timer = myWorld.getSpecialTimer();
        boolean expiring = timer <= 2.0f;

        String title = type.label;
        if (type == SpecialEffectType.NEON_COMBO && myWorld.getSpecialComboCount() > 0) {
            title = title + " X" + myWorld.getSpecialComboCount();
        }
        String timeStr = Math.max(0, (int) Math.ceil(timer)) + "S";
        String line1 = title + "  " + timeStr;

        float maxW = barW - 32f;
        assets.fontUpheaval.getData().setScale(TB * 0.95f);
        glyphLayout.setText(assets.fontUpheaval, line1);
        if (glyphLayout.width > maxW && maxW > 1f) {
            assets.fontUpheaval.getData().setScale(TB * 0.95f * (maxW / glyphLayout.width));
            glyphLayout.setText(assets.fontUpheaval, line1);
        }
        float tx1 = x + (barW - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.70f);
        assets.fontUpheaval.draw(batcher, line1, tx1 + 2.5f, y + 14.5f);
        if (expiring) {
            float pulse = (float) Math.abs(Math.sin(runTime * 22f));
            assets.fontUpheaval.setColor(1f, 0.45f + 0.50f * pulse, 0.25f, 1f);
        } else {
            assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        }
        assets.fontUpheaval.draw(batcher, line1, tx1, y + 12f);

        // Large punchy mechanic hint on Line 2
        if (type.hint != null && !type.hint.isEmpty()) {
            assets.fontUpheaval.getData().setScale(TB * 0.82f);
            glyphLayout.setText(assets.fontUpheaval, type.hint);
            if (glyphLayout.width > maxW && maxW > 1f) {
                assets.fontUpheaval.getData().setScale(TB * 0.82f * (maxW / glyphLayout.width));
                glyphLayout.setText(assets.fontUpheaval, type.hint);
            }
            float tx2 = x + (barW - glyphLayout.width) * 0.5f;
            assets.fontUpheaval.setColor(0f, 0f, 0f, 0.65f);
            assets.fontUpheaval.draw(batcher, type.hint, tx2 + 2f, y + 50f);
            assets.fontUpheaval.setColor(1f, 0.94f, 0.45f, 1f);
            assets.fontUpheaval.draw(batcher, type.hint, tx2, y + 48f);
        }

        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.getData().setScale(TB);
    }

    private void drawGoAnnouncement() {
        String go = "Click to go!";
        glyphLayout.setText(assets.fontUpheavalGray, go);
        assets.fontUpheavalGray.draw(batcher, go, viewLeft + (gameWidth - glyphLayout.width) / 2f, this.gameHeight / 2f - 150);
    }

    private void drawButtons() {
        againButton.draw(batcher);
        exitButton.draw(batcher);

        drawLabelCentered(assets.fontUpheavalGray, "TRY AGAIN", againButton);
        drawLabelCentered(assets.fontUpheavalGray, "EXIT", exitButton);
    }

    private void drawPauseMenu() {
        resumeButton.draw(batcher);
        exitButton.draw(batcher);

        drawLabelCentered(assets.fontUpheavalGray, "RESUME", resumeButton);
        drawLabelCentered(assets.fontUpheavalGray, "EXIT", exitButton);
    }

    private float jarX() {
        return hudRight() - lardE.getRegionWidth() * HS;
    }

    private void drawLardJar(int lardLevel) {
        float jw = lardE.getRegionWidth() * HS;
        float jh = lardE.getRegionHeight() * HS;
        float jx = jarX();
        batcher.draw(lardE, jx, HUD_TOP, jw, jh);

        // Crop the full-jar texture directly (no scissor: it misbehaves with the extended viewport).
        int srcH = 120;
        int lvl = Math.max(1, Math.min(srcH, lardLevel));
        lardFill.setTexture(lardF.getTexture());
        lardFill.setRegion(74, srcH - lvl, 74, lvl);
        lardFill.flip(false, true);
        batcher.draw(lardFill, jx, HUD_TOP + jh - lvl * HS, jw, lvl * HS);

        String num = String.valueOf(lardLevel);
        glyphLayout.setText(assets.fontUpheaval, num);
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.6f);
        assets.fontUpheaval.draw(batcher, num, jx + (jw - glyphLayout.width) / 2f + 2f, HUD_TOP + jh * 0.5f - glyphLayout.height / 2f + 2f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.draw(batcher, num, jx + (jw - glyphLayout.width) / 2f, HUD_TOP + jh * 0.5f - glyphLayout.height / 2f);

        if (lorenzo.isFreeJumpMode()) {
            assets.fontUpheavalGreen.getData().setScale(TB * 0.52f);
            glyphLayout.setText(assets.fontUpheavalGreen, "FREE");
            float fx = jx + (jw - glyphLayout.width) / 2f;
            float fy = HUD_TOP + jh * 0.72f;
            assets.fontUpheavalGreen.setColor(0f, 0f, 0f, 0.7f);
            assets.fontUpheavalGreen.draw(batcher, "FREE", fx + 1.5f, fy + 1.5f);
            assets.fontUpheavalGreen.setColor(0.55f, 1f, 0.62f, 1f);
            assets.fontUpheavalGreen.draw(batcher, "FREE", fx, fy);
            assets.fontUpheavalGreen.setColor(1f, 1f, 1f, 1f);
            assets.fontUpheavalGreen.getData().setScale(TB);
        }
    }

    private void drawPlatforms(CountryConfig cfg) {
        if (myWorld.isSpecialActive() && myWorld.getActiveSpecialType() == SpecialEffectType.NEON_COMBO) {
            float flip = (float) Math.sin(myWorld.getSpecialTimer() * 8f);
            if (flip >= 0f) {
                cloudTint.set(0.35f, 0.96f, 1f, 1f);
            } else {
                cloudTint.set(1f, 0.36f, 0.88f, 1f);
            }
        } else if (myWorld.isSpecialActive() && myWorld.getActiveSpecialType() == SpecialEffectType.CLOUD_CUSHION) {
            cloudTint.set(1f, 0.93f, 0.65f, 1f);
        } else {
            cloudTint.set(cfg.platformTintR, cfg.platformTintG, cfg.platformTintB, 1f);
        }
        batcher.setColor(cloudTint);
        Cplatform[] platforms = scroller.getPlatforms();
        for (int i = 0; i < platforms.length; i++) {
            Cplatform p = platforms[i];
            drawThreeSliceCloud(p.getX(), p.getY(), p.getWidth(), p.getHeight());
        }
        batcher.setColor(Color.WHITE);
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

    private void drawLorenzoReady(float runTime) {
        batcher.draw(lr, lorenzo.getX(), lorenzo.getY(), lorenzo.getWidth(), lorenzo.getHeight(),
                lorenzo.getWidth(), lorenzo.getHeight(), 1, 1, lorenzo.getRotation());
    }

    private void drawLorenzoPaused(float runTime) {
        batcher.draw(lr, lorenzo.getX(), lorenzo.getY(), lorenzo.getWidth(), lorenzo.getHeight(),
                lorenzo.getWidth(), lorenzo.getHeight(), 1, 1, lorenzo.getRotation());
    }

    private void drawLorenzo(float runTime) {
        if (lorenzo.isFlying()) {
            batcher.draw(lorenzoFlyAnim.getKeyFrame(runTime), lorenzo.getX(),
                    lorenzo.getY(), lorenzo.getWidth(),
                    lorenzo.getHeight(), lorenzo.getWidth(), lorenzo.getHeight(),
                    1, 1, lorenzo.getRotation());
        } else if (lorenzo.isJumped()) {
            batcher.draw(lr, lorenzo.getX(), lorenzo.getY(),
                    lorenzo.getWidth(), lorenzo.getHeight(),
                    lorenzo.getWidth(), lorenzo.getHeight(), 1, 1, lorenzo.getRotation());
        } else if (lorenzo.isLanded()) {
            batcher.draw(lorenzoRunAnim.getKeyFrame(runTime), lorenzo.getX(),
                    lorenzo.getY(), lorenzo.getWidth(),
                    lorenzo.getHeight(), lorenzo.getWidth(), lorenzo.getHeight(),
                    1, 1, lorenzo.getRotation());
        }
    }

    private void drawLorenzosMsg() {
        String msg = lorenzo.getMsg();
        if (msg != null && !msg.isEmpty()) {
            int length = msg.length();

            if (lorenzo.getMsgType() == MessageType.POSITIVE) {
                assets.fontUpheavalGreen.getData().setScale(TB * (1.2f));
                assets.fontUpheavalGreen.draw(batcher, msg, Math.max(16f, lorenzo.getX() - (6 * length)), lorenzo.getY() - 30);
                assets.fontUpheavalGreen.getData().setScale(TB * (1f));
            } else if (lorenzo.getMsgType() == MessageType.NEGATIVE) {
                assets.fontUpheavalRed.getData().setScale(TB * (1.2f));
                assets.fontUpheavalRed.draw(batcher, msg, Math.max(16f, lorenzo.getX() - (6 * length)), lorenzo.getY() - 30);
                assets.fontUpheavalRed.getData().setScale(TB * (1f));
            } else if (lorenzo.getMsgType() == MessageType.NEUTRAL) {
                assets.fontUpheavalGray.getData().setScale(TB * (1.2f));
                assets.fontUpheavalGray.draw(batcher, msg, Math.max(16f, lorenzo.getX() - (6 * length)), lorenzo.getY() - 30);
                assets.fontUpheavalGray.getData().setScale(TB * (1f));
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
            scale = 1.0f;
        } else if (effect == EffectType.BONUS) {
            font = assets.fontUpheavalGreen;
            scale = 0.85f;
        } else if (effect == EffectType.MALUS) {
            font = assets.fontUpheavalRed;
            scale = 0.85f;
        } else {
            font = assets.fontUpheaval;
            scale = 0.82f;
        }

        font.getData().setScale(TB * (scale));
        glyphLayout.setText(font, text);

        float x = myWorld.getLastEatenX() - glyphLayout.width * 0.5f;
        float maxX = Math.max(16f, viewLeft + gameWidth - safeRight - glyphLayout.width - 16f);
        if (x < 16f) x = 16f;
        if (x > maxX) x = maxX;
        float y = Math.max(96f, myWorld.getLastEatenY() - 38f * Interpolation.pow2Out.apply(progress));

        font.setColor(0f, 0f, 0f, alpha * 0.55f);
        font.draw(batcher, text, x + 2f, y + 2f);
        font.setColor(1f, 1f, 1f, alpha);
        font.draw(batcher, text, x, y);

        font.setColor(1f, 1f, 1f, 1f);
        font.getData().setScale(TB * (1f));
    }

    private static final float BANNER_FLAG_Y = 150f;
    private static final float BANNER_TEXT_Y = 268f;
    private static final float BANNER_BAR_Y = 352f;
    private static final float HUD_LEFT = 22f;
    private static final float FLAG_W = 72f;
    private static final float FLAG_H = 48f;

    private void drawPauseButtonVector() {
        float cx = pauseButton.getX() + pauseButton.getWidth() * 0.5f;
        float cy = pauseButton.getY() + pauseButton.getHeight() * 0.5f;
        float r = pauseButton.getWidth() * 0.5f;
        boolean pressed = pauseButton.isPressed();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        // Soft drop shadow
        shapeRenderer.setColor(0f, 0f, 0f, 0.35f);
        shapeRenderer.circle(cx + 2f, cy + 3f, r, 32);

        // Crisp white ring border
        shapeRenderer.setColor(1f, 1f, 1f, pressed ? 0.95f : 0.85f);
        shapeRenderer.circle(cx, cy, r, 32);

        // Dark translucent inner disc
        shapeRenderer.setColor(0.08f, 0.11f, 0.18f, pressed ? 0.90f : 0.72f);
        shapeRenderer.circle(cx, cy, r - 3.5f, 32);

        // Crisp centered pause bars (||)
        float barW = 8.5f;
        float barH = 28f;
        float gap = 9f;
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

        // Dark translucent rounded pill matching pause button & progress bar
        shapeRenderer.setColor(0.08f, 0.11f, 0.18f, 0.68f);
        shapeRenderer.rect(pillX + r, pillY, Math.max(0f, pillW - pillH), pillH);
        shapeRenderer.circle(pillX + r, pillY + r, r, 20);
        shapeRenderer.circle(pillRight - r, pillY + r, r, 20);

        // Stylized white flight chevron / airplane icon on the left side of the pill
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

    /** Distance with KM units inside the rounded pill, right-aligned next to the lard jar. */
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
        float barW = 260f;
        float barH = 18f;
        float barY = HUD_TOP + 2f + (FLAG_H - barH) / 2f;
        float progress = Math.min(1f, myWorld.getFloorsCleared() / (float) JourneyConfig.TOTAL_FLOORS);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        // country flag with a dark frame, left of the journey text
        shapeRenderer.setColor(0f, 0f, 0f, 0.6f);
        shapeRenderer.rect(HUD_LEFT - 2f, HUD_TOP - 1f, FLAG_W + 4f, FLAG_H + 4f);
        CountryFlagRenderer.drawFlag(shapeRenderer, cfg.id, HUD_LEFT, HUD_TOP + 1f, FLAG_W, FLAG_H, 1f);

        shapeRenderer.setColor(0.1f, 0.1f, 0.14f, 0.7f);
        shapeRenderer.rect(barX, barY, barW, barH);
        shapeRenderer.setColor(1f, 0.85f, 0.3f, 0.95f);
        shapeRenderer.rect(barX, barY, barW * progress, barH);

        // 10 country border tick marks
        shapeRenderer.setColor(1f, 1f, 1f, 0.85f);
        for (int i = 1; i < JourneyConfig.COUNTRY_COUNT; i++) {
            float tx = barX + (barW * i / JourneyConfig.COUNTRY_COUNT);
            shapeRenderer.rect(tx, barY, 1.5f, barH);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }
    private float getBannerAlpha() {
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

        String title = "COUNTRY " + (cfg.index + 1) + "/10: " + cfg.displayName;
        String sub = cfg.bannerSubtitle + " (" + ((cfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR) + " KM)";

        assets.fontUpheaval.getData().setScale(TB * 0.8f);
        glyphLayout.setText(assets.fontUpheaval, title);
        float tx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, alpha * 0.55f);
        assets.fontUpheaval.draw(batcher, title, tx + 2f, BANNER_TEXT_Y + 2f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, alpha);
        assets.fontUpheaval.draw(batcher, title, tx, BANNER_TEXT_Y);

        assets.fontUpheaval.getData().setScale(TB * 0.6f);
        glyphLayout.setText(assets.fontUpheaval, sub);
        float sx = viewLeft + (gameWidth - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, alpha * 0.55f);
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
        // Smooth sine bell curve peaking gently at 0.48 alpha (zero harsh jumps)
        float alpha = 0.48f * (float) Math.sin(t * Math.PI);

        float rCol = lerp(0.06f, cfg.skyR, 0.30f);
        float gCol = lerp(0.08f, cfg.skyG, 0.30f);
        float bCol = lerp(0.14f, cfg.skyB, 0.30f);
        shapeRenderer.setColor(rCol, gCol, bCol, clamp01(alpha));
        shapeRenderer.rect(viewLeft, 0, gameWidth, gameHeight);
    }

    private void drawCountryBannerFlag(CountryConfig cfg) {
        float timer = myWorld.getBannerTimer();
        float alpha = getBannerAlpha();
        if (alpha <= 0.01f) {
            return;
        }
        float elapsed = GameWorld.BANNER_DURATION - timer;
        float pop = elapsed < 0.35f
                ? 0.90f + 0.10f * Interpolation.pow2Out.apply(elapsed / 0.35f)
                : 1f;
        float w = 168f * pop;
        float h = 108f * pop;
        float x = viewLeft + (gameWidth - w) * 0.5f;
        float y = BANNER_FLAG_Y + (108f - h) * 0.5f;
        CountryFlagRenderer.drawFlag(shapeRenderer, cfg.id, x, y, w, h, alpha);
    }


    private void drawHiScore(CountryConfig cfg) {
        String t = myWorld.isHighScore()
                ? "NEW RECORD! " + prefs.getHighScore() + " KM (" + cfg.displayName + ")"
                : "FLEW " + prefs.getLastScore() + " KM (" + cfg.displayName + "). BEST: " + prefs.getHighScore() + " KM";
        assets.fontUpheaval.getData().setScale(TB * 0.9f);
        glyphLayout.setText(assets.fontUpheaval, t);
        float x = viewLeft + (gameWidth - glyphLayout.width) / 2f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, 0.6f);
        assets.fontUpheaval.draw(batcher, t, x + 2f, midY + 12f + 2f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.draw(batcher, t, x, midY + 12f);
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
        scoreCoin = assets.scoreCoin;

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

}
