package com.equilibrium.mod.climate;

import com.equilibrium.core.Climate;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** The climate anywhere: Geoforge first, then the dimension's file, then the biome. */
public final class Climates {
    private Climates() {}

    private static final ClimateSource GEOFORGE = FabricLoader.getInstance().isModLoaded("geoforge") ? new GeoforgeClimate() : (level, pos) -> null;
    private static final ClimateSource FALLBACK = new FallbackClimate();

    public static void register() { DimensionClimate.register(); }

    /** Never null. */
    public static Climate at(ServerLevel level, BlockPos pos) {
        Climate c = GEOFORGE.at(level, pos);
        if (c != null) return c;
        DimensionClimate d = DimensionClimate.get(level.dimension().location());
        // the same temperature all the way down: no magma zone
        if (d != null) return new Climate(d.temperature(), d.temperature(), d.humidity(), NO_MAGMA, NO_MAGMA - 1);
        return FALLBACK.at(level, pos);
    }

    private static final int NO_MAGMA = -1_000_000;

    /** Whether the time of day changes the air here. */
    public static boolean hasDayCycle(ServerLevel level) {
        DimensionClimate d = DimensionClimate.get(level.dimension().location());
        return d != null ? d.dayCycle() : level.dimensionType().hasSkyLight() && !level.dimensionType().hasFixedTime();
    }

    /** Body temperature nobody stays below for good in this dimension, or NaN. */
    public static double hotFloor(ServerLevel level) {
        DimensionClimate d = DimensionClimate.get(level.dimension().location());
        return d == null ? Double.NaN : d.hotFloor();
    }
}
