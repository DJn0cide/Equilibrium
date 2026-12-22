package com.equilibrium.mod.item;

import com.equilibrium.core.Clothing;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What the four armour slots do together. */
public final class Wearing {
    private Wearing() {}

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static Clothing of(Player p) {
        double insulation = 0, breathability = 0;
        for (EquipmentSlot slot : SLOTS) {
            ClothingValue v = value(p.getItemBySlot(slot));
            insulation += v.insulation();
            breathability += v.breathability();
        }
        return new Clothing(insulation, breathability, 0);
    }

    public static ClothingValue value(ItemStack s) { return ClothingKinds.of(s); }
}
