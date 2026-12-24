package com.equilibrium.mod.client;

import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.item.ClothingTooltip;
import com.equilibrium.mod.item.FoodTooltip;
import com.equilibrium.mod.water.ModItems;
import com.equilibrium.mod.water.Water;
import com.equilibrium.mod.water.WaterTooltip;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;

/** Containers look different with water inside, and tooltips tell what it is. */
public final class ItemLooks {
    private ItemLooks() {}

    static void register() {
        ModItems.CONTAINERS.forEach(item -> ItemProperties.register(item, Equilibrium.id("filled"), (stack, level, entity, seed) -> Water.gulps(stack) > 0 ? 1 : 0));
    }

    /** The lines of a tooltip with ours right below the name. Empty means the item hides its tooltip. */
    public static List<Component> withOurs(ItemStack stack, List<Component> lines) {
        if (lines.isEmpty()) return lines;
        List<Component> ours = ClothingTooltip.lines(stack);
        ours.addAll(FoodTooltip.lines(stack));
        ours.addAll(WaterTooltip.lines(stack));
        if (ours.isEmpty()) return lines;
        List<Component> out = new ArrayList<>(lines);
        if (Water.isBottle(stack)) out.removeIf(l -> l.getContents() instanceof TranslatableContents t && t.getKey().equals("effect.none"));
        out.addAll(Math.min(1, out.size()), ours);
        return out;
    }
}
