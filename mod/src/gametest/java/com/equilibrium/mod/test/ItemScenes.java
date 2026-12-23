package com.equilibrium.mod.test;

import com.equilibrium.mod.item.ClothingKinds;
import com.equilibrium.mod.item.FoodKinds;
import com.equilibrium.mod.item.FoodValue;
import com.equilibrium.mod.item.Linings;
import com.equilibrium.mod.item.Wearing;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.water.Water;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Food, armour and linings with the whole pack. */
final class ItemScenes {
    private ItemScenes() {}

    private static void none(List<String> bad, String what) { if (!bad.isEmpty()) throw new IllegalStateException(what + ": " + bad); }

    /** Every food, drink and wearable has values, and the files name nothing that is gone. */
    static void complete() {
        none(KindsGameTest.missing(null), "no values");
        TreeSet<String> installed = new TreeSet<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) installed.add(id.getNamespace());
        List<String> gone = new ArrayList<>();
        for (var ids : List.of(FoodKinds.KINDS.listed(), ClothingKinds.KINDS.listed(), Linings.KINDS.listed()))
            for (ResourceLocation id : ids) if (installed.contains(id.getNamespace()) && !BuiltInRegistries.ITEM.containsKey(id)) gone.add(id.toString());
        none(gone, "listed, but not in the game");
        Scenes.log("values: " + FoodKinds.KINDS.table().size() + " foods and drinks, " + ClothingKinds.KINDS.table().size() + " clothes, " + Linings.KINDS.table().size() + " linings");
    }

    private static void reset(ServerPlayer p, BlockPos at, int food) {
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(food);
        PlayerState s = PlayerState.of(p);
        s.setThirst(10);
        s.setBody(37);
        s.warm(0);
        p.teleportTo(p.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
    }

    private static boolean got(ServerPlayer p, FoodValue v) {
        PlayerState s = PlayerState.of(p);
        return Math.abs(s.thirst() - 10 - v.hydration()) < 1e-6 && Math.abs(s.warmth() - v.warmth()) < 1e-6;
    }

    /** Finishes every food and drink of the pack once: quenching ones on a full stomach, the others hungry. */
    static void eatEverything(ServerPlayer p, BlockPos at) {
        List<String> refused = new ArrayList<>(), wrong = new ArrayList<>();
        int ok = 0;
        for (Item i : FoodKinds.KINDS.table().keySet()) {
            FoodValue v = FoodKinds.KINDS.of(i);
            ItemStack s = i.getDefaultInstance();
            if (Water.isContainer(s) || v.equals(new FoodValue(0, 0)) || i == Items.STICK || i == Items.FEATHER) continue;       // the last two are test data
            if (!s.has(DataComponents.FOOD) && s.getUseDuration(p) == 0) continue;                                              // only eaten as a block
            reset(p, at, v.hydration() > 0 ? 20 : 5);
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            p.gameMode.useItem(p, p.level(), s, InteractionHand.MAIN_HAND);
            if (!p.isUsingItem()) { refused.add(i.toString()); continue; }
            p.stopUsingItem();
            p.getMainHandItem().finishUsingItem(p.level(), p);
            if (got(p, v)) ok++;
            else wrong.add(i + " thirst " + PlayerState.of(p).thirst() + " warmth " + PlayerState.of(p).warmth());
        }
        p.getInventory().clearContent();
        reset(p, at, 20);
        Scenes.log("eaten and drunk from the hand: " + ok + "; refused: " + refused);
        none(wrong, "wrong values");
        none(refused, "cannot be eaten");
    }

    /** A bite of every block that has bites, cuts or servings. */
    static void bites(ServerPlayer p, BlockPos at) {
        ServerLevel level = p.serverLevel();
        BlockPos table = at.east(2);
        List<String> wrong = new ArrayList<>(), dry = new ArrayList<>(), none = new ArrayList<>();
        int ok = 0;
        for (Block b : BuiltInRegistries.BLOCK) {
            BlockState s = b.defaultBlockState();
            if (s.getProperties().stream().noneMatch(x -> x.getName().matches("bites|cuts|servings"))) continue;
            reset(p, at, 5);
            for (int i = 0; i < 2 && p.getFoodData().getFoodLevel() == 5; i++) {
                level.setBlock(table, s, Block.UPDATE_CLIENTS);
                p.setShiftKeyDown(i == 1);          // an empty hand picks up Bakery's cakes, sneaking eats them
                p.gameMode.useItemOn(p, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false));
            }
            p.setShiftKeyDown(false);
            FoodValue v = FoodKinds.KINDS.of(b.asItem());
            if (p.getFoodData().getFoodLevel() == 5) dry.add(BuiltInRegistries.BLOCK.getKey(b).toString());
            else if (v == null && b.asItem() == Items.AIR) none.add(BuiltInRegistries.BLOCK.getKey(b).toString());
            else if (v == null || !got(p, v)) wrong.add(BuiltInRegistries.BLOCK.getKey(b) + " " + v + " thirst " + PlayerState.of(p).thirst());
            else ok++;
            p.closeContainer();
        }
        level.setBlock(table, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        p.getInventory().clearContent();
        reset(p, at, 20);
        Scenes.log("bites from the table: " + ok + "; no item, so no values: " + none + "; gave no food: " + dry);
        none(wrong, "wrong values at the table");
    }

    /** A hot dish and a dry one, served on Candlelight's table set. */
    static void tableSet(ServerPlayer p, BlockPos at) throws ReflectiveOperationException {
        ServerLevel level = p.serverLevel();
        BlockPos table = at.east(2);
        String dishes = "";
        for (Block b : BuiltInRegistries.BLOCK) {
            if (!b.getClass().getSimpleName().equals("TableSetBlock") || !dishes.isEmpty()) continue;
            for (String dish : List.of("candlelight:bolognese", "minecraft:mushroom_stew", "minecraft:bread")) {
                ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(dish)));
                reset(p, at, 5);
                level.setBlock(table, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(table, b.defaultBlockState(), Block.UPDATE_CLIENTS);
                Object e = level.getBlockEntity(table);
                e.getClass().getMethod("setStack", int.class, ItemStack.class).invoke(e, 0, s);
                p.gameMode.useItemOn(p, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false));
                if (p.getFoodData().getFoodLevel() == 5) throw new IllegalStateException(b + " did not serve " + dish);
                if (!got(p, FoodKinds.of(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(dish)))))) throw new IllegalStateException(dish + " on " + b + ": thirst " + PlayerState.of(p).thirst() + ", warmth " + PlayerState.of(p).warmth());
                dishes += " " + dish;
            }
        }
        level.setBlock(table, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        reset(p, at, 20);
        Scenes.log("eaten off a table set:" + dishes);
    }

    /** No recipe of the pack uses a piece of armour and a lining, or lined armour and shears. */
    static void recipes(ServerLevel level) {
        List<String> bad = new ArrayList<>();
        int ok = 0;
        for (Item armour : ClothingKinds.KINDS.table().keySet()) {
            if (!(armour instanceof ArmorItem)) continue;
            for (Item material : Linings.KINDS.table().keySet()) {
                CraftingInput in = CraftingInput.of(2, 1, List.of(new ItemStack(armour), new ItemStack(material)));
                var found = level.getRecipeManager().getRecipesFor(RecipeType.CRAFTING, in, level);
                if (found.isEmpty() && Wearing.value(new ItemStack(armour)).breathability() == 2) continue;      // hats and swimwear take none
                if (found.size() != 1) { bad.add(armour + " + " + material + ": " + found.size()); continue; }
                ItemStack lined = found.getFirst().value().assemble(in, level.registryAccess());
                CraftingInput back = CraftingInput.of(2, 1, List.of(lined, new ItemStack(Items.SHEARS)));
                if (level.getRecipeManager().getRecipesFor(RecipeType.CRAFTING, back, level).size() != 1) bad.add(lined + " + shears");
                ok++;
            }
        }
        none(bad, "recipes");
        Scenes.log("armour and lining pairs: " + ok);
    }

    /** Four pieces, lined; null if the pack lacks them. */
    private static List<ItemStack> outfit(ServerLevel level, String armour, String lining) {
        List<ItemStack> out = new ArrayList<>();
        for (String piece : List.of("helmet", "chestplate", "leggings", "boots")) {
            Item i = BuiltInRegistries.ITEM.get(ResourceLocation.parse(armour + "_" + piece)), l = lining == null ? null : BuiltInRegistries.ITEM.get(ResourceLocation.parse(lining));
            if (i == Items.AIR || l == Items.AIR) return null;
            ItemStack s = new ItemStack(i);
            if (l != null) {
                CraftingInput in = CraftingInput.of(2, 1, List.of(s, new ItemStack(l)));
                s = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, level).orElseThrow().value().assemble(in, level.registryAccess());
            }
            out.add(s);
        }
        return out;
    }

    private static void wear(ServerPlayer p, List<ItemStack> outfit) {
        for (int i = 0; i < 4; i++) p.setItemSlot(ClothingGameTest.SLOTS[i], outfit == null ? ItemStack.EMPTY : outfit.get(i).copy());
    }

    /** Where the body is heading in each outfit, here and now. */
    static void outfits(ServerPlayer p, String where) {
        ServerLevel level = p.serverLevel();
        Surroundings s = Surroundings.of(p);
        StringBuilder out = new StringBuilder();
        for (String[] o : new String[][]{{"nothing", null}, {"leather", null}, {"iron", null}, {"leather", "equilibrium:wool_cloth"}, {"iron", "equilibrium:wool_cloth"}, {"meadow:fur", "equilibrium:wool_cloth"}, {"iron", "meadow:linen"}, {"leather", "minecraft:blue_ice"}}) {
            List<ItemStack> outfit = o[0].equals("nothing") ? null : outfit(level, o[0], o[1]);
            if (outfit == null && !o[0].equals("nothing")) continue;
            wear(p, outfit);
            out.append(String.format(Locale.ROOT, " %s%s %.1f,", o[0], o[1] == null ? "" : "+" + ResourceLocation.parse(o[1]).getPath(), PlayerTicker.target(p, s)));
        }
        wear(p, null);
        Scenes.log("outfits, " + where + ", air " + Math.round(s.air()) + ":" + out);
    }

    /** What the cost is measured in: the most there is to add up. */
    static void dress(ServerPlayer p) { wear(p, outfit(p.serverLevel(), "leather", "equilibrium:wool_cloth")); }
}
