package io.github.yanney.cobblemonluckyskyblock.ball;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BallMotionTest {
    @Test
    void everyMotionStartsAndEndsUpright() {
        for (BallMotion.Kind kind : BallMotion.Kind.values()) {
            assertEquals(0F, BallMotion.angle(kind, 0), 1e-4);
            assertEquals(0F, BallMotion.angle(kind, BallMotion.RARE_TICKS), 1e-4);
        }
    }

    @Test
    void rareDrawShakesThreeTimes() {
        for (int shake = 0; shake < BallMotion.SHAKES; shake++) {
            assertTrue(BallMotion.angle(BallMotion.Kind.RARE, shake * BallMotion.SHAKE_TICKS + 3) > 10);
            assertEquals(0F, BallMotion.angle(BallMotion.Kind.RARE, shake * BallMotion.SHAKE_TICKS + 15), 1e-4);
        }
    }
}
