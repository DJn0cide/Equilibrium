package com.equilibrium.mod.water;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.satisfy.farm_and_charm.core.block.TimberWellBlock;

/** Farm & Charm's well. The only class that touches that mod; {@link Taps} uses it only when it is present. */
final class TimberWell {
    private TimberWell() {}

    static boolean hasWater(BlockState s) { return s.getBlock() instanceof TimberWellBlock && TimberWellBlock.hasWater(s); }

    static void take(Level level, BlockPos pos, BlockState s) { TimberWellBlock.drink(level, pos, s); }
}
