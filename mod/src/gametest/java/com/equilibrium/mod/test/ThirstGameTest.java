package com.equilibrium.mod.test;

import com.equilibrium.core.Climate;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Sickness;
import com.equilibrium.mod.player.StageEffects;
import com.equilibrium.mod.player.Surroundings;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;

/** Spec section 7 on real players: losing water and what that does. */
public final class ThirstGameTest implements FabricGameTest {
    private static Surroundings air(double t) {
        return new Surroundings(new Climate(t, t, 0.6, -400, -495), t, 0.6, false, false, false, 0, Double.NaN, null);
    }

    private static boolean slowed(ServerPlayer p) { return p.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(StageEffects.THIRST); }

    @GameTest(template = EMPTY_STRUCTURE)
    public void barLastsFortyMinutes(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        h.assertValueEqual(PlayerState.of(p).thirst(), 20.0, "thirst at the start");
        int seconds = 0;
        while (PlayerState.of(p).thirst() > 0 && seconds < 9999) { PlayerTicker.apply(p, air(20), 1); seconds++; }
        h.assertTrue(Math.abs(seconds - 2400) <= 60, "seconds until empty: " + seconds);
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void illnessDoublesTheLoss(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        Sickness.start(p);
        h.assertTrue(Sickness.of(p), "ill");
        h.assertTrue(p.getAttribute(Attributes.ATTACK_DAMAGE).getValue() < 1, "ill players hit weaker");
        PlayerTicker.apply(p, air(20), 60);
        h.assertTrue(Math.abs(PlayerState.of(p).thirst() - 19) < 1e-6, "after a minute: " + PlayerState.of(p).thirst());
        p.removeAllEffects();
        h.assertFalse(Sickness.of(p), "cured");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void noHealingWhenThirsty(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        for (double thirst : new double[]{6, 7}) {
            p.setHealth(10);
            PlayerState.of(p).setThirst(thirst);
            for (int i = 0; i < 200; i++) p.getFoodData().tick(p);
            h.assertTrue(p.getHealth() > 10 == thirst > 6, "health at thirst " + thirst + ": " + p.getHealth());
        }
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lowThenEmpty(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        p.invulnerableTime = 0;
        PlayerState.of(p).setThirst(2.5);
        PlayerTicker.apply(p, air(20), 1);
        h.assertFalse(slowed(p), "slowed above 2");
        PlayerState.of(p).setThirst(2);
        PlayerTicker.apply(p, air(20), 1);
        h.assertTrue(slowed(p), "not slowed at 2");
        h.assertValueEqual(p.getHealth(), 20f, "health at 2");
        PlayerState.of(p).setThirst(0);
        for (int i = 0; i < 12; i++) PlayerTicker.apply(p, air(20), 1);          // not reset between hits: mobs must not shield you from it
        h.assertValueEqual(p.getHealth(), 17f, "health after 12 s at 0");
        h.assertValueEqual(p.getLastDamageSource().getMsgId(), "equilibrium.thirst", "cause of damage");
        PlayerState.of(p).setThirst(20);
        PlayerTicker.apply(p, air(20), 1);
        h.assertFalse(slowed(p), "slowed after drinking");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void noSweatWithoutWater(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setThirst(1);
        double wet = PlayerTicker.target(p, air(35));
        PlayerState.of(p).setThirst(0);
        h.assertTrue(PlayerTicker.target(p, air(35)) > wet + 0.5, "an empty bar stops sweating");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void savedAndFullAfterDeath(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL), q = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setThirst(7.5);
        q.load(p.saveWithoutId(new CompoundTag()));
        h.assertValueEqual(PlayerState.of(q).thirst(), 7.5, "after relog");
        ServerPlayer end = p.server.getPlayerList().respawn(p, true, Entity.RemovalReason.CHANGED_DIMENSION);
        h.assertValueEqual(PlayerState.of(end).thirst(), 7.5, "after the End");
        ServerPlayer again = p.server.getPlayerList().respawn(end, false, Entity.RemovalReason.KILLED);
        h.assertValueEqual(PlayerState.of(again).thirst(), 20.0, "after death");
        CompoundTag old = new CompoundTag();
        old.putDouble("body", 36);
        h.assertValueEqual(PlayerState.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow().thirst(), 20.0, "saved before thirst existed");
        old.putDouble("thirst", Double.NaN);
        h.assertValueEqual(PlayerState.CODEC.parse(NbtOps.INSTANCE, old).getOrThrow().thirst(), 20.0, "broken save");
        TestPlayers.leave(again);
        TestPlayers.leave(q);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void creativeKeepsThirst(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.CREATIVE);
        PlayerState.of(p).setThirst(1);
        PlayerTicker.apply(p, air(60), 60);
        h.assertValueEqual(PlayerState.of(p).thirst(), 1.0, "thirst");
        h.assertFalse(slowed(p), "slowed");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "peaceful")
    public void peacefulHasNoThirst(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        Difficulty before = h.getLevel().getDifficulty();
        p.server.setDifficulty(Difficulty.PEACEFUL, true);
        try {
            PlayerState.of(p).setThirst(0);
            for (int i = 0; i < 10; i++) PlayerTicker.apply(p, air(20), 1);
            h.assertValueEqual(PlayerState.of(p).thirst(), 20.0, "thirst");
            h.assertValueEqual(p.getHealth(), p.getMaxHealth(), "health");
        } finally {
            p.server.setDifficulty(before, true);
        }
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void commandSetsThirst(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        for (String c : new String[]{"equilibrium set thirst 5", "equilibrium get"}) p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2), c);
        h.assertValueEqual(PlayerState.of(p).thirst(), 5.0, "thirst");
        TestPlayers.leave(p);
        h.succeed();
    }
}
