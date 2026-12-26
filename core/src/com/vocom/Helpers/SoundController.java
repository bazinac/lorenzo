package com.vocom.Helpers;

import com.badlogic.gdx.audio.Music;

public class SoundController implements GameAudio {

    private final GameAssets assets;
    private final boolean soundEnabled;

    private Music activeCountryMusic;
    private Music activeSpecialMusic;
    private Music fadingOutMusic;
    private Music pendingCountryMusic;
    private float fadeElapsed = 0f;
    private float fadeDuration = 0f;
    private float fadeInStartVolume = 0f;
    private float fadingOutStartVolume = 1f;
    private boolean beerActive = false;
    private boolean amanitaActive = false;
    private boolean customSpecialActive = false;
    private boolean appPaused = false;
    private boolean pausedCountryMusic = false;
    private boolean pausedFadingOutMusic = false;
    private boolean pausedSpecialMusic = false;
    private boolean pausedBeerMusic = false;
    private boolean pausedAmanitaMusic = false;
    private boolean pausedLittleFaith = false;

    public SoundController(GameAssets assets, boolean soundEnabled) {
        this.assets = assets;
        this.soundEnabled = soundEnabled;
        this.activeCountryMusic = assets.balticLevity;
    }

    private boolean isSpecialMusicActive() {
        return beerActive || amanitaActive || customSpecialActive
                || assets.beerMusic.isPlaying()
                || assets.amanitaMusic.isPlaying()
                || (activeSpecialMusic != null && activeSpecialMusic.isPlaying());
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

    private void stopAndResetMusic(Music music) {
        if (music != null) {
            music.setLooping(false);
            music.stop();
            music.setVolume(1f);
        }
    }

    private void clearFadeState() {
        stopAndResetMusic(fadingOutMusic);
        fadingOutMusic = null;
        fadeElapsed = 0f;
        fadeDuration = 0f;
        fadeInStartVolume = 0f;
        fadingOutStartVolume = 1f;
    }

    private void pauseCountryMusicForSpecial() {
        clearFadeState();
        if (activeCountryMusic != null) {
            activeCountryMusic.setVolume(1f);
            if (activeCountryMusic.isPlaying()) {
                activeCountryMusic.pause();
            }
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
        if (activeCountryMusic != null && activeCountryMusic.isPlaying()) {
            pausedCountryMusic = true;
            activeCountryMusic.pause();
        }
        if (fadingOutMusic != null && fadingOutMusic.isPlaying()) {
            pausedFadingOutMusic = true;
            fadingOutMusic.pause();
        }
        if (activeSpecialMusic != null && activeSpecialMusic.isPlaying()) {
            pausedSpecialMusic = true;
            activeSpecialMusic.pause();
        }
        if (assets.beerMusic.isPlaying()) {
            pausedBeerMusic = true;
            assets.beerMusic.pause();
        }
        if (assets.amanitaMusic.isPlaying()) {
            pausedAmanitaMusic = true;
            assets.amanitaMusic.pause();
        }
        if (assets.littleFaith.isPlaying()) {
            pausedLittleFaith = true;
            assets.littleFaith.pause();
        }
    }

    @Override
    public void resumeAllMusic() {
        appPaused = false;
        if (!soundEnabled) {
            clearPausedFlags();
            return;
        }
        if (pausedCountryMusic && activeCountryMusic != null && !activeCountryMusic.isPlaying()) {
            activeCountryMusic.play();
        }
        if (pausedFadingOutMusic && fadingOutMusic != null && !fadingOutMusic.isPlaying()) {
            fadingOutMusic.play();
        }
        if (pausedSpecialMusic && activeSpecialMusic != null && !activeSpecialMusic.isPlaying()) {
            activeSpecialMusic.play();
        }
        if (pausedBeerMusic && !assets.beerMusic.isPlaying()) {
            assets.beerMusic.play();
        }
        if (pausedAmanitaMusic && !assets.amanitaMusic.isPlaying()) {
            assets.amanitaMusic.play();
        }
        if (pausedLittleFaith && !assets.littleFaith.isPlaying()) {
            assets.littleFaith.play();
        }
        clearPausedFlags();
    }

    @Override
    public void startCountryMusic(String musicPath) {
        if (!soundEnabled) {
            return;
        }
        Music next = assets.getCountryMusic(musicPath);
        clearFadeState();
        pausedCountryMusic = false;
        pausedFadingOutMusic = false;
        pendingCountryMusic = null;
        if (activeCountryMusic != null && activeCountryMusic != next) {
            stopAndResetMusic(activeCountryMusic);
        }
        activeCountryMusic = next;
        if (isSpecialMusicActive() || appPaused) {
            pendingCountryMusic = next;
            return;
        }
        activeCountryMusic.setVolume(1f);
        activeCountryMusic.setLooping(true);
        if (!activeCountryMusic.isPlaying()) {
            activeCountryMusic.play();
        }
    }

    @Override
    public void crossfadeCountryMusic(String musicPath, float fadeSeconds) {
        if (!soundEnabled) {
            return;
        }
        Music next = assets.getCountryMusic(musicPath);
        if (isSpecialMusicActive()) {
            pendingCountryMusic = next;
            return;
        }
        pendingCountryMusic = null;

        if (next == activeCountryMusic) {
            if (fadingOutMusic == null && fadeDuration <= 0f) {
                activeCountryMusic.setVolume(1f);
                activeCountryMusic.setLooping(true);
                if (!activeCountryMusic.isPlaying()) {
                    activeCountryMusic.play();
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
                nextStartVolume = clamp01(fadingOutMusic.getVolume());
                fadingOutMusic = null;
            } else {
                stopAndResetMusic(fadingOutMusic);
                fadingOutMusic = null;
            }
        }

        if (activeCountryMusic != null && activeCountryMusic.isPlaying()) {
            fadingOutMusic = activeCountryMusic;
            float currentVol = clamp01(fadingOutMusic.getVolume());
            fadingOutStartVolume = currentVol > 0f ? currentVol : 1f;
        } else {
            stopAndResetMusic(activeCountryMusic);
            fadingOutMusic = null;
            fadingOutStartVolume = 1f;
        }

        activeCountryMusic = next;
        fadeElapsed = 0f;
        fadeDuration = fadeSeconds;
        fadeInStartVolume = nextStartVolume;
        activeCountryMusic.setLooping(true);
        activeCountryMusic.setVolume(fadeInStartVolume);
        if (!activeCountryMusic.isPlaying()) {
            activeCountryMusic.play();
        }
    }

    @Override
    public void preloadMusic(String musicPath) {
        if (soundEnabled) {
            assets.preloadMusicAsync(musicPath);
        }
    }

    @Override
    public void update(float delta) {
        assets.updateAsyncLoading();
        if (!soundEnabled || fadeDuration <= 0f || delta <= 0f || isSpecialMusicActive()) {
            return;
        }
        fadeElapsed += delta;
        float t = Math.min(1f, fadeElapsed / fadeDuration);

        if (activeCountryMusic != null) {
            activeCountryMusic.setVolume(fadeInStartVolume + (1f - fadeInStartVolume) * t);
        }
        if (fadingOutMusic != null) {
            fadingOutMusic.setVolume(fadingOutStartVolume * (1f - t));
        }

        if (t >= 1f) {
            stopAndResetMusic(fadingOutMusic);
            fadingOutMusic = null;
            if (activeCountryMusic != null) {
                activeCountryMusic.setVolume(1f);
            }
            fadeElapsed = 0f;
            fadeDuration = 0f;
            fadeInStartVolume = 0f;
            fadingOutStartVolume = 1f;
        }
    }

    public void resumeCountryMusic() {
        if (!soundEnabled) {
            return;
        }
        if (pendingCountryMusic != null) {
            clearFadeState();
            if (activeCountryMusic != null && activeCountryMusic != pendingCountryMusic) {
                stopAndResetMusic(activeCountryMusic);
            }
            activeCountryMusic = pendingCountryMusic;
            pendingCountryMusic = null;
        } else if (fadeDuration > 0f && activeCountryMusic != null && activeCountryMusic.isPlaying()) {
            return;
        }

        if (activeCountryMusic == null) {
            activeCountryMusic = assets.balticLevity;
        }
        activeCountryMusic.setVolume(1f);
        activeCountryMusic.setLooping(true);
        if (!activeCountryMusic.isPlaying()) {
            activeCountryMusic.play();
        }
    }

    @Override
    public void stopAllMusic() {
        beerActive = false;
        amanitaActive = false;
        customSpecialActive = false;
        clearPausedFlags();
        pendingCountryMusic = null;
        fadeElapsed = 0f;
        fadeDuration = 0f;
        fadeInStartVolume = 0f;
        fadingOutStartVolume = 1f;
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
        if (!soundEnabled) {
            fadeElapsed = 0f;
            fadeDuration = 0f;
            fadeInStartVolume = 0f;
            fadingOutStartVolume = 1f;
            fadingOutMusic = null;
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
            assets.littleFaith.setVolume(1f);
            assets.littleFaith.play();
        }
    }

    @Override
    public void stopLittleFaith() {
        pausedLittleFaith = false;
        if (soundEnabled && assets.littleFaith.isPlaying()) {
            assets.littleFaith.stop();
            assets.littleFaith.setVolume(1f);
        }
    }

    @Override
    public void playSpecialMusic(String musicPath) {
        if (!soundEnabled) {
            return;
        }
        pauseCountryMusicForSpecial();
        stopAndResetMusic(activeSpecialMusic);
        if (assets.beerMusic.isPlaying()) {
            assets.beerMusic.stop();
            assets.beerMusic.setVolume(1f);
        }
        if (assets.amanitaMusic.isPlaying()) {
            assets.amanitaMusic.stop();
            assets.amanitaMusic.setVolume(1f);
        }
        beerActive = false;
        amanitaActive = false;
        customSpecialActive = true;
        activeSpecialMusic = assets.getSpecialMusic(musicPath);
        activeSpecialMusic.setLooping(true);
        activeSpecialMusic.setVolume(1f);
        activeSpecialMusic.play();
    }

    @Override
    public void stopSpecialMusic() {
        customSpecialActive = false;
        beerActive = false;
        amanitaActive = false;
        if (!soundEnabled) {
            activeSpecialMusic = null;
            return;
        }
        stopAndResetMusic(activeSpecialMusic);
        activeSpecialMusic = null;
        if (assets.beerMusic.isPlaying()) {
            assets.beerMusic.stop();
            assets.beerMusic.setVolume(1f);
        }
        if (assets.amanitaMusic.isPlaying()) {
            assets.amanitaMusic.stop();
            assets.amanitaMusic.setVolume(1f);
        }
    }

    @Override
    public void playBeerMusic() {
        if (soundEnabled) {
            pauseCountryMusicForSpecial();
            stopAndResetMusic(activeSpecialMusic);
            activeSpecialMusic = null;
            customSpecialActive = false;
            beerActive = true;
            assets.beerMusic.setVolume(1f);
            assets.beerMusic.play();
        }
    }

    @Override
    public void stopBeerMusic() {
        beerActive = false;
        if (soundEnabled && assets.beerMusic.isPlaying()) {
            assets.beerMusic.stop();
            assets.beerMusic.setVolume(1f);
        }
    }

    @Override
    public void playAmanitaMusic() {
        if (soundEnabled) {
            pauseCountryMusicForSpecial();
            stopAndResetMusic(activeSpecialMusic);
            activeSpecialMusic = null;
            customSpecialActive = false;
            amanitaActive = true;
            assets.amanitaMusic.setVolume(1f);
            assets.amanitaMusic.play();
        }
    }

    @Override
    public void stopAmanitaMusic() {
        amanitaActive = false;
        if (soundEnabled && assets.amanitaMusic.isPlaying()) {
            assets.amanitaMusic.stop();
            assets.amanitaMusic.setVolume(1f);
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
            assets.borderSfx.play(0.8f);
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
