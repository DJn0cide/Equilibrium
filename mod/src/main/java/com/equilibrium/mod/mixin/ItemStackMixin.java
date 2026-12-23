package com.equilibrium.mod.mixin;

import com.equilibrium.mod.item.Eating;
import com.equilibrium.mod.item.FoodKinds;
import com.equilibrium.mod.item.FoodValue;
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

/** Food, drinks and water bottles count once finished, while the last one is still in the stack. Fabric has no event for that. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void equilibrium$drunk(Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (!(entity instanceof ServerPlayer p)) return;
        if (Water.isBottle(self)) { Drinking.gulp(p, Water.quality(self)); return; }
        FoodValue v = FoodKinds.of(self);
        if (v != null) Eating.eaten(p, v);
    }
}
