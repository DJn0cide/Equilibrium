package com.equilibrium.mod.mixin;

import com.equilibrium.core.Thirst;
import com.equilibrium.mod.player.PlayerState;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A full stomach does not heal a thirsty player. */
@Mixin(FoodData.class)
abstract class FoodDataMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean equilibrium$tooThirstyToHeal(boolean heals, Player player) { return heals && PlayerState.of(player).thirst() > Thirst.NO_HEALING; }
}
