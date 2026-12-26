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
        if (wy >= GRID_TOP && wy < 630) {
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
        return safeLeft + 30f;
    }

    private float contentUsableWidth() {
        return viewport.getWorldWidth() - safeLeft - safeRight - 60f;
    }

    private float mapX() {
        return safeLeft;
    }

    private float mapW() {
        return viewport.getWorldWidth() - safeLeft - safeRight;
    }

    private float pinX(int idx) {
        return mapX() + ROUTE_WAYPOINTS[idx][0] * mapW();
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

        mapBackButton = new Button(0, 0, 140f, 54f, assets.buttonUp, assets.buttonDown);
        viewFoodsButton = new Button(0, 0, 224f, 52f, assets.buttonUp, assets.buttonDown);
        practiceLaunchButton = new Button(0, 0, 224f, 52f, assets.buttonUp, assets.buttonDown);

        prevButton = new Button(0, 0, 210f, 54f, assets.buttonUp, assets.buttonDown);
        backToMapButton = new Button(0, 0, 200f, 54f, assets.buttonUp, assets.buttonDown);
        nextButton = new Button(0, 0, 210f, 54f, assets.buttonUp, assets.buttonDown);
        layoutButtons();
    }

    private void updateLayout(int width, int height) {
        viewport.update(width, height, true);
        float worldW = viewport.getWorldWidth();
        float scale = worldW > 0f ? viewport.getScreenWidth() / worldW : 0f;
        safeLeft = scale > 0f ? Gdx.graphics.getSafeInsetLeft() / scale : 0f;
        safeRight = scale > 0f ? Gdx.graphics.getSafeInsetRight() / scale : 0f;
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

        // Map view dock buttons
        mapBackButton.setBounds(left, DOCK_Y + 53f, 136f, 54f);
        viewFoodsButton.setBounds(right - 224f, DOCK_Y + 22f, 224f, 52f);
        practiceLaunchButton.setBounds(right - 224f, DOCK_Y + 86f, 224f, 52f);

        // Items view bottom bar buttons
        float by = 640f;
        prevButton.setBounds(left, by, 210f, 54f);
        backToMapButton.setBounds((left + right - 200f) * 0.5f, by, 200f, 54f);
        nextButton.setBounds(right - 210f, by, 210f, 54f);
    }

    @Override
    public void render(float delta) {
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

                // Dark pill behind label below flag
                float pillW = selected ? 116f : 98f;
                shapeRenderer.setColor(0.06f, 0.09f, 0.16f, 0.86f);
                shapeRenderer.rect(px - pillW * 0.5f, py + fh * 0.5f + 4f, pillW, 24f);
            } else {
                shapeRenderer.setColor(0.06f, 0.09f, 0.16f, 0.88f);
                shapeRenderer.circle(px, py, selected ? 24f : 20f, 20);
                shapeRenderer.setColor(0.55f, 0.60f, 0.70f, 0.85f);
                shapeRenderer.circle(px, py, selected ? 21f : 17f, 20);
                shapeRenderer.setColor(0.12f, 0.15f, 0.22f, 0.96f);
                shapeRenderer.circle(px, py, selected ? 18f : 14f, 18);

                shapeRenderer.setColor(0.06f, 0.09f, 0.16f, 0.82f);
                shapeRenderer.rect(px - 36f, py + 23f, 72f, 20f);
            }
        }

        // Top header bar
        shapeRenderer.setColor(0.06f, 0.09f, 0.16f, 0.82f);
        shapeRenderer.rect(mx, 0f, mw, 64f);
        shapeRenderer.setColor(1f, 0.85f, 0.30f, 0.88f);
        shapeRenderer.rect(mx, 62f, mw, 2f);

        // Bottom Itinerary Dock
        shapeRenderer.setColor(0.06f, 0.09f, 0.16f, 0.92f);
        shapeRenderer.rect(mx, DOCK_Y, mw, DOCK_H + 16f);
        shapeRenderer.setColor(1f, 0.85f, 0.30f, 0.92f);
        shapeRenderer.rect(mx, DOCK_Y, mw, 4f);

        boolean selUnlocked = isCountryUnlocked(page, furthest);
        float infoX = marginL + 158f;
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
        BitmapFont font = assets.fontUpheaval;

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
                CountryConfig cfg = journey.getCountry(i);
                float fh = selected ? 40f : 33f;
                int tasted = countryFoodTasted[i];
                int total = Math.max(1, countryFoodTotal[i]);
                String label = L10n.countryName(cfg) + " " + tasted + "/" + total;
                if (tasted >= total) {
                    label = "* " + L10n.countryName(cfg);
                }
                drawFitCenteredAt(font, label, px, py + fh * 0.5f + 8f, selected ? 110f : 92f,
                        selected ? 0.78f : 0.68f, tasted >= total ? 1f : 1f, tasted >= total ? 0.90f : 1f, tasted >= total ? 0.32f : 1f);
            } else {
                drawFitCenteredAt(font, "?", px, py - (selected ? 12f : 10f), 28f, selected ? 1.15f : 0.95f, 0.85f, 0.88f, 0.95f);
                int reqKm = i * JourneyConfig.FLOORS_PER_COUNTRY * JourneyConfig.KM_PER_FLOOR;
                drawFitCenteredAt(font, reqKm + " KM", px, py + 26f, 68f, 0.64f, 0.78f, 0.82f, 0.90f);
            }
        }

        // Top header text
        int totalFoods = Kind.values().length - 1;
        String headerRight = L10n.tf("almanac.header_right_fmt", prefs.getDiscoveredFoodCount(), totalFoods, prefs.getHighScore());
        float rightMaxW = Math.min(440f, usableW * 0.45f);
        font.getData().setScale(1.12f);
        glyphLayout.setText(font, headerRight);
        if (glyphLayout.width > rightMaxW && rightMaxW > 1f) {
            font.getData().setScale(1.12f * (rightMaxW / glyphLayout.width));
            glyphLayout.setText(font, headerRight);
        }
        float rightX = marginL + usableW - glyphLayout.width;
        font.setColor(0f, 0f, 0f, 0.6f);
        font.draw(batcher, headerRight, rightX + 2f, 22f);
        font.setColor(1f, 0.90f, 0.45f, 1f);
        font.draw(batcher, headerRight, rightX, 20f);

        drawFitLeft(font, L10n.t("almanac.title"), marginL, 18f, Math.max(200f, rightX - marginL - 20f), 1.42f, 1f, 1f, 1f);

        // Bottom dock buttons & selected itinerary details
        mapBackButton.draw(batcher);
        drawButtonLabel(assets.fontUpheavalGray, L10n.t("almanac.back"), mapBackButton);

        CountryConfig selCfg = journey.getCountry(page);
        float textX = infoX + 108f;
        float textMaxW = selUnlocked
                ? Math.max(160f, viewFoodsButton.getX() - textX - 20f)
                : Math.max(200f, (marginL + usableW) - textX - 20f);

        if (selUnlocked) {
            int startKm = (selCfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR;
            int endKm = selCfg.endFloor * JourneyConfig.KM_PER_FLOOR;
            drawFitLeft(font, (page + 1) + "/10  " + L10n.countryName(selCfg), textX, DOCK_Y + 26f, textMaxW, 1.38f, 1f, 1f, 1f);
            drawFitLeft(font, L10n.countrySubtitle(selCfg) + "  |  " + startKm + "-" + endKm + " KM", textX, DOCK_Y + 68f, textMaxW, 1.04f, 1f, 0.90f, 0.42f);

            String foodLine = L10n.tf("almanac.foods_fmt", countryFoodTasted[page], countryFoodTotal[page]);
            if (page > 0 && prefs.getPracticeBestKm(page) > 0) {
                foodLine += L10n.tf("almanac.prac_best_fmt", prefs.getPracticeBestKm(page));
            }
            drawFitLeft(font, foodLine, textX, DOCK_Y + 104f, textMaxW, 0.98f, 0.78f, 0.92f, 1f);

            viewFoodsButton.draw(batcher);
            practiceLaunchButton.draw(batcher);
            drawButtonLabel(assets.fontUpheavalGray, L10n.t("almanac.view_foods"), viewFoodsButton);
            drawButtonLabel(assets.fontUpheavalGray, page == 0 ? L10n.t("almanac.play") : L10n.t("almanac.practice"), practiceLaunchButton);
        } else {
            drawFitCenteredAt(font, "?", infoX + 44f, DOCK_Y + 62f, 44f, 1.65f, 0.85f, 0.88f, 0.95f);
            int reqKm = (selCfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR;
            drawFitLeft(font, L10n.tf("almanac.leg_locked_fmt", page + 1), textX, DOCK_Y + 42f, textMaxW, 1.42f, 1f, 0.46f, 0.42f);
            drawFitLeft(font, L10n.tf("almanac.reach_unlock", reqKm), textX, DOCK_Y + 88f, textMaxW, 1.12f, 1f, 1f, 1f);
        }

        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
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
        float cellGapX = 18f;
        float cellGapY = 14f;
        float cellW = (usableW - cellGapX) / COLS;
        float cellH = 152f;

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
            }
        }

        if (!unlocked) {
            float lw = Math.min(680f, usableW);
            float lx = marginL + (usableW - lw) * 0.5f;
            shapeRenderer.setColor(0.10f, 0.13f, 0.20f, 0.92f);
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

                shapeRenderer.setColor(0.08f, 0.11f, 0.18f, tasted ? 0.94f : 0.80f);
                shapeRenderer.rect(cx, cy, cellW, cellH);

                if (spec.effectType == EffectType.SPECIAL) {
                    shapeRenderer.setColor(1f, 0.84f, 0.25f, 0.95f);
                } else if (spec.effectType == EffectType.BONUS) {
                    shapeRenderer.setColor(0.32f, 0.90f, 0.48f, 0.95f);
                } else if (spec.effectType == EffectType.NEUTRAL) {
                    shapeRenderer.setColor(0.58f, 0.80f, 1f, 0.92f);
                } else {
                    shapeRenderer.setColor(0.95f, 0.30f, 0.30f, 0.95f);
                }
                shapeRenderer.rect(cx, cy, 8f, cellH);
            }
        }

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        batcher.begin();
        batcher.enableBlending();

        BitmapFont font = assets.fontUpheaval;
        int totalFoods = Kind.values().length - 1;

        String headerLeft = unlocked
                ? ((page + 1) + "/10  " + L10n.countryName(cfg) + (subPages > 1 ? L10n.tf("almanac.page_fmt", subPage + 1, subPages) : ""))
                : L10n.tf("almanac.locked_header_fmt", page + 1);
        String headerRight = L10n.tf("almanac.discovered_fmt", prefs.getDiscoveredFoodCount(), totalFoods);
        float rightMaxW = Math.min(340f, usableW * 0.38f);
        font.getData().setScale(1.12f);
        glyphLayout.setText(font, headerRight);
        if (glyphLayout.width > rightMaxW && rightMaxW > 1f) {
            font.getData().setScale(1.12f * (rightMaxW / glyphLayout.width));
            glyphLayout.setText(font, headerRight);
        }
        float rightX = marginL + usableW - glyphLayout.width;
        font.setColor(0f, 0f, 0f, 0.55f);
        font.draw(batcher, headerRight, rightX + 2f, 28f);
        font.setColor(1f, 0.90f, 0.45f, 1f);
        font.draw(batcher, headerRight, rightX, 26f);

        drawFitLeft(font, headerLeft, marginL, 20f, Math.max(200f, rightX - marginL - 18f), 1.45f,
                unlocked ? 1f : 0.82f, unlocked ? 1f : 0.85f, unlocked ? 1f : 0.92f);

        for (int i = 0; i < count; i++) {
            float tx = marginL + i * (tabW + TAB_GAP);
            boolean tabUnlocked = isCountryUnlocked(i, furthest);
            if (tabUnlocked) {
                String num = String.valueOf(i + 1);
                font.getData().setScale(0.76f);
                font.setColor(0f, 0f, 0f, 0.78f);
                font.draw(batcher, num, tx + 6f, TAB_Y + 6f);
                font.setColor(1f, 0.96f, 0.65f, 1f);
                font.draw(batcher, num, tx + 5f, TAB_Y + 5f);
            } else {
                drawFitCenteredAt(font, "?", tx + tabW * 0.5f, TAB_Y + 12f, tabW - 8f, 1.05f, 0.72f, 0.76f, 0.84f);
            }
        }

        if (!unlocked) {
            int reqKm = (cfg.startFloor - 1) * JourneyConfig.KM_PER_FLOOR;
            float center = marginL + usableW * 0.5f;
            drawFitCenteredAt(font, L10n.tf("almanac.leg_locked_fmt", page + 1), center, 274f, usableW - 60f, 1.75f, 1f, 0.46f, 0.42f);
            drawFitCenteredAt(font, L10n.tf("almanac.reach_full_line1", reqKm), center, 348f, usableW - 60f, 1.25f, 1f, 1f, 1f);
            drawFitCenteredAt(font, L10n.t("almanac.reach_full_line2"), center, 396f, usableW - 60f, 1.15f, 0.82f, 0.88f, 1f);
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
                    batcher.draw(reg, cx + 22f, cy + (cellH - 88f) * 0.5f, 88f, 88f);
                    batcher.setColor(Color.WHITE);
                }

                float textX = cx + 126f;
                float textW = Math.max(120f, cellW - 142f);

                drawFitLeft(font, L10n.foodName(spec.kind), textX, cy + 20f, textW, 1.48f, 1f, 1f, 1f);

                String lardUnit = L10n.t("almanac.lard_unit");
                String lardStr = spec.lardEffect > 0 ? ("+" + spec.lardEffect + " " + lardUnit) : (spec.lardEffect + " " + lardUnit);
                if (spec.effectType == EffectType.SPECIAL) {
                    drawFitLeft(font, L10n.t("almanac.special") + "  " + lardStr, textX, cy + 64f, textW, 1.22f, 1f, 0.88f, 0.30f);
                    String specHint = L10n.specialHint(spec.specialEffectType);
                    if (specHint != null && !specHint.isEmpty()) {
                        drawFitLeft(font, specHint, textX, cy + 98f, textW, 1.08f, 1f, 0.95f, 0.60f);
                    }
                } else if (spec.effectType == EffectType.MALUS) {
                    drawFitLeft(font, L10n.t("almanac.hazard") + "  " + lardStr, textX, cy + 66f, textW, 1.22f, 1f, 0.45f, 0.42f);
                } else if (spec.effectType == EffectType.BONUS) {
                    drawFitLeft(font, L10n.t("almanac.bonus") + "  " + lardStr, textX, cy + 66f, textW, 1.22f, 0.45f, 1f, 0.58f);
                } else {
                    drawFitLeft(font, L10n.t("almanac.neutral") + "  " + lardStr, textX, cy + 66f, textW, 1.22f, 0.70f, 0.88f, 1f);
                }

                if (tasted) {
                    drawFitLeft(font, L10n.t("almanac.tasted"), textX, cy + 123f, textW, 0.95f, 0.48f, 1f, 0.62f);
                }
            }
        }

        prevButton.draw(batcher);
        backToMapButton.draw(batcher);
        nextButton.draw(batcher);
        drawButtonLabel(assets.fontUpheavalGray, L10n.t("almanac.prev"), prevButton);
        drawButtonLabel(assets.fontUpheavalGray, L10n.t("almanac.map"), backToMapButton);
        drawButtonLabel(assets.fontUpheavalGray, L10n.t("almanac.next"), nextButton);

        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
        batcher.end();
    }

    private void drawFitLeft(BitmapFont font, String text, float x, float y, float maxW, float scale,
                             float r, float g, float b) {
        font.getData().setScale(scale);
        glyphLayout.setText(font, text);
        if (glyphLayout.width > maxW && maxW > 1f) {
            font.getData().setScale(scale * (maxW / glyphLayout.width));
        }
        font.setColor(0f, 0f, 0f, 0.55f);
        font.draw(batcher, text, x + 2f, y + 2f);
        font.setColor(r, g, b, 1f);
        font.draw(batcher, text, x, y);
    }

    private void drawFitCenteredAt(BitmapFont font, String text, float centerX, float y, float maxW,
                                   float scale, float r, float g, float b) {
        font.getData().setScale(scale);
        glyphLayout.setText(font, text);
        if (glyphLayout.width > maxW && maxW > 1f) {
            font.getData().setScale(scale * (maxW / glyphLayout.width));
            glyphLayout.setText(font, text);
        }
        float x = centerX - glyphLayout.width * 0.5f;
        font.setColor(0f, 0f, 0f, 0.55f);
        font.draw(batcher, text, x + 2f, y + 2f);
        font.setColor(r, g, b, 1f);
        font.draw(batcher, text, x, y);
    }

    private void drawButtonLabel(BitmapFont font, String text, Button button) {
        float prevX = font.getData().scaleX;
        float prevY = font.getData().scaleY;
        font.getData().setScale(1.18f);
        glyphLayout.setText(font, text);
        float maxW = button.getWidth() - 20f;
        if (glyphLayout.width > maxW && maxW > 1f) {
            font.getData().setScale(1.18f * (maxW / glyphLayout.width));
            glyphLayout.setText(font, text);
        }
        float tx = button.getX() + (button.getWidth() - glyphLayout.width) * 0.5f;
        float ty = button.getY() + (button.getHeight() - glyphLayout.height) * 0.5f;
        font.setColor(0f, 0f, 0f, 0.45f);
        font.draw(batcher, text, tx + 2f, ty + 2f);
        font.setColor(Color.WHITE);
        font.draw(batcher, text, tx, ty);
        font.getData().setScale(prevX, prevY);
    }

    @Override
    public void resize(int width, int height) {
        updateLayout(width, height);
    }

    @Override
    public void hide() {
        assets.fontUpheaval.getData().setScale(1f);
        assets.fontUpheaval.setColor(Color.WHITE);
        assets.fontUpheavalGray.getData().setScale(1f);
        assets.fontUpheavalGray.setColor(Color.WHITE);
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
