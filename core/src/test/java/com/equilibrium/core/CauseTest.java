package com.equilibrium.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** What a player is told to change first. */
class CauseTest {
    static final Clothing IRON = BodyTest.IRON, WOOL = BodyTest.LEATHER_WOOL, ICE = new Clothing(4, 5, 4);

    static Cause cause(double air, boolean sun, double fire, double wet, double humidity, Clothing c, boolean hydrated) {
        return Cause.of(air, sun, fire, wet, humidity, c, 0, hydrated, Double.NaN);
    }

    @Test void fine() { assertEquals(Cause.NONE, cause(20, false, 0, 0, 0.6, Clothing.NONE, true)); }

    @Test void wetInCold() { assertEquals(Cause.WET, cause(5, false, 0, 1, 0.6, Clothing.NONE, true)); }

    @Test void iceInCold() { assertEquals(Cause.ICE_LINING, cause(8, false, 0, 0, 0.6, ICE, true)); }

    @Test void polarNight() { assertEquals(Cause.AIR, cause(-32, false, 0, 0, 0.16, IRON, true)); }

    @Test void ironInSun() { assertEquals(Cause.SUN, cause(35, true, 0, 0, 0.1, IRON, true)); }

    @Test void byTheFire() { assertEquals(Cause.FIRE, cause(28, false, 12, 0, 0.6, Clothing.NONE, true)); }

    @Test void woolInSummer() { assertEquals(Cause.CLOTHES, cause(30, false, 0, 0, 0.6, WOOL, true)); }

    @Test void noWater() { assertEquals(Cause.THIRST, cause(38, false, 0, 0, 0.1, Clothing.NONE, false)); }

    /** Cold clothes are never the reason to freeze, only a lack of them, which the air stands for. */
    @Test void ironInCold() { assertEquals(Cause.AIR, cause(0, false, 0, 0, 0.6, IRON, true)); }

    @Test void nether() {
        for (Clothing c : new Clothing[]{Clothing.NONE, IRON, WOOL, ICE}) assertEquals(Cause.AIR, Cause.of(60, false, 0, 0, 0, c, 0, true, 41.5));
    }
}
