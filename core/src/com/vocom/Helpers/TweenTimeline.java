package com.vocom.Helpers;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.math.Interpolation;

public class TweenTimeline {

    public interface Step {
        /**
         * Advances the step by {@code delta} seconds.
         * @return {@code true} when the step has finished.
         */
        boolean update(float delta);

        /**
         * Whether this step consumes frame time. Instant steps (like {@code call})
         * execute immediately without preventing subsequent steps in the same frame.
         */
        default boolean isInstant() {
            return false;
        }
    }

    private final List<Step> steps = new ArrayList<Step>();
    private int currentIndex = 0;

    public TweenTimeline add(Step step) {
        steps.add(step);
        return this;
    }

    public TweenTimeline delay(float seconds) {
        return add(delayStep(seconds));
    }

    public TweenTimeline call(Runnable action) {
        return add(callStep(action));
    }

    public TweenTimeline parallel(Step... parallelSteps) {
        return add(parallelStep(parallelSteps));
    }

    public boolean isComplete() {
        return currentIndex >= steps.size();
    }

    public void update(float delta) {
        boolean timedStepTicked = false;
        while (currentIndex < steps.size()) {
            Step step = steps.get(currentIndex);
            if (!step.isInstant() && timedStepTicked) {
                break;
            }
            boolean done = step.update(delta);
            if (!step.isInstant()) {
                timedStepTicked = true;
            }
            if (!done) {
                break;
            }
            currentIndex++;
        }
    }

    public static Step delayStep(final float duration) {
        return new Step() {
            private float elapsed = 0f;

            @Override
            public boolean update(float delta) {
                elapsed += delta;
                return elapsed >= duration;
            }
        };
    }

    public static Step callStep(final Runnable action) {
        return new Step() {
            private boolean executed = false;

            @Override
            public boolean update(float delta) {
                if (!executed) {
                    executed = true;
                    action.run();
                }
                return true;
            }

            @Override
            public boolean isInstant() {
                return true;
            }
        };
    }

    public static Step parallelStep(final Step... childSteps) {
        return new Step() {
            private final boolean[] finished = new boolean[childSteps.length];

            @Override
            public boolean update(float delta) {
                boolean allDone = true;
                for (int i = 0; i < childSteps.length; i++) {
                    if (!finished[i]) {
                        finished[i] = childSteps[i].update(delta);
                        if (!finished[i]) {
                            allDone = false;
                        }
                    }
                }
                return allDone;
            }
        };
    }

    public static Step fadeSprite(final Sprite sprite, final float targetAlpha, final float duration, final Interpolation interpolation) {
        return new Step() {
            private boolean started = false;
            private float startAlpha = 0f;
            private float elapsed = 0f;

            @Override
            public boolean update(float delta) {
                if (!started) {
                    started = true;
                    startAlpha = sprite.getColor().a;
                }
                if (duration <= 0f) {
                    sprite.setColor(1f, 1f, 1f, targetAlpha);
                    return true;
                }
                elapsed = Math.min(duration, elapsed + delta);
                float t = interpolation.apply(elapsed / duration);
                float value = startAlpha + (targetAlpha - startAlpha) * t;
                sprite.setColor(1f, 1f, 1f, value);
                return elapsed >= duration;
            }
        };
    }

    public static Step moveSpriteX(final Sprite sprite, final float targetX, final float duration, final Interpolation interpolation) {
        return new Step() {
            private boolean started = false;
            private float startX = 0f;
            private float elapsed = 0f;

            @Override
            public boolean update(float delta) {
                if (!started) {
                    started = true;
                    startX = sprite.getX();
                }
                if (duration <= 0f) {
                    sprite.setX(targetX);
                    return true;
                }
                elapsed = Math.min(duration, elapsed + delta);
                float t = interpolation.apply(elapsed / duration);
                sprite.setX(startX + (targetX - startX) * t);
                return elapsed >= duration;
            }
        };
    }

    public static Step moveSpriteY(final Sprite sprite, final float targetY, final float duration, final Interpolation interpolation) {
        return new Step() {
            private boolean started = false;
            private float startY = 0f;
            private float elapsed = 0f;

            @Override
            public boolean update(float delta) {
                if (!started) {
                    started = true;
                    startY = sprite.getY();
                }
                if (duration <= 0f) {
                    sprite.setY(targetY);
                    return true;
                }
                elapsed = Math.min(duration, elapsed + delta);
                float t = interpolation.apply(elapsed / duration);
                sprite.setY(startY + (targetY - startY) * t);
                return elapsed >= duration;
            }
        };
    }

    public static Step fadeFont(final BitmapFont font, final float targetAlpha, final float duration, final Interpolation interpolation) {
        return new Step() {
            private boolean started = false;
            private float startAlpha = 0f;
            private float elapsed = 0f;

            @Override
            public boolean update(float delta) {
                if (!started) {
                    started = true;
                    startAlpha = font.getColor().a;
                }
                if (duration <= 0f) {
                    font.setColor(1f, 1f, 1f, targetAlpha);
                    return true;
                }
                elapsed = Math.min(duration, elapsed + delta);
                float t = interpolation.apply(elapsed / duration);
                float value = startAlpha + (targetAlpha - startAlpha) * t;
                font.setColor(1f, 1f, 1f, value);
                return elapsed >= duration;
            }
        };
    }

}
