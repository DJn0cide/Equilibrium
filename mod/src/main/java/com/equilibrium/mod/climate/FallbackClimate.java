package com.equilibrium.mod.climate;

import com.equilibrium.core.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;

/** Worlds without Geoforge: a climate from the biome's vanilla temperature and downfall. Never null. */
final class FallbackClimate implements ClimateSource {
    static final int MAGMA_Y = -400, LAVA_Y = -495, SEA_Y = 63;
    private static final double LAPSE_PER_BLOCK = 0.052;       // as in Geoforge

    @Override public Climate at(ServerLevel level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        double t = Mth.clamp(25.0 * biome.getBaseTemperature() - 5, -25, 40) - LAPSE_PER_BLOCK * Math.max(0, pos.getY() - SEA_Y);
        return new Climate(t, t, Mth.clamp((double) biome.climateSettings.downfall(), 0, 1), MAGMA_Y, LAVA_Y);
    }
}
