package com.vocom.GameObjects;

import com.badlogic.gdx.math.Circle;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.vocom.Helpers.GameAudio;

public class Lorenzo {

    private final Vector2 position;
    private final Vector2 defPosition;
    private final Vector2 velocity;
    private final Vector2 acceleration;
    private final Vector2 originalVelocity;

    private float rotation;
    private float scaleX = 1f;
    private float scaleY = 1f;
    private final int width;
    private final float height;
    private int jumpGain;
    private int flyGain;
    private boolean freeJumpMode;

    private float baseGravity = DEFAULT_GRAVITY;
    private float gravityMultiplier = 1f;
    private float coyoteTimer = 0f;
    private float jumpBufferTimer = 0f;
    private float undersideImmunityTimer = 0f;
    private float bonkTimer = 0f;
    private float prevPadBottom = 0f;
    private int consecutiveAirFlaps = 0;

    private final float lastY;
    private boolean isAlive;
    private boolean isLanded;
    private boolean isJumped;
    private boolean isFlying;
    private boolean isSunken;
    private boolean lardDepleted;
    private boolean isFrozen;

    private int lardLevel;

    public static final float DEFAULT_GRAVITY = 250f;
    public static final float COYOTE_TIME = 0.10f;
    public static final float JUMP_BUFFER_TIME = 0.10f;
    public static final float BONK_STUN_TIME = 0.16f;
    public static final int DEFAULT_FLYGAIN = -215;
    public static final int DEFAULT_JUMPGAIN = -210;

    public static final int DEFAULT_LARDLEVEL = 90;
    public static final int DEFAULT_LARDMAXLEVEL = 120;
    public static final int DEFAULT_LARDFLYLOSS = 3;
    public static final int AIR_FLAP_LARD_STEP = 1;

    public enum MessageType {
        NEGATIVE, POSITIVE, NEUTRAL
    }

    private MessageType msgType;
    private String msg;

    private final Circle boundingCircle;
    private final Rectangle landingPad;
    private final GameAudio sound;

    private static final float MSG_DURATION = 0.75f;
    private float msgTimer = 0f;

    public Lorenzo(float x, float y, int width, int height, GameAudio sound) {
        this.width = width;
        this.height = height;
        this.lastY = y;
        this.sound = sound;

        position = new Vector2(x, y);
        defPosition = new Vector2(x, y);
        velocity = new Vector2(0, 0);
        originalVelocity = new Vector2(0, 0);
        acceleration = new Vector2(0, baseGravity);

        lardLevel = DEFAULT_LARDLEVEL;
        jumpGain = DEFAULT_JUMPGAIN;
        flyGain = DEFAULT_FLYGAIN;

        freeJumpMode = false;

        boundingCircle = new Circle();
        landingPad = new Rectangle();
        updateBoundingShapes();
        prevPadBottom = landingPad.y + landingPad.height;

        isAlive = true;
        isFrozen = true;
    }

    private void updateBoundingShapes() {
        boundingCircle.set(position.x + width / 2f, position.y + height / 2f, (height + width) / 4.75f);
        landingPad.set(position.x + 20f, position.y + height / 2f, width - 40f, height / 2.36f);
    }

    public void update(float delta) {
        prevPadBottom = landingPad.y + landingPad.height;

        if (!isLanded && coyoteTimer > 0f) {
            coyoteTimer -= delta;
            if (coyoteTimer <= 0f) {
                coyoteTimer = 0f;
                isJumped = true;
            }
        }

        if (jumpBufferTimer > 0f) {
            jumpBufferTimer = Math.max(0f, jumpBufferTimer - delta);
        }

        if (undersideImmunityTimer > 0f) {
            undersideImmunityTimer = Math.max(0f, undersideImmunityTimer - delta);
        }

        if (bonkTimer > 0f) {
            bonkTimer = Math.max(0f, bonkTimer - delta);
        }

        if (!isLanded) {
            acceleration.y = baseGravity * gravityMultiplier;
        }

        velocity.add(acceleration.x * delta, acceleration.y * delta);
        position.add(velocity.x * delta, velocity.y * delta);

        if (velocity.y > 420) {
            velocity.y = 420;
        }

        // Soft ceiling slide (no harsh downward slam)
        if (position.y < 1f) {
            position.y = 0f;
            velocity.y = Math.max(0f, velocity.y);
        }

        // Flying animation check
        if (isFlying && velocity.y > 0f) {
            this.setFlying(false);
        }

        // Smooth pitch tilt & squash-stretch recovery
        float targetRot = isLanded ? 0f : clamp(velocity.y * 0.045f, -16f, 20f);
        float rotLerp = Math.min(1f, delta * 12f);
        rotation += (targetRot - rotation) * rotLerp;

        float relax = Math.min(1f, delta * 10f);
        scaleX += (1f - scaleX) * relax;
        scaleY += (1f - scaleY) * relax;

        updateBoundingShapes();

        if (msgTimer > 0f) {
            msgTimer -= delta;
            if (msgTimer <= 0f) {
                msg = "";
                msgType = null;
                msgTimer = 0f;
            }
        }
    }

    public void updateReady(float runTime) {
        isFrozen = true;
        position.y = 2 * (float) Math.sin(7 * runTime) + lastY;
        updateBoundingShapes();
        prevPadBottom = landingPad.y + landingPad.height;
    }

    public void updatePaused(float runTime) {
    }

    public void bufferJump() {
        if (isAlive && !isFrozen) {
            jumpBufferTimer = JUMP_BUFFER_TIME;
        }
    }

    public void onClick() {
        if (isAlive && !isFrozen) {
            if (isJumped && coyoteTimer <= 0f) {
                if (bonkTimer > 0f) {
                    return;
                }
                // Guard against wasting lard at ceiling or weakening a faster bounce launch
                if ((position.y <= 2f && velocity.y <= 0f) || velocity.y < flyGain) {
                    return;
                }
                if (!isFreeJumpMode()) {
                    int cost = getNextAirFlapCost();
                    decreaseFat(cost);
                    consecutiveAirFlaps++;
                }
                sound.playFlySound();
                isFlying = true;
                velocity.y = Math.min(velocity.y, flyGain);
                scaleX = 0.94f;
                scaleY = 1.08f;
            } else {
                isJumped = true;
                isLanded = false;
                coyoteTimer = 0f;
                jumpBufferTimer = 0f;
                velocity.y = jumpGain;
                scaleX = 0.88f;
                scaleY = 1.15f;
                sound.playJumpSound();
            }
        }
        isFrozen = false;
    }

    public void decreaseFat(int by) {
        if ((lardLevel - by) > 0) {
            lardLevel = lardLevel - by;
        } else {
            lardLevel = 0;
            setLardDepleted(true);
        }
        setMsg("-" + by, MessageType.NEGATIVE);
    }

    public void increaseFat(int by) {
        if ((lardLevel + by) <= DEFAULT_LARDMAXLEVEL) {
            lardLevel = lardLevel + by;
        } else {
            lardLevel = DEFAULT_LARDMAXLEVEL;
        }
        if (lardLevel > 0) {
            lardDepleted = false;
        }
        setMsg("+" + by, MessageType.POSITIVE);
    }

    public MessageType getMsgType() {
        return msgType;
    }

    public void changeFat(int by) {
        changeFat(by, true);
    }

    public void changeFat(int by, boolean showMsg) {
        String text = "";
        MessageType type = null;

        if (by == 0) {
            type = MessageType.NEUTRAL;
        } else if (by > 0) {
            text = "+";
            type = MessageType.POSITIVE;
        } else {
            type = MessageType.NEGATIVE;
        }

        if ((lardLevel + by) >= DEFAULT_LARDMAXLEVEL) {
            lardLevel = DEFAULT_LARDMAXLEVEL;
        } else if ((lardLevel + by) <= 0) {
            lardLevel = 0;
            setLardDepleted(true);
        } else {
            lardLevel = lardLevel + by;
        }

        if (by > 0 && lardLevel > 0) {
            lardDepleted = false;
        }

        if (showMsg) {
            setMsg(text + by, type);
        }
    }

    public boolean land() {
        boolean newlyLanded = !isLanded;
        isJumped = false;
        isFlying = false;
        isLanded = true;
        coyoteTimer = COYOTE_TIME;
        consecutiveAirFlaps = 0;
        bonkTimer = 0f;
        velocity.y = 0;
        acceleration.y = 0;

        if (jumpBufferTimer > 0f && isAlive && !isFrozen) {
            jumpBufferTimer = 0f;
            isJumped = true;
            isLanded = false;
            coyoteTimer = 0f;
            velocity.y = jumpGain;
            scaleX = 0.88f;
            scaleY = 1.15f;
            sound.playJumpSound();
            return newlyLanded;
        }

        if (newlyLanded) {
            scaleX = 1.16f;
            scaleY = 0.86f;
            sound.playLandSound();
        }
        return newlyLanded;
    }

    public void unland() {
        if (isLanded) {
            isLanded = false;
            coyoteTimer = COYOTE_TIME;
            acceleration.y = baseGravity * gravityMultiplier;
        }
    }

    public void die() {
        isAlive = false;
        velocity.y = 0;
    }

    public void pause() {
        originalVelocity.set(velocity);
        velocity.set(0, 0);
    }

    public void resume() {
        velocity.set(originalVelocity);
    }

    public void bounceDown() {
        isFlying = false;
        isLanded = false;
        isJumped = true;
        coyoteTimer = 0f;
        bonkTimer = BONK_STUN_TIME;
        velocity.y = 160f;
        scaleX = 1.12f;
        scaleY = 0.88f;
        sound.playBonkSound();
    }

    public void boostUp(float upwardVelocity) {
        isLanded = false;
        isJumped = true;
        isFlying = true;
        coyoteTimer = 0f;
        jumpBufferTimer = 0f;
        consecutiveAirFlaps = 0;
        bonkTimer = 0f;
        velocity.y = upwardVelocity;
        scaleX = 0.86f;
        scaleY = 1.18f;
    }

    public void resetAirFlapStreak() {
        consecutiveAirFlaps = 0;
        bonkTimer = 0f;
    }

    public void grantUndersideImmunity(float seconds) {
        if (seconds > undersideImmunityTimer) {
            undersideImmunityTimer = seconds;
        }
    }

    public boolean hasUndersideImmunity() {
        return undersideImmunityTimer > 0f;
    }

    public void clampBottom(float maxY) {
        if (position.y > maxY) {
            position.y = maxY;
            updateBoundingShapes();
        }
    }

    public void onRestart() {
        rotation = 0f;
        scaleX = 1f;
        scaleY = 1f;
        position.set(defPosition);
        velocity.set(0, 0);
        originalVelocity.set(0, 0);
        gravityMultiplier = 1f;
        acceleration.set(0, baseGravity);
        coyoteTimer = 0f;
        jumpBufferTimer = 0f;
        undersideImmunityTimer = 0f;
        bonkTimer = 0f;
        consecutiveAirFlaps = 0;
        msg = "";
        msgType = null;
        msgTimer = 0f;

        isAlive = true;
        isFrozen = true;
        isJumped = false;
        isFlying = false;
        isLanded = false;
        isSunken = false;

        lardDepleted = false;
        lardLevel = DEFAULT_LARDLEVEL;
        updateBoundingShapes();
        prevPadBottom = landingPad.y + landingPad.height;
    }

    public void correctYpos(float platformY) {
        float yDif = (position.y + this.height) - (this.landingPad.getY() - this.landingPad.getHeight());
        position.y = platformY - yDif + 1;
        updateBoundingShapes();
    }

    public float getBaseGravity() {
        return baseGravity;
    }

    public void setBaseGravity(float baseGravity) {
        this.baseGravity = baseGravity;
        if (!isLanded) {
            acceleration.y = baseGravity * gravityMultiplier;
        }
    }

    public float getGravityMultiplier() {
        return gravityMultiplier;
    }

    public void setGravityMultiplier(float gravityMultiplier) {
        this.gravityMultiplier = gravityMultiplier;
        if (!isLanded) {
            acceleration.y = baseGravity * gravityMultiplier;
        }
    }

    public float getVelocityY() {
        return velocity.y;
    }

    public float getPrevPadBottom() {
        return prevPadBottom;
    }

    public float getCoyoteTimer() {
        return coyoteTimer;
    }

    public float getJumpBufferTimer() {
        return jumpBufferTimer;
    }

    public int getConsecutiveAirFlaps() {
        return consecutiveAirFlaps;
    }

    public int getNextAirFlapCost() {
        return DEFAULT_LARDFLYLOSS + consecutiveAirFlaps * AIR_FLAP_LARD_STEP;
    }

    public float getBonkTimer() {
        return bonkTimer;
    }

    public float getX() {
        return position.x;
    }

    public float getY() {
        return position.y;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public float getRotation() {
        return rotation;
    }

    public float getScaleX() {
        return scaleX;
    }

    public float getScaleY() {
        return scaleY;
    }

    public Circle getBoundingCircle() {
        return boundingCircle;
    }

    public Rectangle getLandingPad() {
        return landingPad;
    }

    public boolean isAlive() {
        return isAlive;
    }

    public boolean isJumped() {
        return isJumped;
    }

    public void setJumped(boolean isJumped) {
        this.isJumped = isJumped;
    }

    public boolean isFlying() {
        return isFlying;
    }

    public void setFlying(boolean isFlying) {
        this.isFlying = isFlying;
    }

    public boolean isLanded() {
        return isLanded;
    }

    public void setLanded(boolean isLanded) {
        this.isLanded = isLanded;
    }

    public boolean isSunken() {
        return isSunken;
    }

    public void setSunken(boolean isSunken) {
        this.isSunken = isSunken;
    }

    public int getLardLevel() {
        return lardLevel;
    }

    public void setLardLevel(int lardLevel) {
        this.lardLevel = lardLevel;
    }

    public boolean isLardDepleted() {
        return lardDepleted;
    }

    public void setLardDepleted(boolean lardDepleted) {
        this.lardDepleted = lardDepleted;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg, MessageType msgType) {
        this.msg = msg;
        this.msgType = msgType;
        this.msgTimer = MSG_DURATION;
    }

    public int getJumpGain() {
        return jumpGain;
    }

    public void setJumpGain(int jumpGain) {
        this.jumpGain = jumpGain;
    }

    public int getFlyGain() {
        return flyGain;
    }

    public void setFlyGain(int flyGain) {
        this.flyGain = flyGain;
    }

    public void resetGains() {
        this.jumpGain = DEFAULT_JUMPGAIN;
        this.flyGain = DEFAULT_FLYGAIN;
        this.gravityMultiplier = 1f;
        this.freeJumpMode = false;
        if (!isLanded) {
            acceleration.y = baseGravity;
        }
    }

    public boolean isFreeJumpMode() {
        return freeJumpMode;
    }

    public void setFreeJumpMode(boolean freeJumpMode) {
        this.freeJumpMode = freeJumpMode;
    }

    private static float clamp(float value, float min, float max) {
        if (value < min) return min;
        if (value > max) return max;
        return value;
    }

}
