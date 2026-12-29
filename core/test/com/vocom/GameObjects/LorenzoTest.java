package com.vocom.GameObjects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vocom.GameObjects.Lorenzo.MessageType;
import com.vocom.Helpers.GameAudio;

class LorenzoTest {

    private int flySounds;
    private int jumpSounds;
    private Lorenzo lorenzo;

    @BeforeEach
    void setUp() {
        flySounds = 0;
        jumpSounds = 0;
        GameAudio audio = new GameAudio() {
            @Override public void startCountryMusic(String musicPath) {}
            @Override public void crossfadeCountryMusic(String musicPath, float fadeSeconds) {}
            @Override public void preloadMusic(String musicPath) {}
            @Override public void unloadMusic(String musicPath) {}
            @Override public void update(float delta) {}
            @Override public void pauseAllMusic() {}
            @Override public void resumeAllMusic() {}
            @Override public void stopAllMusic() {}
            @Override public void startBalticLevity() {}
            @Override public void stopBalticLevity() {}
            @Override public void startLittleFaith() {}
            @Override public void stopLittleFaith() {}
            @Override public void playBeerMusic() {}
            @Override public void stopBeerMusic() {}
            @Override public void playAmanitaMusic() {}
            @Override public void stopAmanitaMusic() {}
            @Override public void playSpecialMusic(String musicPath) {}
            @Override public void stopSpecialMusic() {}
            @Override public void playFlySound() { flySounds++; }
            @Override public void playDeathSound() {}
            @Override public void playBonusSound() {}
            @Override public void playMalusSound() {}
            @Override public void playJumpSound() { jumpSounds++; }
            @Override public void playLandSound() {}
            @Override public void playBounceSound() {}
            @Override public void playCrumbleSound() {}
            @Override public void playFakePoofSound() {}
            @Override public void playBonkSound() {}
            @Override public void playSpecialSound() {}
            @Override public void playBorderSound() {}
            @Override public void playLowLardSound() {}
            @Override public void playOinkSound() {}
        };
        lorenzo = new Lorenzo(10f, 200f, 95, 125, audio);
        // Unfreeze just like first tap on READY screen.
        lorenzo.onClick();
    }

    @Test
    void landingPadStaysCenteredUnderLorenzoSprite() {
        assertEquals(30f, lorenzo.getLandingPad().x, 0.001f);
        assertEquals(55f, lorenzo.getLandingPad().width, 0.001f);
        lorenzo.update(0.016f);
        assertEquals(30f, lorenzo.getLandingPad().x, 0.001f);
        assertEquals(55f, lorenzo.getLandingPad().width, 0.001f);
    }

    @Test
    void jumpThenFlyConsumesLardAndPlaysFlySound() {
        lorenzo.onClick();
        assertTrue(lorenzo.isJumped());
        assertFalse(lorenzo.isFlying());
        assertEquals(Lorenzo.DEFAULT_LARDLEVEL, lorenzo.getLardLevel());
        assertEquals(0, flySounds);

        lorenzo.onClick();
        assertTrue(lorenzo.isFlying());
        assertEquals(Lorenzo.DEFAULT_LARDLEVEL - Lorenzo.DEFAULT_LARDFLYLOSS, lorenzo.getLardLevel());
        assertEquals(1, flySounds);
    }

    @Test
    void consecutiveAirFlapsAlwaysLiftEscalateLardCostAndResetOnLandingAndBounce() {
        int startLard = lorenzo.getLardLevel();
        lorenzo.onClick(); // free jump from air-start
        assertEquals(0, lorenzo.getConsecutiveAirFlaps());
        assertEquals(3, lorenzo.getNextAirFlapCost());

        // Flap 1 costs 3
        lorenzo.onClick();
        assertEquals(startLard - 3, lorenzo.getLardLevel());
        assertEquals(1, lorenzo.getConsecutiveAirFlaps());
        assertEquals(4, lorenzo.getNextAirFlapCost());

        // Flap 2 costs 4
        lorenzo.update(0.25f);
        lorenzo.onClick();
        assertEquals(startLard - 7, lorenzo.getLardLevel());
        assertEquals(2, lorenzo.getConsecutiveAirFlaps());
        assertEquals(5, lorenzo.getNextAirFlapCost());

        // Flap 3 costs 5
        lorenzo.update(0.25f);
        lorenzo.onClick();
        assertEquals(startLard - 12, lorenzo.getLardLevel());
        assertEquals(3, lorenzo.getConsecutiveAirFlaps());
        assertEquals(6, lorenzo.getNextAirFlapCost());

        // Flap 4 costs 6
        lorenzo.update(0.25f);
        lorenzo.onClick();
        assertEquals(startLard - 18, lorenzo.getLardLevel());
        assertEquals(4, lorenzo.getConsecutiveAirFlaps());
        assertEquals(7, lorenzo.getNextAirFlapCost());

        // Flap 5 STILL lifts and costs 7 (total 25 lard), next cost is 8
        lorenzo.update(0.25f);
        lorenzo.onClick();
        assertEquals(startLard - 25, lorenzo.getLardLevel());
        assertEquals(5, lorenzo.getConsecutiveAirFlaps());
        assertEquals(8, lorenzo.getNextAirFlapCost());
        assertEquals(5, flySounds);
        assertEquals(Lorenzo.DEFAULT_FLYGAIN, lorenzo.getVelocityY(), 0.001f);

        // Landing resets consecutive flap streak and cost back to 3
        lorenzo.land();
        assertEquals(0, lorenzo.getConsecutiveAirFlaps());
        assertEquals(3, lorenzo.getNextAirFlapCost());

        // bonkTimer blocks immediate mid-air flap after bounceDown()
        lorenzo.onClick(); // jump
        lorenzo.bounceDown();
        assertTrue(lorenzo.getBonkTimer() > 0f);
        assertEquals(160f, lorenzo.getVelocityY(), 0.001f);
        int lardAtBonk = lorenzo.getLardLevel();
        lorenzo.onClick();
        assertEquals(lardAtBonk, lorenzo.getLardLevel());
        assertEquals(5, flySounds);
        assertEquals(160f, lorenzo.getVelocityY(), 0.001f);

        // Once bonkTimer expires, flapping works again
        lorenzo.update(Lorenzo.BONK_STUN_TIME + 0.02f);
        assertEquals(0f, lorenzo.getBonkTimer(), 0.001f);
        lorenzo.onClick();
        assertEquals(lardAtBonk - 3, lorenzo.getLardLevel());
        assertEquals(6, flySounds);

        // boostUp (BOUNCE pad) resets consecutiveAirFlaps and clears bonkTimer
        lorenzo.bounceDown();
        lorenzo.boostUp(-335f);
        assertEquals(0, lorenzo.getConsecutiveAirFlaps());
        assertEquals(3, lorenzo.getNextAirFlapCost());
        assertEquals(0f, lorenzo.getBonkTimer(), 0.001f);
    }

    @Test
    void coyoteTimeAllowsFreeJumpShortlyAfterWalkingOffEdge() {
        lorenzo.land();
        lorenzo.unland();
        // Within coyote window (0.05 < 0.10s), click still performs a free jump.
        lorenzo.update(0.05f);
        lorenzo.onClick();
        assertEquals(Lorenzo.DEFAULT_LARDLEVEL, lorenzo.getLardLevel());
        assertEquals(0, flySounds);

        // After coyote window expires (0.12 > 0.10s), click costs lard and plays fly sound.
        lorenzo.land();
        lorenzo.unland();
        lorenzo.update(0.12f);
        lorenzo.onClick();
        assertEquals(Lorenzo.DEFAULT_LARDLEVEL - Lorenzo.DEFAULT_LARDFLYLOSS, lorenzo.getLardLevel());
        assertEquals(1, flySounds);
    }

    @Test
    void jumpBufferTurnsPreLandingTapIntoFreeJump() {
        lorenzo.onClick();
        lorenzo.bufferJump();
        int lardBefore = lorenzo.getLardLevel();
        int jumpsBefore = jumpSounds;
        lorenzo.land();
        assertTrue(lorenzo.isJumped());
        assertEquals(lardBefore, lorenzo.getLardLevel());
        assertEquals(jumpsBefore + 1, jumpSounds);
        assertEquals(Lorenzo.DEFAULT_JUMPGAIN, lorenzo.getVelocityY(), 0.01f);
    }

    @Test
    void flapGuardProtectsBounceVelocityAndAvoidsWastingLardAtCeiling() {
        lorenzo.boostUp(-350f);
        int lardBefore = lorenzo.getLardLevel();
        lorenzo.onClick();
        assertEquals(-350f, lorenzo.getVelocityY(), 0.01f);
        assertEquals(lardBefore, lorenzo.getLardLevel());
        assertEquals(0, flySounds);

        // Soft ceiling slide and no lard waste when pressing at y == 0
        Lorenzo top = new Lorenzo(10f, 0f, 95, 125, new NoopAudio());
        top.onClick(); // unfreeze
        top.onClick(); // jump up into ceiling
        top.update(0.016f);
        assertEquals(0f, top.getY(), 0.001f);
        assertEquals(0f, top.getVelocityY(), 0.001f);
        int topLard = top.getLardLevel();
        top.onClick();
        assertEquals(topLard, top.getLardLevel());
    }

    @Test
    void configurableBaseGravityAppliesDuringUpdate() {
        lorenzo.setBaseGravity(300f);
        lorenzo.update(0.1f);
        assertEquals(30f, lorenzo.getVelocityY(), 0.01f);

        lorenzo.setGravityMultiplier(0.5f);
        lorenzo.update(0.1f);
        assertEquals(45f, lorenzo.getVelocityY(), 0.01f);
    }

    @Test
    void changeFatClampsAtMaxTriggersDepletionAndClearsOnPositivePickup() {
        lorenzo.changeFat(500);
        assertEquals(Lorenzo.DEFAULT_LARDMAXLEVEL, lorenzo.getLardLevel());
        assertFalse(lorenzo.isLardDepleted());

        lorenzo.changeFat(-500);
        assertEquals(0, lorenzo.getLardLevel());
        assertTrue(lorenzo.isLardDepleted());

        lorenzo.changeFat(10);
        assertEquals(10, lorenzo.getLardLevel());
        assertFalse(lorenzo.isLardDepleted());
    }

    @Test
    void pauseAndResumePreserveVelocityWithoutAliasing() {
        lorenzo.onClick();
        lorenzo.update(0.1f);
        float prePauseY = lorenzo.getY();

        lorenzo.pause();
        lorenzo.update(0.0f);
        lorenzo.resume();
        lorenzo.update(0.05f);

        assertTrue(lorenzo.getY() < prePauseY, "Expected upward motion to resume after pause");
    }

    @Test
    void onRestartResetsPositionToInitialSpawnWithoutAliasing() {
        lorenzo.onClick();
        lorenzo.update(0.1f);
        lorenzo.update(0.1f);
        assertTrue(lorenzo.getY() != 200f);

        lorenzo.onRestart();
        assertEquals(10f, lorenzo.getX(), 0.001f);
        assertEquals(200f, lorenzo.getY(), 0.001f);
        assertEquals(30f, lorenzo.getLandingPad().x, 0.001f);
        assertEquals(Lorenzo.DEFAULT_LARDLEVEL, lorenzo.getLardLevel());
        assertTrue(lorenzo.isAlive());
        assertFalse(lorenzo.isLardDepleted());
    }

    @Test
    void messageTimerClearsMessageAfterDuration() {
        lorenzo.setMsg("+8", MessageType.POSITIVE);
        assertEquals("+8", lorenzo.getMsg());

        lorenzo.update(0.5f);
        assertEquals("+8", lorenzo.getMsg());

        lorenzo.update(0.3f);
        assertEquals("", lorenzo.getMsg());
    }

    private static class NoopAudio implements GameAudio {
        @Override public void startCountryMusic(String musicPath) {}
        @Override public void crossfadeCountryMusic(String musicPath, float fadeSeconds) {}
        @Override public void preloadMusic(String musicPath) {}
        @Override public void unloadMusic(String musicPath) {}
        @Override public void update(float delta) {}
        @Override public void pauseAllMusic() {}
        @Override public void resumeAllMusic() {}
        @Override public void stopAllMusic() {}
        @Override public void startBalticLevity() {}
        @Override public void stopBalticLevity() {}
        @Override public void startLittleFaith() {}
        @Override public void stopLittleFaith() {}
        @Override public void playBeerMusic() {}
        @Override public void stopBeerMusic() {}
        @Override public void playAmanitaMusic() {}
        @Override public void stopAmanitaMusic() {}
        @Override public void playSpecialMusic(String musicPath) {}
        @Override public void stopSpecialMusic() {}
        @Override public void playFlySound() {}
        @Override public void playDeathSound() {}
        @Override public void playBonusSound() {}
        @Override public void playMalusSound() {}
        @Override public void playJumpSound() {}
        @Override public void playLandSound() {}
        @Override public void playBounceSound() {}
        @Override public void playCrumbleSound() {}
        @Override public void playFakePoofSound() {}
        @Override public void playBonkSound() {}
        @Override public void playSpecialSound() {}
        @Override public void playBorderSound() {}
        @Override public void playLowLardSound() {}
        @Override public void playOinkSound() {}
    }

}
