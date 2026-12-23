package com.equilibrium.core;

/** Felt temperature, comfort range and body temperature (spec sections 5 and 9). */
public final class Body {
    private Body() {}

    public static final double NORMAL = 37;
    static final double SUN = 4, SUN_DRY = 6, WET_CHILL = 12;
    /** degC off felt temperature per lining of blue ice. */
    public static final double ICE_COOLING = 3;
    static final double COMFORT_LOW = 10, COMFORT_HIGH = 27, LOW_PER_INSULATION = 1.5, HIGH_PER_INSULATION = 0.5, SWEAT = 8;
    static final double PER_DEGREE_COLD = 0.2, PER_DEGREE_HOT = 0.25;
    /** Air above which nothing protects for good where there is a hot floor. */
    public static final double HOT_FLOOR_AIR = 40;
    static final double MINUTES = 4, MINUTES_IN_WATER = 1, ICE_SLOWDOWN = 0.75;

    /** From coldest to hottest. */
    public enum Stage { CRITICAL_COLD, FREEZING, COLD, CHILLY, NORMAL, WARM, HOT, HEAT_STROKE, CRITICAL_HOT }

    /** @param fireWarmth degC from a fire next to the player */
    public static double felt(double air, boolean inSun, double fireWarmth, double wetness, double humidity, Clothing c) {
        return air + (inSun ? sun(humidity) : 0) + fireWarmth - WET_CHILL * wetness * (1 - humidity / 2) - ICE_COOLING * c.iceLinings();
    }

    /** What the open sky adds on a clear day: little haze in dry air, so more. */
    public static double sun(double humidity) { return SUN + SUN_DRY * (1 - humidity) * (1 - humidity); }

    public static double comfortLow(Clothing c) { return COMFORT_LOW - LOW_PER_INSULATION * c.insulation(); }

    /** The upper limit without sweating. */
    static double sweatFrom(Clothing c) { return COMFORT_HIGH - HIGH_PER_INSULATION * c.insulation(); }

    /** Sweating raises the limit: more in dry air and breathable clothes, not at all without water. */
    public static double comfortHigh(Clothing c, double humidity, boolean hydrated) {
        double sweat = hydrated ? SWEAT * (1 - humidity) * (0.5 + 0.5 * c.breathing()) : 0;
        return sweatFrom(c) + sweat;
    }

    /**
     * The body temperature these conditions lead to.
     *
     * @param air      degC around the player
     * @param hotFloor lowest possible result in air above {@link #HOT_FLOOR_AIR} (the Nether), or NaN
     */
    public static double target(double felt, Clothing c, double humidity, boolean hydrated, double air, double hotFloor) {
        double low = comfortLow(c), high = comfortHigh(c, humidity, hydrated), t = NORMAL;
        if (felt < low) t = NORMAL - PER_DEGREE_COLD * (low - felt);
        else if (felt > high) t = NORMAL + PER_DEGREE_HOT * (felt - high);
        return Double.isNaN(hotFloor) || air <= HOT_FLOOR_AIR ? t : Math.max(t, hotFloor);
    }

    /** Body temperature after that many real minutes. Blue ice slows overheating, never recovery. */
    public static double step(double body, double target, double minutes, Clothing c, boolean inWater) {
        double tau = inWater ? MINUTES_IN_WATER : MINUTES;
        if (target > body && body >= NORMAL) tau *= 1 + ICE_SLOWDOWN * c.iceLinings();
        return target + (body - target) * Math.exp(-minutes / tau);
    }

    public static Stage stage(double body) {
        if (body < 33.5) return Stage.CRITICAL_COLD;
        if (body < 34) return Stage.FREEZING;
        if (body < 35) return Stage.COLD;
        if (body < 36) return Stage.CHILLY;
        if (body <= 38) return Stage.NORMAL;
        if (body <= 39) return Stage.WARM;
        if (body <= 40) return Stage.HOT;
        if (body <= 40.5) return Stage.HEAT_STROKE;
        return Stage.CRITICAL_HOT;
    }
}
