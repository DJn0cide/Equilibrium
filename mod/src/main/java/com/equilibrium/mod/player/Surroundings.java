package com.equilibrium.mod.player;

import com.equilibrium.core.Climate;
import com.equilibrium.mod.climate.Climates;
import com.equilibrium.mod.climate.Outdoors;
import com.equilibrium.mod.room.HeatSource;
import com.equilibrium.mod.room.HeatSources;
import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.Rooms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Everything around a player that matters to the body.
 *
 * @param air        degC, without sun or fire
 * @param fireWarmth degC from the strongest fire within 5 blocks, not through walls of a room
 * @param hotFloor   see {@link Climates#hotFloor}
 * @param room       null outdoors and in caves
 */
public record Surroundings(Climate climate, double air, double humidity, boolean inSun, boolean inRain, boolean inWater, double fireWarmth, double hotFloor, Room room) {
    private static final double FIRE = 12, FIRE_FULL = 1, FIRE_REACH = 5;
    private static final int MAX_COVER = 10;

    public static Surroundings of(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos eye = BlockPos.containing(player.getEyePosition());
        Outdoors o = Outdoors.at(level, eye);
        Rooms rooms = Rooms.of(level);
        Room room = rooms.at(player);
        return new Surroundings(o.climate(), room != null ? room.air() : o.air(cover(level, eye)), room != null ? o.dryHumidity() : o.humidity(),
                room == null && o.sunUp() && level.canSeeSky(eye), level.isRainingAt(eye), player.isInWater(),
                fireWarmth(level, player.getBoundingBox().getCenter(), rooms, room), Climates.hotFloor(level), room);
    }

    /** Solid blocks between a position and the sky, at most 10. Counted from the top, so it stays cheap in deep caves. */
    public static int cover(ServerLevel level, BlockPos pos) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()), n = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(pos.getX(), 0, pos.getZ());
        for (int y = top - 1; y > pos.getY() && n < MAX_COVER; y--) if (level.getBlockState(p.setY(y)).blocksMotion()) n++;
        return n;
    }

    private static double fireWarmth(ServerLevel level, Vec3 at, Rooms rooms, Room room) {
        double nearest = FIRE_REACH;
        BlockPos o = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(o.offset(-4, -2, -4), o.offset(4, 2, 4))) {
            BlockState s = level.getBlockState(p);
            HeatSource h = HeatSources.of(s);
            if (h == null || h.cools() || !HeatSources.burning(s)) continue;
            if (room != null ? !room.scan().hasSource(p) : rooms.at(p) != null) continue;          // behind a wall
            nearest = Math.min(nearest, Math.sqrt(p.distToCenterSqr(at)));
        }
        return FIRE * Math.min(1, (FIRE_REACH - nearest) / (FIRE_REACH - FIRE_FULL));
    }
}
