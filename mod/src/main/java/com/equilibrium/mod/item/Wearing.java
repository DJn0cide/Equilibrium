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
        int ice = 0;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack s = p.getItemBySlot(slot);
            if (s.isEmpty()) { breathability += ClothingValue.BARE.breathability(); continue; }
            Lining l = Linings.of(s);
            ClothingValue v = value(s, l);
            if (l != null && l.ice()) ice++;
            insulation += v.insulation();
            breathability += v.breathability();
        }
        return new Clothing(insulation, breathability, ice);
    }

    /** One piece with its lining. */
    public static ClothingValue value(ItemStack s) { return value(s, Linings.of(s)); }

    private static ClothingValue value(ItemStack s, Lining l) {
        ClothingValue v = ClothingKinds.of(s);
        return l == null ? v : new ClothingValue(Math.max(0, v.insulation() + l.insulation()), Math.max(0, v.breathability() + l.breathability()));
    }
}
