package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.GameObjects.Food;
import com.vocom.GameWorld.CountryFlagRenderer;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.InputHandler;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.UI.Button;

public class MenuScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;
    private static final float BTN_SCALE = 1.12f;
    private static final float BTN_GAP = 12f;
    private static final float BTN_MARGIN_X = 48f;
    private static final float LABEL_SCALE = 1.32f;
    private static final int TOTAL_FOOD_COUNT = Food.Kind.values().length - 1; // exclude NOTHING

    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final LorenzoGame game;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private final JourneyConfig journey = JourneyConfig.createDefault();
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private TextureRegion buttonDown, buttonUp;
    private Sprite sprite;

    private float safeLeft = 0f;
    private float safeRight = 0f;

    private Button playButton, practiceButton, almanacButton, exitButton, introButton, muteButton, infoButton;

    public MenuScreen(LorenzoGame g) {
        this.game = g;
        this.assets = g.getAssets();
        this.prefs = g.getPrefs();

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        Gdx.input.setInputProcessor(new InputHandler(this, prefs, viewport));
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
    }

    @Override
    public void show() {
        initAssets();

        float btnW = buttonUp.getRegionWidth() * BTN_SCALE;
        float btnH = buttonUp.getRegionHeight() * BTN_SCALE;
        playButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);
        practiceButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);
        almanacButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);
        introButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);
        muteButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);
        infoButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);
        exitButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);

        layoutElements();
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, true);
        float worldW = viewport.getWorldWidth();
        float scale = worldW > 0f ? viewport.getScreenWidth() / worldW : 0f;
        safeLeft = scale > 0f ? Gdx.graphics.getSafeInsetLeft() / scale : 0f;
        safeRight = scale > 0f ? Gdx.graphics.getSafeInsetRight() / scale : 0f;
        cam.position.set(worldW / 2f, GAME_HEIGHT / 2f, 0f);
        cam.update();
    }

    private void layoutElements() {
        if (buttonUp == null || sprite == null || playButton == null) {
            return;
        }
        float worldW = viewport.getWorldWidth();
        float btnW = buttonUp.getRegionWidth() * BTN_SCALE;
        float btnH = buttonUp.getRegionHeight() * BTN_SCALE;
        float marginX = worldW > 1060f ? BTN_MARGIN_X : 24f;
        float btnX = worldW - safeRight - marginX - btnW;
        float stackH = 7f * btnH + 6f * BTN_GAP;
        float startY = (GAME_HEIGHT - stackH) * 0.5f;

        playButton.setBounds(btnX, startY, btnW, btnH);
        practiceButton.setBounds(btnX, startY + (btnH + BTN_GAP), btnW, btnH);
        almanacButton.setBounds(btnX, startY + 2f * (btnH + BTN_GAP), btnW, btnH);
        introButton.setBounds(btnX, startY + 3f * (btnH + BTN_GAP), btnW, btnH);
        muteButton.setBounds(btnX, startY + 4f * (btnH + BTN_GAP), btnW, btnH);
        infoButton.setBounds(btnX, startY + 5f * (btnH + BTN_GAP), btnW, btnH);
        exitButton.setBounds(btnX, startY + 6f * (btnH + BTN_GAP), btnW, btnH);

        float leftArea = btnX - safeLeft - 24f;
        float logoH = Math.min(520f, leftArea * (GAME_HEIGHT / GAME_WIDTH) + 32f);
        float logoW = logoH * (GAME_WIDTH / GAME_HEIGHT);
        if (logoW > leftArea) {
            logoW = leftArea;
            logoH = logoW * (GAME_HEIGHT / GAME_WIDTH);
        }
        float logoX = safeLeft + Math.max(12f, (leftArea - logoW) * 0.5f);
        sprite.setBounds(logoX, Math.max(6f, (526f - logoH) * 0.5f), logoW, logoH);
    }

    public void startNewGame() {
        if (!prefs.isIntroPlayed()) {
            game.setScreen(new IntroScreen(game, false));
        } else {
            game.setScreen(new GameScreen(game, 0));
        }
    }

    public void openPractice() {
        game.setScreen(new PracticeScreen(game));
    }

    public void openAlmanac() {
        game.setScreen(new AlmanacScreen(game));
    }

    public void playIntro() {
        game.setScreen(new IntroScreen(game, true));
    }

    public void playCredits() {
        game.setScreen(new CreditsScreen(game));
    }

    @Override
    public void render(float delta) {
        Gdx.gl.glClearColor(1, 1, 1, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        batcher.begin();
        sprite.draw(batcher);
        batcher.end();

        // Large, high-readability Passport card at bottom-left
        float cardX = safeLeft + 24f;
        float cardY = 534f;
        float cardW = Math.min(680f, playButton.getX() - cardX - 28f);
        float cardH = 164f;
        CountryConfig furthest = journey.getCountry(prefs.getFurthestCountry());

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.08f, 0.12f, 0.20f, 0.92f);
        shapeRenderer.rect(cardX, cardY, cardW, cardH);
        shapeRenderer.setColor(1f, 0.85f, 0.30f, 0.95f);
        shapeRenderer.rect(cardX, cardY, cardW, 5f);
        shapeRenderer.setColor(0f, 0f, 0f, 0.55f);
        shapeRenderer.rect(cardX + 16f, cardY + 46f, 108f, 72f);
        CountryFlagRenderer.drawFlag(shapeRenderer, furthest.id, cardX + 18f, cardY + 48f, 104f, 68f, 1f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        playButton.draw(batcher);
        practiceButton.draw(batcher);
        almanacButton.draw(batcher);
        introButton.draw(batcher);
        muteButton.draw(batcher);
        infoButton.draw(batcher);
        exitButton.draw(batcher);

        BitmapFont font = assets.fontUpheavalGray;
        font.getData().setScale(LABEL_SCALE);
        drawLabelCentered(font, "PLAY", playButton);
        drawLabelCentered(font, "PRACTICE", practiceButton);
        drawLabelCentered(font, "ALMANAC", almanacButton);
        drawLabelCentered(font, "INTRO", introButton);
        drawLabelCentered(font, prefs.isSoundEnabled() ? "SOUND: ON" : "SOUND: OFF", muteButton);
        drawLabelCentered(font, "INFO", infoButton);
        drawLabelCentered(font, "EXIT", exitButton);
        font.getData().setScale(1f);
        font.setColor(1f, 1f, 1f, 1f);

        // Passport card text (large phone-readable scales with drop shadow)
        BitmapFont pf = assets.fontUpheaval;
        float tx = cardX + 140f;
        float maxTextW = Math.max(140f, cardW - 156f);

        drawPassportLine(pf, "BEST: " + prefs.getHighScore() + " KM", tx, cardY + 22f, 1.45f, maxTextW, 1f, 0.90f, 0.40f);
        drawPassportLine(pf, "REACHED: " + furthest.displayName + " (" + (furthest.index + 1) + "/10)", tx, cardY + 68f, 1.32f, maxTextW, 1f, 1f, 1f);
        drawPassportLine(pf, "WINS: " + prefs.getVictoriesCount() + "  |  FOODS: " + prefs.getDiscoveredFoodCount() + "/" + TOTAL_FOOD_COUNT, tx, cardY + 114f, 1.24f, maxTextW, 0.78f, 0.92f, 1f);

        pf.getData().setScale(1f);
        pf.setColor(1f, 1f, 1f, 1f);
        batcher.end();
    }

    private void drawPassportLine(BitmapFont font, String text, float x, float y, float scale, float maxW,
                                  float r, float g, float b) {
        font.getData().setScale(scale);
        glyphLayout.setText(font, text);
        if (glyphLayout.width > maxW && maxW > 1f) {
            font.getData().setScale(scale * (maxW / glyphLayout.width));
        }
        font.setColor(0f, 0f, 0f, 0.60f);
        font.draw(batcher, text, x + 2f, y + 2f);
        font.setColor(r, g, b, 1f);
        font.draw(batcher, text, x, y);
    }

    private void drawLabelCentered(BitmapFont font, String text, Button button) {
        float prevX = font.getData().scaleX;
        float prevY = font.getData().scaleY;
        glyphLayout.setText(font, text);
        float maxW = button.getWidth() - 28f;
        if (glyphLayout.width > maxW && maxW > 1f) {
            float shrink = maxW / glyphLayout.width;
            font.getData().setScale(prevX * shrink, prevY * shrink);
            glyphLayout.setText(font, text);
        }
        float tx = button.getX() + (button.getWidth() - glyphLayout.width) * 0.5f;
        float ty = button.getY() + (button.getHeight() - glyphLayout.height) * 0.5f;
        font.setColor(0f, 0f, 0f, 0.45f);
        font.draw(batcher, text, tx + 2f, ty + 2f);
        font.setColor(1f, 1f, 1f, 1f);
        font.draw(batcher, text, tx, ty);
        font.getData().setScale(prevX, prevY);
    }

    @Override
    public void resize(int width, int height) {
        updateLayout(width, height);
        layoutElements();
    }

    @Override
    public void hide() {
        assets.fontUpheavalGray.getData().setScale(1f);
        assets.fontUpheavalGray.setColor(1f, 1f, 1f, 1f);
        assets.fontUpheaval.getData().setScale(1f);
        assets.fontUpheaval.setColor(1f, 1f, 1f, 1f);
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
        if (batcher != null) {
            batcher.dispose();
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }

    private void initAssets() {
        buttonDown = assets.buttonDown;
        buttonUp = assets.buttonUp;
        sprite = new Sprite(assets.gameLogo);
    }

    public Button getPlayButton() {
        return playButton;
    }

    public Button getPracticeButton() {
        return practiceButton;
    }

    public Button getAlmanacButton() {
        return almanacButton;
    }

    public Button getExitButton() {
        return exitButton;
    }

    public Button getIntroButton() {
        return introButton;
    }

    public Button getInfoButton() {
        return infoButton;
    }

    public Button getMuteButton() {
        return muteButton;
    }

}
