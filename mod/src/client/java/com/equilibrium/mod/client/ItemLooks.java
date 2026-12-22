package com.equilibrium.mod.client;

import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.item.ClothingTooltip;
import com.equilibrium.mod.item.FoodTooltip;
import com.equilibrium.mod.water.ModItems;
import com.equilibrium.mod.water.Water;
import com.equilibrium.mod.water.WaterTooltip;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.contents.TranslatableContents;

/** Containers look different with water inside, and tooltips tell what it is. */
final class ItemLooks {
    private ItemLooks() {}

    static void register() {
        ModItems.CONTAINERS.forEach(item -> ItemProperties.register(item, Equilibrium.id("filled"), (stack, level, entity, seed) -> Water.gulps(stack) > 0 ? 1 : 0));
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (Water.isBottle(stack)) lines.removeIf(l -> l.getContents() instanceof TranslatableContents t && t.getKey().equals("effect.none"));
            lines.addAll(Math.min(1, lines.size()), WaterTooltip.lines(stack));
            lines.addAll(Math.min(1, lines.size()), FoodTooltip.lines(stack));
            lines.addAll(Math.min(1, lines.size()), ClothingTooltip.lines(stack));
        });
    }
}
