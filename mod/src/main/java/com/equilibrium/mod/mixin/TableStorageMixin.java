package com.equilibrium.mod.mixin;

import com.equilibrium.mod.item.Eating;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Candlelight's table sets hold any dish; this tells which one was just taken off. Only if the Let's Do mods are there. */
@Pseudo
@Mixin(targets = "net.satisfy.foundation.storage.StorageBlockEntity", remap = false)
abstract class TableStorageMixin {
    @Inject(method = "removeStack", at = @At("RETURN"), remap = false, require = 0)
    private void equilibrium$served(int slot, CallbackInfoReturnable<ItemStack> cir) { Eating.served(cir.getReturnValue()); }
}
