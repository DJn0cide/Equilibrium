package com.equilibrium.core;

/** Air and rock temperature from the climate, time of day, rain and depth (spec section 3). */
public final class Air {
    private Air() {}

    static final double SWING = 4, SWING_DRY = 9, WARMEST_HOUR = 15;
    static final double RAIN_SWING = 0.5, RAIN_COOLING = 2, RAIN_HUMIDITY = 0.9;
    static final int SEA_Y = 63;
    /** Depth heat at the first magma, and what the magma zone adds on top of it. */
    static final double HEAT_TO_MAGMA = 12, HEAT_IN_MAGMA = 35;
    /** Blocks of ground that shut out the weather completely. */
    static final double COVER = 10;

    /** What the time of day adds to the climate (degC). Dry places swing more. */
    public static double dayOffset(double hour, double humidity, boolean raining) {
        double wave = (SWING + SWING_DRY * (1 - humidity)) * Math.cos(2 * Math.PI * (hour - WARMEST_HOUR) / 24);
        return raining ? wave * RAIN_SWING - RAIN_COOLING : wave;
    }

    public static double humidity(double humidity, boolean raining) {
        return raining ? Math.max(humidity, RAIN_HUMIDITY) : humidity;
    }

    /** Heat from below (degC): even down to the first magma, then the curve by which Geoforge makes magma more common. */
    public static double depthHeat(int y, int magmaY, int lavaY) {
        double t = clamp01((double) (magmaY - y) / (magmaY - lavaY));
        return HEAT_TO_MAGMA * clamp01((double) (SEA_Y - y) / (SEA_Y - magmaY)) + HEAT_IN_MAGMA * t * t;
    }

    /** Temperature of the ground, and of deep caves. */
    public static double rock(Climate c, int y) {
        return c.yearlyMean() + depthHeat(y, c.magmaY(), c.lavaY());
    }

    /** Air at a position that many blocks below the surface (0 or less = outdoors). */
    public static double at(Climate c, double hour, boolean raining, int y, int blocksBelowSurface) {
        double outdoors = c.temperature() + dayOffset(hour, c.humidity(), raining);
        return outdoors + (rock(c, y) - outdoors) * clamp01(blocksBelowSurface / COVER);
    }

    static double clamp01(double v) { return Math.max(0, Math.min(1, v)); }
}
