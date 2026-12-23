package com.equilibrium.mod.client.mixin;

import com.equilibrium.mod.client.ScreenEffects;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric's HUD event for 1.21.1 comes after everything else, but these belong below the hotbar. */
@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "renderCameraOverlays", at = @At("TAIL"))
    private void equilibrium$screenEffects(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) { ScreenEffects.render(g, delta); }
}
