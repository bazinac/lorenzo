import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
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
import com.vocom.Journey.JourneyConfig;
import com.vocom.Journey.RunStats;
import com.vocom.Lorenzo.LorenzoGame;
import com.vocom.Screens.AlmanacScreen;
import com.vocom.Screens.IntroScreen;
import com.vocom.Screens.MenuScreen;
import com.vocom.Screens.VictoryScreen;

/**
 * Offscreen 1920x1080 libGDX store asset & promo video frame capturer.
 * Renders 100% real game screens and live autopilot gameplay to an OpenGL FBO,
 * saves crisp 16:9 PNG screenshots, and streams 30fps RGBA frames into the
 * native Swift AVFoundation encoder.
 */
public class CaptureGameAssets extends ApplicationAdapter {

    private static final int W = 1920;
    private static final int H = 1080;
    private static final float DT = 1f / 30f;

    private final File outRoot;
    private final String encoderBin;
    private final File repoRoot;

    private FrameBuffer fbo;
    private ByteBuffer readBuf;
    private byte[] frameA;
    private byte[] frameB;
    private byte[] blendBuf;
    private byte[] lastSceneTail;

    private Process encoderProc;
    private OutputStream encoderOut;

    private CaptureGame game;

    public CaptureGameAssets(File repoRoot, File outRoot, String encoderBin) {
        this.repoRoot = repoRoot;
        this.outRoot = outRoot;
        this.encoderBin = encoderBin;
    }

    public static void main(String[] args) {
        File repoRoot = new File(args[0]);
        File outRoot = new File(args[1]);
        String encoderBin = args[2];

        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Lorenzo Store Capture");
        config.setWindowedMode(640, 360);
        config.setInitialVisible(false);
        config.setHdpiMode(HdpiMode.Pixels);
        config.disableAudio(true);
        new Lwjgl3Application(new CaptureGameAssets(repoRoot, outRoot, encoderBin), config);
    }

    @Override
    public void create() {
        try {
            runCapture();
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        } finally {
            if (fbo != null) {
                fbo.dispose();
            }
            if (game != null) {
                game.dispose();
            }
        }
        Gdx.app.exit();
    }

    private void runCapture() throws Exception {
        File shotsEn = new File(outRoot, "screenshots");
        File shotsCs = new File(outRoot, "screenshots_cs");
        shotsEn.mkdirs();
        shotsCs.mkdirs();

        fbo = new FrameBuffer(Pixmap.Format.RGBA8888, W, H, false);
        int byteCount = W * H * 4;
        readBuf = BufferUtils.newByteBuffer(byteCount);
        frameA = new byte[byteCount];
        frameB = new byte[byteCount];
        blendBuf = new byte[byteCount];

        // Start Swift hardware H.264 encoder + soundtrack muxer
        File mp4Out = new File(outRoot, "lorenzo_promo_1080p.mp4");
        ProcessBuilder pb = new ProcessBuilder(
                encoderBin,
                "--width", String.valueOf(W),
                "--height", String.valueOf(H),
                "--fps", "30",
                "--out", mp4Out.getAbsolutePath(),
                "--audio-intro", new File(repoRoot, "android/assets/data/a_little_faith.mp3").getAbsolutePath(),
                "--audio-main", new File(repoRoot, "android/assets/data/baltic_levity.mp3").getAbsolutePath(),
                "--audio-finale", new File(repoRoot, "android/assets/data/music_japan.mp3").getAbsolutePath(),
                "--intro-sec", "6.0",
                "--main-end-sec", "24.5"
        );
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        encoderProc = pb.start();
        encoderOut = new BufferedOutputStream(encoderProc.getOutputStream(), 1 << 20);

        game = new CaptureGame(createShowcasePrefs());
        game.initCapture();
        L10n.setCzech(false);

        // ============================================================
        // 1. STATIC SCREENSHOTS (EN + CS)
        // ============================================================

        // 01: Main Menu (EN)
        MenuScreen menuEn = new MenuScreen(game);
        menuEn.show();
        menuEn.resize(W, H);
        renderScreenToBuf(menuEn, DT, frameA);
        savePng(frameA, new File(shotsEn, "01_main_menu.png"));
        menuEn.dispose();

        // 02: Story Intro (9,000 KM AHEAD beat — iconic Eurasia journey frame)
        IntroScreen introShot = new IntroScreen(game, IntroScreen.Mode.STORY_ONLY);
        introShot.show();
        introShot.resize(W, H);
        // Advance past beats 0..3 (6.8 + 6.8 + 5.6 + 5.6 = 24.8s) into BEAT_JOURNEY + 2.4s
        stepScreen(introShot, 27.2f, 0.1f);
        renderScreenToBuf(introShot, DT, frameA);
        savePng(frameA, new File(shotsEn, "02_story_journey.png"));
        introShot.dispose();

        // 07: How To Play visual 3-panel tutorial
        IntroScreen tutShot = new IntroScreen(game, IntroScreen.Mode.TUTORIAL_ONLY);
        tutShot.show();
        tutShot.resize(W, H);
        stepScreen(tutShot, 0.85f, DT);
        renderScreenToBuf(tutShot, DT, frameA);
        savePng(frameA, new File(shotsEn, "07_how_to_play.png"));
        tutShot.dispose();

        // 06: Flight Atlas Almanac (EN)
        AlmanacScreen atlasEn = new AlmanacScreen(game);
        atlasEn.show();
        atlasEn.resize(W, H);
        stepScreen(atlasEn, 0.9f, DT);
        renderScreenToBuf(atlasEn, DT, frameA);
        savePng(frameA, new File(shotsEn, "06_flight_atlas.png"));
        atlasEn.dispose();

        // 08: Japan Victory Screen (Mt. Fuji arrival beat + Certificate)
        RunStats demoStats = new RunStats(500, 9000, 10, 148, 6, 12, 84, 518f, true, 9000);
        VictoryScreen vicShot = new VictoryScreen(game, demoStats);
        vicShot.show();
        vicShot.resize(W, H);
        stepScreen(vicShot, 2.2f, DT);
        renderScreenToBuf(vicShot, DT, frameA);
        savePng(frameA, new File(shotsEn, "08_victory_japan.png"));
        vicShot.dispose();

        // Czech localized screenshots
        L10n.setCzech(true);
        game.getPrefs().setLanguage(GamePrefs.LANG_CS);
        MenuScreen menuCs = new MenuScreen(game);
        menuCs.show();
        menuCs.resize(W, H);
        renderScreenToBuf(menuCs, DT, frameA);
        savePng(frameA, new File(shotsCs, "01_main_menu_cs.png"));
        menuCs.dispose();

        AlmanacScreen atlasCs = new AlmanacScreen(game);
        atlasCs.show();
        atlasCs.resize(W, H);
        stepScreen(atlasCs, 0.9f, DT);
        renderScreenToBuf(atlasCs, DT, frameA);
        savePng(frameA, new File(shotsCs, "02_flight_atlas_cs.png"));
        atlasCs.dispose();

        // Restore English for promo video + gameplay captures
        L10n.setCzech(false);
        game.getPrefs().setLanguage(GamePrefs.LANG_EN);

        // ============================================================
        // 2. LIVE GAMEPLAY SCREENSHOTS + 32.5s 1080p 30FPS PROMO VIDEO
        // ============================================================

        // Scene 1 (0.0s - 6.0s): Story Intro highlights (Lety Farm -> Escape Dawn -> 9,000 KM)
        IntroScreen vidIntro = new IntroScreen(game, IntroScreen.Mode.STORY_ONLY);
        vidIntro.show();
        vidIntro.resize(W, H);
        // Beat 0: Lety Farm (2.0s = 60 frames)
        stepScreen(vidIntro, 0.8f, DT);
        recordScreenClip(vidIntro, 60, 0);
        // Jump to Beat 3: Dawn Escape (2.0s = 60 frames)
        stepScreen(vidIntro, 18.8f, 0.1f);
        recordScreenClip(vidIntro, 60, 10);
        // Jump to Beat 4: 9,000 KM Eurasia Route (2.0s = 60 frames)
        stepScreen(vidIntro, 4.8f, 0.1f);
        recordScreenClip(vidIntro, 60, 10);
        vidIntro.dispose();

        // Scene 2 (6.0s - 12.0s): Live Gameplay — Czechia (save 03_gameplay_czechia.png mid-clip!)
        recordGameplayClip(0, 101L, 180, 12, new File(shotsEn, "03_gameplay_czechia.png"), 95);

        // Scene 3 (12.0s - 16.0s): Live Gameplay — Turkey (Istanbul horizon, save 04_gameplay_turkey.png!)
        recordGameplayClip(2, 202L, 120, 10, new File(shotsEn, "04_gameplay_turkey.png"), 65);

        // Scene 4 (16.0s - 20.5s): Live Gameplay — Japan (Mt. Fuji horizon, save 05_gameplay_japan.png!)
        recordGameplayClip(9, 909L, 135, 10, new File(shotsEn, "05_gameplay_japan.png"), 72);

        // Scene 5 (20.5s - 24.5s): Flight Atlas Almanac (4.0s = 120 frames)
        AlmanacScreen vidAtlas = new AlmanacScreen(game);
        vidAtlas.show();
        vidAtlas.resize(W, H);
        recordScreenClip(vidAtlas, 120, 12);
        vidAtlas.dispose();

        // Scene 6 (24.5s - 29.0s): Japan Victory Finale (Arrival -> Piggy Paradise -> Certificate, 4.5s = 135 frames)
        VictoryScreen vidVic = new VictoryScreen(game, demoStats);
        vidVic.show();
        vidVic.resize(W, H);
        stepScreen(vidVic, 0.6f, DT);
        recordScreenClip(vidVic, 75, 12);
        // Fast-forward to Victory Certificate summary beat (2.0s = 60 frames)
        stepScreen(vidVic, 10.5f, 0.1f);
        recordScreenClip(vidVic, 60, 12);
        vidVic.dispose();

        // Scene 7 (29.0s - 32.0s): Main Menu closing hero beat (3.0s = 90 frames)
        MenuScreen vidEnd = new MenuScreen(game);
        vidEnd.show();
        vidEnd.resize(W, H);
        recordScreenClip(vidEnd, 90, 14);
        vidEnd.dispose();

        encoderOut.flush();
        encoderOut.close();
        int exit = encoderProc.waitFor();
        if (exit != 0) {
            throw new RuntimeException("encode_promo exited with code " + exit);
        }
        System.out.println("ALL STORE ASSETS AND PROMO VIDEO CAPTURED SUCCESSFULLY!");
    }

    private void recordScreenClip(Screen screen, int frames, int xfadeFrames) throws IOException {
        for (int i = 0; i < frames; i++) {
            renderScreenToBuf(screen, DT, frameA);
            emitVideoFrame(frameA, i < xfadeFrames ? (i + 1f) / (xfadeFrames + 1f) : 1f);
        }
        rememberTail(frameA);
    }

    private void recordGameplayClip(int countryIndex, long seed, int frames, int xfadeFrames,
                                    File screenshotFile, int screenshotFrame) throws IOException {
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
        renderer.resize(W, H);

        // Start run and warm up 1.5s so banner & first clouds are in active flight
        world.onPlayerTap();
        float runTime = 0f;
        float flapCooldown = 0f;
        for (int w = 0; w < 45; w++) {
            runTime += DT;
            flapCooldown = autopilotTick(world, flapCooldown, DT);
            world.update(DT);
            if (!world.isRunning()) {
                world.restart();
                world.onPlayerTap();
            }
        }

        for (int i = 0; i < frames; i++) {
            runTime += DT;
            flapCooldown = autopilotTick(world, flapCooldown, DT);
            world.update(DT);
            if (!world.isRunning()) {
                world.restart();
                world.onPlayerTap();
                flapCooldown = 0f;
            }
            fbo.begin();
            Gdx.gl.glViewport(0, 0, W, H);
            renderer.render(DT, runTime);
            readFbo(frameA);
            fbo.end();

            if (screenshotFile != null && i == screenshotFrame) {
                savePng(frameA, screenshotFile);
            }
            emitVideoFrame(frameA, i < xfadeFrames ? (i + 1f) / (xfadeFrames + 1f) : 1f);
        }
        rememberTail(frameA);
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

        // Find current platform and nearest solid platform ahead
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

    private void stepScreen(Screen screen, float totalSec, float step) {
        fbo.begin();
        Gdx.gl.glViewport(0, 0, W, H);
        float elapsed = 0f;
        while (elapsed < totalSec) {
            float d = Math.min(step, totalSec - elapsed);
            screen.render(d);
            elapsed += d;
        }
        fbo.end();
    }

    private void renderScreenToBuf(Screen screen, float dt, byte[] dst) {
        fbo.begin();
        Gdx.gl.glViewport(0, 0, W, H);
        screen.render(dt);
        readFbo(dst);
        fbo.end();
    }

    private void readFbo(byte[] dst) {
        readBuf.clear();
        Gdx.gl.glPixelStorei(GL20.GL_PACK_ALIGNMENT, 1);
        Gdx.gl.glReadPixels(0, 0, W, H, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, readBuf);
        readBuf.rewind();
        readBuf.get(dst);
    }

    private void emitVideoFrame(byte[] current, float alpha) throws IOException {
        if (lastSceneTail != null && alpha < 0.999f) {
            int a256 = Math.round(alpha * 256f);
            int inv = 256 - a256;
            for (int i = 0; i < current.length; i += 4) {
                blendBuf[i]     = (byte) (((lastSceneTail[i] & 0xFF) * inv + (current[i] & 0xFF) * a256) >> 8);
                blendBuf[i + 1] = (byte) (((lastSceneTail[i + 1] & 0xFF) * inv + (current[i + 1] & 0xFF) * a256) >> 8);
                blendBuf[i + 2] = (byte) (((lastSceneTail[i + 2] & 0xFF) * inv + (current[i + 2] & 0xFF) * a256) >> 8);
                blendBuf[i + 3] = (byte) 255;
            }
            encoderOut.write(blendBuf);
        } else {
            encoderOut.write(current);
        }
    }

    private void rememberTail(byte[] src) {
        if (lastSceneTail == null) {
            lastSceneTail = new byte[src.length];
        }
        System.arraycopy(src, 0, lastSceneTail, 0, src.length);
    }

    private void savePng(byte[] bottomUpRgba, File outFile) {
        Pixmap pm = new Pixmap(W, H, Pixmap.Format.RGBA8888);
        ByteBuffer dst = pm.getPixels();
        dst.clear();
        int rowBytes = W * 4;
        for (int y = H - 1; y >= 0; y--) {
            dst.put(bottomUpRgba, y * rowBytes, rowBytes);
        }
        dst.rewind();
        PixmapIO.writePNG(Gdx.files.absolute(outFile.getAbsolutePath()), pm);
        pm.dispose();
        System.out.println("Saved screenshot: " + outFile.getAbsolutePath());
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

        CaptureGame(GamePrefs customPrefs) {
            super(new LeaderboardService() {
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
            }, false);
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
