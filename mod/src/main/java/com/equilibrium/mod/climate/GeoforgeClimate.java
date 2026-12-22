package com.equilibrium.mod.climate;

import com.equilibrium.core.Climate;
import com.geoforge.mod.api.GeoClimate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Geoforge planets. The only class that touches Geoforge; {@link Climates} loads it only when Geoforge is present. */
final class GeoforgeClimate implements ClimateSource {
    @Override public Climate at(ServerLevel level, BlockPos pos) {
        GeoClimate.Sample s = GeoClimate.at(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return s == null ? null : new Climate(s.temperature(), s.yearlyMean(), s.humidity(), s.magmaY(), s.lavaY());
    }
}
