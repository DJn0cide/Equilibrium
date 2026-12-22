package com.equilibrium.mod.client.mixin;

import com.equilibrium.core.Body;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.StageEffects;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No sprinting while freezing or with heat stroke. The client decides about sprinting, and no event covers it. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Inject(method = "hasEnoughFoodToStartSprinting", at = @At("HEAD"), cancellable = true)
    private void equilibrium$tooWeakToSprint(CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        if (!self.isCreative() && !self.isSpectator() && StageEffects.severity(Body.stage(PlayerState.of(self).body())) >= 2) cir.setReturnValue(false);
    }
}
