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
        ServerLevel level = (ServerLevel) (Object) this;
        // World generation reports its blocks from worker threads. Asking for a chunk there can deadlock the server,
        // and a chunk that is still being made has no rooms and no water we keep track of.
        if (!level.getServer().isSameThread()) return;
        Rooms.changed(level, pos, old, now);
        CauldronWater.changed(level, pos, old, now);
    }
}
