package com.equilibrium.core;

/** The main reason why a body leaves 37 degC: the one thing that would help most if it were gone. */
public enum Cause {
    NONE, AIR, SUN, FIRE, WET, CLOTHES, ICE_LINING, THIRST;

    private static final double FINE = 0.05, MATTERS = 1 / 3.0;
    private static final Cause[] ALL = values();

    /** Parameters as in {@link Body#felt} and {@link Body#target}; {@code foodWarmth} is degC from food and drink. */
    public static Cause of(double air, boolean inSun, double fireWarmth, double wetness, double humidity, Clothing c, double foodWarmth, boolean hydrated, double hotFloor) {
        double gap = gap(air, inSun, fireWarmth, wetness, humidity, c, foodWarmth, hydrated, hotFloor);
        if (gap <= FINE) return NONE;
        Cause best = AIR;
        double least = gap * (1 - MATTERS);
        for (Cause x : ALL) {
            if (!present(x, inSun, fireWarmth, wetness, c, hydrated)) continue;
            double without = switch (x) {
                case NONE, AIR -> gap;
                case SUN -> gap(air, false, fireWarmth, wetness, humidity, c, foodWarmth, hydrated, hotFloor);
                case FIRE -> gap(air, inSun, 0, wetness, humidity, c, foodWarmth, hydrated, hotFloor);
                case WET -> gap(air, inSun, fireWarmth, 0, humidity, c, foodWarmth, hydrated, hotFloor);
                case CLOTHES -> gap(air, inSun, fireWarmth, wetness, humidity, new Clothing(0, Clothing.FULL_BREATHABILITY, c.iceLinings()), foodWarmth, hydrated, hotFloor);
                case ICE_LINING -> gap(air, inSun, fireWarmth, wetness, humidity, new Clothing(c.insulation(), c.breathability(), 0), foodWarmth, hydrated, hotFloor);
                case THIRST -> gap(air, inSun, fireWarmth, wetness, humidity, c, foodWarmth, true, hotFloor);
            };
            if (without < least) { least = without; best = x; }
        }
        return best;
    }

    /** Whether there is anything to take away. */
    private static boolean present(Cause x, boolean inSun, double fireWarmth, double wetness, Clothing c, boolean hydrated) {
        return switch (x) {
            case NONE, AIR -> false;
            case SUN -> inSun;
            case FIRE -> fireWarmth != 0;
            case WET -> wetness != 0;
            case CLOTHES -> c.insulation() != 0 || c.breathability() != Clothing.FULL_BREATHABILITY;
            case ICE_LINING -> c.iceLinings() != 0;
            case THIRST -> !hydrated;
        };
    }

    /** How far from normal the body would end. */
    private static double gap(double air, boolean inSun, double fireWarmth, double wetness, double humidity, Clothing c, double foodWarmth, boolean hydrated, double hotFloor) {
        return Math.abs(Body.target(Body.felt(air, inSun, fireWarmth, wetness, humidity, c) + foodWarmth, c, humidity, hydrated, air, hotFloor) - Body.NORMAL);
    }
}
