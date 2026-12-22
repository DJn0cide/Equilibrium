package com.equilibrium.mod.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** What the tooltip says about clothes. */
public final class ClothingTooltip {
    private ClothingTooltip() {}

    /** Empty for anything that counts like an empty slot. */
    public static List<Component> lines(ItemStack s) {
        ClothingValue v = Wearing.value(s);
        if (v.equals(ClothingValue.BARE)) return List.of();
        return List.of(Component.translatable("tooltip.equilibrium.clothing", FoodTooltip.plain(v.insulation()), FoodTooltip.plain(v.breathability())).withStyle(ChatFormatting.GRAY));
    }
}
