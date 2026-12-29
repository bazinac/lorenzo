package com.vocom.Helpers;

public interface GameAudio {
    void startCountryMusic(String musicPath);
    void crossfadeCountryMusic(String musicPath, float fadeSeconds);
    void preloadMusic(String musicPath);
    void unloadMusic(String musicPath);
    void update(float delta);
    void pauseAllMusic();
    void resumeAllMusic();
    void stopAllMusic();
    void startBalticLevity();
    void stopBalticLevity();
    void startLittleFaith();
    void stopLittleFaith();
    void playBeerMusic();
    void stopBeerMusic();
    void playAmanitaMusic();
    void stopAmanitaMusic();
    void playSpecialMusic(String musicPath);
    void stopSpecialMusic();
    void playFlySound();
    void playDeathSound();
    void playBonusSound();
    void playMalusSound();
    void playJumpSound();
    void playLandSound();
    void playBounceSound();
    void playCrumbleSound();
    void playFakePoofSound();
    void playBonkSound();
    void playSpecialSound();
    void playBorderSound();
    void playLowLardSound();
    void playOinkSound();
}
