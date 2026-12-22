package com.equilibrium.core;

/**
 * Something that pulls a temperature toward its own: strength k, and k times that temperature.
 * Several add up to one, whose temperature is the weighted mean.
 */
public record Pull(double k, double kt) {
    public static final Pull NONE = new Pull(0, 0);

    public static Pull to(double k, double temperature) { return new Pull(k, k * temperature); }

    public Pull plus(Pull o) { return new Pull(k + o.k, kt + o.kt); }

    /** NaN for {@link #NONE}. */
    public double temperature() { return kt / k; }
}
