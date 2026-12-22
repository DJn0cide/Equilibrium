package com.equilibrium.mod.machine;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.water.Water;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** The two machines: where their slots are on the screen and what fits in them. Slot 0 is always the water container. */
public enum Machine {
    /** Slot 1: fuel. Data: progress, duration, fuel left, fuel of the last item. */
    BOILER(4, new int[][] {{80, 17}, {80, 53}}) {
        @Override public boolean accepts(int slot, ItemStack s) { return slot == 0 ? holds(s, WaterQuality.DIRTY) : AbstractFurnaceBlockEntity.isFuel(s); }
    };

    private final int data;
    private final int[][] slots;

    Machine(int data, int[][] slots) {
        this.data = data;
        this.slots = slots;
    }

    public int slots() { return slots.length; }

    public int x(int slot) { return slots[slot][0]; }

    public int y(int slot) { return slots[slot][1]; }

    /** How many numbers the screen needs. */
    int data() { return data; }

    /** Whether that may be put there. What is in slot 0 and no longer accepted is finished. */
    public abstract boolean accepts(int slot, ItemStack s);

    static boolean holds(ItemStack s, WaterQuality q) { return Water.isContainer(s) && Water.quality(s) == q; }
}
