package com.vocom.Helpers;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.BitmapFontLoader;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Animation.PlayMode;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import com.vocom.GameObjects.Food;
import com.vocom.Journey.FoodRegistry;

public class GameAssets implements Disposable {

    public static final String BUILD_VERSION = "6.3";

    private static final String TEX_VOCOM_LOGO = "data/vocomLogo.png";
    private static final String TEX_BAZINAC_LOGO = "data/bazinacLogo.png";
    private static final String TEX_GAME_LOGO = "data/gameLogo.png";
    private static final String TEX_LORENZO = "data/tex_lorenzo.png";
    private static final String TEX_LARD = "data/lard.png";
    private static final String TEX_COIN = "data/coin.png";
    private static final String TEX_FARM = "data/tex_farm.png";
    private static final String TEX_RAINBOW = "data/tex_rainbow.jpg";
    private static final String TEX_JAPAN = "data/tex_japan.jpg";
    private static final String TEX_BG = "data/tex_bg.png";
    private static final String TEX_FLIGHT_MAP = "data/flight_map.png";
    private static final String TEX_PASSPORT_ICON = "data/passport_icon.png";
    private static final String[] REGIONAL_HORIZONS = {
        "data/horizon_greece.png",
        "data/horizon_turkey.png",
        "data/horizon_georgia.png",
        "data/horizon_russia.png",
        "data/horizon_india.png",
        "data/horizon_nepal.png",
        "data/horizon_china.png",
        "data/horizon_korea.png",
        "data/horizon_japan.png"
    };
    private static final String TEX_PLATFORM = "data/tex_platform.png";
    private static final String TEX_BUTTON = "data/tex_button.png";
    private static final String TEX_BUTTON_SML = "data/tex_button_sml.png";
    private static final String TEX_BONUSES = "data/tex_bonuses.png";
    private static final String TEX_MALUSES = "data/tex_maluses.png";
    private static final String TEX_NEUTRALS = "data/tex_neutrals.png";
    private static final String TEX_SPECIALS = "data/tex_specials.png";
    private static final String TEX_REGIONAL_FOODS = "data/tex_regional_foods.png";
    private static final String REGIONAL_FOODS_MANIFEST = "data/regional_foods.txt";

    private static final String MUS_LITTLE_FAITH = "data/a_little_faith.mp3";
    private static final String MUS_BALTIC_LEVITY = "data/baltic_levity.mp3";
    private static final String MUS_AMANITA = "data/pigfair.mp3";
    private static final String MUS_BEER = "data/drunken.mp3";

    private static final String SFX_DEATH = "data/death.wav";
    private static final String SFX_FLY = "data/fly.wav";
    private static final String SFX_BONUS = "data/bonus.wav";
    private static final String SFX_MALUS = "data/malus.wav";
    private static final String SFX_JUMP = "data/sfx_jump.wav";
    private static final String SFX_LAND = "data/sfx_land.wav";
    private static final String SFX_BOUNCE = "data/sfx_bounce.wav";
    private static final String SFX_CRUMBLE = "data/sfx_crumble.wav";
    private static final String SFX_FAKE = "data/sfx_fake.wav";
    private static final String SFX_BONK = "data/sfx_bonk.wav";
    private static final String SFX_SPECIAL = "data/sfx_special.wav";
    private static final String SFX_BORDER = "data/sfx_border.wav";
    private static final String SFX_LOW_LARD = "data/sfx_low_lard.wav";
    private static final String SFX_OINK = "data/sfx_oink.wav";

    private static final String FNT_DISPLAY = "data/upheaval.fnt";
    private static final String FNT_UI = "data/ui_roboto.fnt";

    private final AssetManager manager = new AssetManager();
    private final Map<Food.Kind, TextureRegion> foodRegions = new EnumMap<Food.Kind, TextureRegion>(Food.Kind.class);
    private final Map<String, TextureRegion> horizonCache = new HashMap<String, TextureRegion>();
    private final Map<String, Music> musicCache = new HashMap<String, Music>();
    private final Set<String> knownExistingFiles = new HashSet<String>();
    private final Set<String> knownMissingFiles = new HashSet<String>();
    private final TextureRegion[] allHorizonRegions;

    public final TextureRegion vocomLogo, bazinacLogo, gameLogo;
    public final TextureRegion lorenzo, lorenzoRunFront, lorenzoRunBack, lorenzoFly1, lorenzoFly2;
    public final TextureRegion farm, rainbow, japan, bg, cplatform, flightMap, passportIcon;
    public final TextureRegion cloudLeft, cloudMid, cloudRight;
    public final TextureRegion lardEmpty, lardFull, scoreCoin;
    public final TextureRegion buttonUp, buttonDown, buttonSmallUp, buttonSmallDown;
    public final TextureRegion burger, broccoli;

    public final Animation<TextureRegion> lorenzoRunAnim, lorenzoFlyAnim;

    public final Sound death, flight, bonus, malus;
    public final Sound jumpSfx, landSfx, bounceSfx, crumbleSfx, fakeSfx, bonkSfx;
    public final Sound specialSfx, borderSfx, lowLardSfx, oinkSfx;
    public final Music balticLevity, littleFaith, amanitaMusic, beerMusic;

    public final BitmapFont fontDisplay, fontUi;

    public GameAssets() {
        loadAll();

        Texture vocomLogoTex = manager.get(TEX_VOCOM_LOGO, Texture.class);
        vocomLogoTex.setFilter(TextureFilter.Linear, TextureFilter.Linear);
        vocomLogo = new TextureRegion(vocomLogoTex, 0, 0, 442, 389);

        Texture bazinacLogoTex = manager.get(TEX_BAZINAC_LOGO, Texture.class);
        bazinacLogoTex.setFilter(TextureFilter.Linear, TextureFilter.Linear);
        bazinacLogo = new TextureRegion(bazinacLogoTex, 0, 0, 442, 389);

        Texture gameLogoTex = manager.get(TEX_GAME_LOGO, Texture.class);
        gameLogoTex.setFilter(TextureFilter.Linear, TextureFilter.Linear);
        gameLogo = flippedRegion(gameLogoTex, 0, 0, 672, 504);

        Texture lorenzoTex = manager.get(TEX_LORENZO, Texture.class);
        lorenzo = flippedRegion(lorenzoTex, 0, 0, 96, 124);
        lorenzoRunFront = flippedRegion(lorenzoTex, 96, 0, 96, 124);
        lorenzoRunBack = flippedRegion(lorenzoTex, 192, 0, 96, 124);
        lorenzoFly1 = flippedRegion(lorenzoTex, 288, 0, 96, 124);
        lorenzoFly2 = flippedRegion(lorenzoTex, 384, 0, 96, 124);

        Texture lardTex = manager.get(TEX_LARD, Texture.class);
        lardEmpty = flippedRegion(lardTex, 0, 0, 74, 120);
        lardFull = flippedRegion(lardTex, 74, 0, 74, 120);

        Texture coinTex = manager.get(TEX_COIN, Texture.class);
        scoreCoin = flippedRegion(coinTex, 0, 0, 60, 60);

        Texture farmTex = manager.get(TEX_FARM, Texture.class);
        farm = flippedRegion(farmTex, 0, 0, farmTex.getWidth(), farmTex.getHeight());

        Texture rainbowTex = manager.get(TEX_RAINBOW, Texture.class);
        rainbow = flippedRegion(rainbowTex, 0, 0, rainbowTex.getWidth(), rainbowTex.getHeight());

        Texture japanTex = manager.get(TEX_JAPAN, Texture.class);
        japan = flippedRegion(japanTex, 0, 0, japanTex.getWidth(), japanTex.getHeight());

        Texture bgTex = manager.get(TEX_BG, Texture.class);
        bg = flippedRegion(bgTex, 0, 0, bgTex.getWidth(), bgTex.getHeight());
        horizonCache.put(TEX_BG, bg);
        if (manager.isLoaded(TEX_FLIGHT_MAP, Texture.class)) {
            Texture mapTex = manager.get(TEX_FLIGHT_MAP, Texture.class);
            mapTex.setFilter(TextureFilter.Linear, TextureFilter.Linear);
            flightMap = flippedRegion(mapTex, 0, 0, mapTex.getWidth(), mapTex.getHeight());
        } else {
            flightMap = null;
        }
        if (manager.isLoaded(TEX_PASSPORT_ICON, Texture.class)) {
            Texture ppTex = manager.get(TEX_PASSPORT_ICON, Texture.class);
            ppTex.setFilter(TextureFilter.Linear, TextureFilter.Linear);
            passportIcon = flippedRegion(ppTex, 0, 0, ppTex.getWidth(), ppTex.getHeight());
        } else {
            passportIcon = null;
        }
        for (String hPath : REGIONAL_HORIZONS) {
            if (manager.isLoaded(hPath, Texture.class)) {
                Texture hTex = manager.get(hPath, Texture.class);
                hTex.setFilter(TextureFilter.Linear, TextureFilter.Linear);
                horizonCache.put(hPath, flippedRegion(hTex, 0, 0, hTex.getWidth(), hTex.getHeight()));
            }
        }
        allHorizonRegions = horizonCache.values().toArray(new TextureRegion[0]);

        Texture platformTex = manager.get(TEX_PLATFORM, Texture.class);
        cplatform = flippedRegion(platformTex, 0, 0, platformTex.getWidth(), platformTex.getHeight());
        // 3-slice cloud regions for distortion-free variable-width clouds in Y-down space
        cloudLeft = flippedRegion(platformTex, 0, 0, 40, 31);
        cloudMid = flippedRegion(platformTex, 40, 0, 95, 31);
        cloudRight = flippedRegion(platformTex, 135, 0, 40, 31);

        Texture buttonTex = manager.get(TEX_BUTTON, Texture.class);
        buttonTex.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        buttonUp = flippedRegion(buttonTex, 0, 0, 246, 50);
        buttonDown = flippedRegion(buttonTex, 0, 50, 246, 50);

        Texture buttonSmallTex = manager.get(TEX_BUTTON_SML, Texture.class);
        buttonSmallTex.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        buttonSmallUp = flippedRegion(buttonSmallTex, 0, 0, 80, 24);
        buttonSmallDown = flippedRegion(buttonSmallTex, 0, 25, 80, 24);

        Texture bonusesTex = manager.get(TEX_BONUSES, Texture.class);
        putFood(Food.Kind.BEEF, bonusesTex, 0, 0);
        burger = putFood(Food.Kind.BURGER, bonusesTex, 75, 0);
        putFood(Food.Kind.CAKE, bonusesTex, 150, 0);
        putFood(Food.Kind.FRIES, bonusesTex, 225, 0);
        putFood(Food.Kind.GUMMI, bonusesTex, 300, 0);
        putFood(Food.Kind.CHICKEN, bonusesTex, 0, 75);
        putFood(Food.Kind.CHOCO, bonusesTex, 75, 75);
        putFood(Food.Kind.PIZZA, bonusesTex, 150, 75);
        putFood(Food.Kind.SALAMI, bonusesTex, 225, 75);
        putFood(Food.Kind.WURST, bonusesTex, 300, 75);

        Texture malusesTex = manager.get(TEX_MALUSES, Texture.class);
        putFood(Food.Kind.APPLE, malusesTex, 0, 0);
        broccoli = putFood(Food.Kind.BROCCOLI, malusesTex, 75, 0);
        putFood(Food.Kind.CABBAGE, malusesTex, 150, 0);
        putFood(Food.Kind.CARROT, malusesTex, 225, 0);
        putFood(Food.Kind.GARLIC, malusesTex, 300, 0);
        putFood(Food.Kind.ONION, malusesTex, 0, 75);
        putFood(Food.Kind.ORANGE, malusesTex, 75, 75);
        putFood(Food.Kind.PEAR, malusesTex, 150, 75);
        putFood(Food.Kind.RADDISH, malusesTex, 225, 75);
        putFood(Food.Kind.TOMATO, malusesTex, 300, 75);

        Texture neutralsTex = manager.get(TEX_NEUTRALS, Texture.class);
        putFood(Food.Kind.ALMOND, neutralsTex, 0, 0);
        putFood(Food.Kind.BOLETUS, neutralsTex, 75, 0);
        putFood(Food.Kind.BREAD, neutralsTex, 150, 0);
        putFood(Food.Kind.EGGS, neutralsTex, 225, 0);
        putFood(Food.Kind.FISH, neutralsTex, 300, 0);
        putFood(Food.Kind.CHEESE, neutralsTex, 0, 75);
        putFood(Food.Kind.POTATO, neutralsTex, 75, 75);
        putFood(Food.Kind.RICE, neutralsTex, 150, 75);
        putFood(Food.Kind.SPAGHETTI, neutralsTex, 225, 75);
        putFood(Food.Kind.SUSHI, neutralsTex, 300, 75);

        Texture specialsTex = manager.get(TEX_SPECIALS, Texture.class);
        putFood(Food.Kind.AMANITA, specialsTex, 0, 0);
        putFood(Food.Kind.BEER, specialsTex, 75, 0);

        loadRegionalFoods();

        TextureRegion[] lorenzoRun = { lorenzoRunFront, lorenzo, lorenzoRunBack };
        lorenzoRunAnim = new Animation<TextureRegion>(0.06f, lorenzoRun);
        lorenzoRunAnim.setPlayMode(PlayMode.LOOP_PINGPONG);

        TextureRegion[] lorenzoFly = { lorenzo, lorenzoFly1, lorenzoFly2 };
        lorenzoFlyAnim = new Animation<TextureRegion>(0.06f, lorenzoFly);
        lorenzoFlyAnim.setPlayMode(PlayMode.LOOP_PINGPONG);

        littleFaith = manager.get(MUS_LITTLE_FAITH, Music.class);
        balticLevity = manager.get(MUS_BALTIC_LEVITY, Music.class);
        amanitaMusic = manager.get(MUS_AMANITA, Music.class);
        beerMusic = manager.get(MUS_BEER, Music.class);
        musicCache.put(MUS_BALTIC_LEVITY, balticLevity);

        death = manager.get(SFX_DEATH, Sound.class);
        flight = manager.get(SFX_FLY, Sound.class);
        bonus = manager.get(SFX_BONUS, Sound.class);
        malus = manager.get(SFX_MALUS, Sound.class);
        jumpSfx = getSoundOrFallback(SFX_JUMP, flight);
        landSfx = getSoundOrFallback(SFX_LAND, bonus);
        bounceSfx = getSoundOrFallback(SFX_BOUNCE, flight);
        crumbleSfx = getSoundOrFallback(SFX_CRUMBLE, malus);
        fakeSfx = getSoundOrFallback(SFX_FAKE, malus);
        bonkSfx = getSoundOrFallback(SFX_BONK, malus);
        specialSfx = getSoundOrFallback(SFX_SPECIAL, bonus);
        borderSfx = getSoundOrFallback(SFX_BORDER, bonus);
        lowLardSfx = getSoundOrFallback(SFX_LOW_LARD, malus);
        oinkSfx = getSoundOrFallback(SFX_OINK, bonus);

        fontDisplay = manager.get(FNT_DISPLAY, BitmapFont.class);
        fontUi = manager.get(FNT_UI, BitmapFont.class);
        fontDisplay.getRegion().getTexture().setFilter(TextureFilter.Linear, TextureFilter.Linear);
        fontUi.getRegion().getTexture().setFilter(TextureFilter.Linear, TextureFilter.Linear);
        fontDisplay.setUseIntegerPositions(false);
        fontUi.setUseIntegerPositions(false);
    }

    private void loadAll() {
        manager.load(TEX_VOCOM_LOGO, Texture.class);
        manager.load(TEX_BAZINAC_LOGO, Texture.class);
        manager.load(TEX_GAME_LOGO, Texture.class);
        manager.load(TEX_LORENZO, Texture.class);
        manager.load(TEX_LARD, Texture.class);
        manager.load(TEX_COIN, Texture.class);
        manager.load(TEX_FARM, Texture.class);
        manager.load(TEX_RAINBOW, Texture.class);
        manager.load(TEX_JAPAN, Texture.class);
        manager.load(TEX_BG, Texture.class);
        if (Gdx.files != null && Gdx.files.internal(TEX_FLIGHT_MAP).exists()) {
            manager.load(TEX_FLIGHT_MAP, Texture.class);
        }
        if (Gdx.files != null && Gdx.files.internal(TEX_PASSPORT_ICON).exists()) {
            manager.load(TEX_PASSPORT_ICON, Texture.class);
        }
        if (Gdx.files != null) {
            for (String hPath : REGIONAL_HORIZONS) {
                if (Gdx.files.internal(hPath).exists()) {
                    manager.load(hPath, Texture.class);
                }
            }
        }
        manager.load(TEX_PLATFORM, Texture.class);
        manager.load(TEX_BUTTON, Texture.class);
        manager.load(TEX_BUTTON_SML, Texture.class);
        manager.load(TEX_BONUSES, Texture.class);
        manager.load(TEX_MALUSES, Texture.class);
        manager.load(TEX_NEUTRALS, Texture.class);
        manager.load(TEX_SPECIALS, Texture.class);

        manager.load(MUS_LITTLE_FAITH, Music.class);
        manager.load(MUS_BALTIC_LEVITY, Music.class);
        manager.load(MUS_AMANITA, Music.class);
        manager.load(MUS_BEER, Music.class);

        manager.load(SFX_DEATH, Sound.class);
        manager.load(SFX_FLY, Sound.class);
        manager.load(SFX_BONUS, Sound.class);
        manager.load(SFX_MALUS, Sound.class);
        loadSoundIfExists(SFX_JUMP);
        loadSoundIfExists(SFX_LAND);
        loadSoundIfExists(SFX_BOUNCE);
        loadSoundIfExists(SFX_CRUMBLE);
        loadSoundIfExists(SFX_FAKE);
        loadSoundIfExists(SFX_BONK);
        loadSoundIfExists(SFX_SPECIAL);
        loadSoundIfExists(SFX_BORDER);
        loadSoundIfExists(SFX_LOW_LARD);
        loadSoundIfExists(SFX_OINK);

        BitmapFontLoader.BitmapFontParameter flippedParam = new BitmapFontLoader.BitmapFontParameter();
        flippedParam.flip = true;
        manager.load(FNT_DISPLAY, BitmapFont.class, flippedParam);
        manager.load(FNT_UI, BitmapFont.class, flippedParam);

        manager.finishLoading();
    }

    private void loadSoundIfExists(String path) {
        if (Gdx.files != null && Gdx.files.internal(path).exists()) {
            manager.load(path, Sound.class);
        }
    }

    private Sound getSoundOrFallback(String path, Sound fallback) {
        if (manager.isLoaded(path, Sound.class)) {
            return manager.get(path, Sound.class);
        }
        return fallback;
    }

    private TextureRegion flippedRegion(Texture texture, int x, int y, int width, int height) {
        TextureRegion region = new TextureRegion(texture, x, y, width, height);
        region.flip(false, true);
        return region;
    }

    private TextureRegion putFood(Food.Kind kind, Texture texture, int x, int y) {
        TextureRegion region = flippedRegion(texture, x, y, 75, 75);
        foodRegions.put(kind, region);
        return region;
    }

    private void loadRegionalFoods() {
        if (Gdx.files == null) {
            return;
        }
        FileHandle texHandle = Gdx.files.internal(TEX_REGIONAL_FOODS);
        FileHandle manifestHandle = Gdx.files.internal(REGIONAL_FOODS_MANIFEST);
        if (!texHandle.exists() || !manifestHandle.exists()) {
            return;
        }
        manager.load(TEX_REGIONAL_FOODS, Texture.class);
        manager.finishLoadingAsset(TEX_REGIONAL_FOODS);
        Texture regionalTex = manager.get(TEX_REGIONAL_FOODS, Texture.class);
        regionalTex.setFilter(TextureFilter.Linear, TextureFilter.Linear);

        String manifestText = manifestHandle.readString("UTF-8");
        String[] lines = manifestText.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            String[] parts = trimmed.split(",");
            if (parts.length < 5) {
                continue;
            }
            try {
                Food.Kind kind = Food.Kind.valueOf(parts[0].trim());
                int x = Integer.parseInt(parts[1].trim());
                int y = Integer.parseInt(parts[2].trim());
                int w = Integer.parseInt(parts[3].trim());
                int h = Integer.parseInt(parts[4].trim());
                if (w > 0 && h > 0 && x >= 0 && y >= 0
                        && x + w <= regionalTex.getWidth()
                        && y + h <= regionalTex.getHeight()) {
                    foodRegions.put(kind, flippedRegion(regionalTex, x, y, w, h));
                }
            } catch (IllegalArgumentException ignored) {
                // Skip unknown Food.Kind names or malformed coordinate entries cleanly.
            }
        }
    }

    private boolean internalFileExists(String path) {
        if (path == null || path.isEmpty() || Gdx.files == null) {
            return false;
        }
        if (knownExistingFiles.contains(path)) {
            return true;
        }
        if (knownMissingFiles.contains(path)) {
            return false;
        }
        if (Gdx.files.internal(path).exists()) {
            knownExistingFiles.add(path);
            return true;
        }
        knownMissingFiles.add(path);
        return false;
    }

    public TextureRegion[] getAllHorizonRegions() {
        return allHorizonRegions;
    }

    public boolean isMusicReady(String musicPath) {
        if (musicPath == null || musicPath.isEmpty() || Gdx.files == null) {
            return true;
        }
        if (musicCache.containsKey(musicPath) || manager.isLoaded(musicPath, Music.class)) {
            return true;
        }
        return !internalFileExists(musicPath);
    }

    public void preloadMusicAsync(String musicPath) {
        if (musicPath == null || musicPath.isEmpty() || Gdx.files == null) {
            return;
        }
        if (musicCache.containsKey(musicPath) || manager.isLoaded(musicPath, Music.class) || manager.contains(musicPath)) {
            return;
        }
        if (internalFileExists(musicPath)) {
            manager.load(musicPath, Music.class);
        }
    }

    public Music peekLoadedMusic(String musicPath) {
        if (musicPath == null || musicPath.isEmpty()) {
            return null;
        }
        Music cached = musicCache.get(musicPath);
        if (cached != null) {
            return cached;
        }
        if (manager.isLoaded(musicPath, Music.class)) {
            return manager.get(musicPath, Music.class);
        }
        return null;
    }

    public void unloadMusicIfUnused(String musicPath) {
        if (musicPath == null || musicPath.isEmpty()) {
            return;
        }
        if (MUS_BALTIC_LEVITY.equals(musicPath)
                || MUS_LITTLE_FAITH.equals(musicPath)
                || MUS_AMANITA.equals(musicPath)
                || MUS_BEER.equals(musicPath)) {
            return;
        }
        musicCache.remove(musicPath);
        if (manager.isLoaded(musicPath, Music.class)) {
            manager.unload(musicPath);
        }
    }

    public void updateAsyncLoading() {
        if (!manager.isFinished()) {
            manager.update();
        }
    }

    public Music getCountryMusic(String musicPath) {
        return getMusicOrFallback(musicPath, balticLevity);
    }

    public Music getSpecialMusic(String musicPath) {
        return getMusicOrFallback(musicPath, beerMusic);
    }

    private Music getMusicOrFallback(String musicPath, Music fallback) {
        if (musicPath == null || musicPath.isEmpty()) {
            return fallback;
        }
        Music cached = musicCache.get(musicPath);
        if (cached != null) {
            return cached;
        }
        if (manager.isLoaded(musicPath, Music.class)) {
            Music loaded = manager.get(musicPath, Music.class);
            musicCache.put(musicPath, loaded);
            return loaded;
        }
        if (Gdx.files != null && internalFileExists(musicPath)) {
            if (!manager.contains(musicPath)) {
                manager.load(musicPath, Music.class);
            }
            manager.finishLoadingAsset(musicPath);
            Music loaded = manager.get(musicPath, Music.class);
            musicCache.put(musicPath, loaded);
            return loaded;
        }
        musicCache.put(musicPath, fallback);
        return fallback;
    }

    public TextureRegion getFoodRegion(Food.Kind kind) {
        TextureRegion region = foodRegions.get(kind);
        if (region != null) {
            return region;
        }
        Food.Kind fallback = FoodRegistry.get(kind).fallbackKind;
        return foodRegions.get(fallback);
    }

    public TextureRegion getHorizonRegion(String horizonPath) {
        if (horizonPath == null || horizonPath.isEmpty()) {
            return bg;
        }
        TextureRegion cached = horizonCache.get(horizonPath);
        if (cached != null) {
            return cached;
        }
        FileHandle handle = Gdx.files.internal(horizonPath);
        if (handle.exists()) {
            manager.load(horizonPath, Texture.class);
            manager.finishLoadingAsset(horizonPath);
            Texture tex = manager.get(horizonPath, Texture.class);
            TextureRegion region = flippedRegion(tex, 0, 0, tex.getWidth(), tex.getHeight());
            horizonCache.put(horizonPath, region);
            return region;
        }
        horizonCache.put(horizonPath, bg);
        return bg;
    }

    @Override
    public void dispose() {
        manager.dispose();
    }

}
