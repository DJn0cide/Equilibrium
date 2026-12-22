package com.equilibrium.core;

/** How wet the player is, 0..1 (spec section 6). */
public final class Wetness {
    private Wetness() {}

    static final double RAIN_SECONDS = 60;
    /** Share dried per minute: 0.1 in the worst conditions, 0.5 in the best (10 and 2 minutes). */
    static final double DRY_MIN = 0.1, DRY_RANGE = 0.4;

    public static double step(double wetness, double seconds, boolean inWater, boolean inRain, double air, double humidity, boolean inSun, boolean nearFire, Clothing c) {
        if (inWater) return 1;
        if (inRain) return Math.min(1, wetness + seconds / RAIN_SECONDS);
        double ease = 0.3 * Air.clamp01(air / 40) + 0.2 * (1 - humidity) + (inSun ? 0.15 : 0) + (nearFire ? 0.2 : 0) + 0.15 * c.breathing();
        return Math.max(0, wetness - (DRY_MIN + DRY_RANGE * ease) * seconds / 60);
    }
}
