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
    private Lorenzo lorenzo;

    @BeforeEach
    void setUp() {
        flySounds = 0;
        GameAudio audio = new GameAudio() {
            @Override public void startBalticLevity() {}
            @Override public void stopBalticLevity() {}
            @Override public void startLittleFaith() {}
            @Override public void stopLittleFaith() {}
            @Override public void playBeerMusic() {}
            @Override public void stopBeerMusic() {}
            @Override public void playAmanitaMusic() {}
            @Override public void stopAmanitaMusic() {}
            @Override public void playFlySound() { flySounds++; }
            @Override public void playDeathSound() {}
            @Override public void playBonusSound() {}
            @Override public void playMalusSound() {}
        };
        lorenzo = new Lorenzo(10f, 200f, 95, 125, audio);
        // Unfreeze just like first tap on READY screen.
        lorenzo.onClick();
    }

    @Test
    void jumpThenFlyConsumesLardAndPlaysFlySound() {
        // First click jumps (no lard cost, no fly sound).
        lorenzo.onClick();
        assertTrue(lorenzo.isJumped());
        assertFalse(lorenzo.isFlying());
        assertEquals(Lorenzo.DEFAULT_LARDLEVEL, lorenzo.getLardLevel());
        assertEquals(0, flySounds);

        // Second click flaps/flies (consumes DEFAULT_LARDFLYLOSS).
        lorenzo.onClick();
        assertTrue(lorenzo.isFlying());
        assertEquals(Lorenzo.DEFAULT_LARDLEVEL - Lorenzo.DEFAULT_LARDFLYLOSS, lorenzo.getLardLevel());
        assertEquals(1, flySounds);
    }

    @Test
    void changeFatClampsAtMaxAndTriggersDepletionAtZero() {
        lorenzo.changeFat(500);
        assertEquals(Lorenzo.DEFAULT_LARDMAXLEVEL, lorenzo.getLardLevel());
        assertFalse(lorenzo.isLardDepleted());

        lorenzo.changeFat(-500);
        assertEquals(0, lorenzo.getLardLevel());
        assertTrue(lorenzo.isLardDepleted());
    }

    @Test
    void pauseAndResumePreserveVelocityWithoutAliasing() {
        lorenzo.onClick(); // jump sets velocity.y = DEFAULT_JUMPGAIN
        lorenzo.update(0.1f);
        float prePauseY = lorenzo.getY();

        lorenzo.pause();
        lorenzo.update(0.0f);
        lorenzo.resume();
        lorenzo.update(0.05f);

        // Velocity was negative (moving upward), so after resume Y should decrease below prePauseY.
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

}
