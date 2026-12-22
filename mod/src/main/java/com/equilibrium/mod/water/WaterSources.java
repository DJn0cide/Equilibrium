package com.equilibrium.mod.water;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.Equilibrium;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Open water: where a player looks at it, and what it is like. Works on both sides. */
public final class WaterSources {
    private WaterSources() {}

    static final TagKey<Biome> SALT_WATER = TagKey.create(Registries.BIOME, Equilibrium.id("salt_water"));

    public static WaterQuality at(Level level, BlockPos pos) { return level.getBiome(pos).is(SALT_WATER) ? WaterQuality.SALTY : WaterQuality.DIRTY; }

    /** The water source block the player looks at within reach, or null. */
    public static BlockPos lookedAt(Player p) {
        Vec3 eye = p.getEyePosition();
        BlockHitResult hit = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(p.blockInteractionRange())), ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, p));
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        return p.level().mayInteract(p, pos) && p.level().getFluidState(pos).is(FluidTags.WATER) ? pos : null;
    }
}
