package com.vocom.Helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Interpolation;

class TweenTimelineTest {

    @Test
    void executesSequentialStepsAndInstantCallsInOrder() {
        List<String> events = new ArrayList<String>();
        TweenTimeline timeline = new TweenTimeline()
                .call(() -> events.add("start"))
                .delay(1.0f)
                .call(() -> events.add("middle"))
                .delay(0.5f)
                .call(() -> events.add("end"));

        timeline.update(0.4f);
        assertEquals(Collections.singletonList("start"), events);
        assertFalse(timeline.isComplete());

        timeline.update(0.6f);
        assertEquals(Arrays.asList("start", "middle"), events);
        assertFalse(timeline.isComplete());

        timeline.update(0.5f);
        assertEquals(Arrays.asList("start", "middle", "end"), events);
        assertTrue(timeline.isComplete());
    }

    @Test
    void parallelStepCompletesOnlyWhenAllChildrenFinish() {
        boolean[] finished = new boolean[2];
        TweenTimeline timeline = new TweenTimeline()
                .parallel(
                        TweenTimeline.delayStep(0.5f),
                        TweenTimeline.delayStep(1.5f)
                )
                .call(() -> {
                    finished[0] = true;
                    finished[1] = true;
                });

        timeline.update(0.6f);
        assertFalse(finished[0]);
        assertFalse(timeline.isComplete());

        timeline.update(0.9f);
        assertTrue(finished[0]);
        assertTrue(finished[1]);
        assertTrue(timeline.isComplete());
    }

    @Test
    void interpolationStepProgressesFromStartToTarget() {
        final float[] value = { 0f };
        final float duration = 2.0f;
        TweenTimeline timeline = new TweenTimeline().add(new TweenTimeline.Step() {
            private float elapsed = 0f;

            @Override
            public boolean update(float delta) {
                elapsed = Math.min(duration, elapsed + delta);
                value[0] = Interpolation.linear.apply(elapsed / duration) * 100f;
                return elapsed >= duration;
            }
        });

        timeline.update(0.5f);
        assertEquals(25f, value[0], 0.001f);
        assertFalse(timeline.isComplete());

        timeline.update(1.5f);
        assertEquals(100f, value[0], 0.001f);
        assertTrue(timeline.isComplete());
    }

}
