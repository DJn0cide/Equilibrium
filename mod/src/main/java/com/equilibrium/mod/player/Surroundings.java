package com.equilibrium.mod.player;

import com.equilibrium.core.Climate;
import com.equilibrium.mod.climate.Climates;
import com.equilibrium.mod.climate.Outdoors;
import com.equilibrium.mod.room.BlockReader;
import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.Rooms;
import com.equilibrium.mod.room.Traits;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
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
    /** Where fires are looked for around the middle of the player. */
    private static final int SIDEWAYS = 4, UP = 2;
    private static final Predicate<BlockState> WARMS = s -> !s.isAir() && Traits.of(s).warms();

    public static Surroundings of(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos eye = BlockPos.containing(player.getEyePosition());
        Outdoors o = Outdoors.at(level, eye);
        Rooms rooms = Rooms.of(level);
        Room room = rooms.at(player);
        double air, fire;
        try (BlockReader read = BlockReader.open(level)) {
            air = room != null ? room.air() : o.air(read.cover(eye.getX(), eye.getY(), eye.getZ()));
            fire = fireWarmth(read, player.getBoundingBox().getCenter(), rooms, room);
        }
        return new Surroundings(o.climate(), air, room != null ? o.dryHumidity() : o.humidity(), room == null && o.sunUp() && level.canSeeSky(eye),
                level.isRainingAt(eye), player.isInWater(), fire, Climates.hotFloor(level), room);
    }

    /** Whole sections without anything that warms are left out: nearly always all of them. */
    private static double fireWarmth(BlockReader read, Vec3 at, Rooms rooms, Room room) {
        double nearest = FIRE_REACH * FIRE_REACH;
        int x0 = Mth.floor(at.x) - SIDEWAYS, x1 = x0 + 2 * SIDEWAYS, y0 = Mth.floor(at.y) - UP, y1 = y0 + 2 * UP, z0 = Mth.floor(at.z) - SIDEWAYS, z1 = z0 + 2 * SIDEWAYS;
        for (int sx = x0 >> 4; sx <= x1 >> 4; sx++) for (int sy = y0 >> 4; sy <= y1 >> 4; sy++) for (int sz = z0 >> 4; sz <= z1 >> 4; sz++) {
            LevelChunkSection section = read.section(sx, sy, sz);
            if (section == null || !section.maybeHas(WARMS)) continue;
            for (int y = Math.max(y0, sy << 4); y <= Math.min(y1, (sy << 4) + 15); y++) for (int z = Math.max(z0, sz << 4); z <= Math.min(z1, (sz << 4) + 15); z++)
                for (int x = Math.max(x0, sx << 4); x <= Math.min(x1, (sx << 4) + 15); x++) {
                    if (!WARMS.test(section.getBlockState(x & 15, y & 15, z & 15))) continue;
                    double dx = x + 0.5 - at.x, dy = y + 0.5 - at.y, dz = z + 0.5 - at.z, distance = dx * dx + dy * dy + dz * dz;
                    if (distance >= nearest) continue;
                    long pos = BlockPos.asLong(x, y, z);
                    if (room != null ? room.scan().hasSource(pos) : rooms.at(pos) == null) nearest = distance;          // else behind a wall
                }
        }
        return FIRE * Math.min(1, (FIRE_REACH - Math.sqrt(nearest)) / (FIRE_REACH - FIRE_FULL));
    }
}
