package com.equilibrium.mod.mixin;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.water.CauldronWater;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.CauldronBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** Rain is as good as boiled water. */
@Mixin({CauldronBlock.class, LayeredCauldronBlock.class})
abstract class CauldronMixin {
    @WrapMethod(method = "handlePrecipitation")
    private void equilibrium$rain(BlockState state, Level level, BlockPos pos, Biome.Precipitation precipitation, Operation<Void> original) {
        CauldronWater.adding(level, pos, WaterQuality.BOILED, () -> original.call(state, level, pos, precipitation));
    }
}
