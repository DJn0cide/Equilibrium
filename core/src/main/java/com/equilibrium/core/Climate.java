package com.equilibrium.core;

/**
 * The climate at one position.
 *
 * @param temperature degC now, corrected for altitude; without the day offset
 * @param yearlyMean  degC, corrected for altitude; what the ground settles at
 * @param humidity    0..1
 * @param magmaY      height where magma starts
 * @param lavaY       height where the lava zone starts, below magmaY
 */
public record Climate(double temperature, double yearlyMean, double humidity, int magmaY, int lavaY) {}
