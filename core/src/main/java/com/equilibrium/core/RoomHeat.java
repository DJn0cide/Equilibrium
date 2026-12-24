package com.equilibrium.core;

import java.util.List;

/** Air and wall temperature of a room (spec section 4). The walls store the heat, the air follows at once. */
public final class RoomHeat {
    private RoomHeat() {}

    /** Heat exchange: per wall face between air and walls, per open cell, per face against solid ground. */
    public static final double FACE = 1, OPENING = 4, GROUND = 0.2;
    /** Share of the loss through a wall that has a roofed space behind it. */
    public static final double SHELTERED = 0.5;
    static final double SUN = 6, EVAPORATION = 12;

    /**
     * What acts on a room.
     *
     * @param openings on the air
     * @param losses   on the walls from behind: outside, ground, other rooms
     * @param fires    on the air, but they never cool
     * @param coolers  on the air, but they never warm
     */
    public record Conditions(Pull openings, Pull losses, List<Pull> fires, List<Pull> coolers) {}

    public static double air(int faces, double walls, Conditions c) {
        Pull p = active(faces, walls, c);
        return mix(faces, walls, p.k(), p.kt());
    }

    /** Wall temperature after some game hours with these conditions, solved exactly, so any step length is stable. */
    public static double walls(int faces, double heat, double walls, Conditions c, double hours) {
        Pull p = active(faces, walls, c);
        double h = FACE * faces, share = h / (h + p.k());             // d walls = (gain - loss * walls) / heat
        double loss = share * p.k() + c.losses.k(), gain = share * p.kt() + c.losses.kt();
        if (loss <= 0) return walls;
        double end = gain / loss;
        return end + (walls - end) * Math.exp(-loss / heat * hours);
    }

    /** Where the walls end without fires and coolers, or {@code ifSealed} if nothing acts on the room. */
    public static double settled(int faces, Conditions c, double ifSealed) {
        double h = FACE * faces, share = h / (h + c.openings.k()), loss = share * c.openings.k() + c.losses.k();
        return loss <= 0 ? ifSealed : (share * c.openings.kt() + c.losses.kt()) / loss;
    }

    /** What the sun adds behind outer walls (degC). */
    public static double sun(double hour, boolean clear) {
        return clear ? SUN * Math.max(0, Math.sin(Math.PI * (hour - 6) / 12)) : 0;
    }

    /** What running water cools toward: evaporation works in dry air only. */
    public static double water(double yearlyMean, double humidity) { return yearlyMean - EVAPORATION * (1 - humidity); }

    private static double mix(int faces, double walls, double k, double kt) {
        double h = FACE * faces;
        return h + k <= 0 ? walls : (h * walls + kt) / (h + k);
    }

    /** Openings plus the sources that work: a fire hotter than the air, a cooler colder than it. */
    private static Pull active(int faces, double walls, Conditions c) {
        if (c.fires.isEmpty() && c.coolers.isEmpty()) return c.openings;
        double k = c.openings.k(), kt = c.openings.kt();
        for (Pull s : c.fires) { k += s.k(); kt += s.kt(); }
        for (Pull s : c.coolers) { k += s.k(); kt += s.kt(); }
        for (int i = 0; i < 4; i++) {
            double air = mix(faces, walls, k, kt), nextK = c.openings.k(), nextKt = c.openings.kt();
            for (Pull s : c.fires) if (s.temperature() > air) { nextK += s.k(); nextKt += s.kt(); }
            for (Pull s : c.coolers) if (s.temperature() < air) { nextK += s.k(); nextKt += s.kt(); }
            if (nextK == k && nextKt == kt) break;
            k = nextK;
            kt = nextKt;
        }
        return new Pull(k, kt);
    }
}
