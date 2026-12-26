package com.vocom.Screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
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
import com.vocom.Helpers.L10n;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.UI.Button;

public class MenuScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;
    private static final float BTN_MARGIN_X = 48f;
    private static final float HERO_BTN_H = 70f;
    private static final float HERO_GAP_Y = 22f;
    private static final float SECTION_GAP_Y = 36f;
    private static final float UTIL_BTN_H = 64f;
    private static final float UTIL_GAP_X = 24f;
    private static final float UTIL_GAP_Y = 22f;
    private static final float HERO_LABEL_SCALE = 1.48f;
    private static final float UTIL_LABEL_SCALE = 1.24f;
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
    private boolean passportOpen = false;

    private Button playButton, practiceButton, almanacButton, exitButton, storyButton, tutorialButton, muteButton, infoButton;
    private Button passportButton, leaderboardButton, languageButton, passportLeaderboardButton;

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

        playButton = new Button(0, 0, 100, HERO_BTN_H, buttonUp, buttonDown);
        practiceButton = new Button(0, 0, 100, HERO_BTN_H, buttonUp, buttonDown);
        almanacButton = new Button(0, 0, 100, HERO_BTN_H, buttonUp, buttonDown);
        storyButton = new Button(0, 0, 100, UTIL_BTN_H, buttonUp, buttonDown);
        tutorialButton = new Button(0, 0, 100, UTIL_BTN_H, buttonUp, buttonDown);
        infoButton = new Button(0, 0, 100, UTIL_BTN_H, buttonUp, buttonDown);
        muteButton = new Button(0, 0, 100, UTIL_BTN_H, buttonUp, buttonDown);
        exitButton = new Button(0, 0, 100, UTIL_BTN_H, buttonUp, buttonDown);
        passportButton = new Button(0, 0, 148, 200, buttonUp, buttonDown);
        leaderboardButton = new Button(0, 0, 76, 76, buttonUp, buttonDown);
        languageButton = new Button(0, 0, 76, 76, buttonUp, buttonDown);
        passportLeaderboardButton = new Button(0, 0, 268, 44, buttonUp, buttonDown);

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
        float panelW = worldW > 1060f ? 380f : 356f;
        float marginX = worldW > 1060f ? BTN_MARGIN_X : 24f;
        float btnX = worldW - safeRight - marginX - panelW;

        float heroBlockH = 3f * HERO_BTN_H + 2f * HERO_GAP_Y;
        float utilBlockH = 3f * UTIL_BTN_H + 2f * UTIL_GAP_Y;
        float totalH = heroBlockH + SECTION_GAP_Y + utilBlockH;
        float startY = (GAME_HEIGHT - totalH) * 0.5f;

        // 3 primary hero buttons with generous spacing
        playButton.setBounds(btnX, startY, panelW, HERO_BTN_H);
        practiceButton.setBounds(btnX, startY + (HERO_BTN_H + HERO_GAP_Y), panelW, HERO_BTN_H);
        almanacButton.setBounds(btnX, startY + 2f * (HERO_BTN_H + HERO_GAP_Y), panelW, HERO_BTN_H);

        // Utility section: STORY | TUTORIAL, SOUND | INFO, EXIT
        float utilY = startY + heroBlockH + SECTION_GAP_Y;
        float utilW = (panelW - UTIL_GAP_X) * 0.5f;
        storyButton.setBounds(btnX, utilY, utilW, UTIL_BTN_H);
        tutorialButton.setBounds(btnX + utilW + UTIL_GAP_X, utilY, utilW, UTIL_BTN_H);
        muteButton.setBounds(btnX, utilY + UTIL_BTN_H + UTIL_GAP_Y, utilW, UTIL_BTN_H);
        infoButton.setBounds(btnX + utilW + UTIL_GAP_X, utilY + UTIL_BTN_H + UTIL_GAP_Y, utilW, UTIL_BTN_H);
        exitButton.setBounds(btnX, utilY + 2f * (UTIL_BTN_H + UTIL_GAP_Y), panelW, UTIL_BTN_H);

        // Compact collapsible passport button in bottom-left corner
        passportButton.setBounds(safeLeft + 26f, GAME_HEIGHT - 216f, 148f, 200f);
        leaderboardButton.setBounds(safeLeft + 188f, GAME_HEIGHT - 102f, 76f, 76f);
        float langX = isLeaderboardSupported() ? safeLeft + 278f : safeLeft + 188f;
        languageButton.setBounds(langX, GAME_HEIGHT - 102f, 76f, 76f);

        // Full spacious logo filling the left area cleanly
        float leftArea = btnX - safeLeft - 16f;
        float logoH = GAME_HEIGHT;
        float logoW = logoH * (GAME_WIDTH / GAME_HEIGHT);
        if (logoW > leftArea && worldW <= 1060f) {
            logoW = leftArea;
            logoH = logoW * (GAME_HEIGHT / GAME_WIDTH);
        }
        float logoX = worldW > 1060f
                ? Math.max(safeLeft + 20f, (btnX - logoW) * 0.5f + 24f)
                : safeLeft + (leftArea - logoW) * 0.5f;
        sprite.setBounds(logoX, (GAME_HEIGHT - logoH) * 0.5f, logoW, logoH);
    }

    public boolean isPassportOpen() {
        return passportOpen;
    }

    public void togglePassport() {
        passportOpen = !passportOpen;
    }

    public void closePassport() {
        passportOpen = false;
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

    public void toggleLanguage() {
        String next = prefs.isCzech() ? GamePrefs.LANG_EN : GamePrefs.LANG_CS;
        prefs.setLanguage(next);
        L10n.setCzech(GamePrefs.LANG_CS.equals(next));
        if (prefs.isSoundEnabled() && assets.jumpSfx != null) {
            assets.jumpSfx.play(0.65f);
        }
    }

    public void openLeaderboards() {
        game.getLeaderboardService().showLeaderboards();
    }

    public void playStory() {
        game.setScreen(new IntroScreen(game, IntroScreen.Mode.STORY_ONLY));
    }

    public void openTutorial() {
        game.setScreen(new IntroScreen(game, IntroScreen.Mode.TUTORIAL_ONLY));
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

        playButton.draw(batcher);
        practiceButton.draw(batcher);
        almanacButton.draw(batcher);
        storyButton.draw(batcher);
        tutorialButton.draw(batcher);
        muteButton.draw(batcher);
        infoButton.draw(batcher);
        exitButton.draw(batcher);

        BitmapFont font = assets.fontUpheavalGray;
        font.getData().setScale(HERO_LABEL_SCALE);
        drawLabelCentered(font, L10n.t("menu.play"), playButton);
        drawLabelCentered(font, L10n.t("menu.practice"), practiceButton);
        drawLabelCentered(font, L10n.t("menu.almanac"), almanacButton);

        font.getData().setScale(UTIL_LABEL_SCALE);
        drawLabelCentered(font, L10n.t("menu.story"), storyButton);
        drawLabelCentered(font, L10n.t("menu.tutorial"), tutorialButton);
        drawLabelCentered(font, prefs.isSoundEnabled() ? L10n.t("menu.sound_on") : L10n.t("menu.sound_off"), muteButton);
        drawLabelCentered(font, L10n.t("menu.info"), infoButton);
        drawLabelCentered(font, L10n.t("menu.exit"), exitButton);
        font.getData().setScale(1f);
        font.setColor(1f, 1f, 1f, 1f);
        batcher.end();

        if (!passportOpen) {
            drawCollapsedPassportBadge();
            if (isLeaderboardSupported()) {
                drawLeaderboardBadge();
            }
            drawLanguageBadge();
        } else {
            drawExpandedPassportOverlay();
        }
    }

    public boolean isLeaderboardSupported() {
        return game.getLeaderboardService().isSupported();
    }

    private void drawLeaderboardBadge() {
        float bx = leaderboardButton.getX();
        float by = leaderboardButton.getY();
        float bw = leaderboardButton.getWidth();
        float bh = leaderboardButton.getHeight();
        float cx = bx + bw * 0.5f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        // Drop shadow + dark navy badge with gold rim
        shapeRenderer.setColor(0f, 0f, 0f, 0.35f);
        shapeRenderer.circle(cx + 2f, by + bh * 0.5f + 3f, 36f, 28);
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 0.96f);
        shapeRenderer.circle(cx, by + bh * 0.5f, 35f, 28);
        shapeRenderer.setColor(0.11f, 0.16f, 0.27f, 0.96f);
        shapeRenderer.circle(cx, by + bh * 0.5f, 31f, 28);

        // Vector podium bars (2nd left, 1st center, 3rd right)
        shapeRenderer.setColor(0.84f, 0.88f, 0.94f, 1f);
        shapeRenderer.rect(cx - 19f, by + 35f, 11f, 17f);
        shapeRenderer.setColor(1f, 0.84f, 0.28f, 1f);
        shapeRenderer.rect(cx - 6f, by + 23f, 12f, 29f);
        shapeRenderer.setColor(0.84f, 0.54f, 0.30f, 1f);
        shapeRenderer.rect(cx + 8f, by + 40f, 11f, 12f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawLanguageBadge() {
        float bx = languageButton.getX();
        float by = languageButton.getY();
        float bw = languageButton.getWidth();
        float bh = languageButton.getHeight();
        float cx = bx + bw * 0.5f;
        float cy = by + bh * 0.5f;
        boolean isCz = L10n.isCzech();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        // Drop shadow + gold rim + dark navy body (matches leaderboardButton)
        shapeRenderer.setColor(0f, 0f, 0f, 0.35f);
        shapeRenderer.circle(cx + 2f, cy + 3f, 36f, 28);
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 0.96f);
        shapeRenderer.circle(cx, cy, 35f, 28);
        shapeRenderer.setColor(0.11f, 0.16f, 0.27f, 0.96f);
        shapeRenderer.circle(cx, cy, 31f, 28);

        // Centered flag only (no text label)
        float fw = 42f;
        float fh = 28f;
        float fx = cx - fw * 0.5f;
        float fy = cy - fh * 0.5f;
        shapeRenderer.setColor(0f, 0f, 0f, 0.55f);
        shapeRenderer.rect(fx - 1.5f, fy - 1.5f, fw + 3f, fh + 3f);
        if (isCz) {
            CountryFlagRenderer.drawFlag(shapeRenderer, "czechia", fx, fy, fw, fh, 1f);
        } else {
            drawUnionJack(fx, fy, fw, fh);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawUnionJack(float fx, float fy, float fw, float fh) {
        float x2 = fx + fw;
        float y2 = fy + fh;

        // Navy field
        shapeRenderer.setColor(0.05f, 0.16f, 0.48f, 1f);
        shapeRenderer.rect(fx, fy, fw, fh);

        // White diagonal saltire (clipped strictly to flag edges)
        shapeRenderer.setColor(1f, 1f, 1f, 1f);
        drawSaltireBand(fx, fy, x2, y2, 6f, 4f);

        // Red diagonal stripes inside the white saltire
        shapeRenderer.setColor(0.84f, 0.16f, 0.22f, 1f);
        drawSaltireBand(fx, fy, x2, y2, 2.6f, 1.8f);

        // White upright cross
        shapeRenderer.setColor(1f, 1f, 1f, 1f);
        shapeRenderer.rect(fx, fy + fh * 0.33f, fw, fh * 0.34f);
        shapeRenderer.rect(fx + fw * 0.38f, fy, fw * 0.24f, fh);

        // Red upright cross
        shapeRenderer.setColor(0.84f, 0.16f, 0.22f, 1f);
        shapeRenderer.rect(fx, fy + fh * 0.41f, fw, fh * 0.18f);
        shapeRenderer.rect(fx + fw * 0.435f, fy, fw * 0.13f, fh);
    }

    private void drawSaltireBand(float x1, float y1, float x2, float y2, float dx, float dy) {
        // Top-left to bottom-right hexagon
        shapeRenderer.triangle(x1, y1, x1 + dx, y1, x2, y2 - dy);
        shapeRenderer.triangle(x1, y1, x2, y2 - dy, x2, y2);
        shapeRenderer.triangle(x1, y1, x2, y2, x2 - dx, y2);
        shapeRenderer.triangle(x1, y1, x2 - dx, y2, x1, y1 + dy);

        // Top-right to bottom-left hexagon
        shapeRenderer.triangle(x2, y1, x2, y1 + dy, x1 + dx, y2);
        shapeRenderer.triangle(x2, y1, x1 + dx, y2, x1, y2);
        shapeRenderer.triangle(x2, y1, x1, y2, x1, y2 - dy);
        shapeRenderer.triangle(x2, y1, x1, y2 - dy, x2 - dx, y1);
    }

    private void drawCollapsedPassportBadge() {
        float px = passportButton.getX();
        float py = passportButton.getY();
        float pw = passportButton.getWidth();
        float ph = passportButton.getHeight();

        if (assets.passportIcon != null) {
            batcher.begin();
            batcher.enableBlending();
            batcher.draw(assets.passportIcon,
                    px, py,
                    pw * 0.5f, ph * 0.5f,
                    pw, ph,
                    1f, 1f, -6f);
            batcher.end();
            return;
        }

        // Clean burgundy booklet fallback if texture missing
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);
        shapeRenderer.setColor(0.45f, 0.10f, 0.16f, 0.96f);
        shapeRenderer.rect(px + 10f, py + 6f, pw - 20f, ph - 12f);
        shapeRenderer.setColor(0.95f, 0.80f, 0.30f, 0.95f);
        shapeRenderer.rect(px + 20f, py + 18f, pw - 40f, 4f);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawExpandedPassportOverlay() {
        float worldW = viewport.getWorldWidth();
        float cardW = Math.min(720f, worldW - safeLeft - safeRight - 72f);
        float cardH = 484f;
        float cardX = safeLeft + (worldW - safeLeft - safeRight - cardW) * 0.5f;
        float cardY = (GAME_HEIGHT - cardH) * 0.5f;
        int furthestIdx = prefs.getFurthestCountry();
        CountryConfig furthest = journey.getCountry(furthestIdx);
        float statsX = cardX + 188f;
        float statsW = cardW - 216f;
        boolean showLb = isLeaderboardSupported();
        if (showLb) {
            passportLeaderboardButton.setBounds(statsX, cardY + 298f, Math.min(268f, statsW), 44f);
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        // Backdrop scrim
        shapeRenderer.setColor(0.04f, 0.06f, 0.12f, 0.66f);
        shapeRenderer.rect(0f, 0f, worldW, GAME_HEIGHT);

        // Card shadow + body
        shapeRenderer.setColor(0f, 0f, 0f, 0.45f);
        shapeRenderer.rect(cardX + 6f, cardY + 8f, cardW, cardH);
        shapeRenderer.setColor(0.10f, 0.13f, 0.21f, 0.97f);
        shapeRenderer.rect(cardX, cardY, cardW, cardH);

        // Burgundy + gold passport header bar
        shapeRenderer.setColor(0.46f, 0.10f, 0.16f, 1f);
        shapeRenderer.rect(cardX, cardY, cardW, 74f);
        shapeRenderer.setColor(1f, 0.84f, 0.30f, 1f);
        shapeRenderer.rect(cardX, cardY + 72f, cardW, 4f);

        // Furthest reached country flag frame
        float flagX = cardX + 36f;
        float flagY = cardY + 216f;
        shapeRenderer.setColor(0f, 0f, 0f, 0.55f);
        shapeRenderer.rect(flagX - 2f, flagY - 2f, 120f, 80f);
        CountryFlagRenderer.drawFlag(shapeRenderer, furthest.id, flagX, flagY, 116f, 76f, 1f);

        if (showLb) {
            float lbx = passportLeaderboardButton.getX();
            float lby = passportLeaderboardButton.getY();
            float lbw = passportLeaderboardButton.getWidth();
            float lbh = passportLeaderboardButton.getHeight();
            shapeRenderer.setColor(1f, 0.84f, 0.30f, 0.96f);
            shapeRenderer.rect(lbx - 2f, lby - 2f, lbw + 4f, lbh + 4f);
            shapeRenderer.setColor(0.18f, 0.25f, 0.38f, 1f);
            shapeRenderer.rect(lbx, lby, lbw, lbh);
        }

        // 10-country stamp strip at bottom of passport card
        float stampGap = 8f;
        float stampAreaW = cardW - 64f;
        float stampW = (stampAreaW - 9f * stampGap) / 10f;
        float stampH = 44f;
        float stampY = cardY + cardH - 72f;
        for (int i = 0; i < journey.getCountryCount(); i++) {
            float sx = cardX + 32f + i * (stampW + stampGap);
            boolean reached = i <= furthestIdx;
            shapeRenderer.setColor(reached ? 0.96f : 0.18f, reached ? 0.82f : 0.21f, reached ? 0.32f : 0.28f, reached ? 0.95f : 0.70f);
            shapeRenderer.rect(sx - 2f, stampY - 2f, stampW + 4f, stampH + 4f);
            shapeRenderer.setColor(0.12f, 0.15f, 0.22f, 0.96f);
            shapeRenderer.rect(sx, stampY, stampW, stampH);
            if (reached) {
                CountryConfig c = journey.getCountry(i);
                float fw = Math.min(stampW - 6f, (stampH - 6f) * 1.5f);
                float fh = fw / 1.5f;
                CountryFlagRenderer.drawFlag(shapeRenderer, c.id, sx + (stampW - fw) * 0.5f, stampY + (stampH - fh) * 0.5f, fw, fh, 1f);
            }
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();
        BitmapFont pf = assets.fontUpheaval;

        // Header text
        drawPassportLine(pf, L10n.t("menu.passport_title"), cardX + 28f, cardY + 22f, 1.55f, cardW - 290f, 1f, 0.90f, 0.42f);
        pf.getData().setScale(0.95f);
        String closeHint = L10n.t("menu.tap_to_close");
        glyphLayout.setText(pf, closeHint);
        if (glyphLayout.width > 240f) {
            pf.getData().setScale(0.95f * (240f / glyphLayout.width));
            glyphLayout.setText(pf, closeHint);
        }
        pf.setColor(1f, 0.92f, 0.85f, 0.90f);
        pf.draw(batcher, closeHint, cardX + cardW - glyphLayout.width - 28f, cardY + 28f);

        // Passport cover thumbnail on left
        if (assets.passportIcon != null) {
            batcher.draw(assets.passportIcon, cardX + 46f, cardY + 90f, 94f, 126f);
        }

        // Large effortless readable stats on right
        drawPassportLine(pf, L10n.tf("menu.best_fmt", prefs.getHighScore()), statsX, cardY + 106f, 1.50f, statsW, 1f, 0.90f, 0.36f);
        drawPassportLine(pf, L10n.tf("menu.reached_fmt", L10n.countryName(furthest), furthest.index + 1), statsX, cardY + 158f, 1.32f, statsW, 1f, 1f, 1f);
        drawPassportLine(pf, L10n.tf("menu.victories_fmt", prefs.getVictoriesCount()), statsX, cardY + 206f, 1.26f, statsW, 0.48f, 1f, 0.62f);
        drawPassportLine(pf, L10n.tf("menu.foods_tasted_fmt", prefs.getDiscoveredFoodCount(), TOTAL_FOOD_COUNT), statsX, cardY + 254f, 1.26f, statsW, 0.72f, 0.90f, 1f);

        if (showLb) {
            pf.getData().setScale(1.08f);
            String lbLabel = L10n.t("menu.leaderboards");
            glyphLayout.setText(pf, lbLabel);
            float lx = passportLeaderboardButton.getX() + (passportLeaderboardButton.getWidth() - glyphLayout.width) * 0.5f;
            float ly = passportLeaderboardButton.getY() + (passportLeaderboardButton.getHeight() - glyphLayout.height) * 0.5f;
            pf.setColor(0f, 0f, 0f, 0.55f);
            pf.draw(batcher, lbLabel, lx + 1.5f, ly + 1.5f);
            pf.setColor(1f, 0.90f, 0.42f, 1f);
            pf.draw(batcher, lbLabel, lx, ly);
        }

        // Stamp strip caption + "?" on unreached stamps
        drawPassportLine(pf, L10n.tf("menu.route_stamps_fmt", furthestIdx + 1), cardX + 32f, cardY + cardH - 104f, 1.05f, cardW - 64f, 1f, 0.88f, 0.42f);
        for (int i = 0; i < journey.getCountryCount(); i++) {
            if (i > furthestIdx) {
                float sx = cardX + 32f + i * (stampW + stampGap);
                pf.getData().setScale(1.05f);
                glyphLayout.setText(pf, "?");
                pf.setColor(0.62f, 0.66f, 0.76f, 1f);
                pf.draw(batcher, "?", sx + (stampW - glyphLayout.width) * 0.5f, stampY + (stampH - glyphLayout.height) * 0.5f);
            }
        }

        pf.getData().setScale(1f);
        pf.setColor(Color.WHITE);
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
        passportOpen = false;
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

    public Button getStoryButton() {
        return storyButton;
    }

    public Button getTutorialButton() {
        return tutorialButton;
    }

    public Button getInfoButton() {
        return infoButton;
    }

    public Button getMuteButton() {
        return muteButton;
    }

    public Button getPassportButton() {
        return passportButton;
    }

    public Button getLeaderboardButton() {
        return leaderboardButton;
    }

    public Button getLanguageButton() {
        return languageButton;
    }

    public Button getPassportLeaderboardButton() {
        return passportLeaderboardButton;
    }

}
