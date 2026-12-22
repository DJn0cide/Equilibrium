package com.equilibrium.mod.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** What both machines share: slots, progress, hoppers, saving. Slot 0 holds the water container; changing it loses the progress. */
public abstract class MachineEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    private static final int SAVE_EVERY = 20;

    private final Machine machine;
    private NonNullList<ItemStack> items;
    private int progress;

    /** What the screen shows, see {@link Machine}. */
    public final ContainerData data = new ContainerData() {
        @Override public int get(int i) { return value(i); }

        @Override public void set(int i, int value) {}       // the server never takes values from a screen

        @Override public int getCount() { return machine.data(); }
    };

    protected MachineEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, Machine machine) {
        super(type, pos, state);
        this.machine = machine;
        items = NonNullList.withSize(machine.slots(), ItemStack.EMPTY);
    }

    /** Ticks of work for what is inside, 0 if there is nothing to do. */
    protected abstract int duration();

    /** Uses up what a tick of work needs. False = wait. */
    protected boolean power() { return true; }

    /** Changes the water in slot 0. */
    protected abstract void finish();

    protected int value(int i) { return i == 0 ? progress : duration(); }

    public int progress() { return progress; }

    public static void tick(Level level, BlockPos pos, BlockState state, MachineEntity e) {
        int duration = e.duration();
        if (duration == 0) e.progress = 0;
        boolean works = duration > 0 && e.power();
        if (works && ++e.progress >= duration) {
            e.finish();
            e.progress = 0;
            works = false;
            e.setChanged();
        }
        if (works && e.progress % SAVE_EVERY == 0) e.setChanged();
        var working = ((MachineBlock) state.getBlock()).working();
        if (state.getValue(working) != works) level.setBlock(pos, state.setValue(working, works), Block.UPDATE_ALL);
    }

    // ---- slots
    @Override public void setItem(int slot, ItemStack s) {
        if (slot == 0 && s != getItem(0)) progress = 0;
        super.setItem(slot, s);
    }

    @Override public boolean canPlaceItem(int slot, ItemStack s) { return machine.accepts(slot, s) && (slot != 0 || getItem(0).isEmpty()); }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack s, Direction side) { return canPlaceItem(slot, s); }

    /** Only what is finished, and empty buckets. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack s, Direction side) { return side == Direction.DOWN && !machine.accepts(slot, s); }

    @Override public int getContainerSize() { return machine.slots(); }

    @Override protected NonNullList<ItemStack> getItems() { return items; }

    @Override protected void setItems(NonNullList<ItemStack> to) { items = to; }

    // ---- screen
    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }

    @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return new MachineMenu(machine, id, inv, this, data); }

    // ---- saving
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(machine.slots(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        progress = Math.max(0, tag.getInt("progress"));
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("progress", progress);
    }
}
