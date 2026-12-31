package com.vocom.Screens;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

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
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.LeaderboardService;
import com.vocom.Helpers.LeaderboardService.Board;
import com.vocom.Helpers.LeaderboardService.LoadCallback;
import com.vocom.Helpers.LeaderboardService.LoadResult;
import com.vocom.Helpers.LeaderboardService.ScoreEntry;
import com.vocom.Helpers.LeaderboardService.TimeSpan;
import com.vocom.Helpers.UiText;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.UI.Button;

/**
 * Custom in-game Leaderboard screen matching AlmanacScreen's Flight Atlas look and feel.
 * Loads real Google Play Games Services v2 scores on Android via {@link LeaderboardService}.
 */
public class LeaderboardScreen implements Screen {

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;

    private static final int ROWS_PER_PAGE = 7;
    private static final float HEADER_H = 64f;
    private static final float FILTER_Y = 74f;
    private static final float FILTER_H = 48f;
    private static final float CARD_Y = 132f;
    private static final float CARD_H = 406f;
    private static final float COL_HDR_H = 38f;
    private static final float ROW_H = 49f;
    private static final float STANDING_Y = 548f;
    private static final float STANDING_H = 76f;
    private static final float NAV_BTN_Y = 640f;
    private static final float NAV_BTN_H = 56f;
    private static final float SWIPE_THRESHOLD = 70f;

    private static final String CZECH_CHARS = "ÁČĎÉĚÍŇÓŘŠŤÚŮÝŽáčďéěíňóřšťúůýž–—•";

    private final LorenzoGame game;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private final LeaderboardService leaderboard;

    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final Vector2 touchPoint = new Vector2();
    private final GlyphLayout glyphLayout = new GlyphLayout();

    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;

    private Button backButton;
    private Button refreshButton;
    private Button playGamesButton;
    private Button prevButton;
    private Button nextButton;
    private Button actionButton;

    private final Rectangle boardDistRect = new Rectangle();
    private final Rectangle boardFastRect = new Rectangle();
    private final Rectangle spanAllRect = new Rectangle();
    private final Rectangle spanWeekRect = new Rectangle();
    private final Rectangle spanTodayRect = new Rectangle();
    private final Rectangle standingStripRect = new Rectangle();
    private final Rectangle publicProfileCtaRect = new Rectangle();

    private Board selectedBoard = Board.BEST_DISTANCE;
    private TimeSpan selectedSpan = TimeSpan.ALL_TIME;
    private LoadResult currentResult = null;
    private boolean loading = false;
    private boolean signingIn = false;
    private boolean pendingRefreshOnResume = false;
    private int requestGeneration = 0;
    private int page = 0;

    private float runTime = 0f;
    private float safeLeft = 0f;
    private float safeRight = 0f;
    private int lastInsetVersion = -1;
    private int lastWidth = 0;
    private int lastHeight = 0;
    private boolean swipeActive = false;
    private float dragStartX = 0f;

    public LeaderboardScreen(LorenzoGame game) {
        this(game, false);
    }

    public LeaderboardScreen(LorenzoGame game, boolean forceReloadOnOpen) {
        this.game = game;
        this.assets = game.getAssets();
        this.prefs = game.getPrefs();
        this.leaderboard = game.getLeaderboardService();

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                int wx = (int) touchPoint.x;
                int wy = (int) touchPoint.y;
                swipeActive = false;
                return handleTouchDown(wx, wy);
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                int wx = (int) touchPoint.x;
                int wy = (int) touchPoint.y;
                releaseAllButtons(wx, wy);

                if (swipeActive) {
                    swipeActive = false;
                    float dx = touchPoint.x - dragStartX;
                    if (dx < -SWIPE_THRESHOLD) {
                        goNextPage();
                        return true;
                    } else if (dx > SWIPE_THRESHOLD) {
                        goPrevPage();
                        return true;
                    }
                }
                swipeActive = false;
                return false;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
                    playClick();
                    LeaderboardScreen.this.game.setScreen(new MenuScreen(LeaderboardScreen.this.game));
                    return true;
                } else if (keycode == Input.Keys.RIGHT) {
                    goNextPage();
                    return true;
                } else if (keycode == Input.Keys.LEFT) {
                    goPrevPage();
                    return true;
                }
                return false;
            }
        });

        loadScores(forceReloadOnOpen);
    }

    public static String formatDistanceKm(long km) {
        if (km < 0L) {
            km = 0L;
        }
        String digits = String.valueOf(km);
        StringBuilder sb = new StringBuilder(digits.length() + 4);
        int n = digits.length();
        for (int i = 0; i < n; i++) {
            if (i > 0 && (n - i) % 3 == 0) {
                sb.append(' ');
            }
            sb.append(digits.charAt(i));
        }
        sb.append(" km");
        return sb.toString();
    }

    public static String formatVictoryTimeMs(long ms) {
        if (ms <= 0L) {
            return "--";
        }
        long tenthsTotal = (ms + 50L) / 100L;
        long tenths = tenthsTotal % 10L;
        long totalSeconds = tenthsTotal / 10L;
        long seconds = totalSeconds % 60L;
        long totalMinutes = totalSeconds / 60L;
        long minutes = totalMinutes % 60L;
        long hours = totalMinutes / 60L;
        if (hours > 0L) {
            return String.format(Locale.ROOT, "%d:%02d:%02d.%d", hours, minutes, seconds, tenths);
        }
        return String.format(Locale.ROOT, "%d:%02d.%d", totalMinutes, seconds, tenths);
    }

    public static String sanitizePlayerName(String raw, long rank) {
        StringBuilder sb = new StringBuilder();
        boolean prevSpace = false;
        if (raw != null) {
            for (int i = 0; i < raw.length(); i++) {
                char c = raw.charAt(i);
                if (isRenderableChar(c)) {
                    prevSpace = appendSanitizedChar(sb, c, prevSpace);
                } else {
                    String decomposed = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD);
                    for (int j = 0; j < decomposed.length(); j++) {
                        char dc = decomposed.charAt(j);
                        if (isRenderableChar(dc)) {
                            prevSpace = appendSanitizedChar(sb, dc, prevSpace);
                        }
                    }
                }
            }
        }
        String cleaned = sb.toString().trim();
        if (cleaned.isEmpty()) {
            return L10n.tf("lb.player_fallback_fmt", Math.max(1L, rank));
        }
        return cleaned;
    }

    private static boolean appendSanitizedChar(StringBuilder sb, char c, boolean prevSpace) {
        if (c == ' ') {
            if (sb.length() > 0 && !prevSpace) {
                sb.append(' ');
                return true;
            }
            return prevSpace;
        }
        sb.append(c);
        return false;
    }

    private static boolean isRenderableChar(char c) {
        return (c >= 32 && c <= 126) || CZECH_CHARS.indexOf(c) >= 0;
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, true);
        float worldW = viewport.getWorldWidth();
        safeLeft = UiText.safeInsetLeft(worldW, viewport.getScreenWidth());
        safeRight = UiText.safeInsetRight(worldW, viewport.getScreenWidth());
        lastWidth = width;
        lastHeight = height;
        lastInsetVersion = UiText.getHardwareInsetVersion();
        rebuildBounds();
    }

    private float contentLeft() {
        return safeLeft + 24f;
    }

    private float contentUsableWidth() {
        return Math.max(600f, viewport.getWorldWidth() - safeLeft - safeRight - 48f);
    }

    private void rebuildBounds() {
        if (assets.buttonUp == null) {
            return;
        }
        float marginL = contentLeft();
        float usableW = contentUsableWidth();
        float rightEdge = marginL + usableW;

        // Board selector pills (left)
        float boardW = Math.min(248f, usableW * 0.27f);
        float gap = 8f;
        boardDistRect.set(marginL, FILTER_Y, boardW, FILTER_H);
        boardFastRect.set(marginL + boardW + gap, FILTER_Y, boardW, FILTER_H);

        // Time-span pills (right)
        float spanW = Math.min(130f, usableW * 0.125f);
        float totalSpanW = spanW * 3f + gap * 2f;
        float spanStartX = rightEdge - totalSpanW;
        spanAllRect.set(spanStartX, FILTER_Y, spanW, FILTER_H);
        spanWeekRect.set(spanStartX + spanW + gap, FILTER_Y, spanW, FILTER_H);
        spanTodayRect.set(spanStartX + 2f * (spanW + gap), FILTER_Y, spanW, FILTER_H);

        standingStripRect.set(marginL, STANDING_Y, usableW, STANDING_H);
        float ctaW = Math.min(254f, usableW * 0.30f);
        float ctaH = 48f;
        publicProfileCtaRect.set(rightEdge - ctaW - 14f, STANDING_Y + (STANDING_H - ctaH) * 0.5f, ctaW, ctaH);

        // Bottom nav buttons (matching AlmanacScreen)
        boolean showPlayGames = leaderboard.isSupported();
        float backW = showPlayGames ? 152f : 176f;
        float refreshW = showPlayGames ? 164f : 176f;
        float playGamesW = 196f;
        float navGap = 16f;
        float refreshX;
        float playGamesX = 0f;
        if (showPlayGames) {
            float centerStart = marginL + backW + navGap;
            float centerEnd = rightEdge - 300f - navGap;
            float groupW = refreshW + navGap + playGamesW;
            refreshX = centerStart + Math.max(0f, (centerEnd - centerStart - groupW) * 0.5f);
            playGamesX = refreshX + refreshW + navGap;
        } else {
            refreshX = marginL + (usableW - refreshW) * 0.5f;
        }

        if (backButton == null) {
            backButton = new Button(marginL, NAV_BTN_Y, backW, NAV_BTN_H, assets.buttonUp, assets.buttonDown);
            refreshButton = new Button(refreshX, NAV_BTN_Y, refreshW, NAV_BTN_H, assets.buttonUp, assets.buttonDown);
            prevButton = new Button(rightEdge - 300f, NAV_BTN_Y, 144f, NAV_BTN_H, assets.buttonUp, assets.buttonDown);
            nextButton = new Button(rightEdge - 144f, NAV_BTN_Y, 144f, NAV_BTN_H, assets.buttonUp, assets.buttonDown);
            actionButton = new Button(marginL + (usableW - 230f) * 0.5f, 392f, 230f, 58f, assets.buttonUp, assets.buttonDown);
        } else {
            backButton.setBounds(marginL, NAV_BTN_Y, backW, NAV_BTN_H);
            refreshButton.setBounds(refreshX, NAV_BTN_Y, refreshW, NAV_BTN_H);
            prevButton.setBounds(rightEdge - 300f, NAV_BTN_Y, 144f, NAV_BTN_H);
            nextButton.setBounds(rightEdge - 144f, NAV_BTN_Y, 144f, NAV_BTN_H);
            actionButton.setBounds(marginL + (usableW - 230f) * 0.5f, 392f, 230f, 58f);
        }

        if (showPlayGames) {
            if (playGamesButton == null) {
                playGamesButton = new Button(playGamesX, NAV_BTN_Y, playGamesW, NAV_BTN_H, assets.buttonUp, assets.buttonDown);
            } else {
                playGamesButton.setBounds(playGamesX, NAV_BTN_Y, playGamesW, NAV_BTN_H);
            }
        } else {
            playGamesButton = null;
        }
    }

    public void setFilter(Board board, TimeSpan span, boolean forceReload) {
        this.selectedBoard = board != null ? board : Board.BEST_DISTANCE;
        this.selectedSpan = span != null ? span : TimeSpan.ALL_TIME;
        this.page = 0;
        loadScores(forceReload);
    }

    public void applyLoadedResult(LoadResult result) {
        this.loading = false;
        this.signingIn = false;
        this.currentResult = result;
        int maxPage = Math.max(0, getTotalPages() - 1);
        if (this.page > maxPage) {
            this.page = maxPage;
        }
    }

    private void loadScores(boolean forceReload) {
        final int gen = ++requestGeneration;
        this.loading = true;
        this.currentResult = null;
        leaderboard.loadScores(selectedBoard, selectedSpan, forceReload, new LoadCallback() {
            @Override
            public void onResult(LoadResult result) {
                if (gen != requestGeneration) {
                    return;
                }
                applyLoadedResult(result);
            }
        });
    }

    private void syncLocalBestScores(boolean forceAll) {
        int localDist = prefs.getHighScore();
        long localTime = prefs.getBestVictoryTimeMs();
        ScoreEntry me = (currentResult != null && currentResult.status == LoadResult.Status.OK)
                ? currentResult.currentPlayerScore
                : null;
        if (localDist > 0) {
            boolean shouldSubmitDist = forceAll
                    || me == null
                    || (selectedBoard == Board.BEST_DISTANCE && me.rawScore < localDist);
            if (shouldSubmitDist) {
                leaderboard.submitDistanceKm(localDist);
            }
        }
        if (localTime > 0L) {
            boolean shouldSubmitTime = forceAll
                    || me == null
                    || (selectedBoard == Board.FASTEST_VICTORY && me.rawScore > localTime);
            if (shouldSubmitTime) {
                leaderboard.submitVictoryTimeMs(localTime);
            }
        }
    }

    private void triggerSignIn() {
        if (signingIn) {
            return;
        }
        signingIn = true;
        loading = true;
        final int gen = ++requestGeneration;
        syncLocalBestScores(true);
        leaderboard.signIn(new Runnable() {
            @Override
            public void run() {
                if (gen != requestGeneration) {
                    return;
                }
                signingIn = false;
                loadScores(true);
            }
        });
    }

    private int getTotalPages() {
        if (currentResult == null || currentResult.status != LoadResult.Status.OK) {
            return 1;
        }
        int count = currentResult.topScores.size();
        if (count == 0) {
            return 1;
        }
        return (count + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE;
    }

    private void goPrevPage() {
        if (page > 0) {
            page--;
            playClick();
        }
    }

    private void goNextPage() {
        if (page + 1 < getTotalPages()) {
            page++;
            playClick();
        }
    }

    private boolean hasCurrentPlayerInTopScores() {
        if (currentResult == null || currentResult.topScores == null) {
            return false;
        }
        for (int i = 0; i < currentResult.topScores.size(); i++) {
            if (currentResult.topScores.get(i).currentPlayer) {
                return true;
            }
        }
        return false;
    }

    boolean shouldShowPublicProfilePrompt() {
        if (!leaderboard.isSupported() || loading || currentResult == null
                || currentResult.status != LoadResult.Status.OK) {
            return false;
        }
        if (selectedBoard == Board.FASTEST_VICTORY
                && prefs.getVictoriesCount() <= 0
                && currentResult.currentPlayerScore == null) {
            return false;
        }
        if (currentResult.currentPlayerScore == null) {
            return true;
        }
        return !hasCurrentPlayerInTopScores() && currentResult.topScores.size() < 25;
    }

    private void openNativePlayGames() {
        pendingRefreshOnResume = true;
        leaderboard.showLeaderboard(selectedBoard);
    }

    private boolean handleTouchDown(int wx, int wy) {
        if (backButton.isTouchDown(wx, wy)) {
            playClick();
            game.setScreen(new MenuScreen(game));
            return true;
        }
        if (refreshButton.isTouchDown(wx, wy)) {
            playClick();
            syncLocalBestScores(false);
            loadScores(true);
            return true;
        }
        if (playGamesButton != null && playGamesButton.isTouchDown(wx, wy)) {
            playClick();
            openNativePlayGames();
            return true;
        }
        if (shouldShowPublicProfilePrompt()
                && (publicProfileCtaRect.contains(wx, wy) || standingStripRect.contains(wx, wy))) {
            playClick();
            openNativePlayGames();
            return true;
        }
        if (getTotalPages() > 1) {
            if (prevButton.isTouchDown(wx, wy)) {
                goPrevPage();
                return true;
            }
            if (nextButton.isTouchDown(wx, wy)) {
                goNextPage();
                return true;
            }
        }
        if (boardDistRect.contains(wx, wy)) {
            if (selectedBoard != Board.BEST_DISTANCE) {
                playClick();
                setFilter(Board.BEST_DISTANCE, selectedSpan, false);
            }
            return true;
        }
        if (boardFastRect.contains(wx, wy)) {
            if (selectedBoard != Board.FASTEST_VICTORY) {
                playClick();
                setFilter(Board.FASTEST_VICTORY, selectedSpan, false);
            }
            return true;
        }
        if (spanAllRect.contains(wx, wy)) {
            if (selectedSpan != TimeSpan.ALL_TIME) {
                playClick();
                setFilter(selectedBoard, TimeSpan.ALL_TIME, false);
            }
            return true;
        }
        if (spanWeekRect.contains(wx, wy)) {
            if (selectedSpan != TimeSpan.WEEKLY) {
                playClick();
                setFilter(selectedBoard, TimeSpan.WEEKLY, false);
            }
            return true;
        }
        if (spanTodayRect.contains(wx, wy)) {
            if (selectedSpan != TimeSpan.DAILY) {
                playClick();
                setFilter(selectedBoard, TimeSpan.DAILY, false);
            }
            return true;
        }
        if (isActionButtonVisible() && actionButton.isTouchDown(wx, wy)) {
            playClick();
            if (currentResult.status == LoadResult.Status.NOT_SIGNED_IN) {
                triggerSignIn();
            } else {
                loadScores(true);
            }
            return true;
        }
        if (wy >= CARD_Y && wy <= CARD_Y + CARD_H && getTotalPages() > 1) {
            swipeActive = true;
            dragStartX = wx;
            return true;
        }
        return false;
    }

    private void releaseAllButtons(int wx, int wy) {
        backButton.isTouchUp(wx, wy);
        refreshButton.isTouchUp(wx, wy);
        if (playGamesButton != null) {
            playGamesButton.isTouchUp(wx, wy);
        }
        prevButton.isTouchUp(wx, wy);
        nextButton.isTouchUp(wx, wy);
        actionButton.isTouchUp(wx, wy);
    }

    private boolean isActionButtonVisible() {
        if (loading || currentResult == null) {
            return false;
        }
        return currentResult.status == LoadResult.Status.NOT_SIGNED_IN
                || currentResult.status == LoadResult.Status.ERROR;
    }

    private void playClick() {
        if (prefs.isSoundEnabled() && assets.jumpSfx != null) {
            assets.jumpSfx.play(0.55f);
        }
    }

    @Override
    public void show() {
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void render(float delta) {
        runTime += Math.max(0f, delta);
        if (lastInsetVersion != UiText.getHardwareInsetVersion() && lastWidth > 0 && lastHeight > 0) {
            updateLayout(lastWidth, lastHeight);
        }

        float worldW = viewport.getWorldWidth();
        float marginL = contentLeft();
        float usableW = contentUsableWidth();
        float rightEdge = marginL + usableW;

        Gdx.gl.glClearColor(0.06f, 0.09f, 0.16f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        // 1. Flight Atlas backdrop for seamless visual continuity with AlmanacScreen
        if (assets.flightMap != null) {
            batcher.begin();
            batcher.enableBlending();
            batcher.draw(assets.flightMap, 0f, 0f, worldW, GAME_HEIGHT);
            batcher.end();
        }

        // 2. Shapes: scrim, header, filter pills, main card, rows, standing strip
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        // Dim atlas backdrop so leaderboard text pops sharply
        shapeRenderer.setColor(0.045f, 0.068f, 0.125f, 0.78f);
        shapeRenderer.rect(0f, 0f, worldW, GAME_HEIGHT);

        // Top header bar
        shapeRenderer.setColor(UiText.CARD_BG_R, UiText.CARD_BG_G, UiText.CARD_BG_B, 0.94f);
        shapeRenderer.rect(0f, 0f, worldW, HEADER_H);
        shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.95f);
        shapeRenderer.rect(0f, HEADER_H - 3f, worldW, 3f);

        // Filter pills
        drawFilterPill(boardDistRect, selectedBoard == Board.BEST_DISTANCE);
        drawFilterPill(boardFastRect, selectedBoard == Board.FASTEST_VICTORY);
        drawFilterPill(spanAllRect, selectedSpan == TimeSpan.ALL_TIME);
        drawFilterPill(spanWeekRect, selectedSpan == TimeSpan.WEEKLY);
        drawFilterPill(spanTodayRect, selectedSpan == TimeSpan.DAILY);

        // Main score card with thin gold rim
        shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.72f);
        UiText.fillRoundRect(shapeRenderer, marginL - 2f, CARD_Y - 2f, usableW + 4f, CARD_H + 4f, 14f);
        shapeRenderer.setColor(UiText.CARD_BG_R, UiText.CARD_BG_G, UiText.CARD_BG_B, 0.93f);
        UiText.fillRoundRect(shapeRenderer, marginL, CARD_Y, usableW, CARD_H, 12f);

        // Column header strip inside card (only when displaying scores)
        boolean showTable = !loading && currentResult != null
                && currentResult.status == LoadResult.Status.OK
                && !currentResult.topScores.isEmpty();
        if (showTable) {
            shapeRenderer.setColor(0.09f, 0.13f, 0.23f, 0.95f);
            shapeRenderer.rect(marginL + 2f, CARD_Y + 2f, usableW - 4f, COL_HDR_H);
            shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.42f);
            shapeRenderer.rect(marginL + 16f, CARD_Y + COL_HDR_H + 1f, usableW - 32f, 2f);

            List<ScoreEntry> scores = currentResult.topScores;
            int startIdx = page * ROWS_PER_PAGE;
            int endIdx = Math.min(scores.size(), startIdx + ROWS_PER_PAGE);
            for (int i = startIdx; i < endIdx; i++) {
                ScoreEntry entry = scores.get(i);
                int rowIdx = i - startIdx;
                float ry = CARD_Y + COL_HDR_H + 8f + rowIdx * ROW_H;
                if (entry.currentPlayer) {
                    shapeRenderer.setColor(0.18f, 0.26f, 0.19f, 0.88f);
                    UiText.fillRoundRect(shapeRenderer, marginL + 10f, ry + 2f, usableW - 20f, ROW_H - 4f, 8f);
                    shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.96f);
                    shapeRenderer.rect(marginL + 10f, ry + 4f, 5f, ROW_H - 8f);
                } else if (rowIdx % 2 == 0) {
                    shapeRenderer.setColor(0.085f, 0.125f, 0.215f, 0.56f);
                    UiText.fillRoundRect(shapeRenderer, marginL + 10f, ry + 2f, usableW - 20f, ROW_H - 4f, 8f);
                }

                // Rank badge pill (gold / silver / bronze for top 3)
                float rankX = marginL + 26f;
                float rankY = ry + 10f;
                float rankW = 62f;
                float rankH = 30f;
                drawRankBadge(rankX, rankY, rankW, rankH, entry.rank);
            }
        } else if (loading) {
            // Subtle animated loading dots
            float cx = marginL + usableW * 0.5f;
            float cy = CARD_Y + CARD_H * 0.44f;
            for (int d = -1; d <= 1; d++) {
                float pulse = 0.4f + 0.6f * (float) Math.abs(Math.sin(runTime * 4.2f - d * 0.65f));
                shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, pulse);
                shapeRenderer.circle(cx + d * 28f, cy, 6f + 3f * pulse, 16);
            }
        }

        // Pinned "Your Standing" strip (elevated to prominent Make Public banner when hidden/unranked)
        boolean showPublicPrompt = shouldShowPublicProfilePrompt();
        if (showPublicPrompt) {
            float rimPulse = 0.82f + 0.18f * (float) Math.abs(Math.sin(runTime * 3.0f));
            shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, rimPulse);
            UiText.fillRoundRect(shapeRenderer, marginL - 2f, STANDING_Y - 2f, usableW + 4f, STANDING_H + 4f, 12f);
            shapeRenderer.setColor(0.22f, 0.16f, 0.05f, 0.96f);
            UiText.fillRoundRect(shapeRenderer, marginL, STANDING_Y, usableW, STANDING_H, 10f);
            shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f);
            shapeRenderer.rect(marginL, STANDING_Y + 6f, 6f, STANDING_H - 12f);
            UiText.drawRoundedPill(shapeRenderer,
                    publicProfileCtaRect.x, publicProfileCtaRect.y,
                    publicProfileCtaRect.width, publicProfileCtaRect.height,
                    UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f,
                    1f, 0.96f, 0.72f, 1f);
        } else {
            shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.58f);
            UiText.fillRoundRect(shapeRenderer, marginL - 2f, STANDING_Y - 2f, usableW + 4f, STANDING_H + 4f, 12f);
            shapeRenderer.setColor(0.075f, 0.115f, 0.205f, 0.94f);
            UiText.fillRoundRect(shapeRenderer, marginL, STANDING_Y, usableW, STANDING_H, 10f);
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // 3. Crisp typography & buttons
        batcher.begin();
        batcher.enableBlending();
        BitmapFont display = assets.fontDisplay;
        BitmapFont ui = assets.fontUi;

        // Top header text
        UiText.drawFitLeft(batcher, display, glyphLayout, L10n.t("lb.title"),
                marginL, 14f, usableW * 0.50f, 0.62f, 1f, 1f, 1f, 1f, false);
        String hdrRight = formatHeaderRight(prefs.getHighScore(), prefs.getVictoriesCount());
        UiText.drawFitRight(batcher, ui, glyphLayout, hdrRight,
                rightEdge, 20f, usableW * 0.46f, 0.48f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);

        // Filter labels
        drawFilterLabel(boardDistRect, L10n.t("lb.tab_distance"), selectedBoard == Board.BEST_DISTANCE);
        drawFilterLabel(boardFastRect, L10n.t("lb.tab_fastest"), selectedBoard == Board.FASTEST_VICTORY);
        drawFilterLabel(spanAllRect, L10n.t("lb.span_all"), selectedSpan == TimeSpan.ALL_TIME);
        drawFilterLabel(spanWeekRect, L10n.t("lb.span_week"), selectedSpan == TimeSpan.WEEKLY);
        drawFilterLabel(spanTodayRect, L10n.t("lb.span_today"), selectedSpan == TimeSpan.DAILY);

        if (showTable) {
            float colRankX = marginL + 57f;
            float colNameX = marginL + 108f;
            float colScoreRight = rightEdge - 28f;
            String colScoreLabel = selectedBoard == Board.FASTEST_VICTORY
                    ? L10n.t("lb.col_time")
                    : L10n.t("lb.col_distance");
            UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("lb.col_rank"),
                    colRankX, CARD_Y + 10f, 60f, 0.42f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.92f, false);
            UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("lb.col_player"),
                    colNameX, CARD_Y + 10f, usableW * 0.45f, 0.42f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.92f, false);
            UiText.drawFitRight(batcher, ui, glyphLayout, colScoreLabel,
                    colScoreRight, CARD_Y + 10f, usableW * 0.30f, 0.42f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.92f, false);

            List<ScoreEntry> scores = currentResult.topScores;
            int startIdx = page * ROWS_PER_PAGE;
            int endIdx = Math.min(scores.size(), startIdx + ROWS_PER_PAGE);
            float maxNameW = Math.max(180f, colScoreRight - colNameX - 185f);
            for (int i = startIdx; i < endIdx; i++) {
                ScoreEntry entry = scores.get(i);
                int rowIdx = i - startIdx;
                float ry = CARD_Y + COL_HDR_H + 8f + rowIdx * ROW_H;
                String rankTxt = "#" + Math.max(1L, entry.rank);
                float inkR = entry.rank <= 3L ? UiText.BTN_INK_R : UiText.BODY_R;
                float inkG = entry.rank <= 3L ? UiText.BTN_INK_G : UiText.BODY_G;
                float inkB = entry.rank <= 3L ? UiText.BTN_INK_B : UiText.BODY_B;
                UiText.drawFitInRect(batcher, ui, glyphLayout, rankTxt,
                        marginL + 26f, ry + 10f, 62f, 30f, 4f, 0.44f, inkR, inkG, inkB, 1f, false);

                String name = sanitizePlayerName(entry.playerName, entry.rank);
                if (entry.currentPlayer) {
                    name = name + " " + L10n.t("lb.you_tag");
                }
                float nameR = entry.currentPlayer ? UiText.MINT_R : UiText.BODY_R;
                float nameG = entry.currentPlayer ? UiText.MINT_G : UiText.BODY_G;
                float nameB = entry.currentPlayer ? UiText.MINT_B : UiText.BODY_B;
                UiText.drawFitLeft(batcher, ui, glyphLayout, name,
                        colNameX, ry + 16f, maxNameW, 0.50f, nameR, nameG, nameB, 1f, false);

                String scoreStr = formatScore(entry.rawScore, entry.displayScore);
                float scR = entry.currentPlayer ? UiText.GOLD_R : 1f;
                float scG = entry.currentPlayer ? UiText.GOLD_G : 1f;
                float scB = entry.currentPlayer ? UiText.GOLD_B : 1f;
                UiText.drawFitRight(batcher, display, glyphLayout, scoreStr,
                        colScoreRight, ry + 15f, 175f, 0.44f, scR, scG, scB, 1f, false);
            }
        } else {
            drawCardStateMessage(display, ui, marginL, usableW);
        }

        // Standing strip text
        drawStandingText(ui, marginL, usableW);

        // Action button on sign-in / error states
        if (isActionButtonVisible()) {
            actionButton.draw(batcher);
            String label = currentResult.status == LoadResult.Status.NOT_SIGNED_IN
                    ? L10n.t("lb.sign_in_btn")
                    : L10n.t("lb.retry");
            UiText.drawButtonLabel(batcher, ui, glyphLayout, label, actionButton, 0.50f);
        }

        // Bottom navigation bar
        backButton.draw(batcher);
        UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("almanac.back"), backButton, 0.50f);

        refreshButton.draw(batcher);
        UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("lb.refresh"), refreshButton, 0.48f);

        if (playGamesButton != null) {
            playGamesButton.draw(batcher);
            UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("lb.play_games"), playGamesButton, 0.44f);
        }

        int totalPages = getTotalPages();
        if (totalPages > 1) {
            if (page > 0) {
                prevButton.draw(batcher);
                UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("almanac.prev"), prevButton, 0.48f);
            }
            if (page + 1 < totalPages) {
                nextButton.draw(batcher);
                UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("almanac.next"), nextButton, 0.48f);
            }
            String pageStr = L10n.tf("lb.page_fmt", page + 1, totalPages);
            UiText.drawFitCentered(batcher, ui, glyphLayout, pageStr,
                    rightEdge - 150f, NAV_BTN_Y - 22f, 120f, 0.34f,
                    UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 0.85f, false);
        }

        batcher.end();
    }

    private void drawFilterPill(Rectangle rect, boolean active) {
        if (active) {
            UiText.drawRoundedPill(shapeRenderer, rect.x, rect.y, rect.width, rect.height,
                    UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.98f,
                    1f, 0.94f, 0.65f, 1f);
        } else {
            UiText.drawRoundedPill(shapeRenderer, rect.x, rect.y, rect.width, rect.height,
                    UiText.PILL_BG_R, UiText.PILL_BG_G, UiText.PILL_BG_B, 0.88f,
                    0.46f, 0.56f, 0.72f, 0.76f);
        }
    }

    private void drawFilterLabel(Rectangle rect, String text, boolean active) {
        float r = active ? UiText.BTN_INK_R : UiText.BODY_R;
        float g = active ? UiText.BTN_INK_G : UiText.BODY_G;
        float b = active ? UiText.BTN_INK_B : UiText.BODY_B;
        UiText.drawFitInRect(batcher, assets.fontUi, glyphLayout, text,
                rect, 10f, 0.44f, r, g, b, 1f, false);
    }

    private void drawRankBadge(float x, float y, float w, float h, long rank) {
        if (rank == 1L) {
            shapeRenderer.setColor(1.00f, 0.82f, 0.22f, 1f);
        } else if (rank == 2L) {
            shapeRenderer.setColor(0.82f, 0.86f, 0.92f, 1f);
        } else if (rank == 3L) {
            shapeRenderer.setColor(0.86f, 0.56f, 0.30f, 1f);
        } else {
            shapeRenderer.setColor(0.16f, 0.22f, 0.34f, 0.95f);
        }
        UiText.fillRoundRect(shapeRenderer, x, y, w, h, 8f);
    }

    private void drawCardStateMessage(BitmapFont display, BitmapFont ui, float marginL, float usableW) {
        float cx = marginL + usableW * 0.5f;
        float maxW = usableW - 96f;
        if (loading) {
            UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("lb.loading"),
                    cx, CARD_Y + CARD_H * 0.52f, maxW, 0.56f, UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 0.95f, false);
            return;
        }
        if (currentResult == null || currentResult.status == LoadResult.Status.NOT_CONFIGURED) {
            UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("lb.not_configured"),
                    cx, CARD_Y + CARD_H * 0.46f, maxW, 0.56f, UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 0.95f, false);
            return;
        }
        if (currentResult.status == LoadResult.Status.NOT_SIGNED_IN) {
            UiText.drawFitCentered(batcher, display, glyphLayout, L10n.t("lb.sign_in_title"),
                    cx, CARD_Y + 132f, maxW, 0.62f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
            UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("lb.sign_in_msg"),
                    cx, CARD_Y + 194f, maxW, 0.52f, UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 0.95f, false);
            UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("lb.sign_in_public_tip"),
                    cx, CARD_Y + 332f, maxW, 0.42f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.95f, false);
            return;
        }
        if (currentResult.status == LoadResult.Status.ERROR) {
            UiText.drawFitCentered(batcher, display, glyphLayout, L10n.t("lb.error_title"),
                    cx, CARD_Y + 132f, maxW, 0.58f, UiText.CORAL_R, UiText.CORAL_G, UiText.CORAL_B, 1f, false);
            UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("lb.error_msg"),
                    cx, CARD_Y + 194f, maxW, 0.52f, UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 0.95f, false);
            return;
        }
        // Empty board
        UiText.drawFitCentered(batcher, display, glyphLayout, L10n.t("lb.empty_title"),
                cx, CARD_Y + 152f, maxW, 0.60f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
        UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("lb.empty_msg"),
                cx, CARD_Y + 216f, maxW, 0.52f, UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 0.95f, false);
    }

    private void drawStandingText(BitmapFont ui, float marginL, float usableW) {
        if (shouldShowPublicProfilePrompt()) {
            float textX = marginL + 22f;
            float textMaxW = publicProfileCtaRect.x - textX - 14f;
            boolean hasLocalBest = (selectedBoard == Board.BEST_DISTANCE && prefs.getHighScore() > 0)
                    || (selectedBoard == Board.FASTEST_VICTORY && prefs.getBestVictoryTimeMs() > 0L);
            String title;
            if (hasLocalBest) {
                String bestStr = selectedBoard == Board.FASTEST_VICTORY
                        ? formatVictoryTimeMs(prefs.getBestVictoryTimeMs())
                        : formatDistanceKm(prefs.getHighScore());
                title = L10n.tf("lb.public_title_best_fmt", bestStr);
            } else {
                title = L10n.t("lb.public_title_nobest");
            }
            UiText.drawFitLeft(batcher, ui, glyphLayout, title,
                    textX, STANDING_Y + 13f, textMaxW, 0.48f,
                    UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
            UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("lb.public_hint"),
                    textX, STANDING_Y + 42f, textMaxW, 0.40f,
                    UiText.BODY_R, UiText.BODY_G, UiText.BODY_B, 1f, false);
            UiText.drawFitInRect(batcher, ui, glyphLayout, L10n.t("lb.public_btn"),
                    publicProfileCtaRect, 10f, 0.44f,
                    UiText.BTN_INK_R, UiText.BTN_INK_G, UiText.BTN_INK_B, 1f, false);
            return;
        }

        String text;
        float r = UiText.GOLD_R, g = UiText.GOLD_G, b = UiText.GOLD_B;
        if (currentResult != null && currentResult.status == LoadResult.Status.OK
                && currentResult.currentPlayerScore != null) {
            ScoreEntry me = currentResult.currentPlayerScore;
            text = L10n.tf("lb.your_rank_fmt", Math.max(1L, me.rank), formatScore(me.rawScore, me.displayScore));
            r = UiText.MINT_R;
            g = UiText.MINT_G;
            b = UiText.MINT_B;
        } else if (selectedBoard == Board.FASTEST_VICTORY && prefs.getVictoriesCount() <= 0) {
            text = L10n.t("lb.local_no_victory");
            r = UiText.BODY_R;
            g = UiText.BODY_G;
            b = UiText.BODY_B;
        } else {
            String bestStr;
            if (selectedBoard == Board.FASTEST_VICTORY) {
                long bestMs = prefs.getBestVictoryTimeMs();
                bestStr = bestMs > 0L ? formatVictoryTimeMs(bestMs) : (prefs.getVictoriesCount() + "x");
            } else {
                bestStr = formatDistanceKm(prefs.getHighScore());
            }
            text = L10n.tf("lb.local_best_fmt", bestStr);
        }
        UiText.drawFitInRect(batcher, ui, glyphLayout, text,
                marginL, STANDING_Y, usableW, STANDING_H, 20f, 0.48f, r, g, b, 1f, false);
    }

    private static String formatHeaderRight(long bestKm, int wins) {
        String dist = formatDistanceKm(bestKm);
        if (L10n.isCzech()) {
            String word = wins == 1 ? "výhra" : ((wins >= 2 && wins <= 4) ? "výhry" : "výher");
            return "Rekord: " + dist + "  •  " + wins + " " + word;
        }
        String word = wins == 1 ? "win" : "wins";
        return "Best: " + dist + "  •  " + wins + " " + word;
    }

    private String formatScore(long rawScore, String fallbackDisplay) {
        if (selectedBoard == Board.FASTEST_VICTORY) {
            return rawScore > 0L ? formatVictoryTimeMs(rawScore) : fallbackDisplay;
        }
        return rawScore >= 0L ? formatDistanceKm(rawScore) : fallbackDisplay;
    }

    @Override
    public void resize(int width, int height) {
        updateLayout(width, height);
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
        if (pendingRefreshOnResume) {
            pendingRefreshOnResume = false;
            syncLocalBestScores(true);
            loadScores(true);
        }
    }

    @Override
    public void hide() {
    }

    @Override
    public void dispose() {
        if (batcher != null) {
            batcher.dispose();
            batcher = null;
        }
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
            shapeRenderer = null;
        }
    }

}
