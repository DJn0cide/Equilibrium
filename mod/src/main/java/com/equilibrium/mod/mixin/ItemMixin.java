package com.equilibrium.mod.mixin;

import com.equilibrium.mod.item.Eating;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Thirsty players may drink tea or eat a melon on a full stomach. */
@Mixin(Item.class)
abstract class ItemMixin {
    @ModifyExpressionValue(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;canEat(Z)Z"))
    private boolean equilibrium$orThirsty(boolean can, @Local(argsOnly = true) Player p, @Local(argsOnly = true) InteractionHand hand) {
        return can || Eating.wants(p, p.getItemInHand(hand));
    }
}
