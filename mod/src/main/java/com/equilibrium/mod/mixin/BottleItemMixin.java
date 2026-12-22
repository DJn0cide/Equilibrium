package com.equilibrium.mod.mixin;

import com.equilibrium.mod.water.Water;
import com.equilibrium.mod.water.WaterSources;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BottleItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Marks bottles filled at open water with its quality. */
@Mixin(BottleItem.class)
abstract class BottleItemMixin {
    @Inject(method = "turnBottleIntoItem", at = @At("HEAD"))
    private void equilibrium$filled(ItemStack bottle, Player p, ItemStack filled, CallbackInfoReturnable<ItemStack> cir) {
        BlockPos water = Water.isBottle(filled) ? WaterSources.lookedAt(p) : null;
        if (water != null) Water.set(filled, 1, WaterSources.at(p.level(), water));
    }
}
