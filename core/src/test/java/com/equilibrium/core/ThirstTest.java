package com.equilibrium.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** Spec section 7. */
class ThirstTest {
    static final Clothing WARM = new Clothing(12, 3, 0);

    static double loss(double felt, double humidity, Clothing c, boolean sprinting, boolean ill) { return Thirst.perMinute(felt, humidity, c, sprinting, ill); }

    @Test void restIsTwoDays() {
        assertEquals(0.5, loss(20, 0.6, Clothing.NONE, false, false), 1e-9);
        assertEquals(0.75, loss(20, 0.6, Clothing.NONE, true, false), 1e-9);
        assertEquals(0.75, loss(20, 0, Clothing.NONE, false, false), 1e-9);
        assertEquals(1.0, loss(20, 0.6, Clothing.NONE, false, true), 1e-9);
    }

    @Test void heat() {
        assertEquals(2.25, loss(60, 0, Clothing.NONE, false, false), 1e-9);
        assertEquals(1.25, loss(31, 0.6, Clothing.NONE, false, false), 1e-9);
        assertEquals(0.5, loss(21, 0.6, WARM, false, false), 1e-9);
        assertEquals(0.5 + 1.5 / 8, loss(22, 0.6, WARM, false, false), 1e-9);
    }

    /** Points lost at rest in one game day (20 minutes) in the open. */
    static double perDay(double mean, double humidity) {
        double sum = 0;
        for (int i = 0; i < 2400; i++) {
            double hour = i / 100.0, felt = mean + Air.dayOffset(hour, humidity, false) + (hour > 6 && hour < 18 ? Body.sun(humidity) : 0);
            sum += loss(felt, humidity, Clothing.NONE, false, false) * 20 / 2400;
        }
        return sum;
    }

    @Test void pointsPerDay() {
        assertEquals(10, perDay(13.2, 0.6), 1);
        assertEquals(24.6, perDay(23.2, 0.08), 2.5);
        assertEquals(16.4, perDay(24.2, 0.95), 1.7);
    }

    @Test void boilThenFilter() {
        assertSame(WaterQuality.CLEAN, WaterQuality.DIRTY.boiled().filtered());
        assertSame(WaterQuality.DIRTY, WaterQuality.DIRTY.filtered());
        assertSame(WaterQuality.SALTY, WaterQuality.SALTY.boiled().filtered());
        assertSame(WaterQuality.CLEAN, WaterQuality.CLEAN.boiled());
        assertSame(WaterQuality.SALTY, WaterQuality.worst(WaterQuality.BOILED, WaterQuality.SALTY));
        assertSame(WaterQuality.BOILED, WaterQuality.worst(WaterQuality.BOILED, WaterQuality.CLEAN));
    }

    @Test void chancesAndPoints() {
        double[] illness = {0, 0.25, 0.05, 0}, points = {-2, 4, 4, 4};
        for (WaterQuality q : WaterQuality.values()) {
            assertEquals(illness[q.ordinal()], q.illness(), q + " illness");
            assertEquals(points[q.ordinal()], q.points(), q + " points");
        }
    }

    /** Above hunger, or above the hearts of a mount; one row higher while the air bubbles show. */
    @Test void barPosition() {
        assertEquals(191, Thirst.barTop(240, 0, false));
        assertEquals(181, Thirst.barTop(240, 0, true));
        assertEquals(191, Thirst.barTop(240, 1, false));
        assertEquals(181, Thirst.barTop(240, 2, false));
        assertEquals(171, Thirst.barTop(240, 2, true));
    }

    @Test void shownPoints() {
        assertEquals(20, Thirst.shown(19.1));
        assertEquals(19, Thirst.shown(19));
        assertEquals(1, Thirst.shown(0.01));
        assertEquals(0, Thirst.shown(0));
    }
}
