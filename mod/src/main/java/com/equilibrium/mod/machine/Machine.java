package com.equilibrium.mod.machine;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.water.Water;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** The two machines: where their slots are on the screen and what fits in them. Slot 0 is always the water container. */
public enum Machine {
    /** Slot 1: fuel. Data: progress, duration, fuel left, fuel of the last item. */
    BOILER("water_boiler", 4, new int[][] {{80, 17}, {80, 53}}) {
        @Override public boolean accepts(int slot, ItemStack s) { return slot == 0 ? holds(s, WaterQuality.DIRTY) : AbstractFurnaceBlockEntity.isFuel(s); }
    },
    /** Slots 1 to 3: sand, block of coal, fabric. Data: progress, duration. */
    FILTERER("water_filterer", 2, new int[][] {{80, 53}, {53, 17}, {80, 17}, {107, 17}}) {
        @Override public boolean accepts(int slot, ItemStack s) {
            return switch (slot) {
                case 0 -> holds(s, WaterQuality.BOILED);
                case 1 -> s.is(SAND);
                case 2 -> s.is(Items.COAL_BLOCK);
                default -> s.is(FABRIC);
            };
        }
    };

    private static final TagKey<Item> SAND = TagKey.create(Registries.ITEM, Equilibrium.id("filter_sand"));
    public static final TagKey<Item> FABRIC = TagKey.create(Registries.ITEM, Equilibrium.id("filter_fabric"));

    /** The water it turns out. */
    public WaterQuality makes() { return this == BOILER ? WaterQuality.BOILED : WaterQuality.CLEAN; }

    private final String id;
    private final int data;
    private final int[][] slots;

    Machine(String id, int data, int[][] slots) {
        this.id = id;
        this.data = data;
        this.slots = slots;
    }

    /** Its name in the registries and asset files. */
    public String id() { return id; }

    public int slots() { return slots.length; }

    public int x(int slot) { return slots[slot][0]; }

    public int y(int slot) { return slots[slot][1]; }

    /** How many numbers the screen needs. */
    int data() { return data; }

    /** Whether that may be put there. What is in slot 0 and no longer accepted is finished. */
    public abstract boolean accepts(int slot, ItemStack s);

    static boolean holds(ItemStack s, WaterQuality q) { return Water.isContainer(s) && Water.quality(s) == q; }
}
