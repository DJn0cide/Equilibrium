package com.equilibrium.core;

/** What kind of water it is, worst first (spec section 7). Rain and well water count as boiled. */
public enum WaterQuality {
    SALTY(0, -2), DIRTY(0.25, Thirst.GULP), BOILED(0.05, Thirst.GULP), CLEAN(0, Thirst.GULP);

    /** How long the two machines take. */
    public static final int BOIL_SECONDS_PER_GULP = 5, FILTER_SECONDS = 60;

    private final double illness, points;

    WaterQuality(double illness, double points) {
        this.illness = illness;
        this.points = points;
    }

    /** Chance per gulp. */
    public double illness() { return illness; }

    /** What a gulp does to the thirst bar. */
    public double points() { return points; }

    public WaterQuality boiled() { return this == DIRTY ? BOILED : this; }

    /** The filter only helps against what is left after boiling. */
    public WaterQuality filtered() { return this == BOILED ? CLEAN : this; }

    public static WaterQuality worst(WaterQuality a, WaterQuality b) { return a.compareTo(b) <= 0 ? a : b; }
}
