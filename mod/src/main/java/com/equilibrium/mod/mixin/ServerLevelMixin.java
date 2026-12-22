package com.equilibrium.mod.mixin;

import com.equilibrium.mod.room.Rooms;
import com.equilibrium.mod.water.CauldronWater;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no event for changed blocks. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "onBlockStateChange", at = @At("HEAD"))
    private void equilibrium$blockChanged(BlockPos pos, BlockState old, BlockState now, CallbackInfo ci) {
        Rooms.changed((ServerLevel) (Object) this, pos, old, now);
        CauldronWater.changed((ServerLevel) (Object) this, pos, old, now);
    }
}
