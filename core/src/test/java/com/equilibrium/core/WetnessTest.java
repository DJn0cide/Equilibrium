package com.equilibrium.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Spec section 6. */
class WetnessTest {
    static final Clothing IRON = new Clothing(0, 0, 0);

    @Test void waterSoaksAtOnceAndRainInAMinute() {
        assertEquals(1, Wetness.step(0, 1, true, false, 13, 0.6, false, false, Clothing.NONE), 1e-9);
        assertEquals(0.5, Wetness.step(0, 30, false, true, 13, 0.6, false, false, Clothing.NONE), 0.01);
        assertEquals(1, Wetness.step(0.9, 30, false, true, 13, 0.6, false, false, Clothing.NONE), 1e-9);
    }

    @Test void dryingTakesTwoToTenMinutes() {
        assertEquals(0.01, Wetness.step(1, 119, false, false, 40, 0, true, true, Clothing.NONE), 0.005);
        assertEquals(0, Wetness.step(1, 125, false, false, 40, 0, true, true, Clothing.NONE), 1e-9);
        assertEquals(0.5, Wetness.step(1, 300, false, false, 0, 1, false, false, IRON), 0.01);
    }
}
