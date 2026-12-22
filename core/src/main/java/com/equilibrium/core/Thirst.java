package com.equilibrium.core;

/** The thirst bar (spec section 7). */
public final class Thirst {
    private Thirst() {}

    public static final double MAX = 20;
    /** Points per gulp: 5 gulps fill the bar. */
    public static final double GULP = 4;
    /** At or below: no natural healing; weaker and slower. */
    public static final double NO_HEALING = 6, WEAK = 2;
    public static final int SICK_SECONDS = 180;
    public static final double SECONDS_PER_DAMAGE = 4;
    static final double REST = 0.5, SPRINT = 1.5, DRY = 0.5, DRY_BELOW = 0.5, SWEAT = 1.5, ILL = 2;

    /** Points lost per real minute. Sweating starts where clothes alone would stop being comfortable. */
    public static double perMinute(double felt, double humidity, Clothing c, boolean sprinting, boolean ill) {
        double dry = 1 + DRY * Air.clamp01((DRY_BELOW - humidity) / DRY_BELOW);
        double sweat = Air.clamp01((felt - Body.sweatFrom(c)) / Body.SWEAT);
        return (REST * (sprinting ? SPRINT : 1) * dry + SWEAT * sweat) * (ill ? ILL : 1);
    }

    /** Whole points on the bar. A bar that looks full takes no more water. */
    public static int shown(double thirst) { return (int) Math.ceil(thirst); }

    /** Top of the bar on a screen that high: above hunger or the rows of mount hearts, and above the air bubbles. */
    public static int barTop(int screenHeight, int mountRows, boolean bubbles) {
        return screenHeight - 39 - 10 * (Math.max(1, mountRows) + (bubbles ? 1 : 0));
    }
}
