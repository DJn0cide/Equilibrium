package com.equilibrium.core;

/**
 * What a player wears, all pieces added up. An empty slot counts as fully breathable.
 *
 * @param insulation    keeps heat in; lowers both comfort limits
 * @param breathability 0..8, lets sweat cool and clothes dry; more than 8 has no effect
 * @param iceLinings    pieces lined with blue ice, 0..4
 */
public record Clothing(double insulation, double breathability, int iceLinings) {
    static final double FULL_BREATHABILITY = 8;
    public static final Clothing NONE = new Clothing(0, FULL_BREATHABILITY, 0);

    /** 0..1 */
    double breathing() { return Air.clamp01(breathability / FULL_BREATHABILITY); }
}
