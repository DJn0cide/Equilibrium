package com.equilibrium.mod.test;

import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.core.registries.Registries;
import java.util.Map;
import com.equilibrium.core.Body;
import com.equilibrium.core.Climate;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.StageEffects;
import com.equilibrium.mod.player.Surroundings;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;

/** Spec section 5 on real players, and the plan's review focus. */
public final class PlayerGameTest implements FabricGameTest {
    /** Surroundings with a given air temperature, nothing else going on. */
    private static Surroundings air(double t, double hotFloor) {
        return new Surroundings(new Climate(t, t, 0.5, -400, -495), t, 0.5, false, false, false, 0, hotFloor, null);
    }

    private static boolean slowed(ServerPlayer p) { return p.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(StageEffects.MODIFIER); }

    private static boolean weakened(ServerPlayer p) { return p.getAttribute(Attributes.BLOCK_BREAK_SPEED).hasModifier(StageEffects.MODIFIER); }

    @GameTest(template = EMPTY_STRUCTURE)
    public void coldPlayerFreezes(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        p.invulnerableTime = 0;
        float health = p.getHealth();
        // -20 degC leads to 31, so damage starts after about 3.5 minutes
        for (int i = 0; i < 3 * 60; i++) PlayerTicker.apply(p, air(-20, Double.NaN), 1);
        h.assertTrue(Body.stage(PlayerState.of(p).body()) == Body.Stage.FREEZING, "after 3 minutes: " + PlayerState.of(p).body());
        h.assertTrue(slowed(p) && weakened(p), "freezing slows");
        h.assertValueEqual(p.getHealth(), health, "health before the critical stage");
        for (int i = 0; i < 120; i++) { p.invulnerableTime = 0; PlayerTicker.apply(p, air(-20, Double.NaN), 1); }
        h.assertTrue(Body.stage(PlayerState.of(p).body()) == Body.Stage.CRITICAL_COLD, "after 5 minutes: " + PlayerState.of(p).body());
        h.assertTrue(p.getHealth() < health, "critical cold hurts");
        h.assertValueEqual(p.getLastDamageSource().getMsgId(), "equilibrium.cold", "cause of damage");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void damageIsHalfAHeartEveryTwoSeconds(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setBody(42);
        for (int i = 0; i < 10; i++) { p.invulnerableTime = 0; PlayerTicker.apply(p, air(60, 41.5), 1); }
        h.assertValueEqual(p.getHealth(), 15f, "health after 10 seconds");
        h.assertValueEqual(p.getLastDamageSource().getMsgId(), "equilibrium.heat", "cause of damage");
        TestPlayers.leave(p);
        h.succeed();
    }

    /** Otherwise natural healing outruns the damage, and a full set could live in the Nether. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void protectionDoesNotHelp(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        var protection = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.PROTECTION);
        for (var e : Map.of(EquipmentSlot.HEAD, Items.NETHERITE_HELMET, EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE, EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS, EquipmentSlot.FEET, Items.NETHERITE_BOOTS).entrySet()) {
            ItemStack armour = new ItemStack(e.getValue());
            armour.enchant(protection, 4);
            p.setItemSlot(e.getKey(), armour);
        }
        PlayerState.of(p).setBody(42);
        for (int i = 0; i < 10; i++) { p.invulnerableTime = 0; PlayerTicker.apply(p, air(60, 41.5), 1); }
        h.assertValueEqual(p.getHealth(), 15f, "health after 10 seconds in Protection IV");
        TestPlayers.leave(p);
        h.succeed();
    }

    /** Coming back from the End makes a new player entity, but nobody died. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void returningFromTheEndKeepsState(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setBody(35.25);
        ServerPlayer again = p.server.getPlayerList().respawn(p, true, Entity.RemovalReason.CHANGED_DIMENSION);
        h.assertValueEqual(PlayerState.of(again).body(), 35.25, "body");
        TestPlayers.leave(again);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void commandSetsValues(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        for (String c : new String[]{"equilibrium set body 35", "equilibrium set wetness 0.5", "equilibrium get"})
            p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2), c);
        h.assertValueEqual(PlayerState.of(p).body(), 35.0, "body");
        h.assertValueEqual(PlayerState.of(p).wetness(), 0.5, "wetness");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void respawnStartsNormal(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setBody(32);
        PlayerState.of(p).setWetness(1);
        p.invulnerableTime = 0;
        p.setHealth(0.5f);
        for (int i = 0; i < 2; i++) PlayerTicker.apply(p, air(-20, Double.NaN), 1);
        h.assertTrue(p.isDeadOrDying(), "the cold kills");
        ServerPlayer again = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        h.assertValueEqual(PlayerState.of(again).body(), 37.0, "body after respawn");
        h.assertValueEqual(PlayerState.of(again).wetness(), 0.0, "wetness after respawn");
        TestPlayers.leave(again);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void relogKeepsState(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL), q = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setBody(35.25);
        PlayerState.of(p).setWetness(0.5);
        q.load(p.saveWithoutId(new CompoundTag()));
        h.assertValueEqual(PlayerState.of(q).body(), 35.25, "body");
        h.assertValueEqual(PlayerState.of(q).wetness(), 0.5, "wetness");
        TestPlayers.leave(p);
        TestPlayers.leave(q);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void badSaveIsRepaired(GameTestHelper h) {
        CompoundTag bad = new CompoundTag();
        bad.putDouble("body", Double.NaN);
        bad.putDouble("wetness", 7);
        PlayerState s = PlayerState.CODEC.parse(NbtOps.INSTANCE, bad).getOrThrow();
        h.assertValueEqual(s.body(), 37.0, "body");
        h.assertValueEqual(s.wetness(), 1.0, "wetness");
        PlayerState empty = PlayerState.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow();
        h.assertValueEqual(empty.body(), 37.0, "body of an empty save");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, batch = "time")
    public void timeSkipDoesNotMoveBody(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        long day = h.getLevel().getDayTime();
        h.getLevel().setDayTime(9000);
        double noon = Surroundings.of(p).air();
        PlayerTicker.update(p, 1);
        double body = PlayerState.of(p).body();
        h.getLevel().setDayTime(9000 + 12000);
        h.assertTrue(noon - Surroundings.of(p).air() > 10, "night air is colder at once");
        PlayerTicker.update(p, 1);
        h.assertTrue(Math.abs(PlayerState.of(p).body() - body) < 0.1, "body jumped");
        h.getLevel().setDayTime(day);
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void creativeAndSpectatorAreFrozen(GameTestHelper h) {
        for (GameType mode : new GameType[]{GameType.CREATIVE, GameType.SPECTATOR}) {
            ServerPlayer p = TestPlayers.join(h, mode);
            for (int i = 0; i < 10; i++) PlayerTicker.apply(p, air(60, 41.5), 60);
            h.assertValueEqual(PlayerState.of(p).body(), 37.0, "body in " + mode);
            PlayerState.of(p).setBody(34.5);
            PlayerTicker.apply(p, air(20, Double.NaN), 1);
            h.assertFalse(weakened(p), "effects in " + mode);
            TestPlayers.leave(p);
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "peaceful")
    public void peacefulHasNoDamage(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        Difficulty before = h.getLevel().getDifficulty();
        p.server.setDifficulty(Difficulty.PEACEFUL, true);
        try {
            PlayerState.of(p).setBody(32);
            for (int i = 0; i < 10; i++) { p.invulnerableTime = 0; PlayerTicker.apply(p, air(-20, Double.NaN), 1); }
            h.assertTrue(slowed(p), "stages still show");
            h.assertValueEqual(p.getHealth(), p.getMaxHealth(), "health");
        } finally {
            p.server.setDifficulty(before, true);
        }
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void modifiersGoAway(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setBody(33.8);
        PlayerTicker.apply(p, air(20, Double.NaN), 1);
        h.assertTrue(slowed(p) && weakened(p), "freezing");
        PlayerState.of(p).setBody(34.5);
        PlayerTicker.apply(p, air(20, Double.NaN), 1);
        h.assertTrue(!slowed(p) && weakened(p), "cold only weakens");
        PlayerState.of(p).setBody(37);
        PlayerTicker.apply(p, air(20, Double.NaN), 1);
        h.assertTrue(!slowed(p) && !weakened(p), "normal has no effects");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)       // otherwise the test arena has a roof
    public void litCampfireWarmsAndCoverCounts(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        h.assertValueEqual(Surroundings.of(p).fireWarmth(), 0.0, "no fire");
        BlockPos fire = new BlockPos(3, 2, 1);
        h.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        h.assertValueEqual(Surroundings.of(p).fireWarmth(), 0.0, "unlit campfire");
        h.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState());
        double w = Surroundings.of(p).fireWarmth();
        h.assertTrue(w > 6 && w < 12, "two blocks from a lit campfire: " + w);
        h.assertValueEqual(cover(h.getLevel(), h.absolutePos(new BlockPos(1, 3, 1))), 0, "open sky");
        for (int y = 5; y < 9; y++) h.setBlock(new BlockPos(1, y, 1), Blocks.STONE);
        h.assertValueEqual(cover(h.getLevel(), h.absolutePos(new BlockPos(1, 3, 1))), 4, "four blocks of stone above");
        TestPlayers.leave(p);
        h.succeed();
    }

    private static int cover(net.minecraft.server.level.ServerLevel level, BlockPos p) {
        try (com.equilibrium.mod.room.BlockReader read = com.equilibrium.mod.room.BlockReader.open(level)) { return read.cover(p.getX(), p.getY(), p.getZ()); }
    }
}
