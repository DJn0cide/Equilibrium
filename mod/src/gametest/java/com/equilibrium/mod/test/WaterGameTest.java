package com.equilibrium.mod.test;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.water.Drinking;
import com.equilibrium.mod.water.ModItems;
import com.equilibrium.mod.water.Water;
import com.equilibrium.mod.water.WaterTooltip;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Spec section 7: water in containers, and drinking it. */
public final class WaterGameTest implements FabricGameTest {
    static ItemStack skin(Item item, int gulps, WaterQuality q) {
        ItemStack s = new ItemStack(item);
        Water.set(s, gulps, q);
        return s;
    }

    static ItemStack bottle() { return PotionContents.createItemStack(Items.POTION, Potions.WATER); }

    /** A player who looks straight down, with that thirst and item. */
    static ServerPlayer player(GameTestHelper h, double thirst, ItemStack held) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        p.setXRot(90);
        PlayerState.of(p).setThirst(thirst);
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        return p;
    }

    /** Presses use, and holds it that many ticks. */
    static void use(ServerPlayer p, int ticks) {
        p.gameMode.useItem(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND);
        for (int i = 0; i < ticks && p.isUsingItem(); i++) p.doTick();
        if (p.isUsingItem()) p.releaseUsingItem();
    }

    private static void check(GameTestHelper h, ItemStack s, int gulps, WaterQuality q, String what) {
        h.assertValueEqual(Water.gulps(s), gulps, what + ": gulps");
        h.assertTrue(Water.quality(s) == q, what + ": " + Water.quality(s));
    }

    private static void waterAtFeet(GameTestHelper h) { h.setBlock(new BlockPos(1, 2, 1), Blocks.WATER); }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fiveGulpsFillTheBar(GameTestHelper h) {
        ServerPlayer p = player(h, 0, skin(ModItems.WATERSKIN, 5, WaterQuality.CLEAN));
        for (int i = 1; i <= 5; i++) {
            use(p, 40);
            h.assertValueEqual(PlayerState.of(p).thirst(), 4.0 * i, "thirst after gulp " + i);
        }
        check(h, p.getMainHandItem(), 0, null, "skin");
        use(p, 40);
        h.assertValueEqual(PlayerState.of(p).thirst(), 20.0, "an empty skin gives nothing");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void capacitiesAndMixing(GameTestHelper h) {
        h.assertValueEqual(List.of(Water.capacity(bottle()), Water.capacity(new ItemStack(ModItems.WATERSKIN)), Water.capacity(new ItemStack(ModItems.BIG_WATERSKIN)), Water.capacity(new ItemStack(ModItems.WATER_BAG))),
                List.of(1, 5, 15, 30), "capacities");
        ItemStack s = skin(ModItems.WATERSKIN, 2, WaterQuality.CLEAN);
        h.assertValueEqual(Water.add(s, 1, WaterQuality.BOILED), 1, "added");
        check(h, s, 3, WaterQuality.BOILED, "clean and boiled");
        h.assertValueEqual(Water.add(s, 9, WaterQuality.CLEAN), 2, "only what fits");
        check(h, s, 5, WaterQuality.BOILED, "better water does not clean");
        h.assertValueEqual(Water.add(s, 1, WaterQuality.SALTY), 0, "full");
        check(h, s, 5, WaterQuality.BOILED, "nothing added, nothing spoiled");
        h.assertFalse(Water.isContainer(PotionContents.createItemStack(Items.POTION, Potions.HEALING)), "a potion is no water");
        h.assertFalse(Water.isContainer(new ItemStack(Items.WATER_BUCKET)), "a bucket is no container");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void illnessChances(GameTestHelper h) {
        RandomSource random = RandomSource.create(1);
        for (WaterQuality q : WaterQuality.values()) {
            int ill = 0;
            for (int i = 0; i < 4000; i++) if (Drinking.makesIll(q, 1, random)) ill++;
            h.assertTrue(Math.abs(ill / 4000.0 - q.illness()) < 0.025 && (q.illness() > 0 || ill == 0), q + ": " + ill + " of 4000");
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void saltyWaterCostsWater(GameTestHelper h) {
        ServerPlayer p = player(h, 10, skin(ModItems.WATERSKIN, 1, WaterQuality.SALTY));
        use(p, 40);
        h.assertValueEqual(PlayerState.of(p).thirst(), 8.0, "thirst");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nothingLostNothingWon(GameTestHelper h) {
        ServerPlayer p = player(h, 10, skin(ModItems.WATERSKIN, 3, WaterQuality.CLEAN));
        use(p, 20);
        check(h, p.getMainHandItem(), 3, WaterQuality.CLEAN, "let go early");
        h.assertValueEqual(PlayerState.of(p).thirst(), 10.0, "let go early");
        PlayerState.of(p).setThirst(19.5);
        use(p, 40);
        check(h, p.getMainHandItem(), 3, WaterQuality.CLEAN, "full bar");
        p.setItemInHand(InteractionHand.MAIN_HAND, bottle());
        use(p, 40);
        h.assertTrue(p.getMainHandItem().is(Items.POTION), "bottle with a full bar");
        p.setGameMode(GameType.CREATIVE);
        p.setItemInHand(InteractionHand.MAIN_HAND, skin(ModItems.WATERSKIN, 3, WaterQuality.DIRTY));
        use(p, 40);
        check(h, p.getMainHandItem(), 3, WaterQuality.DIRTY, "creative");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void offHandDrinks(GameTestHelper h) {
        ServerPlayer p = player(h, 10, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, skin(ModItems.WATERSKIN, 3, WaterQuality.CLEAN));
        p.gameMode.useItem(p, p.level(), p.getOffhandItem(), InteractionHand.OFF_HAND);
        for (int i = 0; i < 40 && p.isUsingItem(); i++) p.doTick();
        check(h, p.getOffhandItem(), 2, WaterQuality.CLEAN, "off hand");
        h.assertValueEqual(PlayerState.of(p).thirst(), 14.0, "thirst");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fillFromOpenWater(GameTestHelper h) {
        waterAtFeet(h);
        ServerPlayer p = player(h, 10, new ItemStack(ModItems.BIG_WATERSKIN));
        use(p, 0);
        check(h, p.getMainHandItem(), 15, WaterQuality.DIRTY, "filled");
        p.setItemInHand(InteractionHand.MAIN_HAND, skin(ModItems.WATERSKIN, 2, WaterQuality.CLEAN));
        use(p, 40);
        check(h, p.getMainHandItem(), 1, WaterQuality.CLEAN, "worse water is not taken, so this drinks");
        p.setShiftKeyDown(true);
        use(p, 0);
        check(h, p.getMainHandItem(), 5, WaterQuality.DIRTY, "sneaking mixes");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sneakingPoursOut(GameTestHelper h) {
        ServerPlayer p = player(h, 10, skin(ModItems.WATERSKIN, 2, WaterQuality.DIRTY));
        p.setShiftKeyDown(true);
        use(p, 0);
        check(h, p.getMainHandItem(), 0, null, "poured out");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bottles(GameTestHelper h) {
        waterAtFeet(h);
        ServerPlayer p = player(h, 10, new ItemStack(Items.GLASS_BOTTLE));
        use(p, 0);
        check(h, p.getMainHandItem(), 1, WaterQuality.DIRTY, "filled bottle");
        h.assertTrue(ItemStack.isSameItemSameComponents(p.getMainHandItem(), bottle()), "a dirty bottle is a plain one");
        Water.set(p.getMainHandItem(), 1, WaterQuality.CLEAN);
        ItemStack loaded = ItemStack.parse(h.getLevel().registryAccess(), (Tag) p.getMainHandItem().save(h.getLevel().registryAccess())).orElseThrow();
        check(h, loaded, 1, WaterQuality.CLEAN, "saved bottle");
        use(p, 40);
        h.assertValueEqual(PlayerState.of(p).thirst(), 14.0, "thirst");
        h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE), "glass bottle back");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void recipes(GameTestHelper h) {
        ItemStack n = ItemStack.EMPTY, s = new ItemStack(Items.STRING), l = new ItemStack(Items.LEATHER), i = new ItemStack(Items.IRON_INGOT), g = new ItemStack(Items.GOLD_INGOT), w = skin(ModItems.BIG_WATERSKIN, 15, WaterQuality.CLEAN);
        crafts(h, ModItems.WATERSKIN, s, l, s, l, n, l, n, l, n);
        crafts(h, ModItems.BIG_WATERSKIN, l, i, l, l, n, l, l, l, l);
        crafts(h, ModItems.WATER_BAG, g, s, g, w, w, w, g, s, g);
        h.succeed();
    }

    private static void crafts(GameTestHelper h, Item result, ItemStack... grid) {
        CraftingInput in = CraftingInput.of(3, 3, List.of(grid));
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel());
        h.assertTrue(recipe.isPresent(), "no recipe for " + result);
        ItemStack out = recipe.get().value().assemble(in, h.getLevel().registryAccess());
        h.assertTrue(out.is(result), "made " + out);
        check(h, out, 0, null, "new " + result);
        h.assertTrue(h.getLevel().getServer().getAdvancements().get(recipe.get().id().withPrefix("recipes/")) != null, "no unlock for " + result);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void handDrinkingIsChecked(GameTestHelper h) {
        ServerPlayer p = player(h, 4, ItemStack.EMPTY);
        p.setShiftKeyDown(true);
        h.assertFalse(Drinking.byHand(p), "no water");
        waterAtFeet(h);
        p.setXRot(-90);
        h.assertFalse(Drinking.byHand(p), "looking up");
        p.setXRot(90);
        p.setShiftKeyDown(false);
        h.assertFalse(Drinking.byHand(p), "standing");
        p.setShiftKeyDown(true);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        h.assertFalse(Drinking.byHand(p), "stick in hand");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(Drinking.byHand(p), "by hand");
        h.assertValueEqual(PlayerState.of(p).thirst(), 8.0, "thirst");
        h.assertFalse(Drinking.byHand(p), "twice at once");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Drinking.byHand(p), "a second later");
            p.setGameMode(GameType.CREATIVE);
            TestPlayers.leave(p);
            h.succeed();
        });
    }

    /** Drops as on the bar: two per gulp. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void tooltip(GameTestHelper h) {
        h.assertValueEqual(text(skin(ModItems.WATERSKIN, 3, WaterQuality.DIRTY)), WaterTooltip.GREEN_DROP + " 6/10 Dirty water|25% risk of illness per gulp", "dirty");
        h.assertValueEqual(text(skin(ModItems.WATER_BAG, 30, WaterQuality.BOILED)), WaterTooltip.GREEN_DROP + " 60/60 Boiled water|5% risk of illness per gulp", "boiled");
        h.assertValueEqual(text(skin(ModItems.WATERSKIN, 5, WaterQuality.CLEAN)), WaterTooltip.BLUE_DROP + " 10/10 Clean water", "clean");
        h.assertValueEqual(text(skin(ModItems.WATERSKIN, 5, WaterQuality.SALTY)), WaterTooltip.GREEN_DROP + " -5 Salty water|Makes you thirstier", "salty");
        h.assertValueEqual(text(bottle()), WaterTooltip.GREEN_DROP + " 2/2 Dirty water|25% risk of illness per gulp", "bottle");
        h.assertValueEqual(text(new ItemStack(ModItems.WATERSKIN)), WaterTooltip.BLUE_DROP + " 0/10 Empty", "empty");
        h.assertTrue(WaterTooltip.lines(new ItemStack(Items.STICK)).isEmpty(), "stick");
        h.succeed();
    }

    private static String text(ItemStack s) { return String.join("|", WaterTooltip.lines(s).stream().map(Component::getString).toList()); }
}
