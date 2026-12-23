package com.equilibrium.mod.test;

import com.equilibrium.core.Climate;
import com.equilibrium.core.Clothing;
import com.equilibrium.mod.item.ClothingTooltip;
import com.equilibrium.mod.item.Wearing;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** Spec section 9: armour keeps heat in or lets it out. */
public final class ClothingGameTest implements FabricGameTest {
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    static final Item[] LEATHER = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};
    static final Item[] IRON = {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS};

    static ServerPlayer wearing(GameTestHelper h, Item... pieces) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        for (int i = 0; i < pieces.length; i++) p.setItemSlot(SLOTS[i], new ItemStack(pieces[i]));
        return p;
    }

    static Surroundings open(double air, double humidity, boolean sun) {
        return new Surroundings(new Climate(air, air, humidity, -400, -495), air, humidity, sun, false, false, 0, Double.NaN, null);
    }

    static final Surroundings WINTER_NIGHT = open(-9, 0.6, false), DESERT_NOON = open(35, 0.08, true);

    private static void near(GameTestHelper h, double got, double want, double by, String what) { h.assertTrue(Math.abs(got - want) <= by, what + ": " + got + ", not " + want); }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sets(GameTestHelper h) {
        h.assertValueEqual(Wearing.of(wearing(h)), Clothing.NONE, "nothing");
        h.assertValueEqual(Wearing.of(wearing(h, LEATHER)), new Clothing(4, 5, 0), "leather");
        h.assertValueEqual(Wearing.of(wearing(h, IRON)), new Clothing(0, 0, 0), "iron");
        h.assertValueEqual(Wearing.of(wearing(h, LEATHER[0], LEATHER[1])), new Clothing(2, 6.5, 0), "two pieces of leather");
        h.assertValueEqual(Wearing.of(wearing(h, Items.CARVED_PUMPKIN, Items.ELYTRA)), Clothing.NONE, "pumpkin and elytra");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void target(GameTestHelper h) {
        ServerPlayer bare = wearing(h), leather = wearing(h, LEATHER), iron = wearing(h, IRON);
        near(h, PlayerTicker.target(bare, WINTER_NIGHT), 33.2, 0.1, "bare, winter night");
        near(h, PlayerTicker.target(leather, WINTER_NIGHT), 34.4, 0.1, "leather, winter night");
        near(h, PlayerTicker.target(iron, WINTER_NIGHT), 33.2, 0.1, "iron, winter night");
        near(h, PlayerTicker.target(bare, DESERT_NOON), 39.4, 0.1, "bare, desert noon");
        near(h, PlayerTicker.target(leather, DESERT_NOON), 40.3, 0.1, "leather, desert noon");
        near(h, PlayerTicker.target(iron, DESERT_NOON), 40.35, 0.1, "iron, desert noon");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void changesAtOnce(GameTestHelper h) {
        ServerPlayer p = wearing(h, LEATHER);
        PlayerTicker.apply(p, WINTER_NIGHT, 3600);
        near(h, PlayerState.of(p).body(), 34.4, 0.1, "after an hour in leather");
        for (EquipmentSlot s : SLOTS) p.setItemSlot(s, ItemStack.EMPTY);
        PlayerState.of(p).setBody(37);
        p.setHealth(20);
        PlayerTicker.apply(p, WINTER_NIGHT, 3600);
        near(h, PlayerState.of(p).body(), 33.2, 0.1, "after an hour without");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void tooltip(GameTestHelper h) {
        h.assertValueEqual(text(new ItemStack(Items.LEATHER_BOOTS)), "Insulation 1, breathability 1.25", "leather");
        h.assertValueEqual(text(new ItemStack(Items.IRON_BOOTS)), "Insulation 0, breathability 0", "iron");
        h.assertValueEqual(text(new ItemStack(Items.ELYTRA)), "", "elytra");
        h.assertValueEqual(text(new ItemStack(Items.STONE)), "", "stone");
        h.succeed();
    }

    static String text(ItemStack s) { return String.join("|", ClothingTooltip.lines(s).stream().map(Component::getString).toList()); }
}
