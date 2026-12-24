package com.equilibrium.mod.test;

import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.room.Rooms;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ServerLevelData;

/** Where the time of an update goes, part by part, with the memory each part uses up: "SCENE part" lines. */
final class CostScenes {
    private CostScenes() {}

    private static final int WARM_UP = 20_000, SAMPLES = 20_000, TICKS = 6000;
    private static final com.sun.management.ThreadMXBean MEMORY = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    /** @param cave a position in an open space */
    static void run(ServerLevel level, BlockPos land, BlockPos cave) {
        ServerPlayer p = TestPlayers.join(level, land, GameType.SURVIVAL);
        parts(p, "surface");

        Built house = Built.room(level, land.above(40), Blocks.OAK_PLANKS, 9, 4);
        house.shell(2, Blocks.OAK_PLANKS);                                  // a house in a hall: hundreds of walls with a roofed space behind them
        house.put(1, 0, 1, Blocks.CAMPFIRE);
        house.door(3, false);
        go(p, house.at(4, 0, 4));
        settle(p);
        if (Rooms.of(level).at(p) == null) throw new IllegalStateException("the house in a hall is no room");
        parts(p, "house in a hall");
        measure("a block that changes next to a room, nothing new", () -> Rooms.changed(level, house.at(-1, 1, 3), Blocks.OAK_PLANKS.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState()));
        BlockState wheat = Blocks.WHEAT.defaultBlockState(), grown = wheat.setValue(net.minecraft.world.level.block.CropBlock.AGE, 1);
        measure("wheat that grows next to a room", () -> Rooms.changed(level, house.at(1, 0, 3), wheat, grown));
        rebuild(level, p, house);
        Rooms.of(level).forget();
        house.shell(2, Blocks.AIR);
        house.clear();

        go(p, cave);
        parts(p, "cave");
        ticks(level, p, "a player standing in a cave", null);
        long[] cells = RoomScan.of(level, cave).cells().toLongArray();
        TestPlayers.leave(p);
        Rooms.of(level).forget();                                           // time starts over, and the player before has seen the cave "later"
        ServerPlayer runner = TestPlayers.join(level, cave, GameType.SURVIVAL);
        ticks(level, runner, "a player running through a cave", cells);
        TestPlayers.leave(runner);
    }

    /** A wall block that comes and goes: each time the room is scanned and replaced. */
    private static void rebuild(ServerLevel level, ServerPlayer p, Built house) {
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long start = data.getGameTime(), sum = 0, bytes = 0;
        int n = 300;
        for (int i = -300; i < n; i++) {
            data.setGameTime(start + (i + 301) * 60L);
            BlockState now = (i & 1) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState();
            level.setBlock(house.at(9, 1, 3), now, 18);
            long b = MEMORY.getCurrentThreadAllocatedBytes(), t = System.nanoTime();
            Rooms.of(level).at(p);
            if (i >= 0) { sum += System.nanoTime() - t; bytes += MEMORY.getCurrentThreadAllocatedBytes() - b; }
        }
        level.setBlock(house.at(9, 1, 3), Blocks.OAK_PLANKS.defaultBlockState(), 18);
        data.setGameTime(start);
        log("a changed house of 324 cells found again", sum / (double) n, bytes / n);
    }

    private static void parts(ServerPlayer p, String where) {
        PlayerState s = PlayerState.of(p);
        Surroundings around = Surroundings.of(p);
        measure(where + ", surroundings", () -> Surroundings.of(p));
        measure(where + ", effects", () -> {
            PlayerTicker.apply(p, around, 1);
            s.setBody(37);
            s.setThirst(15);
            p.setHealth(p.getMaxHealth());
        });
    }

    /** Real ticks for one player, time moved by hand, so scans happen as often as in a game. */
    private static void ticks(ServerLevel level, ServerPlayer p, String what, long[] run) {
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long start = data.getGameTime(), sum = 0, bytes = 0, scans = 0;
        for (int t = -TICKS; t < TICKS; t++) {
            if (t == 0) scans = Rooms.scans();
            data.setGameTime(start + TICKS + t + 1);
            if (t % 20 == 0) {
                if (run != null) go(p, BlockPos.of(run[(t + TICKS) * 31 % run.length]));
                PlayerState.of(p).setBody(37);
                PlayerState.of(p).setThirst(15);
                p.setHealth(p.getMaxHealth());
            }
            long b = MEMORY.getCurrentThreadAllocatedBytes(), from = System.nanoTime();
            if (t % 20 == 0) PlayerTicker.update(p, 1);
            Rooms.of(level).tick();
            if (t >= 0) { sum += System.nanoTime() - from; bytes += MEMORY.getCurrentThreadAllocatedBytes() - b; }
        }
        scans = Rooms.scans() - scans;
        data.setGameTime(start);
        log(what + ", per tick (" + scans + " scans in " + TICKS + " ticks)", sum / (double) TICKS, bytes / TICKS);
    }

    private static void settle(ServerPlayer p) {
        ServerLevelData data = (ServerLevelData) p.serverLevel().getLevelData();
        long start = data.getGameTime();
        for (int i = 1; i <= 5; i++) { data.setGameTime(start + i); Rooms.of(p.serverLevel()).at(p); }
    }

    private static void go(ServerPlayer p, BlockPos at) { p.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5); }

    static void measure(String what, Runnable r) {
        for (int i = 0; i < WARM_UP; i++) r.run();
        long[] ns = new long[20];
        long bytes = MEMORY.getCurrentThreadAllocatedBytes();
        for (int k = 0; k < ns.length; k++) {
            long t = System.nanoTime();
            for (int i = 0; i < SAMPLES / ns.length; i++) r.run();
            ns[k] = System.nanoTime() - t;
        }
        bytes = MEMORY.getCurrentThreadAllocatedBytes() - bytes;
        Arrays.sort(ns);
        log(what, ns[ns.length / 2] / (SAMPLES / (double) ns.length), bytes / SAMPLES);
    }

    private static void log(String what, double ns, long bytes) { Scenes.log(String.format(Locale.ROOT, "part: %s: %.0f ns, %d bytes", what, ns, bytes)); }
}
