package com.equilibrium.mod.test;

import static com.equilibrium.mod.test.ClothingGameTest.IRON;
import static com.equilibrium.mod.test.ClothingGameTest.LEATHER;
import static com.equilibrium.mod.test.ClothingGameTest.SLOTS;
import static com.equilibrium.mod.test.ClothingGameTest.text;

import com.equilibrium.core.Climate;
import com.equilibrium.core.Clothing;
import com.equilibrium.mod.item.ClothingValue;
import com.equilibrium.mod.item.Linings;
import com.equilibrium.mod.item.Wearing;
import com.equilibrium.mod.machine.Machine;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.water.ModItems;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Spec section 9: linings, and wool cloth from the loom. */
public final class LiningGameTest implements FabricGameTest {
    private static CraftingInput grid(ItemStack... s) { return CraftingInput.of(s.length, 1, List.of(s)); }

    /** Empty if there is no such recipe. */
    private static ItemStack craft(GameTestHelper h, ItemStack... s) {
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid(s), h.getLevel()).map(r -> r.value().assemble(grid(s), h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static ItemStack lined(GameTestHelper h, Item piece, Item lining) {
        ItemStack s = craft(h, new ItemStack(piece), new ItemStack(lining));
        h.assertTrue(s.is(piece), "no lining " + piece + " with " + lining);
        return s;
    }

    private static ServerPlayer wearing(GameTestHelper h, Item[] set, Item lining) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        for (int i = 0; i < 4; i++) p.setItemSlot(SLOTS[i], lined(h, set[i], lining));
        return p;
    }

    private static void same(GameTestHelper h, ItemStack got, ItemStack want, String what) { h.assertTrue(ItemStack.matches(got, want), what + ": " + got.getComponentsPatch() + ", not " + want.getComponentsPatch()); }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lines(GameTestHelper h) {
        h.assertValueEqual(Wearing.value(lined(h, Items.LEATHER_BOOTS, ModItems.WOOL_CLOTH)), new ClothingValue(3, 0.75), "boots with cloth");
        h.assertValueEqual(Wearing.of(wearing(h, LEATHER, ModItems.WOOL_CLOTH)), new Clothing(12, 3, 0), "leather and cloth");
        h.assertValueEqual(Wearing.of(wearing(h, LEATHER, Items.RABBIT_HIDE)), new Clothing(16, 1, 0), "leather and fur");
        h.assertValueEqual(Wearing.of(wearing(h, IRON, ModItems.WOOL_CLOTH)), new Clothing(8, 0, 0), "iron and cloth, never below 0");
        h.assertValueEqual(Wearing.of(wearing(h, LEATHER, Items.BLUE_ICE)), new Clothing(4, 5, 4), "leather and blue ice");
        h.succeed();
    }

    /** Everything else on the piece survives, both ways. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void keepsEverything(GameTestHelper h) {
        ItemStack boots = new ItemStack(Items.LEATHER_BOOTS);
        boots.enchant(h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.FEATHER_FALLING), 3);
        boots.set(DataComponents.DYED_COLOR, new DyedItemColor(0x123456, true));
        boots.set(DataComponents.CUSTOM_NAME, Component.literal("Old Friends"));
        boots.setDamageValue(17);
        ItemStack before = boots.copy(), warm = craft(h, new ItemStack(ModItems.WOOL_CLOTH), boots);
        h.assertTrue(Linings.of(warm) != null, "lined");
        same(h, boots, before, "the ingredient is untouched");
        same(h, craft(h, warm, new ItemStack(Items.SHEARS)), before, "lined and unlined");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void whatFits(GameTestHelper h) {
        ItemStack cloth = new ItemStack(ModItems.WOOL_CLOTH), boots = new ItemStack(Items.IRON_BOOTS);
        h.assertTrue(craft(h, lined(h, Items.IRON_BOOTS, ModItems.WOOL_CLOTH), cloth).isEmpty(), "a second lining");
        h.assertTrue(craft(h, boots, cloth, cloth).isEmpty(), "two linings at once");
        h.assertTrue(craft(h, boots, boots, cloth).isEmpty(), "two pieces");
        h.assertTrue(craft(h, new ItemStack(Items.ELYTRA), cloth).isEmpty(), "elytra");
        h.assertTrue(craft(h, new ItemStack(Items.LEATHER_HORSE_ARMOR), cloth).isEmpty(), "horse armour");
        h.assertTrue(craft(h, boots, new ItemStack(Items.SHEARS)).isEmpty(), "shears without a lining");
        h.assertTrue(craft(h, boots, new ItemStack(Items.WHITE_WOOL)).isEmpty(), "wool must be cloth first");
        h.assertValueEqual(text(new ItemStack(Items.LEATHER_HORSE_ARMOR)), "", "horse armour is nobody's clothes");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void unlines(GameTestHelper h) {
        ItemStack boots = lined(h, Items.IRON_BOOTS, Items.BLUE_ICE), shears = new ItemStack(Items.SHEARS);
        CraftingInput in = grid(boots, shears);
        var left = h.getLevel().getRecipeManager().getRemainingItemsFor(RecipeType.CRAFTING, in, h.getLevel());
        same(h, left.get(0), new ItemStack(Items.BLUE_ICE), "the lining comes back");
        h.assertTrue(left.get(1).is(Items.SHEARS) && left.get(1).getDamageValue() == 1, "shears: " + left.get(1));
        h.assertValueEqual(shears.getDamageValue(), 0, "damage before taking the result");
        shears.setDamageValue(shears.getMaxDamage() - 1);
        h.assertTrue(h.getLevel().getRecipeManager().getRemainingItemsFor(RecipeType.CRAFTING, grid(boots, shears), h.getLevel()).get(1).isEmpty(), "worn out shears break");
        h.succeed();
    }

    /** Spec: 24 minutes in the Nether until damage. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void ice(GameTestHelper h) {
        ServerPlayer p = wearing(h, LEATHER, Items.BLUE_ICE);
        Surroundings nether = new Surroundings(new Climate(60, 60, 0, -400, -495), 60, 0, false, false, false, 0, 41.5, null);
        PlayerState s = PlayerState.of(p);
        int seconds = 0;
        for (; s.body() < 40.5 && seconds < 3600; seconds += 5) {
            s.setThirst(20);
            PlayerTicker.apply(p, nether, 5);
        }
        h.assertTrue(Math.abs(seconds / 60.0 - 24) <= 1, "minutes until damage: " + seconds / 60.0);
        h.succeed();
    }

    private static ServerPlayer atLoom(GameTestHelper h, ItemStack held, GameType mode) {
        BlockPos rel = new BlockPos(2, 2, 1), at = h.absolutePos(rel);
        h.setBlock(rel, Blocks.LOOM);
        ServerPlayer p = TestPlayers.join(h, mode);
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        return p;
    }

    private static int cloths(ServerPlayer p) { return p.getInventory().countItem(ModItems.WOOL_CLOTH); }

    @GameTest(template = EMPTY_STRUCTURE)
    public void loom(GameTestHelper h) {
        ServerPlayer p = atLoom(h, new ItemStack(Items.RED_WOOL, 3), GameType.SURVIVAL);
        h.assertValueEqual(cloths(p), 1, "cloth from 3 wool");
        h.assertValueEqual(p.getInventory().countItem(Items.RED_WOOL), 1, "wool left");
        h.assertFalse(p.containerMenu instanceof LoomMenu, "no screen");
        p = atLoom(h, new ItemStack(Items.RED_WOOL), GameType.SURVIVAL);
        h.assertTrue(p.containerMenu instanceof LoomMenu && cloths(p) == 0, "one wool opens the screen");
        p = atLoom(h, ItemStack.EMPTY, GameType.SURVIVAL);
        h.assertTrue(p.containerMenu instanceof LoomMenu, "an empty hand opens the screen");
        p = atLoom(h, new ItemStack(Items.RED_WOOL, 2), GameType.CREATIVE);
        h.assertTrue(cloths(p) == 1 && p.getInventory().countItem(Items.RED_WOOL) == 2, "creative keeps the wool");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void clothFilters(GameTestHelper h) {
        h.assertTrue(new ItemStack(ModItems.WOOL_CLOTH).is(Machine.FABRIC), "wool cloth in the filterer");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void tooltip(GameTestHelper h) {
        h.assertValueEqual(text(lined(h, Items.LEATHER_BOOTS, ModItems.WOOL_CLOTH)), "Insulation 3, breathability 0.75|Lined with Wool Cloth", "lined");
        h.assertValueEqual(text(lined(h, Items.LEATHER_BOOTS, Items.BLUE_ICE)), "Insulation 1, breathability 1.25|Lined with Blue Ice: cools you by 3 °C", "iced");
        h.assertValueEqual(text(new ItemStack(ModItems.WOOL_CLOTH)), "Lines armour: +2 insulation, -0.5 breathability", "cloth");
        h.assertValueEqual(text(new ItemStack(Items.BLUE_ICE)), "Lines armour: cools you by 3 °C, slows overheating", "ice");
        h.assertValueEqual(text(new ItemStack(Items.LIME_WOOL)), "Use 2 on a loom to make wool cloth", "wool");
        h.succeed();
    }
}
