package com.vocom.GameWorld;

import java.util.Random;

import aurelienribon.tweenengine.Tween;
import aurelienribon.tweenengine.TweenEquations;
import aurelienribon.tweenengine.TweenManager;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL30;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.GameObjects.Cplatform;
import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Lorenzo;
import com.vocom.GameObjects.Lorenzo.MessageType;
import com.vocom.GameObjects.ScrollHandler;
import com.vocom.Helpers.AssetLoader;
import com.vocom.TweenAccessors.Value;
import com.vocom.TweenAccessors.ValueAccessor;
import com.vocom.UI.Button;

public class GameRenderer {

    private GameWorld myWorld;
    private OrthographicCamera cam;
    private Viewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch batcher;

    private int gameWidth;
    private int gameHeight;
    private int midY;

    private Random r;

    // Game Objects
    private Lorenzo lorenzo;
    private ScrollHandler scroller;
    private Cplatform platform1, platform2, platform3;
    private Food food1, food2, food3, food4, food5, food6;

    // Game Assets
    private TextureRegion lr, bg, cplatform, lardE, lardF, scoreCoin;
    private TextureRegion buttonDown, buttonUp, buttonSmallDown, buttonSmallUp;

    private Button againButton, exitButton, pauseButton, resumeButton;
    private Color transitionColor, defaultBg = new Color(142 / 255.0f, 170 / 255.0f, 181 / 255.0f, 1);

    private Animation<TextureRegion> lorenzoRunAnim, lorenzoFlyAnim;

    // Tween stuff
    private TweenManager manager;
    private Value alpha = new Value();

    public GameRenderer(GameWorld world, int gameWidth, int gameHeight) {
        myWorld = world;

        this.gameWidth = gameWidth;
        this.gameHeight = gameHeight;
        this.midY = gameHeight / 2;

        cam = new OrthographicCamera();
        cam.setToOrtho(true, gameWidth, gameHeight);
        viewport = new FitViewport(gameWidth, gameHeight, cam);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();

        // Call helper methods to initialize instance variables
        initGameObjects();
        initAssets();
        initButtons();
        prepareFonts();

        transitionColor = new Color();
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
        Gdx.gl.glClear(GL30.GL_COLOR_BUFFER_BIT);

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
        AssetLoader.fontUpheavalGray.draw(batcher, "Click to go!", this.gameWidth / 2f - 100, this.gameHeight / 2f - 200);
    }

    private void drawButtons() {
        againButton.draw(batcher);
        exitButton.draw(batcher);

        AssetLoader.fontUpheavalGray.draw(batcher, "TRY AGAIN", againButton.getX() + againButton.getWidth() / 2 - 70, againButton.getY() + 15);
        AssetLoader.fontUpheavalGray.draw(batcher, "EXIT", exitButton.getX() + exitButton.getWidth() / 2 - 35, exitButton.getY() + 15);
    }

    private void drawPauseMenu() {
        resumeButton.draw(batcher);
        exitButton.draw(batcher);

        AssetLoader.fontUpheavalGray.draw(batcher, "RESUME", resumeButton.getX() + resumeButton.getWidth() / 2 - 70, resumeButton.getY() + 15);
        AssetLoader.fontUpheavalGray.draw(batcher, "EXIT", exitButton.getX() + exitButton.getWidth() / 2 - 35, exitButton.getY() + 15);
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
        AssetLoader.fontUpheaval.draw(batcher, String.valueOf(lardLevel), this.gameWidth - 55 - (3 * length), 60f);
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
        if (food1.isVisible()) batcher.draw(food1.getSprite(), food1.getX(), food1.getY(), food1.getWidth(), food1.getHeight());
        if (food2.isVisible()) batcher.draw(food2.getSprite(), food2.getX(), food2.getY(), food2.getWidth(), food2.getHeight());
        if (food3.isVisible()) batcher.draw(food3.getSprite(), food3.getX(), food3.getY(), food3.getWidth(), food3.getHeight());
        if (food4.isVisible()) batcher.draw(food4.getSprite(), food4.getX(), food4.getY(), food4.getWidth(), food4.getHeight());
        if (food5.isVisible()) batcher.draw(food5.getSprite(), food5.getX(), food5.getY(), food5.getWidth(), food5.getHeight());
        if (food6.isVisible()) batcher.draw(food6.getSprite(), food6.getX(), food6.getY(), food6.getWidth(), food6.getHeight());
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
                AssetLoader.fontUpheavalGreen.getData().setScale(1.2f);
                AssetLoader.fontUpheavalGreen.draw(batcher, msg, lorenzo.getX() - (3 * length), lorenzo.getY() - 5);
                AssetLoader.fontUpheavalGreen.getData().setScale(1f);
            } else if (lorenzo.getMsgType() == MessageType.NEGATIVE) {
                AssetLoader.fontUpheavalRed.getData().setScale(1.2f);
                AssetLoader.fontUpheavalRed.draw(batcher, msg, lorenzo.getX() - (3 * length), lorenzo.getY() - 5);
                AssetLoader.fontUpheavalRed.getData().setScale(1f);
            } else if (lorenzo.getMsgType() == MessageType.NEUTRAL) {
                AssetLoader.fontUpheavalGray.getData().setScale(1.2f);
                AssetLoader.fontUpheavalGray.draw(batcher, msg, lorenzo.getX() - (3 * length), lorenzo.getY() - 5);
                AssetLoader.fontUpheavalGray.getData().setScale(1f);
            }
        }
    }

    private void drawScoreCoin() {
        batcher.draw(scoreCoin, this.gameWidth - 160, 5, scoreCoin.getRegionWidth(), scoreCoin.getRegionHeight());
        int length = ("" + myWorld.getScore()).length();
        AssetLoader.fontUpheaval.draw(batcher, "" + myWorld.getScore(), this.gameWidth - 135 - (3 * length), 25);
    }

    private void drawHiScore() {
        if (myWorld.isHighScore()) {
            AssetLoader.fontUpheaval.draw(batcher, "NICE! YOU'VE SET A NEW RECORD OF " + AssetLoader.getHighScore() + " KM", 200, midY + 50);
        } else {
            AssetLoader.fontUpheaval.draw(batcher, "JUST " + AssetLoader.getLastScore() + "? TRY HARDER! WE HAVE ALREADY SEEN " + AssetLoader.getHighScore() + "KM!", 130, midY + 50);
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
        lr = AssetLoader.lorenzo;
        bg = AssetLoader.bg;
        cplatform = AssetLoader.cplatform;
        lardE = AssetLoader.lardEmpty;
        lardF = AssetLoader.lardFull;
        scoreCoin = AssetLoader.scoreCoin;

        buttonDown = AssetLoader.buttonDown;
        buttonUp = AssetLoader.buttonUp;
        buttonSmallUp = AssetLoader.buttonSmallUp;
        buttonSmallDown = AssetLoader.buttonSmallDown;

        lorenzoRunAnim = AssetLoader.lorenzoRunAnim;
        lorenzoFlyAnim = AssetLoader.lorenzoFlyAnim;
    }

    public void prepareTransition(int r, int g, int b, float duration) {
        transitionColor.set(r / 255.0f, g / 255.0f, b / 255.0f, 1);
        alpha.setValue(1);
        Tween.registerAccessor(Value.class, new ValueAccessor());
        manager = new TweenManager();
        Tween.to(alpha, -1, duration).target(0)
                .ease(TweenEquations.easeOutQuad).start(manager);
    }

    private void drawTransition(float delta) {
        if (alpha.getValue() > 0) {
            manager.update(delta);
            Gdx.gl.glEnable(GL30.GL_BLEND);
            Gdx.gl.glBlendFunc(GL30.GL_SRC_ALPHA, GL30.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeType.Filled);
            shapeRenderer.setColor(1, 1, 1, alpha.getValue());
            shapeRenderer.rect(0, 0, gameWidth, gameHeight);
            shapeRenderer.end();
            Gdx.gl.glDisable(GL30.GL_BLEND);
        }
    }

    private void prepareFonts() {
        AssetLoader.fontUpheavalGray.setColor(1, 1, 1, 1);
        AssetLoader.fontUpheavalGreen.setColor(1, 1, 1, 1);
        AssetLoader.fontUpheavalRed.setColor(1, 1, 1, 1);
        AssetLoader.fontUpheaval.setColor(1, 1, 1, 1);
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
