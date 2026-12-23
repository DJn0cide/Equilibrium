package com.equilibrium.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** How strongly the screen and the ears are told (spec section 10). */
class SignsTest {
    @Test void frost() {
        assertEquals(0, Signs.frost(36), 1e-9);
        assertEquals(0, Signs.frost(39), 1e-9);
        assertEquals(0.5, Signs.frost(34.75), 1e-9);
        assertEquals(1, Signs.frost(33), 1e-9);
    }

    @Test void heat() {
        assertEquals(0, Signs.heat(38), 1e-9);
        assertEquals(0, Signs.heat(35), 1e-9);
        assertEquals(0.5, Signs.heat(39.25), 1e-9);
        assertEquals(1, Signs.heat(41), 1e-9);
    }

    @Test void droplets() {
        assertEquals(0, Signs.droplets(0.2), 1e-9);
        assertEquals(0.5, Signs.droplets(0.6), 1e-9);
        assertEquals(1, Signs.droplets(1), 1e-9);
    }

    @Test void sounds() {
        int[] seconds = {2, 4, 8, 20, 0, 20, 8, 4, 2};
        for (Body.Stage s : Body.Stage.values()) assertEquals(seconds[s.ordinal()], Signs.secondsBetweenSounds(s), s.toString());
    }
}
