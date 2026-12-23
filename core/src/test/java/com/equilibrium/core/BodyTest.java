package com.equilibrium.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Spec section 5 checks and the Nether table in section 9. */
class BodyTest {
    static final Clothing LEATHER_WOOL = new Clothing(12, 3, 0), IRON = new Clothing(0, 0, 0);

    static double target(double air, boolean sun, double wet, double hum, Clothing c, boolean hydrated) {
        return Body.target(Body.felt(air, sun, 0, wet, hum, c), c, hum, hydrated, air, Double.NaN);
    }

    @Test void winterNight() {
        assertEquals(33.2, target(-9, false, 0, 0.5, Clothing.NONE, true), 0.05);
        assertEquals(31.4, target(-9, false, 1, 0.5, Clothing.NONE, true), 0.05);
        assertEquals(36.8, target(-9, false, 0, 0.5, LEATHER_WOOL, true), 0.05);
    }

    @Test void desertAfternoon() {
        assertEquals(40.4, target(39, true, 0, 0.1, Clothing.NONE, true), 0.05);
        assertEquals(41.3, target(39, true, 0, 0.1, IRON, true), 0.05);
        assertEquals(42.5, target(39, true, 0, 0.1, LEATHER_WOOL, true), 0.05);
        assertEquals(42.2, target(39, true, 0, 0.1, Clothing.NONE, false), 0.05);
    }

    @Test void sun() {
        assertEquals(10, Body.sun(0), 1e-9);
        assertEquals(4.96, Body.sun(0.6), 1e-9);
        assertEquals(4, Body.sun(1), 1e-9);
    }

    @Test void comfortIsExactlyNormal() {
        assertEquals(37.0, target(20, false, 0, 0.6, Clothing.NONE, true), 1e-9);
    }

    @Test void fireWarms() {
        assertEquals(12, Body.felt(0, false, 12, 0, 0.5, Clothing.NONE), 1e-9);
    }

    /** Minutes from 37 to damage in the Nether (60 degC, humidity 0, hot floor 41.5). */
    static double netherMinutes(Clothing c) {
        double t = Body.target(Body.felt(60, false, 0, 0, 0, c), c, 0, true, 60, 41.5), b = 37, m = 0;
        while (b <= 40.5 && m < 1000) { b = Body.step(b, t, 1 / 60.0, c, false); m += 1 / 60.0; }
        return m;
    }

    @Test void iceBuysTimeInTheNether() {
        assertEquals(3.3, netherMinutes(Clothing.NONE), 0.2);
        assertEquals(2.6, netherMinutes(IRON), 0.2);
        assertEquals(9.4, netherMinutes(new Clothing(0, 0, 2)), 0.3);
        assertEquals(24.1, netherMinutes(new Clothing(0, 0, 4)), 0.5);
    }

    @Test void noClothingMakesTheNetherLivable() {
        for (int ins = 0; ins <= 28; ins += 4) for (int br = 0; br <= 8; br += 2) for (int ice = 0; ice <= 4; ice++)
            assertTrue(netherMinutes(new Clothing(ins, br, ice)) < 30, ins + "/" + br + "/" + ice);
    }

    /** The Nether kills whatever you wear, but not in a cooled room. */
    @Test void hotFloorNeedsHotAir() {
        Clothing ice = new Clothing(0, 0, 4);
        assertTrue(Body.target(Body.felt(60, false, 0, 0, 0, ice), ice, 0, true, 60, 41.5) >= 41.5);
        assertTrue(Body.target(20, ice, 0, true, 40.1, 41.5) >= 41.5);
        assertEquals(37, Body.target(22, Clothing.NONE, 0, true, 22, 41.5), 1e-9);
    }

    @Test void iceSlowsWarmingOnly() {
        Clothing ice = new Clothing(0, 0, 4);
        assertEquals(Body.step(41, 37, 1, IRON, false), Body.step(41, 37, 1, ice, false), 1e-9);
        assertTrue(Body.step(37, 41, 1, ice, false) < Body.step(37, 41, 1, IRON, false));
        assertEquals(Body.step(34, 37, 1, IRON, false), Body.step(34, 37, 1, ice, false), 1e-9);   // a cold body recovers normally
    }

    @Test void stepSizeDoesNotMatter() {
        double b = 37;
        for (int i = 0; i < 60; i++) b = Body.step(b, 33, 1 / 60.0, IRON, false);
        assertEquals(Body.step(37, 33, 1, IRON, false), b, 1e-9);
    }

    @Test void waterWorksFaster() {
        assertEquals(33 + 4 * Math.exp(-1), Body.step(37, 33, 1, IRON, true), 1e-9);
        assertEquals(33 + 4 * Math.exp(-0.25), Body.step(37, 33, 1, IRON, false), 1e-9);
    }

    @Test void stageBorders() {
        double[] b = {33.4, 33.9, 34.9, 35.9, 37, 38.1, 39.1, 40.1, 40.6};
        for (int i = 0; i < b.length; i++) assertEquals(Body.Stage.values()[i], Body.stage(b[i]), "body " + b[i]);
    }
}
