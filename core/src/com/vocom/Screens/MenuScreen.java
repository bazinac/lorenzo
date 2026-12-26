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
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.InputHandler;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.UI.Button;

public class MenuScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;
    private static final float BTN_SCALE = 1.35f;
    private static final float BTN_GAP = 18f;
    private static final float BTN_MARGIN_X = 56f;
    private static final float LABEL_SCALE = 1.55f;

    private SpriteBatch batcher;
    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final LorenzoGame game;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private final GlyphLayout glyphLayout = new GlyphLayout();
    private TextureRegion buttonDown, buttonUp;
    private Sprite sprite;

    private float safeLeft = 0f;
    private float safeRight = 0f;

    private Button playButton, exitButton, introButton, muteButton, infoButton;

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
        introButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);
        muteButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);
        infoButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);
        exitButton = new Button(0, 0, btnW, btnH, buttonUp, buttonDown);

        layoutElements();
        batcher = new SpriteBatch();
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
        float marginX = worldW > 1060f ? BTN_MARGIN_X : 28f;
        float btnX = worldW - safeRight - marginX - btnW;
        float startY = worldW > 1060f ? (GAME_HEIGHT - (5f * btnH + 4f * BTN_GAP)) * 0.5f : 58f;

        playButton.setBounds(btnX, startY, btnW, btnH);
        introButton.setBounds(btnX, startY + (btnH + BTN_GAP), btnW, btnH);
        muteButton.setBounds(btnX, startY + 2f * (btnH + BTN_GAP), btnW, btnH);
        infoButton.setBounds(btnX, startY + 3f * (btnH + BTN_GAP), btnW, btnH);
        exitButton.setBounds(btnX, startY + 4f * (btnH + BTN_GAP), btnW, btnH);

        float logoH = GAME_HEIGHT;
        float logoW = logoH * (GAME_WIDTH / GAME_HEIGHT);
        float logoX = worldW > 1060f
                ? Math.max(safeLeft + 16f, (btnX - logoW) * 0.5f + 40f)
                : 0f;
        sprite.setBounds(logoX, 0f, logoW, logoH);
    }

    public void startNewGame() {
        if (!prefs.isIntroPlayed()) {
            game.setScreen(new IntroScreen(game, false));
        } else {
            game.setScreen(new GameScreen(game));
        }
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
        batcher.setProjectionMatrix(cam.combined);
        batcher.begin();
        sprite.draw(batcher);

        playButton.draw(batcher);
        introButton.draw(batcher);
        exitButton.draw(batcher);
        muteButton.draw(batcher);
        infoButton.draw(batcher);

        BitmapFont font = assets.fontUpheavalGray;
        font.getData().setScale(LABEL_SCALE);
        drawLabelCentered(font, "PLAY", playButton);
        drawLabelCentered(font, "INTRO", introButton);
        drawLabelCentered(font, prefs.isSoundEnabled() ? "SOUND: ON" : "SOUND: OFF", muteButton);
        drawLabelCentered(font, "INFO", infoButton);
        drawLabelCentered(font, "EXIT", exitButton);
        font.getData().setScale(1f);
        font.setColor(1f, 1f, 1f, 1f);

        batcher.end();
    }

    private void drawLabelCentered(BitmapFont font, String text, Button button) {
        glyphLayout.setText(font, text);
        float tx = button.getX() + (button.getWidth() - glyphLayout.width) * 0.5f;
        float ty = button.getY() + (button.getHeight() - glyphLayout.height) * 0.5f;
        font.setColor(0f, 0f, 0f, 0.45f);
        font.draw(batcher, text, tx + 2f, ty + 2f);
        font.setColor(1f, 1f, 1f, 1f);
        font.draw(batcher, text, tx, ty);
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
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void dispose() {
        assets.fontUpheavalGray.getData().setScale(1f);
        assets.fontUpheavalGray.setColor(1f, 1f, 1f, 1f);
        if (batcher != null) {
            batcher.dispose();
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
