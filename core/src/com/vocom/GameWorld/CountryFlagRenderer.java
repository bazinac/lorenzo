package com.vocom.GameWorld;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Pure ShapeRenderer vector flags for all 10 countries in Y-down camera space
 * (y increases downward; ShapeRenderer.arc sweeps clockwise: 0=right, 90=down, 180=left, 270=up).
 */
public final class CountryFlagRenderer {

    private static final float[][] GEORGIA_CROSS_CENTERS = {
            {0.25f, 0.22f}, {0.75f, 0.22f},
            {0.25f, 0.78f}, {0.75f, 0.78f}
    };

    private CountryFlagRenderer() {
    }

    public static void drawFlag(ShapeRenderer sr, String countryId, float x, float y, float w, float h, float alpha) {
        if (countryId == null || alpha <= 0.01f) {
            return;
        }

        if ("nepal".equals(countryId)) {
            drawNepal(sr, x, y, w, h, alpha);
            return;
        }

        // Subtle drop shadow and crisp white frame
        sr.setColor(0f, 0f, 0f, alpha * 0.38f);
        sr.rect(x + 4f, y + 4f, w, h);
        sr.setColor(1f, 1f, 1f, alpha * 0.92f);
        sr.rect(x - 3f, y - 3f, w + 6f, h + 6f);

        if ("czechia".equals(countryId)) {
            drawCzechia(sr, x, y, w, h, alpha);
        } else if ("greece".equals(countryId)) {
            drawGreece(sr, x, y, w, h, alpha);
        } else if ("turkey".equals(countryId)) {
            drawTurkey(sr, x, y, w, h, alpha);
        } else if ("georgia".equals(countryId)) {
            drawGeorgia(sr, x, y, w, h, alpha);
        } else if ("russia".equals(countryId)) {
            drawRussia(sr, x, y, w, h, alpha);
        } else if ("india".equals(countryId)) {
            drawIndia(sr, x, y, w, h, alpha);
        } else if ("china".equals(countryId)) {
            drawChina(sr, x, y, w, h, alpha);
        } else if ("south_korea".equals(countryId)) {
            drawSouthKorea(sr, x, y, w, h, alpha);
        } else if ("japan".equals(countryId)) {
            drawJapan(sr, x, y, w, h, alpha);
        } else {
            sr.setColor(0.2f, 0.4f, 0.7f, alpha);
            sr.rect(x, y, w, h);
        }
    }

    private static void drawCzechia(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        sr.setColor(1f, 1f, 1f, a);
        sr.rect(x, y, w, h * 0.5f);
        sr.setColor(0.84f, 0.08f, 0.11f, a);
        sr.rect(x, y + h * 0.5f, w, h * 0.5f);
        sr.setColor(0.07f, 0.27f, 0.49f, a);
        sr.triangle(x, y, x + w * 0.5f, y + h * 0.5f, x, y + h);
    }

    private static void drawGreece(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        float stripeH = h / 9f;
        for (int i = 0; i < 9; i++) {
            if (i % 2 == 0) {
                sr.setColor(0.05f, 0.37f, 0.69f, a);
            } else {
                sr.setColor(1f, 1f, 1f, a);
            }
            sr.rect(x, y + i * stripeH, w, stripeH + 0.5f);
        }
        float cantonW = w * 0.38f;
        float cantonH = stripeH * 5f;
        sr.setColor(0.05f, 0.37f, 0.69f, a);
        sr.rect(x, y, cantonW, cantonH);
        sr.setColor(1f, 1f, 1f, a);
        float crossThick = stripeH;
        sr.rect(x + (cantonW - crossThick) * 0.5f, y, crossThick, cantonH);
        sr.rect(x, y + (cantonH - crossThick) * 0.5f, cantonW, crossThick);
    }

    private static void drawTurkey(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        sr.setColor(0.89f, 0.04f, 0.09f, a);
        sr.rect(x, y, w, h);

        // White crescent
        float cx = x + w * 0.43f;
        float cy = y + h * 0.5f;
        float outerR = h * 0.28f;
        float innerR = h * 0.22f;
        sr.setColor(1f, 1f, 1f, a);
        sr.circle(cx, cy, outerR, 28);
        sr.setColor(0.89f, 0.04f, 0.09f, a);
        sr.circle(cx + h * 0.075f, cy, innerR, 28);

        // White 5-point star
        sr.setColor(1f, 1f, 1f, a);
        drawStar(sr, x + w * 0.68f, cy, h * 0.135f, h * 0.052f, -18f);
    }

    private static void drawGeorgia(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        sr.setColor(1f, 1f, 1f, a);
        sr.rect(x, y, w, h);

        sr.setColor(1f, 0f, 0f, a);
        float t = h * 0.18f;
        sr.rect(x + (w - t) * 0.5f, y, t, h);
        sr.rect(x, y + (h - t) * 0.5f, w, t);

        // 4 small quadrant crosses
        float arm = h * 0.17f;
        float st = h * 0.045f;
        for (int i = 0; i < GEORGIA_CROSS_CENTERS.length; i++) {
            float qx = x + w * GEORGIA_CROSS_CENTERS[i][0];
            float qy = y + h * GEORGIA_CROSS_CENTERS[i][1];
            sr.rect(qx - st * 0.5f, qy - arm * 0.5f, st, arm);
            sr.rect(qx - arm * 0.5f, qy - st * 0.5f, arm, st);
        }
    }

    private static void drawRussia(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        float sh = h / 3f;
        sr.setColor(1f, 1f, 1f, a);
        sr.rect(x, y, w, sh + 0.5f);
        sr.setColor(0f, 0.22f, 0.65f, a);
        sr.rect(x, y + sh, w, sh + 0.5f);
        sr.setColor(0.84f, 0.17f, 0.12f, a);
        sr.rect(x, y + 2f * sh, w, sh);
    }

    private static void drawIndia(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        float sh = h / 3f;
        sr.setColor(1f, 0.60f, 0.20f, a);
        sr.rect(x, y, w, sh + 0.5f);
        sr.setColor(1f, 1f, 1f, a);
        sr.rect(x, y + sh, w, sh + 0.5f);
        sr.setColor(0.07f, 0.53f, 0.03f, a);
        sr.rect(x, y + 2f * sh, w, sh);

        // Ashoka Chakra ring and 12 crisp spokes
        float cx = x + w * 0.5f;
        float cy = y + h * 0.5f;
        float r = sh * 0.42f;
        sr.setColor(0f, 0f, 0.5f, a);
        sr.circle(cx, cy, r, 24);
        sr.setColor(1f, 1f, 1f, a);
        sr.circle(cx, cy, r * 0.80f, 24);
        sr.setColor(0f, 0f, 0.5f, a);
        for (int i = 0; i < 12; i++) {
            float rad = i * (MathUtils.PI2 / 12f);
            float ex = cx + MathUtils.cos(rad) * r * 0.84f;
            float ey = cy + MathUtils.sin(rad) * r * 0.84f;
            sr.rectLine(cx, cy, ex, ey, 1.4f);
        }
        sr.circle(cx, cy, r * 0.18f, 12);
    }

    private static void drawNepal(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        // Center the iconic double-pennant cleanly inside the flag slot
        float nw = h * 0.82f;
        float ox = x + (w - nw) * 0.5f;
        float b = 5f;

        // Drop shadow
        sr.setColor(0f, 0f, 0f, a * 0.35f);
        sr.triangle(ox + 4f, y + 4f, ox + nw * 0.88f + 4f, y + h * 0.44f + 4f, ox + 4f, y + h * 0.44f + 4f);
        sr.triangle(ox + 4f, y + h * 0.30f + 4f, ox + nw + 4f, y + h + 4f, ox + 4f, y + h + 4f);

        // Navy outer border
        sr.setColor(0f, 0.22f, 0.58f, a);
        sr.triangle(ox, y, ox + nw * 0.88f, y + h * 0.44f, ox, y + h * 0.44f);
        sr.triangle(ox, y + h * 0.30f, ox + nw, y + h, ox, y + h);

        // Crimson inner field
        sr.setColor(0.86f, 0.08f, 0.24f, a);
        sr.triangle(ox + b, y + b * 1.4f, ox + nw * 0.88f - b * 2.2f, y + h * 0.44f - b * 0.6f, ox + b, y + h * 0.44f - b * 0.6f);
        sr.triangle(ox + b, y + h * 0.30f + b * 1.5f, ox + nw - b * 2.6f, y + h - b, ox + b, y + h - b);

        // Upper white moon crescent (upward-opening bowl in Y-down space)
        float mx = ox + nw * 0.29f;
        float my = y + h * 0.29f;
        sr.setColor(1f, 1f, 1f, a);
        sr.circle(mx, my, h * 0.095f, 20);
        sr.setColor(0.86f, 0.08f, 0.24f, a);
        sr.circle(mx, my - h * 0.032f, h * 0.085f, 20);
        sr.setColor(1f, 1f, 1f, a);
        drawStar(sr, mx, my + h * 0.01f, h * 0.055f, h * 0.025f, -90f);

        // Lower white sun
        float sx = ox + nw * 0.31f;
        float sy = y + h * 0.72f;
        drawStar(sr, sx, sy, h * 0.115f, h * 0.068f, -90f);
    }

    private static void drawChina(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        sr.setColor(0.87f, 0.16f, 0.06f, a);
        sr.rect(x, y, w, h);

        sr.setColor(1f, 0.87f, 0f, a);
        drawStar(sr, x + w * 0.20f, y + h * 0.27f, h * 0.15f, h * 0.058f, -90f);
        drawStar(sr, x + w * 0.34f, y + h * 0.12f, h * 0.055f, h * 0.022f, -65f);
        drawStar(sr, x + w * 0.40f, y + h * 0.22f, h * 0.055f, h * 0.022f, -45f);
        drawStar(sr, x + w * 0.40f, y + h * 0.36f, h * 0.055f, h * 0.022f, -90f);
        drawStar(sr, x + w * 0.34f, y + h * 0.46f, h * 0.055f, h * 0.022f, -110f);
    }

    private static void drawSouthKorea(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        sr.setColor(1f, 1f, 1f, a);
        sr.rect(x, y, w, h);

        float cx = x + w * 0.5f;
        float cy = y + h * 0.5f;
        float r = h * 0.26f;

        // Taegeuk: red top half (180..360 deg in Y-down), blue bottom half (0..180 deg in Y-down)
        sr.setColor(0.80f, 0.18f, 0.24f, a);
        sr.arc(cx, cy, r, 180f, 180f, 28);
        sr.setColor(0f, 0.28f, 0.63f, a);
        sr.arc(cx, cy, r, 0f, 180f, 28);
        // S-curve swirl halves
        sr.setColor(0.80f, 0.18f, 0.24f, a);
        sr.circle(cx - r * 0.5f, cy, r * 0.5f, 18);
        sr.setColor(0f, 0.28f, 0.63f, a);
        sr.circle(cx + r * 0.5f, cy, r * 0.5f, 18);

        // 4 stylized black corner trigrams
        sr.setColor(0.08f, 0.08f, 0.08f, a);
        drawTrigram(sr, cx - w * 0.26f, y + h * 0.22f, h * 0.18f, -0.58f);
        drawTrigram(sr, cx + w * 0.26f, y + h * 0.22f, h * 0.18f, 0.58f);
        drawTrigram(sr, cx - w * 0.26f, y + h * 0.78f, h * 0.18f, 0.58f);
        drawTrigram(sr, cx + w * 0.26f, y + h * 0.78f, h * 0.18f, -0.58f);
    }

    private static void drawTrigram(ShapeRenderer sr, float cx, float cy, float len, float angleRad) {
        float dx = MathUtils.cos(angleRad) * (len * 0.5f);
        float dy = MathUtils.sin(angleRad) * (len * 0.5f);
        float nx = -MathUtils.sin(angleRad) * 5.5f;
        float ny = MathUtils.cos(angleRad) * 5.5f;
        for (int b = -1; b <= 1; b++) {
            float ox = nx * b;
            float oy = ny * b;
            sr.rectLine(cx - dx + ox, cy - dy + oy, cx + dx + ox, cy + dy + oy, 3f);
        }
    }

    private static void drawJapan(ShapeRenderer sr, float x, float y, float w, float h, float a) {
        sr.setColor(1f, 1f, 1f, a);
        sr.rect(x, y, w, h);
        sr.setColor(0.74f, 0f, 0.18f, a);
        sr.circle(x + w * 0.5f, y + h * 0.5f, h * 0.30f, 32);
    }

    private static void drawStar(ShapeRenderer sr, float cx, float cy, float outerR, float innerR, float startDeg) {
        int points = 5;
        float step = 360f / (points * 2f);
        for (int i = 0; i < points * 2; i++) {
            float a1 = (startDeg + i * step) * MathUtils.degreesToRadians;
            float a2 = (startDeg + (i + 1) * step) * MathUtils.degreesToRadians;
            float r1 = (i % 2 == 0) ? outerR : innerR;
            float r2 = ((i + 1) % 2 == 0) ? outerR : innerR;
            sr.triangle(
                    cx, cy,
                    cx + MathUtils.cos(a1) * r1, cy + MathUtils.sin(a1) * r1,
                    cx + MathUtils.cos(a2) * r2, cy + MathUtils.sin(a2) * r2
            );
        }
    }

}
