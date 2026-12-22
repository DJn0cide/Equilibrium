package com.equilibrium.mod.machine;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.water.Water;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Cleans boiled water with sand, coal and fabric, which are used up only at the end. */
public final class FiltererEntity extends MachineEntity {
    private static final int TICKS = 20 * WaterQuality.FILTER_SECONDS;
    private static final int[] ALL = {0, 1, 2, 3}, BOTTOM = {0};

    public FiltererEntity(BlockPos pos, BlockState state) { super(ModBlocks.FILTERER_ENTITY, pos, state, Machine.FILTERER); }

    @Override protected int duration() {
        for (int slot : ALL) if (!Machine.FILTERER.accepts(slot, getItem(slot))) return 0;
        return TICKS;
    }

    @Override protected void finish() {
        Water.set(getItem(0), Water.gulps(getItem(0)), Water.quality(getItem(0)).filtered());
        for (int slot = 1; slot < ALL.length; slot++) getItem(slot).shrink(1);
    }

    @Override public int[] getSlotsForFace(Direction side) { return side == Direction.DOWN ? BOTTOM : ALL; }
}
