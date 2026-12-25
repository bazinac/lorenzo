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
import com.badlogic.gdx.utils.viewport.FitViewport;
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

    private final int gameWidth;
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
        viewport = new FitViewport(gameWidth, gameHeight, cam);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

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
        float btnX = gameWidth / 2f - buttonUp.getRegionWidth() / 2f;
        float btnW = buttonUp.getRegionWidth();
        float btnH = buttonUp.getRegionHeight();

        againButton = new Button(btnX, 95, btnW, btnH, buttonUp, buttonDown);
        resumeButton = new Button(btnX, 95, btnW, btnH, buttonUp, buttonDown);
        exitButton = new Button(btnX, btnH + 120, btnW, btnH, buttonUp, buttonDown);
        pauseButton = new Button(
                gameWidth - buttonSmallUp.getRegionWidth() - 5,
                lardE.getRegionHeight() + 10,
                buttonSmallUp.getRegionWidth(),
                buttonSmallUp.getRegionHeight(),
                buttonSmallUp,
                buttonSmallDown
        );
    }

    public void resize(int width, int height) {
        viewport.update(width, height, true);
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
        shapeRenderer.rect(0, 0, gameWidth, gameHeight);
        shapeRenderer.end();

        // Update parallax scroll while moving
        if (myWorld.isRunning()) {
            horizonScrollX += (-scroller.scrollSpeed * currCfg.horizonParallax) * delta;
            if (horizonScrollX >= gameWidth) {
                horizonScrollX -= gameWidth;
            }
            if (horizonScrollX < 0f) {
                horizonScrollX += gameWidth;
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
            drawJourneyHud(currCfg);
            drawScoreCoin();
            drawLardJar(lorenzo.getLardLevel());
            drawPauseButton();
        } else if (myWorld.isReady()) {
            drawPlatforms(currCfg);
            drawLorenzoReady(runTime);
            drawJourneyHud(currCfg);
            drawScoreCoin();
            drawLardJar(lorenzo.getLardLevel());
            drawGoAnnouncement();
        } else if (myWorld.isPaused()) {
            drawPlatforms(currCfg);
            drawLorenzoPaused(runTime);
            drawLorenzosMsg();
            drawEatenFoodToast();
            drawFood();
            drawJourneyHud(currCfg);
            drawScoreCoin();
            drawLardJar(lorenzo.getLardLevel());
            drawPauseMenu();
        } else if (myWorld.isGameOver() || myWorld.isHighScore()) {
            drawPlatforms(currCfg);
            drawFood();
            drawLorenzoReady(runTime);
            drawJourneyHud(currCfg);
            drawScoreCoin();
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
                drawActiveSpecialHudBar(showBanner);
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
                drawActiveSpecialHudText(showBanner);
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
        batcher.draw(region, x, y, w, region.getRegionHeight());
        batcher.draw(region, x + w, y, w, region.getRegionHeight());
        if (x + 2f * w < gameWidth) {
            batcher.draw(region, x + 2f * w, y, w, region.getRegionHeight());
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

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        if (type == SpecialEffectType.AEGEAN_MAGNET) {
            shapeRenderer.setColor(0.45f, 0.88f, 1f, 0.14f);
            shapeRenderer.circle(lx, ly, 92f + pulse * 10f, 32);
            shapeRenderer.setColor(0.45f, 0.88f, 1f, 0.22f);
            shapeRenderer.circle(lx, ly, 66f - pulse * 6f, 28);
        } else if (type == SpecialEffectType.CAFFEINE_FOCUS) {
            shapeRenderer.setColor(0.24f, 0.12f, 0.05f, 0.28f);
            shapeRenderer.rect(0, 0, gameWidth, 18f);
            shapeRenderer.rect(0, gameHeight - 18f, gameWidth, 18f);
            shapeRenderer.rect(0, 0, 18f, gameHeight);
            shapeRenderer.rect(gameWidth - 18f, 0, 18f, gameHeight);
        } else if (type == SpecialEffectType.IRON_STOMACH) {
            shapeRenderer.setColor(0.72f, 0.90f, 1f, 0.24f);
            shapeRenderer.circle(lx, ly, 76f + pulse * 5f, 32);
        } else if (type == SpecialEffectType.SPICY_JETPACK) {
            for (int i = 0; i < 4; i++) {
                float ox = -24f - i * 18f;
                float oy = 16f + (float) Math.sin(runTime * 18f + i) * 7f;
                shapeRenderer.setColor(1f, 0.36f + i * 0.12f, 0.08f, 0.65f - i * 0.12f);
                shapeRenderer.circle(lx + ox, ly + oy, 16f - i * 2.5f, 12);
            }
        } else if (type == SpecialEffectType.CLOUD_CUSHION) {
            shapeRenderer.setColor(1f, 0.88f, 0.45f, 0.18f);
            shapeRenderer.circle(lx, ly + 10f, 78f + pulse * 6f, 28);
            for (int i = 0; i < 5; i++) {
                float wx = ((i * 210f) + runTime * 40f) % gameWidth;
                float wy = gameHeight - ((runTime * 150f + i * 140f) % gameHeight);
                shapeRenderer.setColor(1f, 0.94f, 0.65f, 0.28f);
                shapeRenderer.rect(wx, wy, 4f, 26f);
            }
        } else if (type == SpecialEffectType.DRAGON_ROCKET) {
            shapeRenderer.setColor(1f, 0.82f, 0.15f, 0.52f);
            shapeRenderer.rect(0, gameHeight - 16f, gameWidth, 8f);
            for (int i = 0; i < 5; i++) {
                float ox = -28f - i * 20f;
                float oy = (float) Math.sin(runTime * 22f + i * 1.4f) * 10f;
                shapeRenderer.setColor(1f, i % 2 == 0 ? 0.22f : 0.82f, 0.10f, 0.72f - i * 0.11f);
                shapeRenderer.circle(lx + ox, ly + oy, 14f - i * 1.8f, 10);
            }
        } else if (type == SpecialEffectType.SUPRA_FEAST) {
            shapeRenderer.setColor(0.95f, 0.65f, 0.72f, 0.18f);
            shapeRenderer.circle(lx, ly, 72f + pulse * 7f, 28);
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawActiveSpecialHudBar(boolean bannerVisible) {
        float barW = 300f;
        float barH = 32f;
        float x = (gameWidth - barW) * 0.5f;
        float y = bannerVisible ? 216f : 12f;
        float frac = myWorld.getSpecialDuration() > 0f
                ? clamp01(myWorld.getSpecialTimer() / myWorld.getSpecialDuration())
                : 0f;

        shapeRenderer.setColor(0.06f, 0.08f, 0.12f, 0.78f);
        shapeRenderer.rect(x, y, barW, barH);

        String hex = myWorld.getActiveSpecialTintHex();
        if (hex != null) {
            parseHexColor(hex, specialColor);
        } else {
            specialColor.set(1f, 0.85f, 0.3f, 1f);
        }
        shapeRenderer.setColor(specialColor.r, specialColor.g, specialColor.b, 0.92f);
        shapeRenderer.rect(x + 3f, y + barH - 8f, (barW - 6f) * frac, 5f);
    }

    private void drawActiveSpecialHudText(boolean bannerVisible) {
        SpecialEffectType type = myWorld.getActiveSpecialType();
        if (type == SpecialEffectType.NONE) {
            return;
        }
        float barW = 300f;
        float x = (gameWidth - barW) * 0.5f;
        float y = bannerVisible ? 216f : 12f;
        String text = type.label;
        if (type == SpecialEffectType.NEON_COMBO && myWorld.getSpecialComboCount() > 0) {
            text = text + " X" + myWorld.getSpecialComboCount();
        }
        int secs = Math.max(0, (int) Math.ceil(myWorld.getSpecialTimer()));
        text = text + " " + secs + "S";

        assets.fontUpheaval.getData().setScale(0.62f);
        glyphLayout.setText(assets.fontUpheaval, text);
        float tx = x + (barW - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.draw(batcher, text, tx, y + 6f);
        assets.fontUpheaval.getData().setScale(1f);
    }

    private void drawGoAnnouncement() {
        assets.fontUpheavalGray.draw(batcher, "Click to go!", this.gameWidth / 2f - 100, this.gameHeight / 2f - 150);
    }

    private void drawButtons() {
        againButton.draw(batcher);
        exitButton.draw(batcher);

        assets.fontUpheavalGray.draw(batcher, "TRY AGAIN", againButton.getX() + againButton.getWidth() / 2 - 70, againButton.getY() + 15);
        assets.fontUpheavalGray.draw(batcher, "EXIT", exitButton.getX() + exitButton.getWidth() / 2 - 35, exitButton.getY() + 15);
    }

    private void drawPauseMenu() {
        resumeButton.draw(batcher);
        exitButton.draw(batcher);

        assets.fontUpheavalGray.draw(batcher, "RESUME", resumeButton.getX() + resumeButton.getWidth() / 2 - 70, resumeButton.getY() + 15);
        assets.fontUpheavalGray.draw(batcher, "EXIT", exitButton.getX() + exitButton.getWidth() / 2 - 35, exitButton.getY() + 15);
    }

    private void drawPauseButton() {
        pauseButton.draw(batcher);
    }

    private void drawLardJar(int lardLevel) {
        batcher.draw(lardE, this.gameWidth - 83, 5, lardE.getRegionWidth(), lardE.getRegionHeight());
        batcher.flush();

        int showLevel = Math.max(1, lardLevel);

        Rectangle scissors = new Rectangle();
        Rectangle clipBounds = new Rectangle(this.gameWidth - 83, 125, lardF.getRegionWidth(), -showLevel);
        ScissorStack.calculateScissors(
                cam,
                viewport.getScreenX(),
                viewport.getScreenY(),
                viewport.getScreenWidth(),
                viewport.getScreenHeight(),
                batcher.getTransformMatrix(),
                clipBounds,
                scissors
        );
        if (ScissorStack.pushScissors(scissors)) {
            batcher.draw(lardF, this.gameWidth - 83, 5, lardF.getRegionWidth(), lardF.getRegionHeight());
            batcher.flush();
            ScissorStack.popScissors();
        }

        int length = String.valueOf(lardLevel).length();
        assets.fontUpheaval.draw(batcher, String.valueOf(lardLevel), this.gameWidth - 55 - (3 * length), 60f);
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
                assets.fontUpheavalGreen.getData().setScale(1.2f);
                assets.fontUpheavalGreen.draw(batcher, msg, lorenzo.getX() - (3 * length), lorenzo.getY() - 5);
                assets.fontUpheavalGreen.getData().setScale(1f);
            } else if (lorenzo.getMsgType() == MessageType.NEGATIVE) {
                assets.fontUpheavalRed.getData().setScale(1.2f);
                assets.fontUpheavalRed.draw(batcher, msg, lorenzo.getX() - (3 * length), lorenzo.getY() - 5);
                assets.fontUpheavalRed.getData().setScale(1f);
            } else if (lorenzo.getMsgType() == MessageType.NEUTRAL) {
                assets.fontUpheavalGray.getData().setScale(1.2f);
                assets.fontUpheavalGray.draw(batcher, msg, lorenzo.getX() - (3 * length), lorenzo.getY() - 5);
                assets.fontUpheavalGray.getData().setScale(1f);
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

        font.getData().setScale(scale);
        glyphLayout.setText(font, text);

        float x = myWorld.getLastEatenX() - glyphLayout.width * 0.5f;
        float maxX = Math.max(16f, gameWidth - glyphLayout.width - 16f);
        if (x < 16f) x = 16f;
        if (x > maxX) x = maxX;
        float y = Math.max(96f, myWorld.getLastEatenY() - 38f * Interpolation.pow2Out.apply(progress));

        font.setColor(0f, 0f, 0f, alpha * 0.55f);
        font.draw(batcher, text, x + 2f, y + 2f);
        font.setColor(1f, 1f, 1f, alpha);
        font.draw(batcher, text, x, y);

        font.setColor(1f, 1f, 1f, 1f);
        font.getData().setScale(1f);
    }

    private void drawJourneyHud(CountryConfig cfg) {
        String label = (cfg.index + 1) + "/10 " + cfg.displayName;
        assets.fontUpheaval.getData().setScale(0.75f);
        assets.fontUpheaval.draw(batcher, label, 16f, 12f);
        assets.fontUpheaval.draw(batcher, myWorld.getDistanceKm() + " / " + JourneyConfig.TOTAL_KM + " KM", 16f, 52f);
        assets.fontUpheaval.getData().setScale(1f);
    }

    private void drawJourneyProgressBar(CountryConfig cfg) {
        float barX = 16f;
        float barY = 36f;
        float barW = 240f;
        float barH = 10f;
        float progress = Math.min(1f, myWorld.getFloorsCleared() / (float) JourneyConfig.TOTAL_FLOORS);

        shapeRenderer.begin(ShapeType.Filled);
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

    private void drawBorderFadeOverlay(CountryConfig cfg) {
        float timer = myWorld.getBorderFadeTimer();
        if (timer <= 0f) {
            return;
        }
        float t = 1f - clamp01(timer / GameWorld.BORDER_FADE_DURATION);
        float peak = 0.60f;
        float alpha;
        if (t < 0.28f) {
            alpha = peak * Interpolation.pow2Out.apply(t / 0.28f);
        } else if (t < 0.42f) {
            alpha = peak;
        } else {
            alpha = peak * (1f - Interpolation.pow2In.apply((t - 0.42f) / 0.58f));
        }

        float rCol = lerp(0.06f, cfg.skyR, 0.25f);
        float gCol = lerp(0.08f, cfg.skyG, 0.25f);
        float bCol = lerp(0.14f, cfg.skyB, 0.25f);
        shapeRenderer.setColor(rCol, gCol, bCol, clamp01(alpha));
        shapeRenderer.rect(0, 0, gameWidth, gameHeight);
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
        float x = (gameWidth - w) * 0.5f;
        float y = 94f + (108f - h) * 0.5f;
        CountryFlagRenderer.drawFlag(shapeRenderer, cfg.id, x, y, w, h, alpha);
    }

    private void drawCountryBanner(CountryConfig cfg) {
        float alpha = getBannerAlpha();
        if (alpha <= 0.01f) {
            return;
        }

        String title = "COUNTRY " + (cfg.index + 1) + "/10: " + cfg.displayName;
        String sub = cfg.bannerSubtitle + " (" + ((cfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR) + " KM)";

        assets.fontUpheaval.getData().setScale(1.05f);
        glyphLayout.setText(assets.fontUpheaval, title);
        float tx = (gameWidth - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, alpha * 0.55f);
        assets.fontUpheaval.draw(batcher, title, tx + 2f, 34f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, alpha);
        assets.fontUpheaval.draw(batcher, title, tx, 32f);

        assets.fontUpheaval.getData().setScale(0.75f);
        glyphLayout.setText(assets.fontUpheaval, sub);
        float sx = (gameWidth - glyphLayout.width) * 0.5f;
        assets.fontUpheaval.setColor(0f, 0f, 0f, alpha * 0.55f);
        assets.fontUpheaval.draw(batcher, sub, sx + 2f, 66f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, alpha);
        assets.fontUpheaval.draw(batcher, sub, sx, 64f);

        assets.fontUpheaval.getData().setScale(1f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
    }

    private void drawScoreCoin() {
        batcher.draw(scoreCoin, this.gameWidth - 160, 5, scoreCoin.getRegionWidth(), scoreCoin.getRegionHeight());
        String val = "" + myWorld.getDistanceKm();
        int length = val.length();
        assets.fontUpheaval.getData().setScale(length >= 4 ? 0.65f : 0.85f);
        assets.fontUpheaval.draw(batcher, val, this.gameWidth - 135 - (4 * length), 25);
        assets.fontUpheaval.getData().setScale(1f);
    }

    private void drawHiScore(CountryConfig cfg) {
        if (myWorld.isHighScore()) {
            assets.fontUpheaval.draw(batcher, "NEW RECORD! " + prefs.getHighScore() + " KM (" + cfg.displayName + ")", 180, midY + 40);
        } else {
            assets.fontUpheaval.draw(batcher, "FLEW " + prefs.getLastScore() + " KM (" + cfg.displayName + "). BEST: " + prefs.getHighScore() + " KM", 130, midY + 40);
        }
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
            shapeRenderer.rect(0, 0, gameWidth, gameHeight);
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
    }

    private void prepareFonts() {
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
