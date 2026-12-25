package com.vocom.GameObjects;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Rectangle;

public class Cplatform extends Scrollable {

    private final Rectangle body;

    public static final int PLATFORM_HEIGHT = 31;

    private boolean isMet = false;
    private int floorNumber = 0;
    private boolean borderCloud = false;
    private int baseWidth;

    public Cplatform(float x, float y, int width, float scrollSpeed, int floorNumber, boolean borderCloud) {
        super(x, y, width, PLATFORM_HEIGHT, scrollSpeed);
        this.baseWidth = width;
        this.body = new Rectangle(x, y, width, PLATFORM_HEIGHT);
        this.floorNumber = floorNumber;
        this.borderCloud = borderCloud;
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        body.set(position.x, position.y, width, PLATFORM_HEIGHT);
    }

    public void reset(float newX, float newY, int newWidth, float scrollSpeed, int floorNumber, boolean borderCloud) {
        super.reset(newX);
        this.position.y = newY;
        this.baseWidth = newWidth;
        this.width = newWidth;
        this.velocity.set(scrollSpeed, 0f);
        this.floorNumber = floorNumber;
        this.borderCloud = borderCloud;
        this.isMet = false;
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

    public char isCrashedBy(Lorenzo lor) {
        // 'L' = landing on top, 'B' = underside bump, '0' = no collision
        Rectangle pad = lor.getLandingPad();
        if (position.x < pad.x + pad.width && position.x + width > pad.x) {
            float snapThreshold = lor.getVelocityY() >= 0f
                    ? pad.y + pad.height * 0.65f
                    : pad.y + pad.height / 1.3f;
            if (position.y >= snapThreshold) {
                if (Intersector.overlaps(pad, body)) {
                    lor.correctYpos(position.y);
                    return 'L';
                }
            } else if (lor.getVelocityY() < 0f && Intersector.overlaps(lor.getBoundingCircle(), body)) {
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

    public int getFloorNumber() {
        return floorNumber;
    }

    public boolean isBorderCloud() {
        return borderCloud;
    }

    public Rectangle getBoundingRectangle() {
        return body;
    }

}
