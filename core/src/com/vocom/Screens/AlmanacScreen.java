package com.vocom.Screens;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.vocom.GameObjects.Food.EffectType;
import com.vocom.GameObjects.Food.Kind;
import com.vocom.GameWorld.CountryFlagRenderer;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.UiText;
import com.vocom.Journey.CountryConfig;
import com.vocom.Journey.FoodRegistry;
import com.vocom.Journey.FoodSpec;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.UI.Button;

/**
 * Lorenzo's Visual Flight Atlas & Navigable Itinerary (MAP view <-> ITEMS dossier).
 * Unreached countries beyond prefs.getFurthestCountry() are strictly locked with zero spoilers.
 */
public class AlmanacScreen implements Screen {

    private enum ViewMode {
        MAP,
        ITEMS
    }

    /** Normalized [u, v] waypoints matching tools/assets/build_flight_map.py (lon 2..154E, lat 2..72N). */
    public static final float[][] ROUTE_WAYPOINTS = {
        { 0.080f, 0.321f }, // 1. Czechia
        { 0.143f, 0.486f }, // 2. Greece
        { 0.216f, 0.477f }, // 3. Turkey
        { 0.282f, 0.433f }, // 4. Georgia
        { 0.391f, 0.236f }, // 5. Russia
        { 0.482f, 0.620f }, // 6. India
        { 0.562f, 0.592f }, // 7. Nepal
        { 0.713f, 0.655f }, // 8. China
        { 0.822f, 0.491f }, // 9. South Korea
        { 0.906f, 0.519f }, // 10. Japan
    };

    private static final float GAME_WIDTH = 960f;
    private static final float GAME_HEIGHT = 720f;
    private static final float MAX_W = 2000f;
    private static final int COLS = 2;
    private static final int ROWS = 3;
    private static final int ITEMS_PER_SUBPAGE = COLS * ROWS;
    private static final float TAB_Y = 70f;
    private static final float TAB_H = 48f;
    private static final float TAB_GAP = 8f;
    private static final float GRID_TOP = 132f;
    private static final float SWIPE_THRESHOLD = 70f;
    private static final float DOCK_Y = 544f;
    private static final float DOCK_H = 160f;
    private static final float PIN_HIT_RADIUS = 44f;

    private final LorenzoGame game;
    private final GameAssets assets;
    private final GamePrefs prefs;
    private final JourneyConfig journey = JourneyConfig.createDefault();

    private final OrthographicCamera cam;
    private final Viewport viewport;
    private final Vector2 touchPoint = new Vector2();
    private final GlyphLayout glyphLayout = new GlyphLayout();

    private SpriteBatch batcher;
    private ShapeRenderer shapeRenderer;

    // Map view buttons
    private Button mapBackButton;
    private Button viewFoodsButton;
    private Button practiceLaunchButton;

    // Items dossier buttons
    private Button prevButton;
    private Button backToMapButton;
    private Button nextButton;

    private ViewMode viewMode = ViewMode.MAP;
    private int page = 0;
    private int subPage = 0;
    private float runTime = 0f;
    private float safeLeft = 0f;
    private float safeRight = 0f;
    private int lastInsetVersion = -1;
    private int lastWidth = 0;
    private int lastHeight = 0;
    private boolean swipeActive = false;
    private float dragStartX = 0f;
    private final List<FoodSpec> pageItems = new ArrayList<FoodSpec>();
    private final int[] countryFoodTotal = new int[JourneyConfig.COUNTRY_COUNT];
    private final int[] countryFoodTasted = new int[JourneyConfig.COUNTRY_COUNT];

    public static boolean isCountryUnlocked(int countryIndex, int furthestCountry) {
        return countryIndex >= 0 && countryIndex <= furthestCountry;
    }

    public AlmanacScreen(LorenzoGame game) {
        this.game = game;
        this.assets = game.getAssets();
        this.prefs = game.getPrefs();

        cam = new OrthographicCamera();
        cam.setToOrtho(true, GAME_WIDTH, GAME_HEIGHT);
        viewport = new ExtendViewport(GAME_WIDTH, GAME_HEIGHT, MAX_W, GAME_HEIGHT, cam);
        updateLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        this.page = Math.max(0, Math.min(journey.getCountryCount() - 1, prefs.getFurthestCountry()));
        computeAllCountryFoodStats();
        rebuildPageItems();

        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                int wx = (int) touchPoint.x;
                int wy = (int) touchPoint.y;
                swipeActive = false;

                if (viewMode == ViewMode.MAP) {
                    return handleMapTouchDown(wx, wy);
                }
                return handleItemsTouchDown(wx, wy);
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                touchPoint.set(screenX, screenY);
                viewport.unproject(touchPoint);
                int wx = (int) touchPoint.x;
                int wy = (int) touchPoint.y;
                releaseAllButtons(wx, wy);

                if (viewMode == ViewMode.ITEMS && swipeActive) {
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
                if (keycode == Input.Keys.BACK) {
                    if (viewMode == ViewMode.ITEMS) {
                        viewMode = ViewMode.MAP;
                    } else {
                        AlmanacScreen.this.game.setScreen(new MenuScreen(AlmanacScreen.this.game));
                    }
                    return true;
                } else if (keycode == Input.Keys.RIGHT) {
                    if (viewMode == ViewMode.ITEMS) {
                        goNextPage();
                    } else {
                        selectCountry((page + 1) % journey.getCountryCount(), 0);
                    }
                    return true;
                } else if (keycode == Input.Keys.LEFT) {
                    if (viewMode == ViewMode.ITEMS) {
                        goPrevPage();
                    } else {
                        selectCountry((page + journey.getCountryCount() - 1) % journey.getCountryCount(), 0);
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private boolean handleMapTouchDown(int wx, int wy) {
        if (mapBackButton != null && (mapBackButton.isTouchDown(wx, wy) || mapBackButton.isClicked(wx, wy))) {
            game.setScreen(new MenuScreen(game));
            return true;
        }
        boolean unlocked = isCountryUnlocked(page, prefs.getFurthestCountry());
        if (unlocked && viewFoodsButton != null && (viewFoodsButton.isTouchDown(wx, wy) || viewFoodsButton.isClicked(wx, wy))) {
            subPage = 0;
            rebuildPageItems();
            viewMode = ViewMode.ITEMS;
            return true;
        }
        if (unlocked && practiceLaunchButton != null && (practiceLaunchButton.isTouchDown(wx, wy) || practiceLaunchButton.isClicked(wx, wy))) {
            game.setScreen(new GameScreen(game, page));
            return true;
        }

        int pinHit = findPinAt(wx, wy);
        if (pinHit >= 0) {
            if (pinHit == page && isCountryUnlocked(pinHit, prefs.getFurthestCountry())) {
                subPage = 0;
                rebuildPageItems();
                viewMode = ViewMode.ITEMS;
            } else {
                selectCountry(pinHit, 0);
            }
            return true;
        }
        return true;
    }

    private boolean handleItemsTouchDown(int wx, int wy) {
        int tabHit = findFlagTabAt(wx, wy);
        if (tabHit >= 0) {
            selectCountry(tabHit, 0);
            return true;
        }
        if (prevButton != null && (prevButton.isTouchDown(wx, wy) || prevButton.isClicked(wx, wy))) {
            goPrevPage();
            return true;
        }
        if (nextButton != null && (nextButton.isTouchDown(wx, wy) || nextButton.isClicked(wx, wy))) {
            goNextPage();
            return true;
        }
        if (backToMapButton != null && (backToMapButton.isTouchDown(wx, wy) || backToMapButton.isClicked(wx, wy))) {
            viewMode = ViewMode.MAP;
            return true;
        }
        if (wy >= GRID_TOP && wy < 626) {
            swipeActive = true;
            dragStartX = wx;
        }
        return true;
    }

    private void releaseAllButtons(int wx, int wy) {
        if (mapBackButton != null) mapBackButton.isTouchUp(wx, wy);
        if (viewFoodsButton != null) viewFoodsButton.isTouchUp(wx, wy);
        if (practiceLaunchButton != null) practiceLaunchButton.isTouchUp(wx, wy);
        if (prevButton != null) prevButton.isTouchUp(wx, wy);
        if (backToMapButton != null) backToMapButton.isTouchUp(wx, wy);
        if (nextButton != null) nextButton.isTouchUp(wx, wy);
    }

    private void computeAllCountryFoodStats() {
        for (int i = 0; i < journey.getCountryCount(); i++) {
            CountryConfig cfg = journey.getCountry(i);
            Set<Kind> unique = new HashSet<Kind>();
            for (Kind k : cfg.specialPool) if (k != null && k != Kind.NOTHING) unique.add(k);
            for (Kind k : cfg.bonusPool) if (k != null && k != Kind.NOTHING) unique.add(k);
            for (Kind k : cfg.neutralPool) if (k != null && k != Kind.NOTHING) unique.add(k);
            for (Kind k : cfg.malusPool) if (k != null && k != Kind.NOTHING) unique.add(k);
            int tasted = 0;
            for (Kind k : unique) {
                if (prefs.isFoodDiscovered(k)) {
                    tasted++;
                }
            }
            countryFoodTotal[i] = unique.size();
            countryFoodTasted[i] = tasted;
        }
    }

    private void selectCountry(int countryIndex, int targetSubPage) {
        page = Math.max(0, Math.min(journey.getCountryCount() - 1, countryIndex));
        rebuildPageItems();
        int maxSub = Math.max(0, getSubPageCount() - 1);
        subPage = Math.max(0, Math.min(maxSub, targetSubPage));
    }

    private void goNextPage() {
        if (isCountryUnlocked(page, prefs.getFurthestCountry()) && subPage + 1 < getSubPageCount()) {
            subPage++;
        } else {
            int nextCountry = (page + 1) % journey.getCountryCount();
            selectCountry(nextCountry, 0);
        }
    }

    private void goPrevPage() {
        if (isCountryUnlocked(page, prefs.getFurthestCountry()) && subPage > 0) {
            subPage--;
        } else {
            int prevCountry = (page + journey.getCountryCount() - 1) % journey.getCountryCount();
            selectCountry(prevCountry, 999);
        }
    }

    private float contentLeft() {
        return safeLeft + 36f;
    }

    private float contentUsableWidth() {
        return viewport.getWorldWidth() - safeLeft - safeRight - 72f;
    }

    private float mapX() {
        return 0f;
    }

    private float mapW() {
        return viewport.getWorldWidth();
    }

    private float pinX(int idx) {
        float mapSafeX = safeLeft + 24f;
        float mapSafeW = viewport.getWorldWidth() - safeLeft - safeRight - 48f;
        return mapSafeX + ROUTE_WAYPOINTS[idx][0] * mapSafeW;
    }

    private float pinY(int idx) {
        return ROUTE_WAYPOINTS[idx][1] * GAME_HEIGHT;
    }

    private int findPinAt(float wx, float wy) {
        int best = -1;
        float bestDistSq = PIN_HIT_RADIUS * PIN_HIT_RADIUS;
        for (int i = 0; i < ROUTE_WAYPOINTS.length; i++) {
            float dx = wx - pinX(i);
            float dy = wy - pinY(i);
            float dSq = dx * dx + dy * dy;
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                best = i;
            }
        }
        return best;
    }

    private int findFlagTabAt(float wx, float wy) {
        if (wy < TAB_Y - 4f || wy > TAB_Y + TAB_H + 4f) {
            return -1;
        }
        int count = journey.getCountryCount();
        float marginL = contentLeft();
        float tabW = (contentUsableWidth() - (count - 1) * TAB_GAP) / count;
        for (int i = 0; i < count; i++) {
            float tx = marginL + i * (tabW + TAB_GAP);
            if (wx >= tx && wx <= tx + tabW) {
                return i;
            }
        }
        return -1;
    }

    private void rebuildPageItems() {
        pageItems.clear();
        if (!isCountryUnlocked(page, prefs.getFurthestCountry())) {
            return;
        }
        Set<Kind> seen = new HashSet<Kind>();
        CountryConfig cfg = journey.getCountry(page);
        addUnique(cfg.specialPool, seen);
        addUnique(cfg.bonusPool, seen);
        addUnique(cfg.neutralPool, seen);
        addUnique(cfg.malusPool, seen);
    }

    private void addUnique(List<Kind> pool, Set<Kind> seen) {
        for (Kind k : pool) {
            if (k != null && k != Kind.NOTHING && seen.add(k)) {
                pageItems.add(FoodRegistry.get(k));
            }
        }
    }

    private int getSubPageCount() {
        if (pageItems.isEmpty()) {
            return 1;
        }
        return (pageItems.size() + ITEMS_PER_SUBPAGE - 1) / ITEMS_PER_SUBPAGE;
    }

    @Override
    public void show() {
        batcher = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();

        mapBackButton = new Button(0, 0, 176f, 54f, assets.buttonUp, assets.buttonDown);
        viewFoodsButton = new Button(0, 0, 224f, 52f, assets.buttonUp, assets.buttonDown);
        practiceLaunchButton = new Button(0, 0, 224f, 54f, assets.buttonUp, assets.buttonDown);

        prevButton = new Button(0, 0, 190f, 54f, assets.buttonUp, assets.buttonDown);
        backToMapButton = new Button(0, 0, 176f, 54f, assets.buttonUp, assets.buttonDown);
        nextButton = new Button(0, 0, 190f, 54f, assets.buttonUp, assets.buttonDown);
        layoutButtons();
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, true);
        float worldW = viewport.getWorldWidth();
        safeLeft = UiText.safeInsetLeft(worldW, viewport.getScreenWidth());
        safeRight = UiText.safeInsetRight(worldW, viewport.getScreenWidth());
        lastWidth = width;
        lastHeight = height;
        lastInsetVersion = UiText.getHardwareInsetVersion();
        cam.position.set(worldW * 0.5f, GAME_HEIGHT * 0.5f, 0f);
        cam.update();
        layoutButtons();
    }

    private void layoutButtons() {
        if (prevButton == null) {
            return;
        }
        float left = contentLeft();
        float right = left + contentUsableWidth();

        // Map view dock buttons (consistent bottom-left back/up anchor)
        mapBackButton.setBounds(left, 636f, 176f, 54f);
        viewFoodsButton.setBounds(right - 224f, 566f, 224f, 52f);
        practiceLaunchButton.setBounds(right - 224f, 636f, 224f, 54f);

        // Items view bottom bar buttons (back/up anchored at identical bottom-left slot; pagination paired right)
        backToMapButton.setBounds(left, 636f, 176f, 54f);
        prevButton.setBounds(right - 396f, 636f, 190f, 54f);
        nextButton.setBounds(right - 190f, 636f, 190f, 54f);
    }

    @Override
    public void render(float delta) {
        if (lastInsetVersion != UiText.getHardwareInsetVersion() && lastWidth > 0 && lastHeight > 0) {
            updateLayout(lastWidth, lastHeight);
        }
        runTime += delta;
        if (viewMode == ViewMode.MAP) {
            renderMapView();
        } else {
            renderItemsView();
        }
    }

    private void renderMapView() {
        int furthest = prefs.getFurthestCountry();
        int furthestFloor = prefs.getFurthestFloor();
        float mx = mapX();
        float mw = mapW();
        float marginL = contentLeft();
        float usableW = contentUsableWidth();

        Gdx.gl.glClearColor(0.11f, 0.16f, 0.24f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        // 1. Vintage Natural Earth Eurasia atlas backdrop
        if (assets.flightMap != null) {
            batcher.begin();
            batcher.enableBlending();
            batcher.draw(assets.flightMap, mx, 0f, mw, GAME_HEIGHT);
            batcher.end();
        } else {
            shapeRenderer.begin(ShapeType.Filled);
            shapeRenderer.setColor(0.18f, 0.28f, 0.36f, 1f);
            shapeRenderer.rect(mx, 0f, mw, GAME_HEIGHT);
            shapeRenderer.end();
        }

        // 2. Fog of war over unreached east, curved flight arcs, waypoint halos, header & dock
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        if (furthest < journey.getCountryCount() - 1) {
            float frontierX = pinX(furthest) + 28f;
            float fogW = Math.max(0f, (mx + mw) - frontierX);
            shapeRenderer.setColor(0.06f, 0.08f, 0.14f, 0.34f);
            shapeRenderer.rect(frontierX, 0f, fogW, GAME_HEIGHT);
        }

        // Draw curved dashed flight arcs between consecutive countries
        for (int i = 0; i < ROUTE_WAYPOINTS.length - 1; i++) {
            float x0 = pinX(i);
            float y0 = pinY(i);
            float x2 = pinX(i + 1);
            float y2 = pinY(i + 1);
            float cx = (x0 + x2) * 0.5f;
            float cy = Math.min(y0, y2) - (i == 4 ? 22f : 42f);

            if (i < furthest) {
                drawDashedCurve(x0, y0, cx, cy, x2, y2, 0f, 1f, 1f, 0.84f, 0.24f, 0.95f, 4.5f, true);
            } else if (i == furthest) {
                float legFloors = furthestFloor - i * JourneyConfig.FLOORS_PER_COUNTRY;
                float frac = Math.max(0f, Math.min(1f, legFloors / (float) JourneyConfig.FLOORS_PER_COUNTRY));
                if (frac > 0.01f) {
                    float pulse = 0.78f + 0.22f * (float) Math.sin(runTime * 5f);
                    drawDashedCurve(x0, y0, cx, cy, x2, y2, 0f, frac, 1f, 0.92f, 0.38f, pulse, 5f, true);
                }
                if (frac < 0.99f) {
                    drawDashedCurve(x0, y0, cx, cy, x2, y2, frac, 1f, 0.72f, 0.76f, 0.84f, 0.45f, 3f, false);
                }
            } else {
                drawDashedCurve(x0, y0, cx, cy, x2, y2, 0f, 1f, 0.68f, 0.72f, 0.80f, 0.38f, 2.8f, false);
            }
        }

        // Precompute dynamic non-overlapping pin pill geometry
        String[] pinLabels = new String[ROUTE_WAYPOINTS.length];
        float[] pinPillW = new float[ROUTE_WAYPOINTS.length];
        float[] pinPillX = new float[ROUTE_WAYPOINTS.length];
        float[] pinPillY = new float[ROUTE_WAYPOINTS.length];
        float worldW = viewport.getWorldWidth();
        BitmapFont ui = assets.fontUi;
        BitmapFont display = assets.fontDisplay;

        for (int i = 0; i < ROUTE_WAYPOINTS.length; i++) {
            float px = pinX(i);
            float py = pinY(i);
            boolean unlocked = isCountryUnlocked(i, furthest);
            boolean selected = (i == page);
            if (unlocked) {
                CountryConfig cfg = journey.getCountry(i);
                int tasted = countryFoodTasted[i];
                int total = Math.max(1, countryFoodTotal[i]);
                String label = tasted >= total
                        ? ("• " + L10n.countryPinName(cfg))
                        : (L10n.countryPinName(cfg) + " " + tasted + "/" + total);
                pinLabels[i] = label;
                ui.getData().setScale(0.46f);
                glyphLayout.setText(ui, label);
                float pw = Math.max(82f, glyphLayout.width + 22f);
                float offX = "south_korea".equals(cfg.id) ? -26f : ("greece".equals(cfg.id) ? -14f : 0f);
                float offY = ("turkey".equals(cfg.id) || "nepal".equals(cfg.id)) ? 6f : 0f;
                float fh = selected ? 40f : 33f;
                pinPillW[i] = pw;
                pinPillX[i] = Math.max(safeLeft + 16f, Math.min(worldW - safeRight - pw - 16f, px + offX - pw * 0.5f));
                pinPillY[i] = py + fh * 0.5f + 6f + offY;
            } else {
                int reqKm = i * JourneyConfig.FLOORS_PER_COUNTRY * JourneyConfig.KM_PER_FLOOR;
                pinLabels[i] = reqKm + " km";
                pinPillW[i] = 82f;
                pinPillX[i] = Math.max(safeLeft + 16f, Math.min(worldW - safeRight - 98f, px - 41f));
                pinPillY[i] = py + 23f;
            }
        }
        ui.getData().setScale(1f);

        // Draw waypoint pins (flags for unlocked, "?" circles for locked)
        for (int i = 0; i < ROUTE_WAYPOINTS.length; i++) {
            float px = pinX(i);
            float py = pinY(i);
            boolean unlocked = isCountryUnlocked(i, furthest);
            boolean selected = (i == page);

            if (selected) {
                float pulse = 0.55f + 0.35f * (float) Math.abs(Math.sin(runTime * 4.5f));
                shapeRenderer.setColor(1f, 0.88f, 0.28f, 0.42f * pulse);
                shapeRenderer.circle(px, py, 38f + 6f * pulse, 24);
                shapeRenderer.setColor(1f, 0.92f, 0.40f, 0.95f);
                shapeRenderer.circle(px, py, 32f, 24);
            }

            if (unlocked) {
                CountryConfig cfg = journey.getCountry(i);
                float fw = selected ? 60f : 50f;
                float fh = selected ? 40f : 33f;
                shapeRenderer.setColor(0.05f, 0.08f, 0.14f, 0.95f);
                shapeRenderer.rect(px - fw * 0.5f - 3f, py - fh * 0.5f - 3f, fw + 6f, fh + 6f);
                CountryFlagRenderer.drawFlag(shapeRenderer, cfg.id, px - fw * 0.5f, py - fh * 0.5f, fw, fh, 1f);

                // Crisp auto-sized dark pill behind label below flag
                shapeRenderer.setColor(0.05f, 0.08f, 0.14f, 0.90f);
                shapeRenderer.rect(pinPillX[i], pinPillY[i], pinPillW[i], 28f);
                shapeRenderer.setColor(selected ? UiText.GOLD_R : 0.45f, selected ? UiText.GOLD_G : 0.55f, selected ? UiText.GOLD_B : 0.68f, 0.90f);
                shapeRenderer.rect(pinPillX[i], pinPillY[i] + 26f, pinPillW[i], 2f);
            } else {
                shapeRenderer.setColor(0.06f, 0.09f, 0.16f, 0.88f);
                shapeRenderer.circle(px, py, selected ? 24f : 20f, 20);
                shapeRenderer.setColor(0.55f, 0.60f, 0.70f, 0.85f);
                shapeRenderer.circle(px, py, selected ? 21f : 17f, 20);
                shapeRenderer.setColor(0.12f, 0.15f, 0.22f, 0.96f);
                shapeRenderer.circle(px, py, selected ? 18f : 14f, 18);

                shapeRenderer.setColor(0.05f, 0.08f, 0.14f, 0.86f);
                shapeRenderer.rect(pinPillX[i], pinPillY[i], pinPillW[i], 26f);
            }
        }

        // Top header bar
        shapeRenderer.setColor(UiText.CARD_BG_R, UiText.CARD_BG_G, UiText.CARD_BG_B, 0.92f);
        shapeRenderer.rect(mx, 0f, mw, 64f);
        shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.95f);
        shapeRenderer.rect(mx, 61f, mw, 3f);

        // Bottom Itinerary Dock
        shapeRenderer.setColor(UiText.CARD_BG_R, UiText.CARD_BG_G, UiText.CARD_BG_B, 0.94f);
        shapeRenderer.rect(mx, DOCK_Y, mw, DOCK_H + 16f);
        shapeRenderer.setColor(UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 0.95f);
        shapeRenderer.rect(mx, DOCK_Y, mw, 4f);

        boolean selUnlocked = isCountryUnlocked(page, furthest);
        float infoX = marginL + 196f;
        if (selUnlocked) {
            CountryConfig selCfg = journey.getCountry(page);
            shapeRenderer.setColor(0f, 0f, 0f, 0.60f);
            shapeRenderer.rect(infoX - 2f, DOCK_Y + 49f, 92f, 62f);
            CountryFlagRenderer.drawFlag(shapeRenderer, selCfg.id, infoX, DOCK_Y + 51f, 88f, 58f, 1f);
        } else {
            shapeRenderer.setColor(0.18f, 0.22f, 0.30f, 0.95f);
            shapeRenderer.circle(infoX + 44f, DOCK_Y + 80f, 32f, 20);
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // 3. Animated flying Lorenzo marker at exact furthest progress + labels + dock UI
        batcher.begin();
        batcher.enableBlending();

        // Animated mini flying Lorenzo at exact furthest progress point
        float lx = pinX(furthest);
        float ly = pinY(furthest);
        if (furthest < ROUTE_WAYPOINTS.length - 1) {
            float legFloors = furthestFloor - furthest * JourneyConfig.FLOORS_PER_COUNTRY;
            float frac = Math.max(0f, Math.min(1f, legFloors / (float) JourneyConfig.FLOORS_PER_COUNTRY));
            float x0 = pinX(furthest);
            float y0 = pinY(furthest);
            float x2 = pinX(furthest + 1);
            float y2 = pinY(furthest + 1);
            float cx = (x0 + x2) * 0.5f;
            float cy = Math.min(y0, y2) - (furthest == 4 ? 22f : 42f);
            lx = quadPoint(x0, cx, x2, frac);
            ly = quadPoint(y0, cy, y2, frac);
        }
        float bob = (float) Math.sin(runTime * 6f) * 4f;
        batcher.draw(assets.lorenzoFlyAnim.getKeyFrame(runTime), lx - 24f, ly - 56f + bob, 48f, 62f);

        // Pin labels
        for (int i = 0; i < ROUTE_WAYPOINTS.length; i++) {
            float px = pinX(i);
            float py = pinY(i);
            boolean unlocked = isCountryUnlocked(i, furthest);
            boolean selected = (i == page);

            if (unlocked) {
                int tasted = countryFoodTasted[i];
                int total = Math.max(1, countryFoodTotal[i]);
                boolean complete = tasted >= total;
                UiText.drawFitInRect(batcher, ui, glyphLayout, pinLabels[i],
                        pinPillX[i], pinPillY[i], pinPillW[i], 26f, 6f, 0.45f,
                        (selected || complete) ? UiText.GOLD_R : 1f,
                        (selected || complete) ? UiText.GOLD_G : 1f,
                        (selected || complete) ? UiText.GOLD_B : 1f, 1f, false);
            } else {
                UiText.drawFitCentered(batcher, display, glyphLayout, "?", px, py - (selected ? 12f : 10f), 28f,
                        selected ? 0.54f : 0.46f, 0.88f, 0.90f, 0.96f, 1f, false);
                UiText.drawFitInRect(batcher, ui, glyphLayout, pinLabels[i],
                        pinPillX[i], pinPillY[i], pinPillW[i], 24f, 4f, 0.42f,
                        0.78f, 0.82f, 0.90f, 1f, false);
            }
        }

        // Top header text
        int totalFoods = Kind.values().length - 1;
        String headerRight = L10n.tf("almanac.header_right_fmt", prefs.getDiscoveredFoodCount(), totalFoods, prefs.getHighScore());
        float rightMaxW = Math.min(480f, usableW * 0.46f);
        UiText.drawFitRight(batcher, ui, glyphLayout, headerRight, marginL + usableW, 20f, rightMaxW, 0.58f,
                UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, true);
        UiText.drawFitLeft(batcher, display, glyphLayout, L10n.t("almanac.title"),
                marginL, 14f, Math.max(200f, usableW - rightMaxW - 24f), 0.72f, 1f, 1f, 1f, 1f, false);

        // Bottom dock buttons & selected itinerary details
        mapBackButton.draw(batcher);
        UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("almanac.back"), mapBackButton, 0.56f);

        CountryConfig selCfg = journey.getCountry(page);
        float textX = infoX + 106f;
        float textMaxW = selUnlocked
                ? Math.max(160f, viewFoodsButton.getX() - textX - 20f)
                : Math.max(200f, (marginL + usableW) - textX - 20f);

        if (selUnlocked) {
            int startKm = (selCfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR;
            int endKm = selCfg.endFloor * JourneyConfig.KM_PER_FLOOR;
            UiText.drawFitLeft(batcher, display, glyphLayout, (page + 1) + "/10  " + L10n.countryName(selCfg),
                    textX, DOCK_Y + 26f, textMaxW, 0.66f, 1f, 1f, 1f, 1f, false);
            UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.countrySubtitleUi(selCfg) + "  •  " + startKm + "–" + endKm + " km",
                    textX, DOCK_Y + 74f, textMaxW, 0.56f, UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, true);

            String foodLine = L10n.tf("almanac.foods_fmt", countryFoodTasted[page], countryFoodTotal[page]);
            if (page > 0 && prefs.getPracticeBestKm(page) > 0) {
                foodLine += L10n.tf("almanac.prac_best_fmt", prefs.getPracticeBestKm(page));
            }
            UiText.drawFitLeft(batcher, ui, glyphLayout, foodLine,
                    textX, DOCK_Y + 112f, textMaxW, 0.52f, UiText.SKY_R, UiText.SKY_G, UiText.SKY_B, 1f, true);

            viewFoodsButton.draw(batcher);
            practiceLaunchButton.draw(batcher);
            UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("almanac.view_foods"), viewFoodsButton, 0.54f);
            UiText.drawButtonLabel(batcher, ui, glyphLayout, page == 0 ? L10n.t("almanac.play") : L10n.t("almanac.practice"), practiceLaunchButton, 0.54f);
        } else {
            UiText.drawFitCentered(batcher, display, glyphLayout, "?", infoX + 44f, DOCK_Y + 60f, 44f, 0.78f, 0.85f, 0.88f, 0.95f, 1f, false);
            int reqKm = (selCfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR;
            UiText.drawFitLeft(batcher, display, glyphLayout, L10n.tf("almanac.leg_locked_fmt", page + 1),
                    textX, DOCK_Y + 38f, textMaxW, 0.68f, UiText.CORAL_R, UiText.CORAL_G, UiText.CORAL_B, 1f, false);
            UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.tf("almanac.reach_unlock", reqKm),
                    textX, DOCK_Y + 90f, textMaxW, 0.58f, 1f, 1f, 1f, 1f, true);
        }

        batcher.end();
    }

    private void drawDashedCurve(float x0, float y0, float cx, float cy, float x2, float y2,
                                 float tStart, float tEnd,
                                 float r, float g, float b, float alpha, float thickness, boolean shadow) {
        int steps = 28;
        for (int s = 0; s < steps; s++) {
            float a = s / (float) steps;
            float z = (s + 0.58f) / (float) steps;
            if (z <= tStart || a >= tEnd) {
                continue;
            }
            float ta = Math.max(tStart, a);
            float tz = Math.min(tEnd, z);
            float ax = quadPoint(x0, cx, x2, ta);
            float ay = quadPoint(y0, cy, y2, ta);
            float zx = quadPoint(x0, cx, x2, tz);
            float zy = quadPoint(y0, cy, y2, tz);
            if (shadow) {
                shapeRenderer.setColor(0f, 0f, 0f, alpha * 0.48f);
                shapeRenderer.rectLine(ax + 1.5f, ay + 2f, zx + 1.5f, zy + 2f, thickness + 1.5f);
            }
            shapeRenderer.setColor(r, g, b, alpha);
            shapeRenderer.rectLine(ax, ay, zx, zy, thickness);
        }
    }

    private static float quadPoint(float p0, float p1, float p2, float t) {
        float u = 1f - t;
        return u * u * p0 + 2f * u * t * p1 + t * t * p2;
    }

    private void renderItemsView() {
        int furthest = prefs.getFurthestCountry();
        CountryConfig cfg = journey.getCountry(page);
        boolean unlocked = isCountryUnlocked(page, furthest);
        float marginL = contentLeft();
        float usableW = contentUsableWidth();
        int count = journey.getCountryCount();
        float tabW = (usableW - (count - 1) * TAB_GAP) / count;

        Gdx.gl.glClearColor(
                unlocked ? cfg.skyR * 0.30f : 0.08f,
                unlocked ? cfg.skyG * 0.30f : 0.10f,
                unlocked ? cfg.skyB * 0.30f : 0.16f,
                1f
        );
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        cam.update();
        shapeRenderer.setProjectionMatrix(cam.combined);
        batcher.setProjectionMatrix(cam.combined);

        int subPages = getSubPageCount();
        int startIdx = subPage * ITEMS_PER_SUBPAGE;
        int endIdx = Math.min(pageItems.size(), startIdx + ITEMS_PER_SUBPAGE);
        int visibleCount = Math.max(0, endIdx - startIdx);
        float cellGapX = 18f;
        float cellGapY = 14f;
        float cellW = (usableW - cellGapX) / COLS;
        float cellH = 152f;
        float cardTextW = Math.max(120f, cellW - 148f);

        BitmapFont display = assets.fontDisplay;
        BitmapFont ui = assets.fontUi;

        // Precompute exact pill text and tight rounded-rect widths before ShapeRenderer pass
        String[] badgeTexts = new String[visibleCount];
        float[] badgePillW = new float[visibleCount];
        float[] tastedPillW = new float[visibleCount];
        float[] accentR = new float[visibleCount];
        float[] accentG = new float[visibleCount];
        float[] accentB = new float[visibleCount];
        if (unlocked) {
            String lardUnit = L10n.t("almanac.lard_unit");
            String tastedLabel = L10n.t("almanac.tasted");
            ui.getData().setScale(0.42f);
            glyphLayout.setText(ui, tastedLabel);
            float sharedTastedW = Math.max(92f, Math.min(132f, glyphLayout.width + 20f));

            ui.getData().setScale(0.48f);
            for (int idx = startIdx; idx < endIdx; idx++) {
                int slot = idx - startIdx;
                FoodSpec spec = pageItems.get(idx);
                String cat;
                if (spec.effectType == EffectType.SPECIAL) {
                    cat = L10n.t("almanac.special");
                    accentR[slot] = UiText.GOLD_R; accentG[slot] = UiText.GOLD_G; accentB[slot] = UiText.GOLD_B;
                } else if (spec.effectType == EffectType.BONUS) {
                    cat = L10n.t("almanac.bonus");
                    accentR[slot] = 0.36f; accentG[slot] = 0.96f; accentB[slot] = 0.54f;
                } else if (spec.effectType == EffectType.NEUTRAL) {
                    cat = L10n.t("almanac.neutral");
                    accentR[slot] = 0.58f; accentG[slot] = 0.82f; accentB[slot] = 1f;
                } else {
                    cat = L10n.t("almanac.hazard");
                    accentR[slot] = UiText.CORAL_R; accentG[slot] = UiText.CORAL_G; accentB[slot] = UiText.CORAL_B;
                }
                String lardStr = spec.lardEffect > 0 ? ("+" + spec.lardEffect + " " + lardUnit) : (spec.lardEffect + " " + lardUnit);
                String bText = cat + "  •  " + lardStr;
                glyphLayout.setText(ui, bText);
                float measuredW = Math.min(cardTextW - 16f, glyphLayout.width);
                badgeTexts[slot] = bText;
                badgePillW[slot] = Math.min(cardTextW + 10f, measuredW + 20f);
                tastedPillW[slot] = sharedTastedW;
            }
            ui.getData().setScale(1f);
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeType.Filled);

        // Top 10-country tab strip (locked countries show "?" instead of flag to keep zero spoilers)
        for (int i = 0; i < count; i++) {
            CountryConfig tc = journey.getCountry(i);
            boolean tabUnlocked = isCountryUnlocked(i, furthest);
            boolean selected = (i == page);
            float tx = marginL + i * (tabW + TAB_GAP);

            if (selected) {
                shapeRenderer.setColor(1f, 0.86f, 0.25f, 1f);
                shapeRenderer.rect(tx - 3f, TAB_Y - 3f, tabW + 6f, TAB_H + 6f);
            } else {
                shapeRenderer.setColor(0f, 0f, 0f, 0.48f);
                shapeRenderer.rect(tx - 1f, TAB_Y - 1f, tabW + 2f, TAB_H + 2f);
            }

            shapeRenderer.setColor(0.08f, 0.11f, 0.18f, 0.90f);
            shapeRenderer.rect(tx, TAB_Y, tabW, TAB_H);
            if (tabUnlocked) {
                float innerH = TAB_H - 6f;
                float innerW = tabW - 6f;
                float fw = Math.min(innerW, innerH * 1.5f);
                float fh = Math.min(innerH, fw / 1.5f);
                float fx = tx + (tabW - fw) * 0.5f;
                float fy = TAB_Y + (TAB_H - fh) * 0.5f;
                CountryFlagRenderer.drawFlag(shapeRenderer, tc.id, fx, fy, fw, fh, 1f);
                // Tiny dark corner badge for tab number so it pops over red/white flags
                shapeRenderer.setColor(0.05f, 0.08f, 0.14f, 0.82f);
                shapeRenderer.rect(tx + 2f, TAB_Y + 2f, 26f, 21f);
            }
        }

        if (!unlocked) {
            float lw = Math.min(680f, usableW);
            float lx = marginL + (usableW - lw) * 0.5f;
            shapeRenderer.setColor(UiText.CARD_BG_R, UiText.CARD_BG_G, UiText.CARD_BG_B, 0.94f);
            shapeRenderer.rect(lx, 214f, lw, 260f);
            shapeRenderer.setColor(0.55f, 0.58f, 0.68f, 0.70f);
            shapeRenderer.rect(lx, 214f, lw, 5f);
        } else {
            for (int idx = startIdx; idx < endIdx; idx++) {
                int slot = idx - startIdx;
                int col = slot % COLS;
                int row = slot / COLS;
                float cx = marginL + col * (cellW + cellGapX);
                float cy = GRID_TOP + row * (cellH + cellGapY);
                FoodSpec spec = pageItems.get(idx);
                boolean tasted = prefs.isFoodDiscovered(spec.kind);

                shapeRenderer.setColor(0f, 0f, 0f, 0.35f);
                shapeRenderer.rect(cx + 3f, cy + 4f, cellW, cellH);
                shapeRenderer.setColor(UiText.CARD_BG_R, UiText.CARD_BG_G, UiText.CARD_BG_B, tasted ? 0.94f : 0.84f);
                shapeRenderer.rect(cx, cy, cellW, cellH);

                float ar = accentR[slot];
                float ag = accentG[slot];
                float ab = accentB[slot];
                shapeRenderer.setColor(ar, ag, ab, 0.96f);
                shapeRenderer.rect(cx, cy, 9f, cellH);

                // Tight rounded semantic category pill flush-aligned with text column (cx + 132f - 10f)
                shapeRenderer.setColor(ar, ag, ab, 0.18f);
                UiText.fillRoundRect(shapeRenderer, cx + 122f, cy + 64f, badgePillW[slot], 30f, 6f);

                // Compact green "Tasted" rounded pill top-right
                if (tasted) {
                    float tw = tastedPillW[slot];
                    shapeRenderer.setColor(0.18f, 0.65f, 0.36f, 0.28f);
                    UiText.fillRoundRect(shapeRenderer, cx + cellW - tw - 14f, cy + 21f, tw, 28f, 6f);
                }
            }
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();

        int totalFoods = Kind.values().length - 1;

        String headerLeft = unlocked
                ? ((page + 1) + "/10  " + L10n.countryName(cfg) + (subPages > 1 ? L10n.tf("almanac.page_fmt", subPage + 1, subPages) : ""))
                : L10n.tf("almanac.locked_header_fmt", page + 1);
        String headerRight = L10n.tf("almanac.discovered_fmt", prefs.getDiscoveredFoodCount(), totalFoods);
        float rightMaxW = Math.min(360f, usableW * 0.38f);
        UiText.drawFitRight(batcher, ui, glyphLayout, headerRight, marginL + usableW, 20f, rightMaxW, 0.58f,
                UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, true);
        UiText.drawFitLeft(batcher, display, glyphLayout, headerLeft, marginL, 14f,
                Math.max(200f, usableW - rightMaxW - 22f), 0.72f,
                unlocked ? 1f : 0.82f, unlocked ? 1f : 0.85f, unlocked ? 1f : 0.92f, 1f, false);

        for (int i = 0; i < count; i++) {
            float tx = marginL + i * (tabW + TAB_GAP);
            boolean tabUnlocked = isCountryUnlocked(i, furthest);
            if (tabUnlocked) {
                UiText.drawFitInRect(batcher, ui, glyphLayout, String.valueOf(i + 1),
                        tx + 2f, TAB_Y + 2f, 26f, 21f, 2f, 0.36f, 1f, 0.95f, 0.60f, 1f, false);
            } else {
                UiText.drawFitInRect(batcher, display, glyphLayout, "?",
                        tx, TAB_Y, tabW, TAB_H, 4f, 0.52f, 0.72f, 0.76f, 0.84f, 1f, false);
            }
        }

        if (!unlocked) {
            int reqKm = (cfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR;
            float center = marginL + usableW * 0.5f;
            UiText.drawFitCentered(batcher, display, glyphLayout, L10n.tf("almanac.leg_locked_fmt", page + 1),
                    center, 270f, usableW - 60f, 0.82f, UiText.CORAL_R, UiText.CORAL_G, UiText.CORAL_B, 1f, false);
            UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.tf("almanac.reach_full_line1", reqKm),
                    center, 348f, usableW - 60f, 0.64f, 1f, 1f, 1f, 1f, true);
            UiText.drawFitCentered(batcher, ui, glyphLayout, L10n.t("almanac.reach_full_line2"),
                    center, 396f, usableW - 60f, 0.60f, 0.82f, 0.88f, 1f, 1f, true);
        } else {
            for (int idx = startIdx; idx < endIdx; idx++) {
                int slot = idx - startIdx;
                int col = slot % COLS;
                int row = slot / COLS;
                float cx = marginL + col * (cellW + cellGapX);
                float cy = GRID_TOP + row * (cellH + cellGapY);
                FoodSpec spec = pageItems.get(idx);
                boolean tasted = prefs.isFoodDiscovered(spec.kind);

                TextureRegion reg = assets.getFoodRegion(spec.kind);
                if (reg != null) {
                    batcher.setColor(1f, 1f, 1f, tasted ? 1f : 0.78f);
                    batcher.draw(reg, cx + 20f, cy + (cellH - 92f) * 0.5f, 92f, 92f);
                    batcher.setColor(Color.WHITE);
                }

                // Unified flush-left 3-row text column
                float textX = cx + 132f;
                float tw = tastedPillW[slot];
                float nameMaxW = tasted ? Math.max(80f, cardTextW - tw - 12f) : cardTextW;

                // Row 1: Food name + optional right-aligned "Tasted" pill
                UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.foodNameUi(spec.kind),
                        textX, cy + 22f, nameMaxW, 0.74f, 1f, 1f, 1f, 1f, true);

                if (tasted) {
                    UiText.drawFitInRect(batcher, ui, glyphLayout, L10n.t("almanac.tasted"),
                            cx + cellW - tw - 14f, cy + 21f, tw, 28f, 8f, 0.42f,
                            UiText.MINT_R, UiText.MINT_G, UiText.MINT_B, 1f, false);
                }

                // Row 2: Tight semantic category + lard badge optically centered inside its pill
                float pillX = textX - 10f;
                float pillY = cy + 64f;
                float pillH = 30f;
                float pillW = badgePillW[slot];
                if (spec.effectType == EffectType.SPECIAL) {
                    UiText.drawFitInRect(batcher, ui, glyphLayout, badgeTexts[slot],
                            pillX, pillY, pillW, pillH, 10f, 0.48f,
                            UiText.GOLD_R, UiText.GOLD_G, UiText.GOLD_B, 1f, false);
                    String specHint = L10n.specialHintUi(spec.specialEffectType);
                    if (specHint != null && !specHint.isEmpty()) {
                        UiText.drawFitLeft(batcher, ui, glyphLayout, specHint,
                                textX, cy + 110f, cardTextW, 0.50f, 1f, 0.93f, 0.62f, 1f, true);
                    }
                } else if (spec.effectType == EffectType.MALUS) {
                    UiText.drawFitInRect(batcher, ui, glyphLayout, badgeTexts[slot],
                            pillX, pillY, pillW, pillH, 10f, 0.48f,
                            UiText.CORAL_R, UiText.CORAL_G, UiText.CORAL_B, 1f, false);
                    UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("almanac.desc_malus"),
                            textX, cy + 110f, cardTextW, 0.48f, 0.78f, 0.84f, 0.94f, 1f, false);
                } else if (spec.effectType == EffectType.BONUS) {
                    UiText.drawFitInRect(batcher, ui, glyphLayout, badgeTexts[slot],
                            pillX, pillY, pillW, pillH, 10f, 0.48f,
                            0.36f, 0.96f, 0.54f, 1f, false);
                    UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("almanac.desc_bonus"),
                            textX, cy + 110f, cardTextW, 0.48f, 0.78f, 0.84f, 0.94f, 1f, false);
                } else {
                    UiText.drawFitInRect(batcher, ui, glyphLayout, badgeTexts[slot],
                            pillX, pillY, pillW, pillH, 10f, 0.48f,
                            0.62f, 0.86f, 1f, 1f, false);
                    UiText.drawFitLeft(batcher, ui, glyphLayout, L10n.t("almanac.desc_neutral"),
                            textX, cy + 110f, cardTextW, 0.48f, 0.78f, 0.84f, 0.94f, 1f, false);
                }
            }
        }

        backToMapButton.draw(batcher);
        prevButton.draw(batcher);
        nextButton.draw(batcher);
        UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("almanac.map"), backToMapButton, 0.56f);
        UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("almanac.prev"), prevButton, 0.56f);
        UiText.drawButtonLabel(batcher, ui, glyphLayout, L10n.t("almanac.next"), nextButton, 0.56f);

        batcher.end();
    }

    @Override
    public void resize(int width, int height) {
        updateLayout(width, height);
    }

    @Override
    public void hide() {
        assets.fontDisplay.getData().setScale(1f);
        assets.fontDisplay.setColor(Color.WHITE);
        assets.fontUi.getData().setScale(1f);
        assets.fontUi.setColor(Color.WHITE);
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
        if (batcher != null) batcher.dispose();
        if (shapeRenderer != null) shapeRenderer.dispose();
    }

}
