package com.vocom.Helpers;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.vocom.UI.Button;

/**
 * Pure Java 8 typography & pill scrim helpers for Option C
 * (Fixed Retro Upheaval display font + Clean Roboto-Bold UI font).
 * All text helpers restore font scale and color to (1, WHITE) after drawing.
 */
public final class UiText {

    // Palette constants
    public static final float BTN_INK_R = 0.102f; // #1A1F2E dark charcoal for bright yellow buttons
    public static final float BTN_INK_G = 0.122f;
    public static final float BTN_INK_B = 0.180f;

    public static final float CARD_BG_R = 0.048f;
    public static final float CARD_BG_G = 0.072f;
    public static final float CARD_BG_B = 0.132f;
    public static final float CARD_BG_A = 0.92f;

    public static final float GOLD_R = 1.00f;
    public static final float GOLD_G = 0.85f;
    public static final float GOLD_B = 0.30f;

    public static final float BODY_R = 0.96f;
    public static final float BODY_G = 0.97f;
    public static final float BODY_B = 1.00f;

    public static final float MINT_R = 0.46f;
    public static final float MINT_G = 1.00f;
    public static final float MINT_B = 0.60f;

    public static final float CORAL_R = 1.00f;
    public static final float CORAL_G = 0.44f;
    public static final float CORAL_B = 0.40f;

    public static final float SKY_R = 0.68f;
    public static final float SKY_G = 0.88f;
    public static final float SKY_B = 1.00f;

    public static final float PILL_BG_R = 0.055f;
    public static final float PILL_BG_G = 0.088f;
    public static final float PILL_BG_B = 0.160f;

    private static volatile int hwCornerLeftPx = 0;
    private static volatile int hwCornerRightPx = 0;
    private static volatile int hwInsetVersion = 0;

    private UiText() {
    }

    public static void setHardwareCornerInsets(int leftPx, int rightPx) {
        int l = Math.max(0, leftPx);
        int r = Math.max(0, rightPx);
        if (l != hwCornerLeftPx || r != hwCornerRightPx) {
            hwCornerLeftPx = l;
            hwCornerRightPx = r;
            hwInsetVersion++;
        }
    }

    public static int getHardwareInsetVersion() {
        return hwInsetVersion;
    }

    public static float safeInsetLeft(float worldW, float screenW) {
        float scale = worldW > 0f ? screenW / worldW : 0f;
        float rawCutout = (scale > 0f && Gdx.graphics != null) ? Gdx.graphics.getSafeInsetLeft() / scale : 0f;
        float hwCorner = scale > 0f ? hwCornerLeftPx / scale : 0f;
        float mobileFloor = (Gdx.app != null
                && (Gdx.app.getType() == Application.ApplicationType.Android
                || Gdx.app.getType() == Application.ApplicationType.iOS)
                && worldW > 1100f) ? 38f : 0f;
        return Math.max(rawCutout, Math.max(hwCorner, mobileFloor));
    }

    public static float safeInsetRight(float worldW, float screenW) {
        float scale = worldW > 0f ? screenW / worldW : 0f;
        float rawCutout = (scale > 0f && Gdx.graphics != null) ? Gdx.graphics.getSafeInsetRight() / scale : 0f;
        float hwCorner = scale > 0f ? hwCornerRightPx / scale : 0f;
        float mobileFloor = (Gdx.app != null
                && (Gdx.app.getType() == Application.ApplicationType.Android
                || Gdx.app.getType() == Application.ApplicationType.iOS)
                && worldW > 1100f) ? 38f : 0f;
        return Math.max(rawCutout, Math.max(hwCorner, mobileFloor));
    }

    public static void drawFitLeft(SpriteBatch batch, BitmapFont font, GlyphLayout layout,
                                   String text, float x, float y, float maxW, float scale,
                                   float r, float g, float b, float a, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return;
        }
        font.getData().setScale(scale);
        layout.setText(font, text);
        if (maxW > 1f && layout.width > maxW) {
            font.getData().setScale(scale * (maxW / layout.width));
            layout.setText(font, text);
        }
        if (shadow) {
            font.setColor(0f, 0f, 0f, a * 0.50f);
            font.draw(batch, text, x + 1.5f, y + 1.5f);
        }
        font.setColor(r, g, b, a);
        font.draw(batch, text, x, y);
        font.setColor(Color.WHITE);
        font.getData().setScale(1f);
    }

    public static void drawFitCentered(SpriteBatch batch, BitmapFont font, GlyphLayout layout,
                                       String text, float cx, float y, float maxW, float scale,
                                       float r, float g, float b, float a, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return;
        }
        font.getData().setScale(scale);
        layout.setText(font, text);
        if (maxW > 1f && layout.width > maxW) {
            font.getData().setScale(scale * (maxW / layout.width));
            layout.setText(font, text);
        }
        float x = cx - layout.width * 0.5f;
        if (shadow) {
            font.setColor(0f, 0f, 0f, a * 0.50f);
            font.draw(batch, text, x + 1.5f, y + 1.5f);
        }
        font.setColor(r, g, b, a);
        font.draw(batch, text, x, y);
        font.setColor(Color.WHITE);
        font.getData().setScale(1f);
    }

    public static void drawFitRight(SpriteBatch batch, BitmapFont font, GlyphLayout layout,
                                    String text, float rightX, float y, float maxW, float scale,
                                    float r, float g, float b, float a, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return;
        }
        font.getData().setScale(scale);
        layout.setText(font, text);
        if (maxW > 1f && layout.width > maxW) {
            font.getData().setScale(scale * (maxW / layout.width));
            layout.setText(font, text);
        }
        float x = rightX - layout.width;
        if (shadow) {
            font.setColor(0f, 0f, 0f, a * 0.50f);
            font.draw(batch, text, x + 1.5f, y + 1.5f);
        }
        font.setColor(r, g, b, a);
        font.draw(batch, text, x, y);
        font.setColor(Color.WHITE);
        font.getData().setScale(1f);
    }

    public static void drawFitInRect(SpriteBatch batch, BitmapFont font, GlyphLayout layout,
                                     String text, float rx, float ry, float rw, float rh,
                                     float padX, float scale,
                                     float r, float g, float b, float a, boolean shadow) {
        if (text == null || text.isEmpty()) {
            return;
        }
        font.getData().setScale(scale);
        layout.setText(font, text);
        float maxW = rw - padX * 2f;
        if (maxW > 1f && layout.width > maxW) {
            font.getData().setScale(scale * (maxW / layout.width));
            layout.setText(font, text);
        }
        float tx = rx + (rw - layout.width) * 0.5f;
        float ty = ry + (rh - layout.height) * 0.5f;
        if (shadow) {
            font.setColor(0f, 0f, 0f, a * 0.50f);
            font.draw(batch, text, tx + 1.5f, ty + 1.5f);
        }
        font.setColor(r, g, b, a);
        font.draw(batch, text, tx, ty);
        font.setColor(Color.WHITE);
        font.getData().setScale(1f);
    }

    public static void drawFitInRect(SpriteBatch batch, BitmapFont font, GlyphLayout layout,
                                     String text, Rectangle rect, float padX, float scale,
                                     float r, float g, float b, float a, boolean shadow) {
        drawFitInRect(batch, font, layout, text, rect.x, rect.y, rect.width, rect.height,
                padX, scale, r, g, b, a, shadow);
    }

    /**
     * Draws high-contrast dark charcoal ink inside bright yellow UI buttons with
     * a subtle 1px bottom bevel highlight (no muddy dark shadow).
     */
    public static void drawButtonLabel(SpriteBatch batch, BitmapFont fontUi, GlyphLayout layout,
                                       String text, Button button, float scale) {
        if (text == null || text.isEmpty() || button == null) {
            return;
        }
        fontUi.getData().setScale(scale);
        layout.setText(fontUi, text);
        float maxW = button.getWidth() - 24f;
        if (maxW > 1f && layout.width > maxW) {
            fontUi.getData().setScale(scale * (maxW / layout.width));
            layout.setText(fontUi, text);
        }
        float tx = button.getX() + (button.getWidth() - layout.width) * 0.5f;
        float ty = button.getY() + (button.getHeight() - layout.height) * 0.5f + (button.isPressed() ? 1.5f : 0f);
        fontUi.setColor(1f, 0.97f, 0.82f, 0.45f);
        fontUi.draw(batch, text, tx, ty + 1f);
        fontUi.setColor(BTN_INK_R, BTN_INK_G, BTN_INK_B, 1f);
        fontUi.draw(batch, text, tx, ty);
        fontUi.setColor(Color.WHITE);
        fontUi.getData().setScale(1f);
    }

    public static void drawRoundedPill(ShapeRenderer sr, float x, float y, float w, float h,
                                       float r, float g, float b, float a,
                                       float br, float bg, float bb, float ba) {
        float rad = Math.min(12f, h * 0.42f);
        sr.setColor(br, bg, bb, ba);
        fillRoundRect(sr, x - 2f, y - 2f, w + 4f, h + 4f, rad + 1.5f);
        sr.setColor(r, g, b, a);
        fillRoundRect(sr, x, y, w, h, rad);
    }

    public static void fillRoundRect(ShapeRenderer sr, float x, float y, float w, float h, float rad) {
        float r = Math.min(rad, Math.min(w, h) * 0.5f);
        float innerW = Math.max(0f, w - 2f * r);
        float innerH = Math.max(0f, h - 2f * r);
        // Non-overlapping center and edge strips + 4 corner quarter-arcs to avoid double-alpha artifacts
        sr.rect(x + r, y, innerW, h);
        sr.rect(x, y + r, r, innerH);
        sr.rect(x + w - r, y + r, r, innerH);
        if (r > 0.5f) {
            sr.arc(x + r, y + r, r, 180f, 90f, 10);
            sr.arc(x + w - r, y + r, r, 270f, 90f, 10);
            sr.arc(x + w - r, y + h - r, r, 0f, 90f, 10);
            sr.arc(x + r, y + h - r, r, 90f, 90f, 10);
        }
    }

}
