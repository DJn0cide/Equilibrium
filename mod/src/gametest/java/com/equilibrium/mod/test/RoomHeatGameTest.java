package com.equilibrium.mod.test;

import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.room.RoomStore;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;

/** Stored heat, absence and saving (spec section 4). */
public final class RoomHeatGameTest implements FabricGameTest {
    private static final long HOUR = 1000;

    private static RoomScan scan(Built b) { return RoomScan.of(b.level, b.middle()); }

    private static Room room(Built b, double walls) { return new Room(scan(b), walls, 0); }

    private static void near(GameTestHelper h, double got, double want, double by, String what) { h.assertTrue(Math.abs(got - want) <= by, what + ": " + got + ", expected " + want); }

    private static double after(Built b, double walls, long ticks) {
        Room r = room(b, walls);
        r.advance(b.level, ticks, p -> null);
        return r.walls();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void fireWarmsAirAtOnceWallsSlowly(GameTestHelper h) {
        Built b = Built.room(h, Blocks.STONE_BRICKS, 5, 3);
        b.put(2, 0, 2, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        Room r = room(b, 5);
        r.advance(b.level, 1, p -> null);
        double cold = r.air();
        b.put(2, 0, 2, Blocks.CAMPFIRE);                 // no new scan needed
        r.advance(b.level, 20, p -> null);
        h.assertTrue(r.air() > cold + 4, "air at once: " + cold + " -> " + r.air());
        r.advance(b.level, 1200, p -> null);
        h.assertTrue(r.walls() > 5 && r.walls() < 6, "walls after a minute: " + r.walls());
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, batch = "time")
    public void absence(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        b.put(2, 0, 2, Blocks.CAMPFIRE);
        long day = b.level.getDayTime();
        Room lived = room(b, 0);
        for (int i = 1; i <= 600; i++) {
            b.level.setDayTime(24000 + i * HOUR / 60);
            lived.advance(b.level, i * HOUR / 60, p -> null);
        }
        near(h, after(b, 0, 10 * HOUR), lived.walls(), 0.2, "ten hours away");
        double long1 = after(b, 200, 1000 * HOUR), long2 = after(b, 200, 72 * HOUR);
        near(h, long1, long2, 1e-9, "1000 hours count as 72");
        b.level.setDayTime(day);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void furnaceDoesNotBurnAlone(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        b.put(2, 0, 2, Blocks.STONE);                    // stores as much heat as a furnace
        double nothing = after(b, 10, 10 * HOUR);
        b.put(2, 0, 2, Blocks.FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.FurnaceBlock.LIT, true));
        Room furnace = room(b, 10);
        furnace.advance(b.level, 10 * HOUR, p -> null);
        near(h, furnace.walls(), nothing, 1e-9, "walls after hours with a furnace");
        double air = furnace.air();
        h.assertTrue(air > furnace.walls() + 3, "but now it burns: " + air);
        b.put(2, 0, 2, Blocks.CAMPFIRE);
        h.assertTrue(after(b, 10, 10 * HOUR) > nothing + 3, "a campfire keeps going");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void doorsAndNeighbours(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        for (int y = 0; y < 3; y++) for (int z = 0; z < 5; z++) b.put(2, y, z, Blocks.OAK_PLANKS);
        var door = Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.EAST);
        double[] walls = new double[3];
        for (int i = 0; i < 3; i++) {                    // alone, door closed, door open
            var s = door.setValue(net.minecraft.world.level.block.DoorBlock.OPEN, i == 2);
            b.put(2, 0, 2, s);
            b.put(2, 1, 2, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            RoomScan warmScan = RoomScan.of(b.level, b.at(0, 1, 2)), coldScan = RoomScan.of(b.level, b.at(4, 1, 2));
            h.assertValueEqual(coldScan.shape().cells(), 30, "cells of the cold room");
            Room warm = new Room(warmScan, 60, 0), cold = new Room(coldScan, 0, 0);
            warm.advance(b.level, 1, p -> null);
            boolean alone = i == 0;
            cold.advance(b.level, HOUR / 2, p -> !alone && warmScan.cells().contains(p) ? warm : null);
            walls[i] = cold.walls();
        }
        h.assertTrue(walls[1] > walls[0] + 0.5, "a warm neighbour helps: " + walls[0] + " -> " + walls[1]);
        h.assertTrue(walls[2] > walls[1] + 0.5, "an open door helps more: " + walls[1] + " -> " + walls[2]);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void openDoorLetsTheColdIn(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        b.put(2, 0, 2, Blocks.CAMPFIRE);
        b.door(2, false);
        Room r = room(b, 40);
        r.advance(b.level, 1, p -> null);
        double closed = r.air();
        b.door(2, true);
        r.advance(b.level, 21, p -> null);
        h.assertTrue(r.air() < closed - 1, "air with the door open: " + closed + " -> " + r.air());
        h.succeed();
    }

    // ---- saving ----

    private static CompoundTag saved(RoomStore s, GameTestHelper h) { return s.save(new CompoundTag(), h.getLevel().registryAccess()); }

    private static RoomStore loaded(CompoundTag t, GameTestHelper h) { return RoomStore.load(t, h.getLevel().registryAccess()); }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void saveAndLoad(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        RoomStore s = new RoomStore();
        s.save(new Room(scan(b), 21.25, 777));
        Room again = loaded(saved(s, h), h).restore(scan(b), -5, 1000);
        h.assertValueEqual(again.walls(), 21.25, "walls");
        h.assertValueEqual(again.time(), 777L, "time");
        Room unknown = new RoomStore().restore(scan(b), -5, 1000);
        h.assertValueEqual(unknown.walls(), -5.0, "an unknown room starts settled");
        h.assertValueEqual(unknown.time(), 1000L, "and now");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void badSavesAreSkipped(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        RoomStore s = new RoomStore();
        s.save(new Room(scan(b), 20, 0));
        CompoundTag good = saved(s, h), nan = good.copy(), empty = good.copy();
        ListTag l = nan.getList("rooms", Tag.TAG_COMPOUND);
        h.assertValueEqual(l.size(), 1, "saved rooms");
        l.getCompound(0).putDouble("walls", Double.NaN);
        empty.getList("rooms", Tag.TAG_COMPOUND).getCompound(0).putLongArray("cells", new long[0]);
        for (CompoundTag bad : new CompoundTag[]{nan, empty, new CompoundTag()}) h.assertValueEqual(loaded(bad, h).restore(scan(b), 3, 0).walls(), 3.0, "walls from a bad save");
        h.succeed();
    }

    private static void split(Built b, Block wall) { for (int y = 0; y < 3; y++) for (int z = 0; z < 5; z++) b.put(2, y, z, wall); }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void splitAndJoin(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        RoomStore s = new RoomStore();
        s.save(new Room(scan(b), 20, 0));
        split(b, Blocks.OAK_PLANKS);
        RoomScan west = RoomScan.of(b.level, b.at(0, 1, 2)), east = RoomScan.of(b.level, b.at(4, 1, 2));
        near(h, s.restore(west, -30, 0).walls(), 20, 1, "west half");
        near(h, s.restore(east, -30, 0).walls(), 20, 1, "east half");
        near(h, s.restore(east, -30, 0).walls(), -30, 1e-9, "heat is given out once");
        s = new RoomStore();                             // the old one still knows the cells that are wall now
        s.save(new Room(west, 20, 0));
        s.save(new Room(east, 10, 0));
        split(b, Blocks.AIR);
        near(h, s.restore(scan(b), 15, 0).walls(), 15, 0.5, "joined");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void oldestRoomGoesFirst(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        RoomStore s = new RoomStore();
        s.save(new Room(scan(b), 20, 5));
        CompoundTag t = saved(s, h);
        ListTag l = t.getList("rooms", Tag.TAG_COMPOUND);
        for (int i = 1; i < RoomStore.MAX; i++) {
            CompoundTag c = l.getCompound(0).copy();
            c.putLong("time", 100 + i);
            c.putLongArray("cells", new long[]{BlockPos.asLong(10_000 + i, 0, 0)});
            l.add(c);
        }
        RoomStore full = loaded(t, h);
        h.assertValueEqual(full.size(), RoomStore.MAX, "rooms");
        split(b, Blocks.OAK_PLANKS);
        Built far = b;
        full.save(new Room(RoomScan.of(far.level, far.at(0, 1, 2)), 7, 9999));
        h.assertValueEqual(full.size(), RoomStore.MAX, "rooms after one more");
        near(h, full.restore(RoomScan.of(b.level, b.at(4, 1, 2)), -30, 0).walls(), -30, 1e-9, "the one unvisited longest is gone");
        h.succeed();
    }
}
