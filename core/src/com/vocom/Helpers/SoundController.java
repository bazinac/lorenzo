package com.vocom.Helpers;

public class SoundController implements GameAudio {

    private final GameAssets assets;
    private final boolean soundEnabled;

    public SoundController(GameAssets assets, boolean soundEnabled) {
        this.assets = assets;
        this.soundEnabled = soundEnabled;
    }

    @Override
    public void startBalticLevity() {
        if (soundEnabled) {
            assets.balticLevity.setLooping(true);
            assets.balticLevity.play();
        }
    }

    @Override
    public void stopBalticLevity() {
        if (soundEnabled) {
            assets.balticLevity.setLooping(false);
            assets.balticLevity.stop();
        }
    }

    @Override
    public void startLittleFaith() {
        if (soundEnabled) {
            assets.littleFaith.play();
        }
    }

    @Override
    public void stopLittleFaith() {
        if (soundEnabled && assets.littleFaith.isPlaying()) {
            assets.littleFaith.stop();
        }
    }

    @Override
    public void playBeerMusic() {
        if (soundEnabled) {
            if (assets.balticLevity.isPlaying()) {
                stopBalticLevity();
            }
            assets.beerMusic.play();
        }
    }

    @Override
    public void stopBeerMusic() {
        if (soundEnabled && assets.beerMusic.isPlaying()) {
            assets.beerMusic.stop();
        }
    }

    @Override
    public void playAmanitaMusic() {
        if (soundEnabled) {
            if (assets.balticLevity.isPlaying()) {
                stopBalticLevity();
            }
            assets.amanitaMusic.play();
        }
    }

    @Override
    public void stopAmanitaMusic() {
        if (soundEnabled && assets.amanitaMusic.isPlaying()) {
            assets.amanitaMusic.stop();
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

}
