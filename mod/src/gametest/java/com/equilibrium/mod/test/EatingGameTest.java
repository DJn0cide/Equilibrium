package com.equilibrium.mod.test;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.item.Eating;
import com.equilibrium.mod.item.FoodTooltip;
import com.equilibrium.mod.item.FoodValue;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.water.Water;
import com.equilibrium.mod.water.WaterTooltip;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Spec section 8: food and drink quench, dry, warm and cool. */
public final class EatingGameTest implements FabricGameTest {
    private static final FoodValue TEA = new FoodValue(6, 6), JUICE = new FoodValue(6, -3), BREAD = new FoodValue(-1, 0);
    private static final int LONG = 40;

    private static ServerPlayer hungry(GameTestHelper h, double thirst, ItemStack held) {
        ServerPlayer p = WaterGameTest.player(h, thirst, held);
        p.getFoodData().setFoodLevel(10);
        return p;
    }

    private static double thirst(ServerPlayer p) { return PlayerState.of(p).thirst(); }

    private static double warmth(ServerPlayer p) { return PlayerState.of(p).warmth(); }

    private static void near(GameTestHelper h, double got, double want, String what) { h.assertTrue(Math.abs(got - want) < 1e-6, what + ": " + got + ", not " + want); }

    private static void bite(ServerPlayer p, BlockPos at) {
        p.gameMode.useItemOn(p, p.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void drinks(GameTestHelper h) {
        ServerPlayer p = hungry(h, 5, ItemStack.EMPTY);
        Surroundings s = Surroundings.of(p);
        double before = PlayerTicker.felt(p, s);
        Eating.eaten(p, TEA);
        near(h, thirst(p), 11, "thirst");
        near(h, PlayerTicker.felt(p, s) - before, 6, "felt");
        PlayerTicker.apply(p, s, 179);
        near(h, warmth(p), 6, "warmth after 179 s");
        PlayerTicker.apply(p, s, 1);
        near(h, warmth(p), 0, "warmth after 180 s");
        h.succeed();
    }

    /** The stack is empty once the last one is eaten, but it still counts. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void lastOfStack(GameTestHelper h) {
        ServerPlayer p = hungry(h, 5, new ItemStack(Items.MELON_SLICE));
        WaterGameTest.use(p, LONG);
        h.assertTrue(p.getMainHandItem().isEmpty(), "eaten");
        near(h, thirst(p), 7, "thirst");
        near(h, warmth(p), -1, "warmth");
        ServerPlayer q = hungry(h, 5, new ItemStack(Items.MUSHROOM_STEW));
        WaterGameTest.use(q, LONG);
        near(h, thirst(q), 9, "thirst after stew");
        near(h, warmth(q), 5, "warmth after stew");
        ServerPlayer r = hungry(h, 5, new ItemStack(Items.MILK_BUCKET));
        WaterGameTest.use(r, LONG);
        near(h, thirst(r), 9, "thirst after milk");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bottleOnlyOnce(GameTestHelper h) {
        ItemStack bottle = WaterGameTest.bottle();
        Water.set(bottle, 1, WaterQuality.CLEAN);
        ServerPlayer p = hungry(h, 5, bottle);
        WaterGameTest.use(p, LONG);
        near(h, thirst(p), 9, "thirst");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void replaces(GameTestHelper h) {
        ServerPlayer p = hungry(h, 5, ItemStack.EMPTY);
        Eating.eaten(p, TEA);
        Eating.eaten(p, JUICE);
        near(h, warmth(p), -3, "juice after tea");
        Eating.eaten(p, BREAD);
        near(h, warmth(p), -3, "bread changes no warmth");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void staysOnTheBar(GameTestHelper h) {
        ServerPlayer p = hungry(h, 0.5, ItemStack.EMPTY);
        Eating.eaten(p, BREAD);
        near(h, thirst(p), 0, "bread when dry");
        PlayerState.of(p).setThirst(17);
        Eating.eaten(p, TEA);
        near(h, thirst(p), 20, "tea when nearly full");
        h.succeed();
    }

    /** With a full stomach, something watery still goes down while the bar has room; bread does not. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void thirstyButNotHungry(GameTestHelper h) {
        ServerPlayer p = WaterGameTest.player(h, 5, new ItemStack(Items.MELON_SLICE));
        WaterGameTest.use(p, LONG);
        near(h, thirst(p), 7, "melon");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        WaterGameTest.use(p, LONG);
        h.assertValueEqual(p.getMainHandItem().getCount(), 1, "bread left");
        PlayerState.of(p).setThirst(20);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MELON_SLICE));
        WaterGameTest.use(p, LONG);
        h.assertValueEqual(p.getMainHandItem().getCount(), 1, "melon left with a full bar");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cake(GameTestHelper h) {
        BlockPos rel = new BlockPos(2, 2, 1), at = h.absolutePos(rel);
        for (Block b : new Block[]{Blocks.CAKE, Blocks.RED_CANDLE_CAKE}) {
            h.setBlock(rel, b);
            ServerPlayer p = hungry(h, 5, ItemStack.EMPTY);
            bite(p, at);
            near(h, thirst(p), 4, "a bite of " + b);
            p.getFoodData().setFoodLevel(20);
            bite(p, at);
            near(h, thirst(p), 4, "not hungry");
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void saved(GameTestHelper h) {
        ServerPlayer p = hungry(h, 5, ItemStack.EMPTY);
        Eating.eaten(p, TEA);
        PlayerState.of(p).passWarmth(60);
        Tag saved = PlayerState.CODEC.encodeStart(NbtOps.INSTANCE, PlayerState.of(p)).getOrThrow();
        PlayerState back = PlayerState.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        near(h, back.warmth(), 6, "warmth");
        near(h, back.warmthSeconds(), 120, "seconds left");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void creative(GameTestHelper h) {
        ServerPlayer p = hungry(h, 5, ItemStack.EMPTY);
        p.setGameMode(GameType.CREATIVE);
        Eating.eaten(p, TEA);
        near(h, thirst(p), 5, "thirst");
        near(h, warmth(p), 0, "warmth");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void tooltip(GameTestHelper h) {
        String drop = WaterTooltip.BLUE_DROP;
        h.assertValueEqual(text(new ItemStack(Items.MUSHROOM_STEW)), drop + " +2|+5 °C for 3 min", "stew");
        h.assertValueEqual(text(new ItemStack(Items.MELON_SLICE)), drop + " +1|-1 °C for 3 min", "melon");
        h.assertValueEqual(text(new ItemStack(Items.BREAD)), drop + " -0.5", "bread");
        h.assertValueEqual(text(new ItemStack(Items.CAKE)), drop + " -0.5 per bite", "cake");
        h.assertValueEqual(text(new ItemStack(Items.COOKED_BEEF)), "", "steak");
        h.assertValueEqual(text(WaterGameTest.bottle()), "", "water has its own tooltip");
        h.assertValueEqual(text(new ItemStack(Items.DIRT)), "", "dirt");
        h.succeed();
    }

    private static String text(ItemStack s) { return String.join("|", FoodTooltip.lines(s).stream().map(Component::getString).toList()); }
}
