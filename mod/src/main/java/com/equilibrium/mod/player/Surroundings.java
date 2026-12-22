package com.equilibrium.mod.player;

import com.equilibrium.core.Air;
import com.equilibrium.core.Climate;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.climate.Climates;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Everything around a player that matters to the body.
 *
 * @param air        degC, without sun or fire
 * @param fireWarmth degC from the strongest fire within 5 blocks
 * @param hotFloor   see {@link Climates#hotFloor}
 */
public record Surroundings(Climate climate, double air, double humidity, boolean inSun, boolean inRain, boolean inWater, double fireWarmth, double hotFloor) {
    public static final TagKey<Block> WARMS_NEARBY = TagKey.create(Registries.BLOCK, Equilibrium.id("warms_nearby"));
    private static final double FIRE = 12, FIRE_FULL = 1, FIRE_REACH = 5;
    private static final int MAX_COVER = 10;
    /** The hour at which the day offset is zero. */
    private static final double AVERAGE_HOUR = 9;

    public static Surroundings of(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos eye = BlockPos.containing(player.getEyePosition());
        Climate c = Climates.at(level, eye);
        boolean days = Climates.hasDayCycle(level), raining = days && level.isRaining() && level.getBiome(eye).value().hasPrecipitation();
        double hour = days ? hour(level) : AVERAGE_HOUR;
        return new Surroundings(c, Air.at(c, hour, raining, eye.getY(), cover(level, eye)), Air.humidity(c.humidity(), raining),
                days && !level.isRaining() && hour > 6 && hour < 18 && level.canSeeSky(eye),
                level.isRainingAt(eye), player.isInWater(), fireWarmth(level, player.getBoundingBox().getCenter()), Climates.hotFloor(level));
    }

    /** 0..24, 6 = sunrise. */
    static double hour(ServerLevel level) { return (level.getDayTime() % 24000 / 1000.0 + 6) % 24; }

    /** Solid blocks between a position and the sky, at most 10. Counted from the top, so it stays cheap in deep caves. */
    public static int cover(ServerLevel level, BlockPos pos) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()), n = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(pos.getX(), 0, pos.getZ());
        for (int y = top - 1; y > pos.getY() && n < MAX_COVER; y--) if (level.getBlockState(p.setY(y)).blocksMotion()) n++;
        return n;
    }

    private static double fireWarmth(ServerLevel level, Vec3 at) {
        double nearest = FIRE_REACH;
        BlockPos o = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-4, -2, -4), o.offset(4, 2, 4))) {
            BlockState s = level.getBlockState(p);
            if (s.isAir() || !s.is(WARMS_NEARBY) || !burns(s)) continue;
            nearest = Math.min(nearest, Math.sqrt(p.distToCenterSqr(at)));
        }
        return FIRE * Math.min(1, (FIRE_REACH - nearest) / (FIRE_REACH - FIRE_FULL));
    }

    /** Looked up by name: some pack stoves have their own "lit" property, and Brewery's oven has "heat" (off, weak, lit). Lava has neither. */
    private static boolean burns(BlockState s) {
        for (Property<?> p : s.getProperties()) if (p.getName().equals("lit") || p.getName().equals("heat")) {
            String v = s.getValue(p).toString().toLowerCase(Locale.ROOT);
            return !v.equals("false") && !v.equals("off");
        }
        return true;
    }
}
