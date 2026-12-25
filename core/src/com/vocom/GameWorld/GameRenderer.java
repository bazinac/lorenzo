package com.vocom.GameWorld;

import java.util.Random;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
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
import com.vocom.GameObjects.Lorenzo;
import com.vocom.GameObjects.Lorenzo.MessageType;
import com.vocom.GameObjects.ScrollHandler;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.UI.Button;

public class GameRenderer {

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

    private final Random r;

    // Game Objects
    private Lorenzo lorenzo;
    private ScrollHandler scroller;
    private Cplatform platform1, platform2, platform3;
    private Food food1, food2, food3, food4, food5, food6;

    // Game Assets
    private TextureRegion lr, bg, cplatform, lardE, lardF, scoreCoin;
    private TextureRegion buttonDown, buttonUp, buttonSmallDown, buttonSmallUp;

    private Button againButton, exitButton, pauseButton, resumeButton;
    private final Color transitionColor = new Color();
    private Color defaultBg = new Color(142 / 255.0f, 170 / 255.0f, 181 / 255.0f, 1);

    private Animation<TextureRegion> lorenzoRunAnim, lorenzoFlyAnim;

    // Transition fade state
    private float transitionElapsed = 0f;
    private float transitionDuration = 0.5f;
    private float transitionAlpha = 0f;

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
        prepareFonts();

        prepareTransition(255, 255, 255, .5f);

        r = new Random();
    }

    private void initButtons() {
        float btnX = gameWidth / 2f - buttonUp.getRegionWidth() / 2f;
        float btnW = buttonUp.getRegionWidth();
        float btnH = buttonUp.getRegionHeight();

        againButton = new Button(btnX, 75, btnW, btnH, buttonUp, buttonDown);
        resumeButton = new Button(btnX, 75, btnW, btnH, buttonUp, buttonDown);
        exitButton = new Button(btnX, btnH + 100, btnW, btnH, buttonUp, buttonDown);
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

        // Shapes
        shapeRenderer.begin(ShapeType.Filled);
        String specialBg = myWorld.getSpecialBgColor();
        if (specialBg != null) {
            if ("PINK+PURPLE+GREEN".equals(specialBg)) {
                int rr = r.nextInt(3);
                switch (rr) {
                    case 0:
                        shapeRenderer.setColor(Color.PINK);
                        break;
                    case 1:
                        shapeRenderer.setColor(Color.PURPLE);
                        break;
                    case 2:
                        shapeRenderer.setColor(Color.GREEN);
                        break;
                }
            } else if ("BEER".equals(specialBg)) {
                shapeRenderer.setColor(new Color(192 / 255.0f, 124 / 255.0f, 59 / 255.0f, 1));
            } else {
                shapeRenderer.setColor(defaultBg);
            }
        } else {
            shapeRenderer.setColor(defaultBg);
        }
        shapeRenderer.rect(0, 0, gameWidth, gameHeight);
        shapeRenderer.end();

        // Sprites and textures
        batcher.begin();
        batcher.enableBlending();

        if (myWorld.isRunning()) {
            drawBg();
            drawLorenzo(runTime);
            drawLorenzosMsg();
            drawPlatforms();
            drawFood();
            drawScoreCoin();
            drawLardJar(lorenzo.getLardLevel());
            drawPauseButton();
        } else if (myWorld.isReady()) {
            drawBg();
            drawPlatforms();
            drawLorenzoReady(runTime);
            drawScoreCoin();
            drawLardJar(lorenzo.getLardLevel());
            drawGoAnnouncement();
        } else if (myWorld.isPaused()) {
            drawBg();
            drawPlatforms();
            drawLorenzoPaused(runTime);
            drawLorenzosMsg();
            drawFood();
            drawScoreCoin();
            drawLardJar(lorenzo.getLardLevel());
            drawPauseMenu();
        } else if (myWorld.isGameOver() || myWorld.isHighScore()) {
            drawBg();
            drawPlatforms();
            drawFood();
            drawLorenzoReady(runTime);
            drawScoreCoin();
            drawLardJar(lorenzo.getLardLevel());
            drawHiScore();
            drawButtons();
        }

        batcher.end();

        drawTransition(delta);
    }

    private void drawGoAnnouncement() {
        assets.fontUpheavalGray.draw(batcher, "Click to go!", this.gameWidth / 2f - 100, this.gameHeight / 2f - 200);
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

    private void drawBg() {
        batcher.draw(bg, 0, this.gameHeight - bg.getRegionHeight(), bg.getRegionWidth(), bg.getRegionHeight());
    }

    private void drawPlatforms() {
        batcher.draw(cplatform, platform1.getX(), platform1.getY(), platform1.getWidth(), platform1.getHeight());
        batcher.draw(cplatform, platform2.getX(), platform2.getY(), platform2.getWidth(), platform2.getHeight());
        batcher.draw(cplatform, platform3.getX(), platform3.getY(), platform3.getWidth(), platform3.getHeight());
    }

    private void drawFood() {
        drawFoodItem(food1);
        drawFoodItem(food2);
        drawFoodItem(food3);
        drawFoodItem(food4);
        drawFoodItem(food5);
        drawFoodItem(food6);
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

    private void drawScoreCoin() {
        batcher.draw(scoreCoin, this.gameWidth - 160, 5, scoreCoin.getRegionWidth(), scoreCoin.getRegionHeight());
        int length = ("" + myWorld.getScore()).length();
        assets.fontUpheaval.draw(batcher, "" + myWorld.getScore(), this.gameWidth - 135 - (3 * length), 25);
    }

    private void drawHiScore() {
        if (myWorld.isHighScore()) {
            assets.fontUpheaval.draw(batcher, "NICE! YOU'VE SET A NEW RECORD OF " + prefs.getHighScore() + " KM", 200, midY + 50);
        } else {
            assets.fontUpheaval.draw(batcher, "JUST " + prefs.getLastScore() + "? TRY HARDER! WE HAVE ALREADY SEEN " + prefs.getHighScore() + "KM!", 130, midY + 50);
        }
    }

    private void initGameObjects() {
        lorenzo = myWorld.getLorenzo();
        scroller = myWorld.getScroller();
        platform1 = scroller.getPlatform1();
        platform2 = scroller.getPlatform2();
        platform3 = scroller.getPlatform3();

        food1 = scroller.getFood1();
        food2 = scroller.getFood2();
        food3 = scroller.getFood3();
        food4 = scroller.getFood4();
        food5 = scroller.getFood5();
        food6 = scroller.getFood6();
    }

    private void initAssets() {
        lr = assets.lorenzo;
        bg = assets.bg;
        cplatform = assets.cplatform;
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

    public Color getDefaultBg() {
        return defaultBg;
    }

    public void setDefaultBg(Color defaultBg) {
        this.defaultBg = defaultBg;
    }

}
