package com.equilibrium.mod.mixin;

import com.equilibrium.mod.water.Drinking;
import com.equilibrium.mod.water.Water;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Water bottles quench thirst. Fabric has no event for finished eating or drinking. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void equilibrium$drunk(Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (entity instanceof ServerPlayer p && Water.isBottle(self)) Drinking.gulp(p, Water.quality(self));
    }
}
