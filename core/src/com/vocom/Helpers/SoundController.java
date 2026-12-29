package com.vocom.Helpers;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;

public class SoundController implements GameAudio {

    private static final float VOLUME_SEND_THRESHOLD = 0.015f;
    private static final float ANDROID_BORDER_START_DELAY = 0.14f;

    private static final ExecutorService ANDROID_MUSIC_EXECUTOR = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "lorenzo-music-worker");
            t.setDaemon(true);
            return t;
        }
    });

    private final GameAssets assets;
    private final boolean soundEnabled;

    private Music activeCountryMusic;
    private Music activeSpecialMusic;
    private Music fadingOutMusic;
    private Music pendingCountryMusic;
    private String pendingLoadCrossfadePath = null;
    private float pendingLoadFadeSeconds = 0f;
    private String pendingSpecialMusicPath = null;
    private boolean activeCountryStarted = true;
    private float pendingStartDelay = 0f;

    private float fadeElapsed = 0f;
    private float fadeDuration = 0f;
    private float fadeInStartVolume = 0f;
    private float fadingOutStartVolume = 1f;
    private float activeCountryVolume = 1f;
    private float fadingOutVolume = 0f;
    private float lastSentActiveVol = -1f;
    private float lastSentFadeOutVol = -1f;

    // Logical playback state kept strictly on GL thread to avoid Android MediaPlayer Binder IPC stalls
    private boolean countryPlaying = false;
    private boolean fadingOutPlaying = false;
    private boolean beerActive = false;
    private boolean amanitaActive = false;
    private boolean customSpecialActive = false;
    private boolean littleFaithPlaying = false;
    private boolean appPaused = false;
    private boolean pausedCountryMusic = false;
    private boolean pausedFadingOutMusic = false;
    private boolean pausedSpecialMusic = false;
    private boolean pausedBeerMusic = false;
    private boolean pausedAmanitaMusic = false;
    private boolean pausedLittleFaith = false;

    private final AtomicBoolean volumeTaskQueued = new AtomicBoolean(false);
    private volatile Music volTargetActive;
    private volatile float volTargetActiveVal;
    private volatile Music volTargetFadeOut;
    private volatile float volTargetFadeOutVal;

    public SoundController(GameAssets assets, boolean soundEnabled) {
        this.assets = assets;
        this.soundEnabled = soundEnabled;
        this.activeCountryMusic = assets.balticLevity;
    }

    private static boolean isAndroid() {
        return Gdx.app != null && Gdx.app.getType() == Application.ApplicationType.Android;
    }

    private static void dispatchMusic(final Runnable task) {
        if (isAndroid()) {
            ANDROID_MUSIC_EXECUTOR.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        task.run();
                    } catch (Throwable ignored) {
                        // Guard worker thread against OEM MediaPlayer illegal state exceptions
                    }
                }
            });
        } else {
            try {
                task.run();
            } catch (Throwable ignored) {
            }
        }
    }

    private boolean isSpecialMusicActive() {
        return beerActive || amanitaActive || customSpecialActive;
    }

    private static float clamp01(float value) {
        if (value < 0f) {
            return 0f;
        }
        if (value > 1f) {
            return 1f;
        }
        return value;
    }

    private void clearVolTarget(Music music) {
        if (music == null) {
            return;
        }
        if (volTargetActive == music) {
            volTargetActive = null;
        }
        if (volTargetFadeOut == music) {
            volTargetFadeOut = null;
        }
    }

    private void queueVolumeUpdate(Music active, float activeVol, Music fadeOut, float fadeOutVol) {
        volTargetActive = active;
        volTargetActiveVal = activeVol;
        volTargetFadeOut = fadeOut;
        volTargetFadeOutVal = fadeOutVol;
        if (!isAndroid()) {
            applyQueuedVolumes();
            return;
        }
        if (volumeTaskQueued.compareAndSet(false, true)) {
            dispatchMusic(new Runnable() {
                @Override
                public void run() {
                    volumeTaskQueued.set(false);
                    applyQueuedVolumes();
                }
            });
        }
    }

    private void applyQueuedVolumes() {
        Music a = volTargetActive;
        float av = volTargetActiveVal;
        Music f = volTargetFadeOut;
        float fv = volTargetFadeOutVal;
        if (a != null) {
            a.setVolume(av);
        }
        if (f != null) {
            f.setVolume(fv);
        }
    }

    private void stopAndResetMusic(final Music music) {
        if (music == null) {
            return;
        }
        clearVolTarget(music);
        dispatchMusic(new Runnable() {
            @Override
            public void run() {
                if (isAndroid()) {
                    if (music.isPlaying()) {
                        music.pause();
                    }
                    music.setPosition(0f);
                    music.setLooping(false);
                    music.setVolume(1f);
                } else {
                    music.setLooping(false);
                    music.stop();
                    music.setVolume(1f);
                }
            }
        });
    }

    private void startMusicOnWorker(final Music music, final float volume, final boolean looping) {
        if (music == null) {
            return;
        }
        clearVolTarget(music);
        dispatchMusic(new Runnable() {
            @Override
            public void run() {
                music.setLooping(looping);
                music.setVolume(volume);
                if (!music.isPlaying()) {
                    music.play();
                }
            }
        });
    }

    private void pauseMusicOnWorker(final Music music, final boolean resetVolume) {
        if (music == null) {
            return;
        }
        clearVolTarget(music);
        dispatchMusic(new Runnable() {
            @Override
            public void run() {
                if (resetVolume) {
                    music.setVolume(1f);
                }
                if (music.isPlaying()) {
                    music.pause();
                }
            }
        });
    }

    private void resumeMusicOnWorker(final Music music) {
        if (music == null) {
            return;
        }
        dispatchMusic(new Runnable() {
            @Override
            public void run() {
                if (!music.isPlaying()) {
                    music.play();
                }
            }
        });
    }

    private void clearFadeState() {
        stopAndResetMusic(fadingOutMusic);
        fadingOutMusic = null;
        fadingOutPlaying = false;
        fadingOutVolume = 0f;
        pendingLoadCrossfadePath = null;
        pendingLoadFadeSeconds = 0f;
        activeCountryStarted = true;
        pendingStartDelay = 0f;
        fadeElapsed = 0f;
        fadeDuration = 0f;
        fadeInStartVolume = 0f;
        fadingOutStartVolume = 1f;
        lastSentActiveVol = -1f;
        lastSentFadeOutVol = -1f;
    }

    private void pauseCountryMusicForSpecial() {
        clearFadeState();
        if (activeCountryMusic != null && countryPlaying) {
            activeCountryVolume = 1f;
            pauseMusicOnWorker(activeCountryMusic, true);
        }
    }

    private void clearPausedFlags() {
        pausedCountryMusic = false;
        pausedFadingOutMusic = false;
        pausedSpecialMusic = false;
        pausedBeerMusic = false;
        pausedAmanitaMusic = false;
        pausedLittleFaith = false;
    }

    @Override
    public void pauseAllMusic() {
        appPaused = true;
        clearPausedFlags();
        if (activeCountryMusic != null && countryPlaying) {
            pausedCountryMusic = true;
            countryPlaying = false;
            pauseMusicOnWorker(activeCountryMusic, false);
        }
        if (fadingOutMusic != null && fadingOutPlaying) {
            pausedFadingOutMusic = true;
            fadingOutPlaying = false;
            pauseMusicOnWorker(fadingOutMusic, false);
        }
        if (activeSpecialMusic != null && customSpecialActive) {
            pausedSpecialMusic = true;
            pauseMusicOnWorker(activeSpecialMusic, false);
        }
        if (beerActive) {
            pausedBeerMusic = true;
            pauseMusicOnWorker(assets.beerMusic, false);
        }
        if (amanitaActive) {
            pausedAmanitaMusic = true;
            pauseMusicOnWorker(assets.amanitaMusic, false);
        }
        if (littleFaithPlaying) {
            pausedLittleFaith = true;
            littleFaithPlaying = false;
            pauseMusicOnWorker(assets.littleFaith, false);
        }
    }

    @Override
    public void resumeAllMusic() {
        appPaused = false;
        if (!soundEnabled) {
            clearPausedFlags();
            return;
        }
        if (pausedCountryMusic && activeCountryMusic != null) {
            countryPlaying = true;
            resumeMusicOnWorker(activeCountryMusic);
        }
        if (pausedFadingOutMusic && fadingOutMusic != null) {
            fadingOutPlaying = true;
            resumeMusicOnWorker(fadingOutMusic);
        }
        if (pausedSpecialMusic && activeSpecialMusic != null) {
            resumeMusicOnWorker(activeSpecialMusic);
        }
        if (pausedBeerMusic) {
            resumeMusicOnWorker(assets.beerMusic);
        }
        if (pausedAmanitaMusic) {
            resumeMusicOnWorker(assets.amanitaMusic);
        }
        if (pausedLittleFaith) {
            littleFaithPlaying = true;
            resumeMusicOnWorker(assets.littleFaith);
        }
        clearPausedFlags();
    }

    @Override
    public void startCountryMusic(String musicPath) {
        if (!soundEnabled) {
            return;
        }
        clearFadeState();
        pausedCountryMusic = false;
        pausedFadingOutMusic = false;
        pendingCountryMusic = null;
        if (!assets.isMusicReady(musicPath)) {
            assets.preloadMusicAsync(musicPath);
            stopAndResetMusic(activeCountryMusic);
            activeCountryMusic = null;
            countryPlaying = false;
            activeCountryVolume = 0f;
            pendingLoadCrossfadePath = musicPath;
            pendingLoadFadeSeconds = 0.4f;
            return;
        }
        Music next = assets.getCountryMusic(musicPath);
        if (activeCountryMusic != null && activeCountryMusic != next) {
            stopAndResetMusic(activeCountryMusic);
        }
        activeCountryMusic = next;
        activeCountryVolume = 1f;
        if (isSpecialMusicActive() || appPaused) {
            countryPlaying = false;
            pendingCountryMusic = next;
            return;
        }
        countryPlaying = true;
        activeCountryStarted = true;
        pendingStartDelay = 0f;
        startMusicOnWorker(activeCountryMusic, 1f, true);
    }

    @Override
    public void crossfadeCountryMusic(String musicPath, float fadeSeconds) {
        if (!soundEnabled) {
            return;
        }
        if (isSpecialMusicActive()) {
            pendingLoadCrossfadePath = null;
            pendingLoadFadeSeconds = 0f;
            if (assets.isMusicReady(musicPath)) {
                pendingCountryMusic = assets.getCountryMusic(musicPath);
            } else {
                assets.preloadMusicAsync(musicPath);
                pendingLoadCrossfadePath = musicPath;
                pendingLoadFadeSeconds = fadeSeconds;
            }
            return;
        }
        pendingCountryMusic = null;

        // Non-blocking deferred crossfade when the next track is still loading
        if (!assets.isMusicReady(musicPath)) {
            assets.preloadMusicAsync(musicPath);
            if (fadingOutMusic != null) {
                stopAndResetMusic(fadingOutMusic);
                fadingOutMusic = null;
                fadingOutPlaying = false;
                fadingOutVolume = 0f;
            }
            if (activeCountryMusic != null && countryPlaying) {
                fadingOutMusic = activeCountryMusic;
                fadingOutPlaying = true;
                fadingOutStartVolume = activeCountryVolume > 0f ? activeCountryVolume : 1f;
                fadingOutVolume = fadingOutStartVolume;
            } else {
                stopAndResetMusic(activeCountryMusic);
                fadingOutMusic = null;
                fadingOutPlaying = false;
                fadingOutStartVolume = 1f;
                fadingOutVolume = 0f;
            }
            activeCountryMusic = null;
            countryPlaying = false;
            activeCountryVolume = 0f;
            fadeElapsed = 0f;
            fadeDuration = Math.max(0.5f, fadeSeconds);
            fadeInStartVolume = 0f;
            lastSentActiveVol = -1f;
            lastSentFadeOutVol = -1f;
            pendingLoadCrossfadePath = musicPath;
            pendingLoadFadeSeconds = fadeSeconds;
            return;
        }

        pendingLoadCrossfadePath = null;
        pendingLoadFadeSeconds = 0f;
        Music next = assets.getCountryMusic(musicPath);

        if (next == activeCountryMusic) {
            if (fadingOutMusic == null && fadeDuration <= 0f) {
                activeCountryVolume = 1f;
                if (!countryPlaying && !appPaused) {
                    countryPlaying = true;
                    startMusicOnWorker(activeCountryMusic, 1f, true);
                } else {
                    queueVolumeUpdate(activeCountryMusic, 1f, null, 0f);
                }
            }
            return;
        }

        if (fadeSeconds <= 0f) {
            startCountryMusic(musicPath);
            return;
        }

        float nextStartVolume = 0f;
        if (fadingOutMusic != null) {
            if (fadingOutMusic == next) {
                nextStartVolume = clamp01(fadingOutVolume);
                fadingOutMusic = null;
                fadingOutPlaying = false;
                fadingOutVolume = 0f;
            } else {
                stopAndResetMusic(fadingOutMusic);
                fadingOutMusic = null;
                fadingOutPlaying = false;
                fadingOutVolume = 0f;
            }
        }

        if (activeCountryMusic != null && countryPlaying) {
            fadingOutMusic = activeCountryMusic;
            fadingOutPlaying = true;
            float currentVol = clamp01(activeCountryVolume);
            fadingOutStartVolume = currentVol > 0f ? currentVol : 1f;
            fadingOutVolume = fadingOutStartVolume;
        } else {
            stopAndResetMusic(activeCountryMusic);
            fadingOutMusic = null;
            fadingOutPlaying = false;
            fadingOutStartVolume = 1f;
            fadingOutVolume = 0f;
        }

        activeCountryMusic = next;
        fadeElapsed = 0f;
        fadeDuration = fadeSeconds;
        fadeInStartVolume = nextStartVolume;
        activeCountryVolume = fadeInStartVolume;
        lastSentActiveVol = fadeInStartVolume;
        lastSentFadeOutVol = fadingOutVolume;
        countryPlaying = !appPaused;
        if (!appPaused) {
            if (isAndroid() && fadeInStartVolume == 0f && fadingOutMusic != null) {
                activeCountryStarted = false;
                pendingStartDelay = ANDROID_BORDER_START_DELAY;
            } else {
                activeCountryStarted = true;
                pendingStartDelay = 0f;
                startMusicOnWorker(activeCountryMusic, fadeInStartVolume, true);
            }
        }
    }

    @Override
    public void preloadMusic(String musicPath) {
        if (soundEnabled) {
            assets.preloadMusicAsync(musicPath);
        }
    }

    @Override
    public void unloadMusic(String musicPath) {
        if (musicPath == null || musicPath.isEmpty()) {
            return;
        }
        Music loaded = assets.peekLoadedMusic(musicPath);
        if (loaded == null
                || (loaded != activeCountryMusic
                && loaded != fadingOutMusic
                && loaded != activeSpecialMusic
                && loaded != pendingCountryMusic)) {
            assets.unloadMusicIfUnused(musicPath);
        }
    }

    @Override
    public void update(float delta) {
        // Avoid competing I/O during active ready-track crossfades
        if (pendingLoadCrossfadePath != null || pendingSpecialMusicPath != null || fadeDuration <= 0f) {
            assets.updateAsyncLoading();
        }
        if (!soundEnabled) {
            return;
        }

        // Complete non-blocking special music start once loaded
        if (pendingSpecialMusicPath != null && customSpecialActive && assets.isMusicReady(pendingSpecialMusicPath)) {
            String readySpecial = pendingSpecialMusicPath;
            pendingSpecialMusicPath = null;
            activeSpecialMusic = assets.getSpecialMusic(readySpecial);
            if (!appPaused) {
                startMusicOnWorker(activeSpecialMusic, 1f, true);
            }
        }

        if (isSpecialMusicActive()) {
            return;
        }

        // Complete deferred crossfade once the track finishes async loading
        if (pendingLoadCrossfadePath != null && assets.isMusicReady(pendingLoadCrossfadePath)) {
            String readyPath = pendingLoadCrossfadePath;
            float targetFade = pendingLoadFadeSeconds;
            pendingLoadCrossfadePath = null;
            pendingLoadFadeSeconds = 0f;
            if (!appPaused) {
                Music next = assets.getCountryMusic(readyPath);
                float remaining = Math.max(1.0f, fadeDuration > 0f ? (fadeDuration - fadeElapsed) : targetFade);
                activeCountryMusic = next;
                activeCountryVolume = 0f;
                fadeInStartVolume = 0f;
                fadeElapsed = 0f;
                fadeDuration = remaining;
                lastSentActiveVol = 0f;
                if (fadingOutMusic != null) {
                    fadingOutStartVolume = fadingOutVolume > 0f ? fadingOutVolume : 1f;
                    lastSentFadeOutVol = fadingOutVolume;
                }
                countryPlaying = true;
                activeCountryStarted = true;
                pendingStartDelay = 0f;
                startMusicOnWorker(activeCountryMusic, 0f, true);
            }
        }

        if (fadeDuration <= 0f || delta <= 0f || appPaused) {
            return;
        }

        fadeElapsed += delta;
        float t = Math.min(1f, fadeElapsed / fadeDuration);
        float smooth = t * t * (3f - 2f * t);
        float angle = smooth * (float) (Math.PI * 0.5);
        float volIn = fadeInStartVolume + (1f - fadeInStartVolume) * (float) Math.sin(angle);
        float volOut = fadingOutStartVolume * (float) Math.cos(angle);

        activeCountryVolume = volIn;
        fadingOutVolume = volOut;

        if (!activeCountryStarted && activeCountryMusic != null) {
            pendingStartDelay -= delta;
            if (pendingStartDelay <= 0f) {
                pendingStartDelay = 0f;
                activeCountryStarted = true;
                lastSentActiveVol = volIn;
                startMusicOnWorker(activeCountryMusic, volIn, true);
            }
        }

        boolean sendActive = activeCountryMusic != null && activeCountryStarted
                && (t >= 1f || Math.abs(volIn - lastSentActiveVol) >= VOLUME_SEND_THRESHOLD);
        boolean sendFadeOut = fadingOutMusic != null
                && (t >= 1f || Math.abs(volOut - lastSentFadeOutVol) >= VOLUME_SEND_THRESHOLD);
        if (sendActive || sendFadeOut) {
            if (sendActive) {
                lastSentActiveVol = volIn;
            }
            if (sendFadeOut) {
                lastSentFadeOutVol = volOut;
            }
            queueVolumeUpdate(
                    sendActive ? activeCountryMusic : null, volIn,
                    sendFadeOut ? fadingOutMusic : null, volOut
            );
        }

        if (t >= 1f) {
            stopAndResetMusic(fadingOutMusic);
            fadingOutMusic = null;
            fadingOutPlaying = false;
            fadingOutVolume = 0f;
            if (activeCountryMusic != null) {
                activeCountryVolume = 1f;
                lastSentActiveVol = 1f;
            }
            fadeElapsed = 0f;
            fadeDuration = 0f;
            fadeInStartVolume = 0f;
            fadingOutStartVolume = 1f;
            lastSentFadeOutVol = -1f;
        }
    }

    public void resumeCountryMusic() {
        if (!soundEnabled) {
            return;
        }
        if (pendingLoadCrossfadePath != null && assets.isMusicReady(pendingLoadCrossfadePath)) {
            pendingCountryMusic = assets.getCountryMusic(pendingLoadCrossfadePath);
            pendingLoadCrossfadePath = null;
            pendingLoadFadeSeconds = 0f;
        }
        if (pendingCountryMusic != null) {
            clearFadeState();
            if (activeCountryMusic != null && activeCountryMusic != pendingCountryMusic) {
                stopAndResetMusic(activeCountryMusic);
            }
            activeCountryMusic = pendingCountryMusic;
            pendingCountryMusic = null;
        } else if (fadeDuration > 0f && activeCountryMusic != null && countryPlaying) {
            return;
        }

        if (activeCountryMusic == null) {
            activeCountryMusic = assets.balticLevity;
        }
        activeCountryVolume = 1f;
        lastSentActiveVol = 1f;
        if (!appPaused) {
            countryPlaying = true;
            startMusicOnWorker(activeCountryMusic, 1f, true);
        }
    }

    @Override
    public void stopAllMusic() {
        beerActive = false;
        amanitaActive = false;
        customSpecialActive = false;
        countryPlaying = false;
        fadingOutPlaying = false;
        littleFaithPlaying = false;
        clearPausedFlags();
        pendingCountryMusic = null;
        pendingLoadCrossfadePath = null;
        pendingLoadFadeSeconds = 0f;
        pendingSpecialMusicPath = null;
        activeCountryStarted = true;
        pendingStartDelay = 0f;
        fadeElapsed = 0f;
        fadeDuration = 0f;
        fadeInStartVolume = 0f;
        fadingOutStartVolume = 1f;
        activeCountryVolume = 1f;
        fadingOutVolume = 0f;
        lastSentActiveVol = -1f;
        lastSentFadeOutVol = -1f;
        if (!soundEnabled) {
            fadingOutMusic = null;
            activeSpecialMusic = null;
            return;
        }
        stopAndResetMusic(fadingOutMusic);
        fadingOutMusic = null;
        stopAndResetMusic(activeSpecialMusic);
        activeSpecialMusic = null;
        stopAndResetMusic(activeCountryMusic);
        stopAndResetMusic(assets.balticLevity);
        stopAndResetMusic(assets.beerMusic);
        stopAndResetMusic(assets.amanitaMusic);
        stopAndResetMusic(assets.littleFaith);
    }

    @Override
    public void startBalticLevity() {
        resumeCountryMusic();
    }

    @Override
    public void stopBalticLevity() {
        pendingCountryMusic = null;
        pausedCountryMusic = false;
        pausedFadingOutMusic = false;
        countryPlaying = false;
        if (!soundEnabled) {
            fadeElapsed = 0f;
            fadeDuration = 0f;
            fadeInStartVolume = 0f;
            fadingOutStartVolume = 1f;
            fadingOutMusic = null;
            fadingOutPlaying = false;
            pendingLoadCrossfadePath = null;
            pendingLoadFadeSeconds = 0f;
            return;
        }
        clearFadeState();
        stopAndResetMusic(activeCountryMusic);
        if (assets.balticLevity != activeCountryMusic) {
            stopAndResetMusic(assets.balticLevity);
        }
    }

    @Override
    public void startLittleFaith() {
        if (soundEnabled) {
            littleFaithPlaying = true;
            startMusicOnWorker(assets.littleFaith, 1f, false);
        }
    }

    @Override
    public void stopLittleFaith() {
        pausedLittleFaith = false;
        if (soundEnabled && littleFaithPlaying) {
            littleFaithPlaying = false;
            stopAndResetMusic(assets.littleFaith);
        }
    }

    @Override
    public void playSpecialMusic(String musicPath) {
        if (!soundEnabled) {
            return;
        }
        pauseCountryMusicForSpecial();
        stopAndResetMusic(activeSpecialMusic);
        if (beerActive) {
            stopAndResetMusic(assets.beerMusic);
        }
        if (amanitaActive) {
            stopAndResetMusic(assets.amanitaMusic);
        }
        beerActive = false;
        amanitaActive = false;
        customSpecialActive = true;
        if (!assets.isMusicReady(musicPath)) {
            assets.preloadMusicAsync(musicPath);
            activeSpecialMusic = null;
            pendingSpecialMusicPath = musicPath;
            return;
        }
        pendingSpecialMusicPath = null;
        activeSpecialMusic = assets.getSpecialMusic(musicPath);
        startMusicOnWorker(activeSpecialMusic, 1f, true);
    }

    @Override
    public void stopSpecialMusic() {
        boolean wasCustom = customSpecialActive;
        boolean wasBeer = beerActive;
        boolean wasAmanita = amanitaActive;
        customSpecialActive = false;
        beerActive = false;
        amanitaActive = false;
        pendingSpecialMusicPath = null;
        if (!soundEnabled) {
            activeSpecialMusic = null;
            return;
        }
        if (wasCustom || activeSpecialMusic != null) {
            stopAndResetMusic(activeSpecialMusic);
            activeSpecialMusic = null;
        }
        if (wasBeer) {
            stopAndResetMusic(assets.beerMusic);
        }
        if (wasAmanita) {
            stopAndResetMusic(assets.amanitaMusic);
        }
    }

    @Override
    public void playBeerMusic() {
        if (soundEnabled) {
            pauseCountryMusicForSpecial();
            stopAndResetMusic(activeSpecialMusic);
            activeSpecialMusic = null;
            pendingSpecialMusicPath = null;
            customSpecialActive = false;
            amanitaActive = false;
            beerActive = true;
            startMusicOnWorker(assets.beerMusic, 1f, true);
        }
    }

    @Override
    public void stopBeerMusic() {
        boolean wasBeer = beerActive;
        beerActive = false;
        if (soundEnabled && wasBeer) {
            stopAndResetMusic(assets.beerMusic);
        }
    }

    @Override
    public void playAmanitaMusic() {
        if (soundEnabled) {
            pauseCountryMusicForSpecial();
            stopAndResetMusic(activeSpecialMusic);
            activeSpecialMusic = null;
            pendingSpecialMusicPath = null;
            customSpecialActive = false;
            beerActive = false;
            amanitaActive = true;
            startMusicOnWorker(assets.amanitaMusic, 1f, true);
        }
    }

    @Override
    public void stopAmanitaMusic() {
        boolean wasAmanita = amanitaActive;
        amanitaActive = false;
        if (soundEnabled && wasAmanita) {
            stopAndResetMusic(assets.amanitaMusic);
        }
    }

    @Override
    public void playFlySound() {
        if (soundEnabled) {
            assets.flight.play();
        }
    }

    @Override
    public void playDeathSound() {
        if (soundEnabled) {
            assets.death.play();
        }
    }

    @Override
    public void playBonusSound() {
        if (soundEnabled) {
            assets.bonus.play();
        }
    }

    @Override
    public void playMalusSound() {
        if (soundEnabled) {
            assets.malus.play();
        }
    }

    @Override
    public void playJumpSound() {
        if (soundEnabled && assets.jumpSfx != null) {
            assets.jumpSfx.play(0.65f);
        }
    }

    @Override
    public void playLandSound() {
        if (soundEnabled && assets.landSfx != null) {
            assets.landSfx.play(0.55f);
        }
    }

    @Override
    public void playBounceSound() {
        if (soundEnabled && assets.bounceSfx != null) {
            assets.bounceSfx.play(0.8f);
        }
    }

    @Override
    public void playCrumbleSound() {
        if (soundEnabled && assets.crumbleSfx != null) {
            assets.crumbleSfx.play(0.75f);
        }
    }

    @Override
    public void playFakePoofSound() {
        if (soundEnabled && assets.fakeSfx != null) {
            assets.fakeSfx.play(0.7f);
        }
    }

    @Override
    public void playBonkSound() {
        if (soundEnabled && assets.bonkSfx != null) {
            assets.bonkSfx.play(0.75f);
        }
    }

    @Override
    public void playSpecialSound() {
        if (soundEnabled && assets.specialSfx != null) {
            assets.specialSfx.play(0.85f);
        }
    }

    @Override
    public void playBorderSound() {
        if (soundEnabled && assets.borderSfx != null) {
            assets.borderSfx.play(0.55f);
        }
    }

    @Override
    public void playLowLardSound() {
        if (soundEnabled && assets.lowLardSfx != null) {
            assets.lowLardSfx.play(0.6f);
        }
    }

    @Override
    public void playOinkSound() {
        if (soundEnabled && assets.oinkSfx != null) {
            assets.oinkSfx.play(0.85f);
        }
    }

}
