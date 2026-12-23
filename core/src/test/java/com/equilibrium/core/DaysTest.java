package com.equilibrium.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Whole days outdoors in each climate: the balance of the mod at a glance. Change a value anywhere, and this tells who dies now. */
class DaysTest {
    static final Clothing NONE = Clothing.NONE, LEATHER = new Clothing(4, 5, 0), IRON = new Clothing(0, 0, 0), IRON_LINEN = new Clothing(0, 4, 0), LEATHER_WOOL = new Clothing(12, 3, 0),
            LEATHER_HIDE = new Clothing(16, 1, 0), FUR_WOOL = new Clothing(24, 0, 0), LEATHER_ICE = new Clothing(4, 5, 4);
    static final double[] TEMPERATE = {13.2, 0.6}, SUMMER = {22, 0.6}, HOT_DESERT = {27, 0.1}, DESERT = {23, 0.1}, JUNGLE = {24.2, 0.95}, POLAR = {-20.1, 0.16};

    /** Lowest and highest body temperature on the third dry day, always under the open sky. */
    static double[] day(double[] climate, Clothing c) {
        double t = climate[0], h = climate[1], body = 37, low = 99, high = 0;
        for (int s = 0; s < 3600; s++) {
            double hour = (7 + s / 50.0) % 24, air = t + Air.dayOffset(hour, h, false);
            body = Body.step(body, Body.target(Body.felt(air, hour > 6 && hour < 18, 0, 0, h, c), c, h, true, air, Double.NaN), 1 / 60.0, c, false);
            if (s >= 2400) { low = Math.min(low, body); high = Math.max(high, body); }
        }
        return new double[]{low, high};
    }

    static void hottest(double expected, double[] climate, Clothing c) { assertEquals(expected, day(climate, c)[1], 0.2); }

    static void coldest(double expected, double[] climate, Clothing c) { assertEquals(expected, day(climate, c)[0], 0.2); }

    @Test void springIsFree() {
        double[] d = day(TEMPERATE, NONE);
        assertTrue(d[0] >= 36.4 && d[1] <= 37.1, d[0] + " to " + d[1]);
    }

    @Test void desertsPunishTheWrongClothes() {
        hottest(39.5, HOT_DESERT, NONE);
        hottest(40.2, HOT_DESERT, LEATHER);
        hottest(40.3, HOT_DESERT, IRON);
        hottest(39.9, HOT_DESERT, IRON_LINEN);
        hottest(41.3, HOT_DESERT, LEATHER_WOOL);
        hottest(37.3, HOT_DESERT, LEATHER_ICE);
        hottest(38.6, DESERT, NONE);
        hottest(39.4, DESERT, IRON);
        hottest(40.4, DESERT, LEATHER_WOOL);
    }

    @Test void summerAndJungle() {
        hottest(37.7, SUMMER, NONE);
        hottest(39.2, SUMMER, LEATHER_WOOL);
        hottest(38.0, JUNGLE, NONE);
        hottest(39.4, JUNGLE, LEATHER_WOOL);
    }

    @Test void polarLandNeedsFurs() {
        coldest(29.7, POLAR, NONE);
        coldest(30.9, POLAR, LEATHER);
        coldest(33.2, POLAR, LEATHER_WOOL);
        coldest(34.3, POLAR, LEATHER_HIDE);
        coldest(36.3, POLAR, FUR_WOOL);
    }
}
