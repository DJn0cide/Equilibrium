package com.equilibrium.mod.climate;

import com.equilibrium.core.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** One way to know the climate. Returns null where it has nothing to say. */
interface ClimateSource {
    Climate at(ServerLevel level, BlockPos pos);
}
