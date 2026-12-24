package com.equilibrium.mod.machine;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.water.Water;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Boils dirty water. The fire burns only while there is water to boil; what is left of the fuel waits for the next container. */
public final class BoilerEntity extends MachineEntity {
    private static final int TICKS_PER_GULP = 20 * WaterQuality.BOIL_SECONDS_PER_GULP;
    private static final int[] TOP = {0}, SIDES = {1}, BOTTOM = {0, 1};

    private int fuel, fuelOfItem;

    public BoilerEntity(BlockPos pos, BlockState state) { super(ModBlocks.BOILER_ENTITY, pos, state, Machine.BOILER); }

    /** Ticks of fire left. */
    public int fuel() { return fuel; }

    @Override protected int duration() { return Machine.BOILER.accepts(0, getItem(0)) ? TICKS_PER_GULP * Water.gulps(getItem(0)) : 0; }

    @Override protected boolean power() {
        if (fuel == 0) light();
        if (fuel == 0) return false;
        fuel--;
        return true;
    }

    private void light() {
        ItemStack s = getItem(1);
        int ticks = s.isEmpty() ? 0 : AbstractFurnaceBlockEntity.getFuel().getOrDefault(s.getItem(), 0);
        if (ticks <= 0) return;
        fuel = fuelOfItem = ticks;
        Item left = s.getItem().getCraftingRemainingItem();
        s.shrink(1);
        if (s.isEmpty() && left != null) setItem(1, new ItemStack(left));
        setChanged();
    }

    @Override protected void finish() { Water.set(getItem(0), Water.gulps(getItem(0)), Water.quality(getItem(0)).boiled()); }

    @Override protected int value(int i) { return i == 2 ? fuel : i == 3 ? fuelOfItem : super.value(i); }

    @Override public int[] getSlotsForFace(Direction side) { return side == Direction.UP ? TOP : side == Direction.DOWN ? BOTTOM : SIDES; }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuel = Math.max(0, tag.getInt("fuel"));
        fuelOfItem = Math.max(fuel, tag.getInt("fuel_of_item"));
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("fuel", fuel);
        tag.putInt("fuel_of_item", fuelOfItem);
    }
}
