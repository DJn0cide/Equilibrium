package com.equilibrium.mod.mixin;

import com.equilibrium.mod.item.Eating;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** {@link ItemMixin} for Farmer's Delight's drinks, which have their own {@code use}. No event: the game asks inside it whether the player is full. */
@Pseudo
@Mixin(targets = "vectorwing.farmersdelight.common.item.DrinkableItem")
abstract class DrinkMixin {
    @ModifyExpressionValue(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;canEat(Z)Z"))
    private boolean equilibrium$orThirsty(boolean can, @Local(argsOnly = true) Player p, @Local(argsOnly = true) InteractionHand hand) {
        return can || Eating.wants(p, p.getItemInHand(hand));
    }
}
