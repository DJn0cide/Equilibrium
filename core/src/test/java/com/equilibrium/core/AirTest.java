package com.equilibrium.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Spec section 3. */
class AirTest {
    @Test void dayOffsetPeaksAtThree() {
        assertEquals(12.1, Air.dayOffset(15, 0.1, false), 0.01);   // desert
        assertEquals(-12.1, Air.dayOffset(3, 0.1, false), 0.01);
        assertEquals(4.9, Air.dayOffset(15, 0.9, false), 0.01);    // jungle
    }

    @Test void rainHalvesTheSwingAndCools() {
        assertEquals(12.1 / 2 - 2, Air.dayOffset(15, 0.1, true), 0.01);
        assertEquals(0.9, Air.humidity(0.1, true), 1e-9);
        assertEquals(0.95, Air.humidity(0.95, true), 1e-9);        // rain never dries the air
        assertEquals(0.1, Air.humidity(0.1, false), 1e-9);
    }

    @Test void depthHeatFollowsMagma() {
        int[] y = {200, 63, -170, -400, -450, -495, -512};
        double[] want = {0, 0, 6, 12, 21.7, 47, 47};
        for (int i = 0; i < y.length; i++) assertEquals(want[i], Air.depthHeat(y[i], -400, -495), 0.1, "y " + y[i]);
        assertEquals(47, Air.depthHeat(-435, -340, -435), 0.1);    // hot crust: the zone is 60 blocks higher
    }

    @Test void undergroundLosesTheDaySwing() {
        Climate c = new Climate(13, 13, 0.6, -400, -495);
        assertEquals(20.6, Air.at(c, 15, false, 63, 0), 0.01);
        assertEquals(16.8, Air.at(c, 15, false, 63, 5), 0.01);     // halfway to rock temperature
        assertEquals(Air.rock(c, 0), Air.at(c, 15, false, 0, 63), 1e-9);
    }

    @Test void winterCaveUsesTheYearlyMean() {
        Climate winter = new Climate(-1, 13, 0.6, -400, -495);
        assertEquals(13, Air.at(winter, 3, false, 50, 13), 0.5);
    }
}
