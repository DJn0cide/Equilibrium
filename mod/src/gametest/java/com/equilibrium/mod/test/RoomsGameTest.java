package com.equilibrium.mod.test;

import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.room.RoomStore;
import com.equilibrium.mod.room.Rooms;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraft.world.level.storage.LevelResource;

/** Which room a player is in, and when it is looked at again. The players are in creative, so only these tests ask. */
public final class RoomsGameTest implements FabricGameTest {
    /** A 5 x 5 x 3 room with a player in it whose room has been found. */
    private static final class Home {
        final GameTestHelper h;
        final Built b;
        final Rooms rooms;
        final ServerPlayer p;
        Room first;

        Home(GameTestHelper h, Block walls) {
            this.h = h;
            b = Built.room(h, walls, 5, 3);
            rooms = Rooms.of(b.level);
            p = TestPlayers.join(b.level, b.at(1, 0, 2), GameType.CREATIVE);
        }

        GameTestSequence found() {
            return h.startSequence().thenWaitUntil(() -> {
                first = rooms.at(p);
                if (first == null) throw new GameTestAssertException("no room yet");
            });
        }

        void split(Block wall) { for (int y = 0; y < 3; y++) for (int z = 0; z < 5; z++) b.put(2, y, z, wall); }

        void doorInside(boolean open) {
            var s = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST).setValue(DoorBlock.OPEN, open);
            b.put(2, 0, 2, s);
            b.put(2, 1, 2, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }

        void move(int x, int y, int z) {
            BlockPos to = b.at(x, y, z);
            p.teleportTo(b.level, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 0, 0);
        }

        void done(GameTestSequence s) { s.thenExecute(() -> TestPlayers.leave(p)).thenSucceed(); }
    }

    private static GameTestSequence eachTick(GameTestSequence s, int ticks, Consumer<Integer> what) {
        for (int i = 0; i < ticks; i++) {
            int n = i;
            s = s.thenExecute(() -> what.accept(n)).thenIdle(1);
        }
        return s;
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200)
    public void twoPlayersAdvanceOnce(GameTestHelper h) {
        Home o = new Home(h, Blocks.OAK_PLANKS);
        ServerPlayer q = TestPlayers.join(o.b.level, o.b.at(3, 0, 3), GameType.CREATIVE);
        long[] times = {0, 0};
        o.done(eachTick(o.found(), 60, i -> {
            h.assertTrue(o.rooms.at(o.p) == o.first && o.rooms.at(q) == o.first, "one room for both");
            if (o.first.time() != times[0]) { times[0] = o.first.time(); times[1]++; }
        }).thenExecute(() -> {
            h.assertTrue(times[1] >= 3 && times[1] <= 4, "advanced in 3 seconds: " + times[1]);
            TestPlayers.leave(q);
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200)
    public void outdoorsHasNoRoom(GameTestHelper h) {
        Home o = new Home(h, Blocks.OAK_PLANKS);
        o.done(o.found().thenExecute(() -> {
            o.move(2, 4, 2);
            h.assertTrue(o.rooms.at(o.p) == null, "on the roof");
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200)
    public void brokenWallIsSeen(GameTestHelper h) {
        Home o = new Home(h, Blocks.STONE_BRICKS);
        o.done(o.found().thenExecute(() -> {
            o.first.setWalls(33);
            o.b.put(-1, 1, 2, Blocks.AIR);
        }).thenIdle(45).thenWaitUntil(() -> { if (o.rooms.at(o.p) == o.first) throw new GameTestAssertException("still the old room"); }).thenExecute(() -> {
            Room now = o.rooms.at(o.p);
            h.assertValueEqual(now.scan().shape().openings(), 1, "openings");
            h.assertTrue(Math.abs(now.walls() - 33) < 0.5, "walls " + now.walls());
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200)
    public void doorsAndLightsDoNotRescan(GameTestHelper h) {
        Home o = new Home(h, Blocks.OAK_PLANKS);
        o.b.door(2, false);
        o.b.put(-1, 1, 2, Blocks.OAK_TRAPDOOR);
        o.b.put(4, 0, 4, Blocks.CAMPFIRE);
        o.done(eachTick(o.found(), 60, i -> {
            boolean on = i % 2 == 0;
            o.b.door(2, on);
            o.b.put(-1, 1, 2, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, on));
            o.b.put(4, 0, 4, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, on));
            o.b.put(4, 0, 0, on ? Blocks.TORCH : Blocks.AIR);
            h.assertTrue(o.rooms.at(o.p) == o.first, "scanned again after " + i);
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200)
    public void neighbourIsFoundThroughDoor(GameTestHelper h) {
        Home o = new Home(h, Blocks.OAK_PLANKS);
        o.split(Blocks.OAK_PLANKS);
        o.doorInside(false);
        o.done(o.found().thenWaitUntil(() -> {
            o.rooms.at(o.p);
            if (o.rooms.at(o.b.at(4, 1, 2)) == null) throw new GameTestAssertException("no neighbour yet");
        }).thenIdle(25).thenExecute(() -> {
            Room next = o.rooms.at(o.b.at(4, 1, 2));
            long before = next.time();
            o.rooms.at(o.p);
            h.assertTrue(next != o.first && next.time() > before, "the neighbour advances too");
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200)
    public void headInDoorwayKeepsRoom(GameTestHelper h) {
        Home o = new Home(h, Blocks.OAK_PLANKS);
        o.b.door(2, true);
        o.done(o.found().thenExecute(() -> {
            o.move(2, 0, -1);
            h.assertTrue(o.rooms.at(o.p) == o.first, "in the doorway");
            for (int y = 6; y < 9; y++) o.b.put(2, y, 2, Blocks.STONE);
            o.move(2, 6, 2);
            h.assertTrue(o.rooms.at(o.p) == null, "inside a block elsewhere");
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200, batch = "restart")
    public void restart(GameTestHelper h) {
        Home o = new Home(h, Blocks.STONE_BRICKS);
        o.done(o.found().thenExecute(() -> {
            o.first.setWalls(33);
            o.rooms.forget();
            h.assertTrue(o.rooms.at(o.b.middle()) == null, "gone from memory");
        }).thenWaitUntil(() -> { if (o.rooms.at(o.p) == null) throw new GameTestAssertException("no room yet"); }).thenExecute(() -> {
            Room now = o.rooms.at(o.p);
            h.assertTrue(now != o.first && Math.abs(now.walls() - 33) < 0.5, "walls " + now.walls());
        }));
    }

    /** Through the real save file, with the room still in use. */
    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200, batch = "file")
    public void saveFile(GameTestHelper h) {
        Home o = new Home(h, Blocks.STONE_BRICKS);
        o.done(o.found().thenExecute(() -> {
            o.first.setWalls(33);
            o.b.level.getDataStorage().save();
            var server = o.b.level.getServer();
            var file = server.getWorldPath(LevelResource.ROOT).resolve("data").toFile();
            h.assertTrue(new java.io.File(file, "equilibrium_rooms.dat").isFile(), "file written");
            RoomStore read = RoomStore.of(new DimensionDataStorage(file, server.getFixerUpper(), server.registryAccess()));
            h.assertValueEqual(read.restore(o.first.scan(), -5, 0).walls(), 33.0, "walls from the file");
        }));
    }

    /** Its chunks may be unloaded by then, with the fire in it. What it missed is caught up when someone is back. */
    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 1500, batch = "unused")
    public void unusedRoomIsPutAwayAsItWas(GameTestHelper h) {
        Home o = new Home(h, Blocks.OAK_PLANKS);
        long[] time = {0};
        o.found().thenExecute(() -> { time[0] = o.first.time(); TestPlayers.leave(o.p); }).thenIdle(1150)
                .thenExecute(() -> h.assertTrue(o.rooms.at(o.b.middle()) == o.first, "still there after 57 seconds"))
                .thenIdle(100).thenExecute(() -> {
                    h.assertTrue(o.rooms.at(o.b.middle()) == null, "put away after 62 seconds");
                    h.assertValueEqual(o.first.time(), time[0], "its time");
                }).thenSucceed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 300, batch = "limits")
    public void manyChangesFewScans(GameTestHelper h) {
        TestPlayers.leaveAll(h.getLevel());
        Home o = new Home(h, Blocks.OAK_PLANKS);
        long[] scans = {0};
        o.done(eachTick(o.found().thenExecute(() -> scans[0] = Rooms.scans()), 100, i -> {
            o.b.put(-1, 1, 2, i % 2 == 0 ? Blocks.STONE : Blocks.OAK_PLANKS);
            o.rooms.at(o.p);
        }).thenExecute(() -> h.assertTrue(Rooms.scans() - scans[0] <= 3 && Rooms.scans() > scans[0], "scans in 5 seconds: " + (Rooms.scans() - scans[0]))));
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 300, batch = "hallplayer")
    public void cavesAreRarelyScanned(GameTestHelper h) {
        TestPlayers.leaveAll(h.getLevel());
        Built b = Built.room(h.getLevel(), h.absolutePos(new BlockPos(1, 40, 1)), Blocks.OAK_PLANKS, 21, 10);
        ServerPlayer p = TestPlayers.join(b.level, b.middle(), GameType.CREATIVE);
        Rooms rooms = Rooms.of(b.level);
        long[] scans = {Rooms.scans()};
        eachTick(h.startSequence(), 95, i -> h.assertTrue(rooms.at(p) == null, "a cave is no room"))
                .thenExecute(() -> h.assertValueEqual(Rooms.scans() - scans[0], 1L, "scans in 5 seconds"))
                .thenExecute(() -> { TestPlayers.leave(p); Built.room(b.level, b.in, Blocks.AIR, 21, 10); }).thenSucceed();
    }

    /** Nobody has touched the cave, so what was seen of it still holds. */
    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 400, batch = "untouchedcave")
    public void untouchedCaveIsScannedOnce(GameTestHelper h) {
        TestPlayers.leaveAll(h.getLevel());
        Built b = Built.room(h.getLevel(), h.absolutePos(new BlockPos(1, 40, 1)), Blocks.OAK_PLANKS, 21, 10);
        ServerPlayer p = TestPlayers.join(b.level, b.middle(), GameType.CREATIVE);
        Rooms rooms = Rooms.of(b.level);
        long[] scans = {Rooms.scans()};
        eachTick(h.startSequence(), 210, i -> rooms.at(p)).thenExecute(() -> {
            h.assertValueEqual(Rooms.scans() - scans[0], 1L, "scans in 10 seconds");
            for (int y = 0; y < 10; y++) for (int z = 0; z < 21; z++) b.put(6, y, z, Blocks.STONE);
            for (int y = 0; y < 10; y++) for (int z = 0; z < 21; z++) b.put(13, y, z, Blocks.STONE);     // leaves 6 x 21 x 10 around the player
        }).thenIdle(1).thenWaitUntil(() -> { if (rooms.at(p) == null) throw new GameTestAssertException("the new room is not found"); })
                .thenExecute(() -> { TestPlayers.leave(p); Built.room(b.level, b.in, Blocks.AIR, 21, 10); }).thenSucceed();
    }

    /** A scan must not keep unloaded chunks in memory. */
    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void scansHoldNothingOfTheLevel(GameTestHelper h) throws IllegalAccessException {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        RoomScan s = RoomScan.of(b.level, b.middle());
        for (var f : RoomScan.class.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            f.setAccessible(true);
            Object v = f.get(s);
            h.assertTrue(!(v instanceof net.minecraft.world.level.chunk.ChunkAccess) && !(v instanceof net.minecraft.world.level.Level), "the scan keeps " + f.getName());
        }
        h.succeed();
    }

    /** At the edge of the loaded land: the room behind the door has lost its far wall, and nobody can tell yet what is there. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600, batch = "edge")
    public void roomAtUnloadedChunksIsRarelyScanned(GameTestHelper h) {
        TestPlayers.leaveAll(h.getLevel());
        var level = h.getLevel();
        int cx = 3000, cz = 3000;
        level.setChunkForced(cx, cz, true);
        ServerPlayer p = TestPlayers.join(h, GameType.CREATIVE);
        Rooms rooms = Rooms.of(level);
        int y = level.getMinBuildHeight() + 40;
        int[] edge = {0};
        long[] scans = {0};
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        Consumer<Runnable> there = what -> {
            var back = p.position();
            p.setPos(edge[0] + 3.5, y, (cz << 4) + 8.5);
            what.run();
            p.setPos(back);
        };
        eachTick(h.startSequence().thenWaitUntil(() -> {
            if (level.getChunkSource().getChunkNow(cx + 1, cz) == null) throw new GameTestAssertException("not loaded yet");
        }).thenExecute(() -> {
            int x = cx;
            while (level.getChunkSource().getChunkNow(x + 1, cz) != null) x++;
            edge[0] = x << 4;
            // two rooms of 2 x 2 x 2 in solid stone, a door between them
            for (int dx = 0; dx < 16; dx++) for (int dy = -5; dy < 7; dy++) for (int dz = 2; dz < 14; dz++) {
                boolean air = dy >= 0 && dy < 2 && dz >= 8 && dz < 10 && (dx == 3 || dx == 4 || dx == 6 || dx == 7);
                level.setBlock(m.set(edge[0] + dx, y + dy, (cz << 4) + dz), (air ? Blocks.AIR : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            var door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
            level.setBlock(m.set(edge[0] + 5, y, (cz << 4) + 8), door, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(m.set(edge[0] + 5, y + 1, (cz << 4) + 8), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }).thenWaitUntil(() -> there.accept(() -> {
            rooms.at(p);
            if (rooms.at(new BlockPos(edge[0] + 6, y, (cz << 4) + 8)) == null) throw new GameTestAssertException("no neighbour yet");
        })).thenExecute(() -> {
            for (int dx = 8; dx < 16; dx++) level.setBlock(m.set(edge[0] + dx, y, (cz << 4) + 8), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            scans[0] = Rooms.scans();
        }), 200, i -> there.accept(() -> rooms.at(p))).thenExecute(() -> {
            long n = Rooms.scans() - scans[0];
            h.assertTrue(n >= 1 && n <= 4, "scans in 10 seconds: " + n);
            level.setChunkForced(cx, cz, false);
            TestPlayers.leave(p);
        }).thenSucceed();
    }
}
