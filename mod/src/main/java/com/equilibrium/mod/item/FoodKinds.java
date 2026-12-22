package com.equilibrium.mod.item;

import com.equilibrium.mod.water.Water;
import net.minecraft.world.item.ItemStack;

/** What foods and drinks do besides feeding: {@code data/<ns>/equilibrium/food/*.json}. */
public final class FoodKinds {
    private FoodKinds() {}

    public static final ItemKinds<FoodValue> KINDS = new ItemKinds<>("food", id -> FoodValue.CODEC);

    /** Loads the class, which starts listening for data packs. */
    public static void register() {}

    /** Null if it has no values. Water containers have their own rules. */
    public static FoodValue of(ItemStack s) { return Water.isContainer(s) ? null : KINDS.of(s.getItem()); }
}
