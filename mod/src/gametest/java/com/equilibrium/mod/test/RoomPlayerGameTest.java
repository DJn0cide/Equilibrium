package com.equilibrium.mod.test;

import com.equilibrium.core.Body;
import com.equilibrium.core.Climate;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.room.Rooms;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** What a room does to the player in it (spec sections 4, 5 and 9). */
public final class RoomPlayerGameTest implements FabricGameTest {
    private static void waitForRoom(ServerPlayer p) { if (Surroundings.of(p).room() == null) throw new GameTestAssertException("no room yet"); }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200)
    public void roomAirReachesTheBody(GameTestHelper h) {
        Built b = Built.room(h, Blocks.STONE_BRICKS, 5, 3);
        ServerPlayer p = TestPlayers.join(b.level, b.at(1, 0, 2), GameType.CREATIVE);
        h.startSequence().thenWaitUntil(() -> waitForRoom(p)).thenExecute(() -> Rooms.of(b.level).at(p).setWalls(120)).thenIdle(21).thenExecute(() -> {
            Surroundings s = Surroundings.of(p);
            h.assertTrue(s.air() == s.room().air() && s.air() > 60, "air " + s.air());
            h.assertTrue(PlayerTicker.target(p, s) > 41, "the body heads for " + PlayerTicker.target(p, s));
            h.assertFalse(s.inSun(), "no sun indoors");
            TestPlayers.leave(p);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200)
    public void fireBehindWall(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        ServerPlayer in = TestPlayers.join(b.level, b.at(0, 0, 2), GameType.CREATIVE);
        b.put(-2, 0, 2, Blocks.CAMPFIRE);
        h.startSequence().thenWaitUntil(() -> waitForRoom(in)).thenExecute(() -> {
            h.assertValueEqual(Surroundings.of(in).fireWarmth(), 0.0, "warmth from a fire outside");
            b.put(-2, 0, 2, Blocks.AIR);
            b.put(1, 0, 2, Blocks.CAMPFIRE);
        }).thenIdle(45).thenWaitUntil(() -> { if (Surroundings.of(in).fireWarmth() == 0) throw new GameTestAssertException("fire in the room not noticed"); }).thenExecute(() -> {
            for (int y = -1; y < 3; y++) b.put(-2, y, 2, Blocks.STONE);
            ServerPlayer out = TestPlayers.join(b.level, b.at(-2, 3, 2), GameType.CREATIVE);
            h.assertTrue(Surroundings.of(out).room() == null, "outdoors");
            h.assertValueEqual(Surroundings.of(out).fireWarmth(), 0.0, "warmth outside from a fire in the room");
            TestPlayers.leave(out);
            TestPlayers.leave(in);
        }).thenSucceed();
    }

    /** The Nether's climate in a room of the given air. */
    private static Surroundings nether(Built b, double air) {
        return new Surroundings(new Climate(60, 60, 0, -400, -495), air, 0, false, false, false, 0, 41.5, new Room(RoomScan.of(b.level, b.middle()), air, 0));
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void iceRoomHealsInTheNether(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setBody(40);
        for (int i = 0; i < 5 * 60; i++) PlayerTicker.apply(p, nether(b, 22), 1);
        h.assertTrue(PlayerState.of(p).body() < 38, "after 5 minutes: " + PlayerState.of(p).body());
        h.assertTrue(PlayerTicker.target(p, nether(b, 60)) >= 41.5, "without ice it still kills");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 200)
    public void commands(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        b.put(4, 0, 4, Blocks.CAMPFIRE);
        b.door(2, true);
        ServerPlayer p = TestPlayers.join(b.level, b.at(1, 0, 2), GameType.CREATIVE);
        var source = p.createCommandSourceStack().withPermission(2);
        StringBuilder said = new StringBuilder();
        var listening = source.withCallback((ok, result) -> said.append(ok).append(result).append(' '));
        var commands = b.level.getServer().getCommands();
        h.startSequence().thenWaitUntil(() -> waitForRoom(p)).thenExecute(() -> {
            commands.performPrefixedCommand(listening, "equilibrium room");
            commands.performPrefixedCommand(listening, "equilibrium set walls 55");
            h.assertValueEqual(said.toString(), "true1 true1 ", "commands");
            h.assertValueEqual(Rooms.of(b.level).at(p).walls(), 55.0, "walls");
            String text = com.equilibrium.mod.command.EquilibriumCommand.describeRoom(p);
            h.assertTrue(text.contains("campfire") && text.contains("2 of 2 open"), text);
            p.teleportTo(b.level, b.at(2, 4, 2).getX() + 0.5, b.at(2, 4, 2).getY(), b.at(2, 4, 2).getZ() + 0.5, 0, 0);
            commands.performPrefixedCommand(listening, "equilibrium set walls 5");
            h.assertTrue(said.toString().endsWith("0 "), "set walls outdoors fails: " + said);
            TestPlayers.leave(p);
        }).thenSucceed();
    }
}
