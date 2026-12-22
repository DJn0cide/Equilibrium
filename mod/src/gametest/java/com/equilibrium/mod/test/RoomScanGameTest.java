package com.equilibrium.mod.test;

import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.room.RoomScan.Kind;
import com.equilibrium.mod.room.RoomShape;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/** Finding rooms (spec section 4). The usual room is 5 x 5 x 3 in oak: 75 cells, 110 faces.
 * It floats, so the outer 16 of the 25 cells below its floor lie under a "roof edge" and count as outdoors. */
public final class RoomScanGameTest implements FabricGameTest {
    private static final double LINED = 1 / (1 + 1 / 0.35);

    private static RoomScan scan(Built b) { return RoomScan.of(b.level, b.middle()); }

    private static void near(GameTestHelper h, double got, double want, String what) { h.assertTrue(Math.abs(got - want) < 1e-6, what + ": " + got + ", expected " + want); }

    private static RoomScan room(GameTestHelper h, Built b, int cells, int openings) {
        RoomScan s = scan(b);
        h.assertTrue(s.kind() == Kind.ROOM, "a room, but it is " + s.kind());
        h.assertValueEqual(s.shape().cells(), cells, "cells");
        h.assertValueEqual(s.shape().openings(), openings, "openings");
        return s;
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void plainRoom(GameTestHelper h) {
        RoomScan s = room(h, Built.room(h, Blocks.OAK_PLANKS, 5, 3), 75, 0);
        RoomShape r = s.shape();
        h.assertValueEqual(r.faces(), 110, "faces");
        near(h, r.heat(), 110, "heat");
        near(h, r.wallOut(), (85 + 16) * 0.35, "outer walls");
        h.assertValueEqual(r.ground(), 0, "ground faces");
        h.assertValueEqual(s.links().size(), 9, "links below the floor");
        near(h, s.links().getFirst().cover(), 0.2, "cover below the floor");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void doorAndWindow(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        b.door(2, false);
        b.put(-1, 1, 2, Blocks.GLASS_PANE);
        RoomScan s = room(h, b, 75, 0);
        h.assertValueEqual(s.doors().size(), 2, "door blocks");
        h.assertTrue(s.doors().getFirst().outdoors(), "the door leads outdoors");
        near(h, s.shape().wallOut(), (82 + 16) * 0.35 + 2, "outer walls with a pane");
        b.door(2, true);
        h.assertValueEqual(room(h, b, 75, 0).doors().size(), 2, "door blocks when open");
        b.put(-1, 1, 2, Blocks.AIR);
        room(h, b, 75, 1);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, batch = "wide")
    public void holeUnderRoofEdge(GameTestHelper h) {
        for (int edge = 0; edge <= 2; edge++) {
            Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
            for (BlockPos p : BlockPos.betweenClosed(b.at(-1 - edge, 3, -1 - edge), b.at(5 + edge, 3, 5 + edge))) b.put(p, Blocks.OAK_PLANKS.defaultBlockState());
            b.put(-1, 1, 2, Blocks.AIR);
            RoomScan s = room(h, b, edge < 2 ? 75 : 76, 1);
            h.assertTrue(s.cells().contains(b.at(0, 1, 2).asLong()), "the cell behind the hole is in the room");
            h.assertTrue(RoomScan.of(b.level, b.at(0, 1, 2)).kind() == Kind.ROOM, "standing right behind the hole");
            h.assertTrue(RoomScan.of(b.level, b.at(-2, 0, 2)).kind() == Kind.OUTDOORS, "standing under the roof edge");
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void chimney(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        b.put(2, 3, 2, Blocks.AIR);
        RoomScan s = RoomScan.of(b.level, b.at(0, 1, 0));
        h.assertTrue(s.kind() == Kind.ROOM, "a room, but it is " + s.kind());
        h.assertValueEqual(s.shape().cells(), 72, "cells");
        h.assertValueEqual(s.shape().openings(), 3, "openings");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void pillarInside(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        for (int y = 0; y < 3; y++) b.put(1, y, 1, Blocks.STONE);
        RoomScan s = room(h, b, 72, 0);
        h.assertValueEqual(s.shape().faces(), 110 - 2 + 12, "faces");
        near(h, s.shape().heat(), 108 + 12 * 16, "the pillar stores heat");
        near(h, s.shape().wallOut(), (84 + 16) * 0.35, "but loses none");
        h.assertValueEqual(s.links().size(), 8, "links");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void stairRoof(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        for (BlockPos p : BlockPos.betweenClosed(b.at(0, 3, 0), b.at(4, 3, 4))) b.put(p, Blocks.AIR.defaultBlockState());
        BlockState west = Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST), east = west.setValue(StairBlock.FACING, Direction.WEST);
        for (int z = -1; z <= 5; z++) for (int i = 0; i < 3; i++) {            // rises from both sides to the ridge at x = 2
            boolean gable = z == -1 || z == 5;
            b.put(i - 1, 3 + i, z, west);
            b.put(5 - i, 3 + i, z, east);
            if (gable) for (int x = i; x <= 4 - i; x++) b.put(x, 3 + i, z, Blocks.OAK_PLANKS);
            if (i == 2) b.put(2, 6, z, Blocks.OAK_SLAB);
        }
        RoomScan s = scan(b);
        h.assertTrue(s.kind() == Kind.ROOM, "a room, but it is " + s.kind());
        h.assertValueEqual(s.shape().openings(), 0, "openings");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void leavesAreNoRoof(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        for (BlockPos p : BlockPos.betweenClosed(b.at(-1, 3, -1), b.at(5, 3, 5))) b.put(p, Blocks.OAK_LEAVES.defaultBlockState());
        h.assertTrue(scan(b).kind() == Kind.OUTDOORS, "outdoors, but it is " + scan(b).kind());
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, batch = "wide2")
    public void linedWall(GameTestHelper h) {
        Built b = Built.room(h, Blocks.WHITE_WOOL, 5, 3);
        b.shell(1, Blocks.STONE_BRICKS);
        RoomScan s = room(h, b, 75, 0);
        near(h, s.shape().heat(), 110 * 16.5, "heat");
        near(h, s.shape().wallOut(), 85 * LINED, "outer walls");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void groundFloor(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        for (BlockPos p : BlockPos.betweenClosed(b.at(-1, -5, -1), b.at(5, -2, 5))) b.put(p, Blocks.STONE.defaultBlockState());
        RoomScan s = room(h, b, 75, 0);
        h.assertValueEqual(s.shape().ground(), 25, "ground faces");
        h.assertValueEqual(s.links().size(), 0, "links");
        near(h, s.shape().heat(), 110, "only the first block stores heat");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void sources(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        b.put(0, 0, 0, Blocks.CAMPFIRE);
        b.put(1, 0, 0, Blocks.CAMPFIRE);
        h.assertValueEqual(scan(b).sources().size(), 2, "campfires");
        for (int x = 0; x < 2; x++) b.put(x, 0, 0, Blocks.AIR);
        for (int x = 0; x < 3; x++) b.put(x, 0, 4, Blocks.GOLD_BLOCK);
        h.assertValueEqual(scan(b).sources().size(), 1, "three blocks of one stove");
        for (int x = 0; x < 3; x++) b.put(x, 0, 4, Blocks.AIR);
        for (int x = 0; x < 4; x++) for (int z = 0; z < 3; z++) b.put(x, 0, z, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 2));
        h.assertValueEqual(scan(b).sources().size(), 2, "running water");
        for (int x = 0; x < 4; x++) for (int z = 0; z < 3; z++) b.put(x, 0, z, Blocks.AIR);
        b.put(2, -1, 2, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP));
        b.put(2, -2, 2, Blocks.BLUE_ICE);
        h.assertValueEqual(scan(b).sources().size(), 0, "ice under a trapdoor");
        b.put(2, -1, 2, Blocks.AIR);
        for (Direction d : Direction.Plane.HORIZONTAL) b.put(b.at(2, -2, 2).relative(d), Blocks.OAK_PLANKS.defaultBlockState());
        h.assertValueEqual(scan(b).sources().size(), 1, "ice in an open pit");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void startInsideABlock(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        h.assertTrue(RoomScan.of(b.level, b.at(-1, 1, 1)).kind() == Kind.BLOCKED, "inside the wall");
        b.door(2, true);
        h.assertTrue(RoomScan.of(b.level, b.at(2, 1, -1)).kind() == Kind.BLOCKED, "in the doorway");
        h.succeed();
    }

    /** A tunnel that runs out of the loaded chunks. */
    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, batch = "unloaded")
    public void unloaded(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = h.absolutePos(new BlockPos(1, 30, 1));
        int x = p.getX();
        while (level.getChunkSource().getChunkNow(x >> 4, p.getZ() >> 4) != null) x += 16;
        int edge = (x >> 4) << 4;                 // first block of the unloaded chunk
        BlockPos start = new BlockPos(edge - 3, p.getY(), p.getZ());
        for (BlockPos b : BlockPos.betweenClosed(start.offset(-1, -1, -1), start.offset(2, 1, 1)))
            level.setBlock(b, b.getY() == start.getY() && b.getZ() == start.getZ() && b.getX() >= start.getX() ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState(), 18);
        h.assertTrue(RoomScan.of(level, start).kind() == Kind.UNLOADED, "unloaded, but it is " + RoomScan.of(level, start).kind());
        h.assertTrue(level.getChunkSource().getChunkNow(edge >> 4, p.getZ() >> 4) == null, "the scan loaded a chunk");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, batch = "hall", timeoutTicks = 200)
    public void tooBigIsOpenSpace(GameTestHelper h) {
        Built b = Built.room(h.getLevel(), h.absolutePos(new BlockPos(1, 40, 1)), Blocks.OAK_PLANKS, 21, 10);
        h.assertTrue(scan(b).kind() == Kind.OPEN_SPACE, "open space, but it is " + scan(b).kind());
        Built.room(h.getLevel(), b.in, Blocks.AIR, 21, 10);
        h.succeed();
    }
}
