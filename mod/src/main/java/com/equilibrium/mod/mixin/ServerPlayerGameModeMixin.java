package com.equilibrium.mod.mixin;

import com.equilibrium.mod.item.Eating;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

/** Notices dishes and cakes eaten where they stand. */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
    @WrapMethod(method = "useItemOn")
    private InteractionResult equilibrium$eatFromBlock(ServerPlayer p, Level level, ItemStack s, InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> use) {
        Eating.AtBlock b = Eating.startUsing(p, level.getBlockState(hit.getBlockPos()));
        try {
            return use.call(p, level, s, hand, hit);
        } finally {
            Eating.stopUsing(b);
        }
    }
}
