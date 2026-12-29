import java.io.File;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import com.badlogic.gdx.utils.BufferUtils;
import com.vocom.GameObjects.Cplatform;
import com.vocom.GameObjects.Cplatform.PlatformType;
import com.vocom.GameObjects.Food;
import com.vocom.GameObjects.Lorenzo;
import com.vocom.GameWorld.GameRenderer;
import com.vocom.GameWorld.GameWorld;
import com.vocom.Helpers.GameAssets;
import com.vocom.Helpers.GamePrefs;
import com.vocom.Helpers.L10n;
import com.vocom.Helpers.LeaderboardService;
import com.vocom.Helpers.SoundController;
import com.vocom.Helpers.UiText;
import com.vocom.Journey.JourneyConfig;
import com.vocom.Journey.RunStats;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.Screens.AlmanacScreen;
import com.vocom.Screens.IntroScreen;
import com.vocom.Screens.MenuScreen;
import com.vocom.Screens.VictoryScreen;

/**
 * Offscreen live v6.2 libGDX screenshot capturer for Apple App Store Connect.
 * Renders real game screens & autopilot gameplay at exact master landscape sizes:
 *   - iPhone 6.9" Landscape: 2868 x 1320 (with realistic Dynamic Island safe insets)
 *   - iPad 13" Landscape:    2752 x 2064 (4:3 native tablet framing)
 *
 * Output PNGs are converted to strict opaque RGB PNGs by build_ios_store_assets.py.
 */
public class CaptureIosStoreAssets extends ApplicationAdapter {

    private static final float DT = 1f / 30f;

    private final File outRoot;
    private final boolean withGameCenter;

    private ByteBuffer readBuf;
    private byte[] frameBuf;
    private CaptureGame game;

    public CaptureIosStoreAssets(File outRoot, boolean withGameCenter) {
        this.outRoot = outRoot;
        this.withGameCenter = withGameCenter;
    }

    public static void main(String[] args) {
        File outRoot = new File(args[0]);
        boolean withGameCenter = false;
        for (int i = 1; i < args.length; i++) {
            if ("--with-gamecenter".equals(args[i])) {
                withGameCenter = true;
            }
        }

        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Lorenzo iOS Store Capture");
        config.setWindowedMode(640, 360);
        config.setInitialVisible(false);
        config.setHdpiMode(HdpiMode.Pixels);
        config.disableAudio(true);
        new Lwjgl3Application(new CaptureIosStoreAssets(outRoot, withGameCenter), config);
    }

    @Override
    public void create() {
        try {
            game = new CaptureGame(createShowcasePrefs(), withGameCenter);
            game.initCapture();

            // 1. iPhone 6.3" Landscape (2622 x 1206, Medium Dynamic Island)
            captureProfile("iphone_6.3", 2622, 1206, 62, 62);

            // 2. iPhone 6.9" Landscape (2868 x 1320, authentic Dynamic Island corner insets)
            captureProfile("iphone_6.9", 2868, 1320, 68, 68);

            // 3. iPad 13" Landscape (2752 x 2064, native 4:3 tablet framing)
            captureProfile("ipad_13", 2752, 2064, 0, 0);

            System.out.println("ALL iOS STORE SCREENSHOTS CAPTURED SUCCESSFULLY!");
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        } finally {
            if (game != null) {
                game.dispose();
            }
        }
        Gdx.app.exit();
    }

    private void captureProfile(String profileName, int w, int h, int insetLeftPx, int insetRightPx) {
        File enDir = new File(outRoot, profileName + "_en");
        File csDir = new File(outRoot, profileName + "_cs");
        enDir.mkdirs();
        csDir.mkdirs();

        UiText.setHardwareCornerInsets(insetLeftPx, insetRightPx);
        FrameBuffer fbo = new FrameBuffer(Pixmap.Format.RGBA8888, w, h, false);
        int byteCount = w * h * 4;
        readBuf = BufferUtils.newByteBuffer(byteCount);
        frameBuf = new byte[byteCount];

        try {
            // ============================================================
            // ENGLISH (8 shots)
            // ============================================================
            L10n.setCzech(false);
            game.getPrefs().setLanguage(GamePrefs.LANG_EN);

            // 01: Main Menu
            MenuScreen menuEn = new MenuScreen(game);
            menuEn.show();
            menuEn.resize(w, h);
            renderScreen(fbo, w, h, menuEn, DT);
            savePng(w, h, frameBuf, new File(enDir, "01_main_menu.png"));
            menuEn.dispose();

            // 02: Gameplay Czechia
            captureGameplayShot(fbo, w, h, 0, 101L, 140, new File(enDir, "02_gameplay_czechia.png"));

            // 03: Gameplay Turkey
            captureGameplayShot(fbo, w, h, 2, 202L, 110, new File(enDir, "03_gameplay_turkey.png"));

            // 04: Gameplay Japan
            captureGameplayShot(fbo, w, h, 9, 909L, 117, new File(enDir, "04_gameplay_japan.png"));

            // 05: Flight Atlas Map
            AlmanacScreen atlasEn = new AlmanacScreen(game);
            atlasEn.show();
            atlasEn.resize(w, h);
            stepScreen(fbo, w, h, atlasEn, 0.9f, DT);
            renderScreen(fbo, w, h, atlasEn, DT);
            savePng(w, h, frameBuf, new File(enDir, "05_flight_atlas_map.png"));
            atlasEn.dispose();

            // 06: Story Intro Journey beat (9,000 KM AHEAD)
            IntroScreen storyEn = new IntroScreen(game, IntroScreen.Mode.STORY_ONLY);
            storyEn.show();
            storyEn.resize(w, h);
            stepScreen(fbo, w, h, storyEn, 27.2f, 0.1f);
            renderScreen(fbo, w, h, storyEn, DT);
            savePng(w, h, frameBuf, new File(enDir, "06_story_journey.png"));
            storyEn.dispose();

            // 07: How To Play 3-card Tutorial
            IntroScreen tutEn = new IntroScreen(game, IntroScreen.Mode.TUTORIAL_ONLY);
            tutEn.show();
            tutEn.resize(w, h);
            stepScreen(fbo, w, h, tutEn, 0.85f, DT);
            renderScreen(fbo, w, h, tutEn, DT);
            savePng(w, h, frameBuf, new File(enDir, "07_how_to_play.png"));
            tutEn.dispose();

            // 08: Japan Victory Screen
            RunStats demoStats = new RunStats(500, 9000, 10, 148, 6, 12, 84, 518f, true, 9000);
            VictoryScreen vicEn = new VictoryScreen(game, demoStats);
            vicEn.show();
            vicEn.resize(w, h);
            stepScreen(fbo, w, h, vicEn, 2.2f, DT);
            renderScreen(fbo, w, h, vicEn, DT);
            savePng(w, h, frameBuf, new File(enDir, "08_victory_japan.png"));
            vicEn.dispose();

            // ============================================================
            // CZECH (8 full localized shots)
            // ============================================================
            L10n.setCzech(true);
            game.getPrefs().setLanguage(GamePrefs.LANG_CS);

            // 01: Main Menu
            MenuScreen menuCs = new MenuScreen(game);
            menuCs.show();
            menuCs.resize(w, h);
            renderScreen(fbo, w, h, menuCs, DT);
            savePng(w, h, frameBuf, new File(csDir, "01_main_menu_cs.png"));
            menuCs.dispose();

            // 02: Gameplay Czechia
            captureGameplayShot(fbo, w, h, 0, 101L, 140, new File(csDir, "02_gameplay_czechia_cs.png"));

            // 03: Gameplay Turkey
            captureGameplayShot(fbo, w, h, 2, 202L, 110, new File(csDir, "03_gameplay_turkey_cs.png"));

            // 04: Gameplay Japan
            captureGameplayShot(fbo, w, h, 9, 909L, 117, new File(csDir, "04_gameplay_japan_cs.png"));

            // 05: Flight Atlas Map
            AlmanacScreen atlasCs = new AlmanacScreen(game);
            atlasCs.show();
            atlasCs.resize(w, h);
            stepScreen(fbo, w, h, atlasCs, 0.9f, DT);
            renderScreen(fbo, w, h, atlasCs, DT);
            savePng(w, h, frameBuf, new File(csDir, "05_flight_atlas_map_cs.png"));
            atlasCs.dispose();

            // 06: Story Intro Journey beat
            IntroScreen storyCs = new IntroScreen(game, IntroScreen.Mode.STORY_ONLY);
            storyCs.show();
            storyCs.resize(w, h);
            stepScreen(fbo, w, h, storyCs, 27.2f, 0.1f);
            renderScreen(fbo, w, h, storyCs, DT);
            savePng(w, h, frameBuf, new File(csDir, "06_story_journey_cs.png"));
            storyCs.dispose();

            // 07: How To Play 3-card Tutorial
            IntroScreen tutCs = new IntroScreen(game, IntroScreen.Mode.TUTORIAL_ONLY);
            tutCs.show();
            tutCs.resize(w, h);
            stepScreen(fbo, w, h, tutCs, 0.85f, DT);
            renderScreen(fbo, w, h, tutCs, DT);
            savePng(w, h, frameBuf, new File(csDir, "07_how_to_play_cs.png"));
            tutCs.dispose();

            // 08: Japan Victory Screen
            VictoryScreen vicCs = new VictoryScreen(game, demoStats);
            vicCs.show();
            vicCs.resize(w, h);
            stepScreen(fbo, w, h, vicCs, 2.2f, DT);
            renderScreen(fbo, w, h, vicCs, DT);
            savePng(w, h, frameBuf, new File(csDir, "08_victory_japan_cs.png"));
            vicCs.dispose();
        } finally {
            fbo.dispose();
        }
    }

    private void captureGameplayShot(FrameBuffer fbo, int w, int h, int countryIndex, long seed,
                                     int ticks, File outFile) {
        GameWorld world = new GameWorld(
                960, 720,
                JourneyConfig.createDefault(),
                new Random(seed),
                new SoundController(game.getAssets(), false),
                game.getPrefs(),
                new Runnable() { @Override public void run() {} },
                new GameWorld.VictoryListener() { @Override public void onVictory(RunStats stats) {} },
                countryIndex,
                LeaderboardService.NOOP
        );
        GameRenderer renderer = new GameRenderer(world, game.getAssets(), game.getPrefs(), 960, 720);
        renderer.resize(w, h);

        world.onPlayerTap();
        float runTime = 0f;
        float flapCooldown = 0f;
        for (int i = 0; i < ticks; i++) {
            runTime += DT;
            flapCooldown = autopilotTick(world, flapCooldown, DT);
            world.update(DT);
            if (!world.isRunning()) {
                world.restart();
                world.onPlayerTap();
                flapCooldown = 0f;
            }
        }

        renderer.prepareTransition(255, 255, 255, 0.001f);
        fbo.begin();
        Gdx.gl.glViewport(0, 0, w, h);
        renderer.render(0.01f, runTime);
        renderer.render(DT, runTime);
        readFbo(w, h, frameBuf);
        fbo.end();

        savePng(w, h, frameBuf, outFile);
        renderer.restoreFonts();
        renderer.dispose();
    }

    private float autopilotTick(GameWorld world, float flapCooldown, float dt) {
        flapCooldown = Math.max(0f, flapCooldown - dt);
        Lorenzo lor = world.getLorenzo();
        if (lor.getLardLevel() < 42) {
            lor.setLardLevel(78);
        }
        Cplatform[] plats = world.getScroller().getPlatforms();
        float lorX = lor.getX();
        float lorY = lor.getY();
        float lorFeet = lorY + lor.getHeight();

        Cplatform current = null;
        Cplatform target = null;
        float bestDist = Float.MAX_VALUE;
        for (Cplatform p : plats) {
            if (p.isDissolved() || p.getType() == PlatformType.FAKE) {
                continue;
            }
            if (p.getX() <= lorX + lor.getWidth() && p.getTailX() >= lorX) {
                current = p;
            }
            if (p.getTailX() > lorX + 40f) {
                float d = Math.max(0f, p.getX() - lorX);
                if (d < bestDist) {
                    bestDist = d;
                    target = p;
                }
            }
        }

        if (lor.isLanded()) {
            boolean nearEdge = current == null || (lorX + 76f >= current.getTailX());
            boolean crumbling = current != null && current.getType() == PlatformType.CRUMBLE;
            if ((nearEdge || crumbling) && flapCooldown <= 0f) {
                world.onPlayerTap();
                return 0.28f;
            }
        } else {
            float desiredY = (target != null ? target.getY() - 56f : 310f);
            boolean needLift = (lorFeet > desiredY && lor.getVelocityY() > 15f)
                    || (lorY > 455f && lor.getVelocityY() > -40f);
            if (needLift && flapCooldown <= 0f) {
                world.onPlayerTap();
                return 0.25f;
            }
        }
        return flapCooldown;
    }

    private void stepScreen(FrameBuffer fbo, int w, int h, Screen screen, float totalSec, float step) {
        fbo.begin();
        Gdx.gl.glViewport(0, 0, w, h);
        float elapsed = 0f;
        while (elapsed < totalSec) {
            float d = Math.min(step, totalSec - elapsed);
            screen.render(d);
            elapsed += d;
        }
        fbo.end();
    }

    private void renderScreen(FrameBuffer fbo, int w, int h, Screen screen, float dt) {
        fbo.begin();
        Gdx.gl.glViewport(0, 0, w, h);
        screen.render(dt);
        readFbo(w, h, frameBuf);
        fbo.end();
    }

    private void readFbo(int w, int h, byte[] dst) {
        readBuf.clear();
        Gdx.gl.glPixelStorei(GL20.GL_PACK_ALIGNMENT, 1);
        Gdx.gl.glReadPixels(0, 0, w, h, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, readBuf);
        readBuf.rewind();
        readBuf.get(dst);
    }

    private void savePng(int w, int h, byte[] bottomUpRgba, File outFile) {
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        ByteBuffer dst = pm.getPixels();
        dst.clear();
        int rowBytes = w * 4;
        for (int y = h - 1; y >= 0; y--) {
            dst.put(bottomUpRgba, y * rowBytes, rowBytes);
        }
        dst.rewind();
        PixmapIO.writePNG(Gdx.files.absolute(outFile.getAbsolutePath()), pm);
        pm.dispose();
        System.out.println("Saved: " + outFile.getAbsolutePath() + " (" + w + "x" + h + ")");
    }

    private static GamePrefs createShowcasePrefs() {
        InMemoryPrefs raw = new InMemoryPrefs();
        GamePrefs gp = new GamePrefs(raw);
        gp.setIntroPlayed(true);
        gp.setSoundEnabled(true);
        gp.setLanguage(GamePrefs.LANG_EN);
        gp.setHighScore(9000);
        gp.setFurthestCountry(9);
        gp.setFurthestFloor(500);
        gp.incrementVictories();
        gp.incrementVictories();
        gp.incrementVictories();
        int count = 0;
        for (Food.Kind k : Food.Kind.values()) {
            if (k != Food.Kind.NOTHING && count < 68) {
                gp.markFoodDiscovered(k);
                count++;
            }
        }
        return gp;
    }

    private static class CaptureGame extends LorenzoGame {
        private final GamePrefs customPrefs;
        private GameAssets customAssets;

        CaptureGame(GamePrefs customPrefs, final boolean withLeaderboards) {
            super(withLeaderboards ? new LeaderboardService() {
                @Override public boolean isSupported() { return true; }
                @Override public boolean isConfigured() { return true; }
                @Override public void signIn() {}
                @Override public void signIn(Runnable onComplete) { if (onComplete != null) onComplete.run(); }
                @Override public void submitDistanceKm(int distanceKm) {}
                @Override public void submitVictoryTimeMs(long durationMs) {}
                @Override public void loadScores(Board board, TimeSpan span, boolean forceReload, LoadCallback callback) {
                    if (callback != null) callback.onResult(LoadResult.notConfigured());
                }
                @Override public void showLeaderboards() {}
            } : LeaderboardService.NOOP, false);
            this.customPrefs = customPrefs;
        }

        void initCapture() {
            this.customAssets = new GameAssets();
        }

        @Override
        public GameAssets getAssets() {
            return customAssets;
        }

        @Override
        public GamePrefs getPrefs() {
            return customPrefs;
        }

        @Override
        public void dispose() {
            if (customAssets != null) {
                customAssets.dispose();
            }
        }
    }

    private static class InMemoryPrefs implements Preferences {
        private final Map<String, Object> map = new HashMap<String, Object>();
        @Override public Preferences putBoolean(String key, boolean val) { map.put(key, val); return this; }
        @Override public Preferences putInteger(String key, int val) { map.put(key, val); return this; }
        @Override public Preferences putLong(String key, long val) { map.put(key, val); return this; }
        @Override public Preferences putFloat(String key, float val) { map.put(key, val); return this; }
        @Override public Preferences putString(String key, String val) { map.put(key, val); return this; }
        @Override public Preferences put(Map<String, ?> vals) { map.putAll(vals); return this; }
        @Override public boolean getBoolean(String key) { return getBoolean(key, false); }
        @Override public int getInteger(String key) { return getInteger(key, 0); }
        @Override public long getLong(String key) { return getLong(key, 0L); }
        @Override public float getFloat(String key) { return getFloat(key, 0f); }
        @Override public String getString(String key) { return getString(key, ""); }
        @Override public boolean getBoolean(String key, boolean defValue) { Object v = map.get(key); return v instanceof Boolean ? (Boolean) v : defValue; }
        @Override public int getInteger(String key, int defValue) { Object v = map.get(key); return v instanceof Number ? ((Number) v).intValue() : defValue; }
        @Override public long getLong(String key, long defValue) { Object v = map.get(key); return v instanceof Number ? ((Number) v).longValue() : defValue; }
        @Override public float getFloat(String key, float defValue) { Object v = map.get(key); return v instanceof Number ? ((Number) v).floatValue() : defValue; }
        @Override public String getString(String key, String defValue) { Object v = map.get(key); return v instanceof String ? (String) v : defValue; }
        @Override public Map<String, ?> get() { return map; }
        @Override public boolean contains(String key) { return map.containsKey(key); }
        @Override public void clear() { map.clear(); }
        @Override public void remove(String key) { map.remove(key); }
        @Override public void flush() {}
    }
}
