package com.equilibrium.mod.test;

import com.equilibrium.core.Pull;
import com.equilibrium.core.RoomHeat;
import com.equilibrium.core.RoomHeat.Conditions;
import com.equilibrium.mod.climate.Outdoors;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.room.Material;
import com.equilibrium.mod.room.Materials;
import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.room.RoomScan.Kind;
import com.equilibrium.mod.room.Rooms;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.LongFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;

/** The room scenes of plan 2: houses in each climate against the bare formulas, and what rooms cost with 8 players. */
final class RoomScenes {
    private RoomScenes() {}

    private static final int DAYS = 5, HOURS = (DAYS - 1) * 24 + 21;          // ends at 3:00
    private static final double ALLOWED = 1.5;
    private static final List<String> WRONG = new ArrayList<>();

    static void finish() { if (!WRONG.isEmpty()) throw new IllegalStateException("too far from the formulas: " + WRONG); }

    // ---- houses ----

    static void houses(ServerLevel level, String where, BlockPos land) {
        for (int fires = 0; fires < 2; fires++) {
            String with = where + ", " + fires + " campfire, ";
            house(level, with + "oak", land, Blocks.OAK_PLANKS, null, fires, null, 0);
            house(level, with + "stone", land, Blocks.STONE_BRICKS, null, fires, null, 0);
            house(level, with + "mud brick", land, Blocks.MUD_BRICKS, null, fires, null, 0);
            house(level, with + "stone lined with wool", land, Blocks.STONE_BRICKS, Blocks.WHITE_WOOL, fires, null, 0);
        }
    }

    static void desertHouses(ServerLevel level, BlockPos land) {
        for (Block wall : new Block[]{Blocks.MUD_BRICKS, Blocks.OAK_PLANKS}) {
            String with = "desert, " + (wall == Blocks.OAK_PLANKS ? "oak, " : "mud brick, ");
            house(level, with + "nothing", land, wall, null, 0, null, 0);
            house(level, with + "2 running water", land, wall, null, 0, Blocks.WATER, 2);
            house(level, with + "4 packed ice", land, wall, null, 0, Blocks.PACKED_ICE, 4);
            house(level, with + "4 blue ice", land, wall, null, 0, Blocks.BLUE_ICE, 4);
        }
    }

    /** 7 x 7 x 3 on solid ground. */
    private static void house(ServerLevel level, String name, BlockPos land, Block wall, Block lining, int fires, Block cooler, int coolers) {
        Built b = Built.room(level, land.above(40), lining != null ? lining : wall, 7, 3);
        if (lining != null) b.shell(1, wall);
        for (BlockPos p : BlockPos.betweenClosed(b.at(-1, -6, -1), b.at(7, -2, 7))) b.put(p, Blocks.STONE.defaultBlockState());
        if (fires > 0) b.put(3, 0, 3, Blocks.CAMPFIRE);
        cool(b, cooler, coolers);
        RoomScan s = RoomScan.of(level, b.middle());
        if (s.kind() != Kind.ROOM) throw new IllegalStateException(name + " is " + s.kind());
        double[] real = run(level, s);
        b.clear();

        Material w = Materials.of(wall.defaultBlockState()), in = Materials.of((lining != null ? lining : wall).defaultBlockState());
        double u = lining != null ? 1 / (1 / w.u() + 1 / in.u()) : w.u(), heat = 133 * (lining != null ? w.c() + in.c() : w.c()) + 49 * in.c();
        double walls = Outdoors.at(level, s.start()).climate().temperature();
        double[] ideal = new double[2];
        for (int h = 1; h <= HOURS; h++) {
            level.setDayTime(h * 1000L);
            Outdoors o = Outdoors.at(level, s.start());
            Conditions c = new Conditions(Pull.NONE, Pull.to(133 * u, o.air(0) + o.sunOnWalls()).plus(Pull.to(RoomHeat.GROUND * 49, o.rock())),
                    Collections.nCopies(fires, Pull.to(16, 60)), Collections.nCopies(coolers, cooler == Blocks.WATER ? Pull.to(3, RoomHeat.water(o.climate().yearlyMean(), o.humidity())) : Pull.to(cooler == Blocks.BLUE_ICE ? 6 : 3, 0)));
            walls = RoomHeat.walls(182, heat, walls, c, 1);
            if (h == HOURS - 12) ideal[0] = RoomHeat.air(182, walls, c);
            if (h == HOURS) ideal[1] = RoomHeat.air(182, walls, c);
        }
        boolean ok = Math.abs(real[0] - ideal[0]) <= ALLOWED && Math.abs(real[1] - ideal[1]) <= ALLOWED;
        if (!ok) WRONG.add(name);
        log(String.format(Locale.ROOT, "%s: air 15:00 %.1f / 3:00 %.1f, formula %.1f / %.1f, outside %.1f / %.1f%s", name, real[0], real[1], ideal[0], ideal[1], real[2], real[3], ok ? "" : "  <-- off"));
    }

    private static void cool(Built b, Block cooler, int n) {
        int[][] corners = {{0, 0}, {b.width - 1, b.width - 1}, {0, b.width - 1}, {b.width - 1, 0}};
        for (int i = 0; i < n; i++) {
            if (cooler == Blocks.WATER) b.put(corners[i][0], 0, corners[i][1], cooler.defaultBlockState().setValue(LiquidBlock.LEVEL, 2));
            else b.put(corners[i][0], -1, corners[i][1], cooler);                  // in the floor
        }
    }

    /** Five days in the room: air at 15:00 and 3:00, then outside at the same times. */
    private static double[] run(ServerLevel level, RoomScan s) {
        LongFunction<Room> alone = p -> null;
        Room r = new Room(s, Outdoors.at(level, s.start()).climate().temperature(), 0);
        double[] out = new double[4];
        for (int h = 1; h <= HOURS; h++) {
            level.setDayTime(h * 1000L);
            r.advance(level, h * 1000L, alone);
            if (h == HOURS - 12) { out[0] = r.air(); out[2] = r.outside(); }
            if (h == HOURS) { out[1] = r.air(); out[3] = r.outside(); }
        }
        return out;
    }

    // ---- below ground and in the Nether ----

    static void underground(ServerLevel level, BlockPos land) {
        land = land.east(24);                                  // away from where the player looks at the plain rock
        report(level, "cellar 5x5x3", Built.cave(level, land.below(16), 5, 3));
        Built deep = Built.cave(level, land.atY(-450), 5, 3);
        report(level, "base at y -450", deep);
        cool(deep, Blocks.BLUE_ICE, 4);
        report(level, "base at y -450, 4 blue ice", deep);
        deep.fill(Blocks.STONE);
    }

    static void nether(ServerLevel nether) {
        Built b = Built.room(nether, new BlockPos(0, 100, 0), Blocks.OAK_PLANKS, 3, 3);
        b.door(1, false);
        report(nether, "nether 3x3x3 oak", b);
        cool(b, Blocks.BLUE_ICE, 4);
        log("  with the ice as outer floor: " + round(run(nether, RoomScan.of(nether, b.middle()))[1]));
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) b.put(x, -2, z, Blocks.OAK_PLANKS);
        double closed = report(nether, "nether 3x3x3 oak, 4 blue ice, door closed", b);
        b.door(1, true);
        double open = report(nether, "nether 3x3x3 oak, 4 blue ice, door open", b);
        b.clear();
        if (closed < 21 || closed > 23 || open > 30) WRONG.add("nether shelter " + closed + " / " + open);
    }

    private static double report(ServerLevel level, String name, Built b) {
        RoomScan s = RoomScan.of(level, b.middle());
        if (s.kind() != Kind.ROOM) throw new IllegalStateException(name + " is " + s.kind());
        double[] r = run(level, s);
        log(String.format(Locale.ROOT, "%s: air 15:00 %.1f / 3:00 %.1f, outside %.1f / %.1f; %s", name, r[0], r[1], r[2], r[3], s.shape()));
        return r[1];
    }

    // ---- a house the world built ----

    static void village(ServerLevel level, BlockPos from) {
        BlockPos at = level.findNearestMapStructure(StructureTags.VILLAGE, from, 40, false);
        if (at == null) { log("no village within 40 chunks"); return; }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) level.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
        List<RoomScan> found = new ArrayList<>();
        int solid = 0, unknown = 0;
        for (int x = -32; x <= 32; x += 2) for (int z = -32; z <= 32; z += 2) {
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX() + x, at.getZ() + z);
            for (int y = top - 2; y > top - 10; y--) {
                BlockPos p = new BlockPos(at.getX() + x, y, at.getZ() + z);
                if (!level.getBlockState(p).isAir() || found.stream().anyMatch(s -> s.cells().contains(p.asLong()))) continue;
                RoomScan s = RoomScan.of(level, p);
                if (s.kind() != Kind.ROOM || s.shape().cells() < 12) continue;
                found.add(s);
                for (long c : s.cells()) for (Direction d : Direction.values()) {
                    BlockPos q = BlockPos.of(c).relative(d);
                    var state = level.getBlockState(q);
                    if (!state.isFaceSturdy(level, q, d.getOpposite())) continue;
                    solid++;
                    if (Materials.of(state) == Materials.DEFAULT) unknown++;
                }
            }
        }
        log("village at " + at.toShortString() + ": " + found.size() + " rooms, default material " + (solid == 0 ? 0 : 100 * unknown / solid) + "% of their walls");
        for (RoomScan s : found.subList(0, Math.min(8, found.size()))) log("  " + s.start().toShortString() + ": " + s.shape() + ", doors " + s.doors().size() + ", sources " + s.sources().size());
    }

    // ---- cost ----

    /** Six players in three houses, one of them changing a wall every second, and two running through a cave. Game time is moved by hand. */
    static void cost(ServerLevel level, BlockPos land, BlockPos cave) {
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long start = data.getGameTime();
        Rooms rooms = Rooms.of(level);
        List<ServerPlayer> players = new ArrayList<>();
        Built[] houses = new Built[3];
        for (int i = 0; i < 3; i++) {
            houses[i] = Built.room(level, land.offset(-20 + 20 * i, 40, 0), Blocks.OAK_PLANKS, 7, 3);
            houses[i].door(3, false);
            houses[i].put(1, 0, 1, Blocks.CAMPFIRE);
            for (int k = 0; k < 2; k++) players.add(TestPlayers.join(level, houses[i].at(3 + k, 0, 3), GameType.SURVIVAL));
        }
        long[] cells = RoomScan.of(level, cave).cells().toLongArray();
        for (int k = 0; k < 2; k++) players.add(TestPlayers.join(level, cave, GameType.SURVIVAL));
        int ticks = 2400;
        for (int round = 0; round < 3; round++) {                    // two to warm up
            long[] ns = new long[ticks];
            long scans = Rooms.scans();
            for (int t = 0; t < ticks; t++) {
                long now = start + (long) round * ticks + t;
                data.setGameTime(now);
                boolean second = t % 20 == 0;
                BlockPos wall = houses[0].at(-1, 1, 3);
                var old = level.getBlockState(wall);
                var next = (t / 20 % 2 == 0 ? Blocks.AIR : Blocks.OAK_PLANKS).defaultBlockState();
                if (second) {
                    level.setBlock(wall, next, 18);
                    for (int k = 6; k < 8; k++) {
                        BlockPos to = BlockPos.of(cells[(int) ((now * 31 + k * 977) % cells.length)]);
                        players.get(k).setPos(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
                    }
                    for (ServerPlayer p : players) { p.setHealth(p.getMaxHealth()); PlayerState.of(p).setBody(37); }
                }
                long from = System.nanoTime();
                if (second) Rooms.changed(level, wall, old, next);
                for (int k = 0; k < players.size(); k++) if ((t + k * 3) % 20 == 0) PlayerTicker.update(players.get(k), 1);
                rooms.tick();
                ns[t] = System.nanoTime() - from;
            }
            if (round < 2) continue;
            double mean = Arrays.stream(ns).average().orElse(0) / 1e6;
            Arrays.sort(ns);
            log(String.format(Locale.ROOT, "cost, 8 players with rooms: %.4f ms per tick, p99 %.2f, max %.2f, %d scans in %d ticks", mean, ns[ticks * 99 / 100] / 1e6, ns[ticks - 1] / 1e6, Rooms.scans() - scans, ticks));
        }
        for (int k = 0; k < 6; k++) if (rooms.at(players.get(k)) == null) throw new IllegalStateException("player " + k + " has no room");
        long from = System.nanoTime();
        BlockPos far = land.offset(100, 0, 100);
        for (int i = 0; i < 1_000_000; i++) Rooms.changed(level, far, Blocks.STONE.defaultBlockState(), Blocks.AIR.defaultBlockState());
        log("a changed block away from rooms: " + (System.nanoTime() - from) / 1_000_000 + " ns");
        for (ServerPlayer p : players) TestPlayers.leave(p);
        rooms.forget();
        for (Built b : houses) b.clear();
        data.setGameTime(start);
    }

    private static double round(double v) { return Math.round(v * 10) / 10.0; }

    private static void log(String s) { Scenes.log(s); }
}
