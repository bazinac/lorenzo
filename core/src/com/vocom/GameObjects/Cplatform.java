package com.vocom.GameObjects;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Rectangle;

public class Cplatform extends Scrollable {

    public enum PlatformType {
        NORMAL, CRUMBLE, MOVING, BOUNCE, FAKE
    }

    private final Rectangle body;

    public static final int PLATFORM_HEIGHT = 31;
    public static final float CRUMBLE_DELAY = 0.17f;
    public static final float BOUNCE_VELOCITY = -335f;
    public static final float DISSOLVE_DURATION = 0.35f;

    private boolean isMet = false;
    private boolean landedOn = false;
    private int floorNumber = 0;
    private boolean borderCloud = false;
    private int baseWidth;

    private PlatformType type = PlatformType.NORMAL;
    private float baseY;
    private float moveAmplitude = 0f;
    private float moveSpeed = 0f;
    private float movePhase = 0f;
    private float age = 0f;

    private boolean crumbleTriggered = false;
    private float crumbleTimer = 0f;
    private boolean crumbleFalling = false;
    private float fallVelocity = 0f;
    private float shakeOffsetX = 0f;
    private float shakeOffsetY = 0f;

    private float bounceAnimTimer = 0f;

    private boolean dissolved = false;
    private float dissolveTimer = 0f;

    private float lastDeltaY = 0f;
    private float lastVelY = 0f;
    private float prevY = 0f;

    public static float bounceVelocityForGravity(float gravity) {
        float g = Math.max(180f, gravity);
        return clamp(-(float) Math.sqrt(2.0 * g * 165.0), -390f, -295f);
    }

    public Cplatform(float x, float y, int width, float scrollSpeed, int floorNumber, boolean borderCloud) {
        this(x, y, width, scrollSpeed, floorNumber, borderCloud, PlatformType.NORMAL, 0f, 0f, 0f);
    }

    public Cplatform(float x, float y, int width, float scrollSpeed, int floorNumber, boolean borderCloud,
                     PlatformType type, float moveAmplitude, float moveSpeed, float movePhase) {
        super(x, y, width, PLATFORM_HEIGHT, scrollSpeed);
        this.baseWidth = width;
        this.body = new Rectangle(x, y, width, PLATFORM_HEIGHT);
        this.floorNumber = floorNumber;
        this.borderCloud = borderCloud;
        this.type = type != null ? type : PlatformType.NORMAL;
        this.baseY = y;
        this.prevY = y;
        this.moveAmplitude = moveAmplitude;
        this.moveSpeed = moveSpeed;
        this.movePhase = movePhase;
    }

    @Override
    public void update(float delta) {
        prevY = position.y;
        super.update(delta);
        age += delta;

        if (bounceAnimTimer > 0f) {
            bounceAnimTimer = Math.max(0f, bounceAnimTimer - delta);
        }
        if (dissolveTimer > 0f) {
            dissolveTimer = Math.max(0f, dissolveTimer - delta);
        }

        if (type == PlatformType.MOVING && moveAmplitude > 0f) {
            float targetY = baseY + moveAmplitude * (float) Math.sin(movePhase + age * moveSpeed);
            position.y = clamp(targetY, 145f, 665f);
        } else if (type == PlatformType.CRUMBLE) {
            if (crumbleTriggered && !crumbleFalling) {
                crumbleTimer -= delta;
                shakeOffsetX = (float) Math.sin(age * 65f) * 4.5f;
                shakeOffsetY = (float) Math.cos(age * 78f) * 2.5f;
                if (crumbleTimer <= 0f) {
                    crumbleTimer = 0f;
                    crumbleFalling = true;
                    shakeOffsetX = 0f;
                    shakeOffsetY = 0f;
                }
            } else if (crumbleFalling) {
                fallVelocity += 760f * delta;
                position.y += fallVelocity * delta;
            } else {
                shakeOffsetX = 0f;
                shakeOffsetY = 0f;
            }
        }

        lastDeltaY = position.y - prevY;
        lastVelY = delta > 0.0001f ? (lastDeltaY / delta) : 0f;
        body.set(position.x, position.y, width, PLATFORM_HEIGHT);
    }

    public void reset(float newX, float newY, int newWidth, float scrollSpeed, int floorNumber, boolean borderCloud) {
        reset(newX, newY, newWidth, scrollSpeed, floorNumber, borderCloud, PlatformType.NORMAL, 0f, 0f, 0f);
    }

    public void reset(float newX, float newY, int newWidth, float scrollSpeed, int floorNumber, boolean borderCloud,
                      PlatformType type, float moveAmplitude, float moveSpeed, float movePhase) {
        super.reset(newX);
        this.position.y = newY;
        this.baseY = newY;
        this.baseWidth = newWidth;
        this.width = newWidth;
        this.velocity.set(scrollSpeed, 0f);
        this.floorNumber = floorNumber;
        this.borderCloud = borderCloud;
        this.type = type != null ? type : PlatformType.NORMAL;
        this.moveAmplitude = moveAmplitude;
        this.moveSpeed = moveSpeed;
        this.movePhase = movePhase;
        this.age = 0f;
        this.crumbleTriggered = false;
        this.crumbleTimer = 0f;
        this.crumbleFalling = false;
        this.fallVelocity = 0f;
        this.shakeOffsetX = 0f;
        this.shakeOffsetY = 0f;
        this.bounceAnimTimer = 0f;
        this.dissolved = false;
        this.dissolveTimer = 0f;
        this.lastDeltaY = 0f;
        this.lastVelY = 0f;
        this.prevY = newY;
        this.isMet = false;
        this.landedOn = false;
        this.body.set(position.x, position.y, width, PLATFORM_HEIGHT);
    }

    public void setWidthMultiplier(float multiplier) {
        int scaled = Math.max(80, Math.round(baseWidth * multiplier));
        this.width = scaled;
        this.body.set(position.x, position.y, scaled, PLATFORM_HEIGHT);
    }

    public int getBaseWidth() {
        return baseWidth;
    }

    public void resetScrollSpeed(int scrollSpeed) {
        velocity.set(scrollSpeed, 0f);
    }

    public boolean isSupporting(Lorenzo lor) {
        if (lor == null) {
            return false;
        }
        Rectangle pad = lor.getLandingPad();
        return position.x < pad.x + pad.width && position.x + width > pad.x;
    }

    public char isCrashedBy(Lorenzo lor) {
        // 'L' = landing on top, 'J' = bounce pad launch, 'B' = underside bump, '0' = no collision
        Rectangle pad = lor.getLandingPad();
        float padBottom = pad.y + pad.height;

        if (type == PlatformType.FAKE) {
            if (!dissolved && (Intersector.overlaps(pad, body) || Intersector.overlaps(lor.getBoundingCircle(), body))) {
                dissolved = true;
                dissolveTimer = DISSOLVE_DURATION;
            }
            return '0';
        }

        if (type == PlatformType.CRUMBLE && crumbleFalling) {
            return '0';
        }

        if (position.x < pad.x + pad.width && position.x + width > pad.x) {
            if (type == PlatformType.MOVING && lor.isLanded() && lor.getVelocityY() >= 0f
                    && Math.abs(position.y - padBottom) <= 14f) {
                lor.correctYpos(position.y);
                return 'L';
            }

            // Swept one-way top landing: only catch downward/co-moving approaches (never eat upward jumps)
            boolean descendingOntoTop = lor.getVelocityY() >= 0f && lor.getVelocityY() >= lastVelY - 15f;
            boolean sweptCross = lor.getPrevPadBottom() <= prevY + 12f && padBottom >= position.y;
            boolean restingOverlap = position.y >= pad.y + pad.height * 0.55f && Intersector.overlaps(pad, body);

            if (descendingOntoTop && (sweptCross || restingOverlap)) {
                if (type == PlatformType.BOUNCE) {
                    bounceAnimTimer = 0.25f;
                    lor.correctYpos(position.y);
                    return 'J';
                }
                if (type == PlatformType.CRUMBLE && !crumbleTriggered) {
                    crumbleTriggered = true;
                    crumbleTimer = CRUMBLE_DELAY;
                }
                lor.correctYpos(position.y);
                return 'L';
            } else if (!lor.hasUndersideImmunity()
                    && lor.getVelocityY() < 0f
                    && position.y + PLATFORM_HEIGHT * 0.5f < pad.y + pad.height * 0.55f
                    && Intersector.overlaps(lor.getBoundingCircle(), body)) {
                return 'B';
            }
        }
        return '0';
    }

    public boolean isMet() {
        return isMet;
    }

    public void setMet(boolean b) {
        isMet = b;
    }

    public boolean isLandedOn() {
        return landedOn;
    }

    public void setLandedOn(boolean landedOn) {
        this.landedOn = landedOn;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public boolean isBorderCloud() {
        return borderCloud;
    }

    public PlatformType getType() {
        return type;
    }

    public boolean isCrumbling() {
        return type == PlatformType.CRUMBLE && crumbleTriggered && !crumbleFalling;
    }

    public boolean isCrumbleFalling() {
        return type == PlatformType.CRUMBLE && crumbleFalling;
    }

    public float getCrumbleProgress() {
        if (type != PlatformType.CRUMBLE || !crumbleTriggered) {
            return 0f;
        }
        if (crumbleFalling) {
            return 1f;
        }
        return clamp(1f - crumbleTimer / CRUMBLE_DELAY, 0f, 1f);
    }

    public float getShakeOffsetX() {
        return shakeOffsetX;
    }

    public float getShakeOffsetY() {
        return shakeOffsetY;
    }

    public float getBounceAnimTimer() {
        return bounceAnimTimer;
    }

    public boolean isDissolved() {
        return dissolved;
    }

    public float getDissolveTimer() {
        return dissolveTimer;
    }

    public float getMoveAmplitude() {
        return moveAmplitude;
    }

    public float getBaseY() {
        return baseY;
    }

    public float getLastDeltaY() {
        return lastDeltaY;
    }

    public float getLastVelY() {
        return lastVelY;
    }

    public Rectangle getBoundingRectangle() {
        return body;
    }

    private static float clamp(float value, float min, float max) {
        if (value < min) return min;
        if (value > max) return max;
        return value;
    }

}
