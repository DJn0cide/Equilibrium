package com.equilibrium.core;

/** How strongly a player is told about their body: 0 not at all, 1 at the point where damage starts (spec section 10). */
public final class Signs {
    private Signs() {}

    private static final double FROST_FROM = 36, FROST_FULL = 33.5, HEAT_FROM = 38, HEAT_FULL = 40.5, WET_FROM = 0.2;
    /** By how far the stage is from normal. */
    private static final int[] SOUND_SECONDS = {0, 20, 8, 4, 2};

    public static double frost(double body) { return Air.clamp01((FROST_FROM - body) / (FROST_FROM - FROST_FULL)); }

    public static double heat(double body) { return Air.clamp01((body - HEAT_FROM) / (HEAT_FULL - HEAT_FROM)); }

    public static double droplets(double wetness) { return Air.clamp01((wetness - WET_FROM) / (1 - WET_FROM)); }

    /** 0 = silent. */
    public static int secondsBetweenSounds(Body.Stage s) { return SOUND_SECONDS[Math.abs(s.ordinal() - Body.Stage.NORMAL.ordinal())]; }
}
