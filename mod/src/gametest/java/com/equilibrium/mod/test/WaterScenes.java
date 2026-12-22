package com.equilibrium.mod.test;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.water.ModItems;
import com.equilibrium.mod.water.Water;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The thirst part of {@link Scenes}: water use per climate, the pack's well, and recipes. */
final class WaterScenes {
    private WaterScenes() {}

    /** Points per game day at rest, from the table in spec section 7. */
    private static final Map<String, Double> PER_DAY = Map.of("temperate", 10.0, "desert", 24.6, "jungle", 16.4, "polar", 13.4);
    private static final double TOLERANCE = 0.15;

    static void day(ServerPlayer p, String climate) {
        double sum = 0;
        for (int hour = 0; hour < 24; hour++) {
            p.serverLevel().setDayTime(hour * 1000L);
            sum += PlayerTicker.thirstPerMinute(p, Surroundings.of(p)) * 20 / 24;
        }
        double wanted = PER_DAY.get(climate);
        Scenes.log(String.format(Locale.ROOT, "water per day, %s: %.1f points (spec %.1f), a bar lasts %.1f days", climate, sum, wanted, 20 / sum));
        if (Math.abs(sum / wanted - 1) > TOLERANCE) throw new IllegalStateException(climate + " uses " + sum + " points a day");
    }

    static void nether(ServerPlayer p) {
        PlayerState s = PlayerState.of(p);
        s.setThirst(20);
        int seconds = 0;
        while (s.thirst() > 0 && seconds < 3600) { p.setHealth(p.getMaxHealth()); s.setBody(37); PlayerTicker.update(p, 1); seconds++; }
        Scenes.log(String.format(Locale.ROOT, "nether, a full bar lasts %.1f min", seconds / 60.0));
        if (Math.abs(seconds / 60.0 - 9) > 1) throw new IllegalStateException("thirst in the Nether");
        s.setThirst(20);
    }

    /** Every part of the well fills a waterskin and loses one level; an empty well gives nothing. */
    static void well(ServerPlayer p, BlockPos at) {
        ServerLevel level = p.serverLevel();
        Block block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("farm_and_charm:timber_well")).orElse(null);
        if (block == null) { Scenes.log("no Farm & Charm, no well"); return; }
        BlockPos base = at.above(30);
        for (BlockPos b : BlockPos.betweenClosed(base.offset(-4, -1, -4), base.offset(4, -1, 4))) level.setBlockAndUpdate(b, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(base, block.defaultBlockState());
        block.setPlacedBy(level, base, level.getBlockState(base), p, new ItemStack(block));
        List<BlockPos> parts = new ArrayList<>();
        for (BlockPos b : BlockPos.betweenClosed(base.offset(-4, 0, -4), base.offset(4, 4, 4))) if (level.getBlockState(b).is(block)) parts.add(b.immutable());
        int filled = 0;
        for (BlockPos part : parts) {
            water(level, parts, 2);
            ItemStack s = click(p, part, new ItemStack(ModItems.WATERSKIN));
            if (Water.gulps(s) != 5 || Water.quality(s) != WaterQuality.BOILED) throw new IllegalStateException("well part " + level.getBlockState(part) + " gave " + Water.gulps(s) + " " + Water.quality(s));
            for (BlockPos b : parts) if (water(level.getBlockState(b)) != 1) throw new IllegalStateException("level after one fill: " + level.getBlockState(b));
            if (Water.quality(click(p, part, new ItemStack(Items.GLASS_BOTTLE))) != WaterQuality.BOILED) throw new IllegalStateException("bottle at the well");
            if (Water.gulps(click(p, part, new ItemStack(ModItems.WATERSKIN))) != 0) throw new IllegalStateException("an empty well gave water");
            filled++;
        }
        if (filled < 2) throw new IllegalStateException("well has " + filled + " parts");
        for (BlockPos b : parts) level.setBlock(b, Blocks.AIR.defaultBlockState(), 18);
        for (BlockPos b : BlockPos.betweenClosed(base.offset(-4, -1, -4), base.offset(4, 4, 4))) level.setBlock(b, Blocks.AIR.defaultBlockState(), 18);
        Scenes.log("timber well: all " + filled + " parts fill waterskins and bottles, one level each");
    }

    private static IntegerProperty levels(BlockState s) {
        return (IntegerProperty) s.getProperties().stream().filter(x -> x instanceof IntegerProperty).findFirst().orElseThrow();
    }

    private static int water(BlockState s) { return s.getValue(levels(s)); }

    private static void water(ServerLevel level, List<BlockPos> parts, int n) {
        for (BlockPos b : parts) { BlockState s = level.getBlockState(b); level.setBlock(b, s.setValue(levels(s), n), 18); }
    }

    private static ItemStack click(ServerPlayer p, BlockPos at, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        p.gameMode.useItemOn(p, p.serverLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        ItemStack s = p.getMainHandItem();
        p.getInventory().clearContent();
        return s;
    }

    /** No pack recipe may take our patterns. */
    static void recipes(ServerLevel level) {
        ItemStack n = ItemStack.EMPTY, s = new ItemStack(Items.STRING), l = new ItemStack(Items.LEATHER), i = new ItemStack(Items.IRON_INGOT), g = new ItemStack(Items.GOLD_INGOT), w = new ItemStack(ModItems.BIG_WATERSKIN);
        recipes(level, Map.of(ModItems.WATERSKIN, List.of(s, l, s, l, n, l, n, l, n), ModItems.BIG_WATERSKIN, List.of(l, i, l, l, n, l, l, l, l), ModItems.WATER_BAG, List.of(g, s, g, w, w, w, g, s, g)));
    }

    static void recipes(ServerLevel level, Map<? extends Item, List<ItemStack>> grids) {
        grids.forEach((item, grid) -> {
            CraftingInput in = CraftingInput.of(3, 3, grid);
            var found = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().filter(r -> r.value().matches(in, level)).toList();
            if (found.size() != 1 || !found.getFirst().value().assemble(in, level.registryAccess()).is(item)) throw new IllegalStateException(item + " is made by " + found);
        });
        Scenes.log("recipes: ours are the only ones for " + grids.keySet());
    }
}
