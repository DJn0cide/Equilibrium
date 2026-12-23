package com.equilibrium.mod.test;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.ModRules;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.water.Drinking;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** The game rules (spec section 11). Each test is alone in its batch, as a rule counts for everybody. */
public final class RulesGameTest implements FabricGameTest {
    private static final Surroundings COLD = ClothingGameTest.open(-32, 0.2, false);

    private static void set(GameTestHelper h, GameRules.Key<GameRules.IntegerValue> rule, int percent) { h.getLevel().getGameRules().getRule(rule).set(percent, h.getLevel().getServer()); }

    private static void near(GameTestHelper h, double got, double want, String what) { h.assertTrue(Math.abs(got - want) < 1e-6, what + ": " + got + ", not " + want); }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ruleDefaults")
    public void defaults(GameTestHelper h) {
        var l = h.getLevel();
        near(h, ModRules.thirst(l), 1, "thirst");
        near(h, ModRules.body(l), 1, "body");
        near(h, ModRules.room(l), 1, "room");
        near(h, ModRules.illness(l), 1, "illness");
        h.assertTrue(ModRules.death(l), "death");
        h.succeed();
    }

    private static double lost(GameTestHelper h, int percent) {
        set(h, ModRules.THIRST_SPEED, percent);
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setThirst(20);
        PlayerTicker.apply(p, ClothingGameTest.open(20, 0.6, false), 10);
        double lost = 20 - PlayerState.of(p).thirst();
        TestPlayers.leave(p);
        set(h, ModRules.THIRST_SPEED, 100);
        return lost;
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ruleThirst")
    public void thirst(GameTestHelper h) {
        Difficulty before = h.getLevel().getDifficulty();
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        double normal = lost(h, 100), twice = lost(h, 200), none = lost(h, 0);
        h.getLevel().getServer().setDifficulty(before, true);
        h.assertTrue(normal > 0, "thirst runs");
        near(h, twice, 2 * normal, "200%");
        near(h, none, 0, "0%");
        h.succeed();
    }

    private static double body(GameTestHelper h, int percent, double seconds) {
        set(h, ModRules.BODY_SPEED, percent);
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setBody(36.5);
        PlayerTicker.apply(p, COLD, seconds);
        double body = PlayerState.of(p).body();
        TestPlayers.leave(p);
        set(h, ModRules.BODY_SPEED, 100);
        return body;
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ruleBody")
    public void body(GameTestHelper h) {
        near(h, body(h, 50, 120), body(h, 100, 60), "half the speed, twice the time");
        near(h, body(h, 0, 60), 37, "0%");
        h.succeed();
    }

    private static double walls(GameTestHelper h, Built b, int percent, long ticks) {
        set(h, ModRules.ROOM_SPEED, percent);
        Room r = new Room(RoomScan.of(b.level, b.middle()), 5, 0);
        r.advance(b.level, ticks, p -> null);
        set(h, ModRules.ROOM_SPEED, 100);
        return r.walls();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, batch = "ruleRoom")
    public void room(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        b.put(2, 0, 2, Blocks.CAMPFIRE);
        double hour = walls(h, b, 100, 1000);
        h.assertTrue(hour > 5.1, "the walls warm up: " + hour);
        near(h, walls(h, b, 1000, 100), hour, "ten times the speed, a tenth of the time");
        h.assertTrue(walls(h, b, 1000, 5000) > walls(h, b, 100, 5000), "when catching up too");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ruleIllness")
    public void illness(GameTestHelper h) {
        int never = 0, always = 0;
        for (int i = 0; i < 200; i++) {
            set(h, ModRules.ILLNESS_CHANCE, 0);
            if (Drinking.makesIll(WaterQuality.DIRTY, ModRules.illness(h.getLevel()), h.getLevel().random)) never++;
            set(h, ModRules.ILLNESS_CHANCE, 400);
            if (Drinking.makesIll(WaterQuality.DIRTY, ModRules.illness(h.getLevel()), h.getLevel().random)) always++;
        }
        set(h, ModRules.ILLNESS_CHANCE, 100);
        h.assertValueEqual(never, 0, "ill at 0%");
        h.assertValueEqual(always, 200, "ill at 400%");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "ruleDeath")
    public void death(GameTestHelper h) {
        Difficulty before = h.getLevel().getDifficulty();
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        var rule = h.getLevel().getGameRules().getRule(ModRules.DEATH);
        ServerPlayer safe = TestPlayers.join(h, GameType.SURVIVAL), mortal = TestPlayers.join(h, GameType.SURVIVAL);
        rule.set(false, h.getLevel().getServer());
        hurt(safe);
        h.assertValueEqual(safe.getHealth(), 1f, "health at the end");
        rule.set(true, h.getLevel().getServer());
        hurt(mortal);
        h.assertFalse(mortal.isAlive(), "death is on again");
        h.getLevel().getServer().setDifficulty(before, true);
        h.succeed();
    }

    private static void hurt(ServerPlayer p) {
        for (int i = 0; i < 60 && p.isAlive(); i++) {
            p.invulnerableTime = 0;
            PlayerState.of(p).setBody(30);
            PlayerState.of(p).setThirst(0);
            PlayerTicker.apply(p, COLD, 1);
        }
    }
}
