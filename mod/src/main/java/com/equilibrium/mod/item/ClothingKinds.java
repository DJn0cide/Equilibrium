package com.equilibrium.mod.item;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** How warm and airy clothes are: {@code data/<ns>/equilibrium/clothing/*.json}. */
public final class ClothingKinds {
    private ClothingKinds() {}

    public static final ItemKinds<ClothingValue> KINDS = new ItemKinds<>("clothing", id -> ClothingValue.CODEC);

    /** Loads the class, which starts listening for data packs. */
    public static void register() {}

    /** Armour for players, not for horses and wolves. */
    static boolean isArmour(Item item) { return item instanceof ArmorItem a && a.getType() != ArmorItem.Type.BODY; }

    /** Of one piece, without its lining. */
    public static ClothingValue of(ItemStack s) {
        ClothingValue v = KINDS.of(s.getItem());
        return v != null ? v : isArmour(s.getItem()) ? ClothingValue.PLATE : ClothingValue.BARE;
    }
}
