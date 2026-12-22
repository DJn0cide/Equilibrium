package com.equilibrium.mod.test;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.machine.BoilerBlock;
import com.equilibrium.mod.machine.Machine;
import com.equilibrium.mod.machine.MachineEntity;
import com.equilibrium.mod.machine.ModBlocks;
import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.water.ModItems;
import com.equilibrium.mod.water.Water;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The machine part of {@link Scenes}: recipes and fabrics of the pack, the way of the water, heat and cost. */
final class MachineScenes {
    private MachineScenes() {}

    private static final int EACH = 50, WARM_UP = 2000, SAMPLES = 1000;
    private static final double BUDGET_MS = 0.05;

    static void recipes(ServerLevel level) {
        ItemStack c = new ItemStack(Items.COPPER_INGOT), f = new ItemStack(Items.FURNACE), b = new ItemStack(Items.BARREL), k = new ItemStack(Items.CAULDRON), s = new ItemStack(Items.COBBLESTONE);
        WaterScenes.recipes(level, Map.of(ModBlocks.BOILER.asItem(), List.of(c, c, c, c, f, c, c, c, c), ModBlocks.FILTERER.asItem(), List.of(c, b, c, s, k, s, c, s, c)));
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("meadow:linen")).ifPresentOrElse(linen -> {
            if (!Machine.FILTERER.accepts(3, new ItemStack(linen))) throw new IllegalStateException("linen is no fabric");
            Scenes.log("linen filters; fabrics: " + BuiltInRegistries.ITEM.stream().filter(i -> Machine.FILTERER.accepts(3, new ItemStack(i))).count());
        }, () -> Scenes.log("no Meadow, no linen"));
    }

    private static MachineEntity put(ServerLevel level, BlockPos at, Block block) {
        level.setBlock(at, block.defaultBlockState(), Block.UPDATE_CLIENTS);
        return (MachineEntity) level.getBlockEntity(at);
    }

    private static void load(MachineEntity e, boolean boiler) {
        e.setItem(0, WaterGameTest.skin(ModItems.WATER_BAG, 30, boiler ? WaterQuality.DIRTY : WaterQuality.BOILED));
        if (boiler) { e.setItem(1, new ItemStack(Items.COAL_BLOCK, 64)); return; }
        e.setItem(1, new ItemStack(Items.SAND, 64));
        e.setItem(2, new ItemStack(Items.COAL_BLOCK, 64));
        e.setItem(3, new ItemStack(Items.WHITE_WOOL, 64));
    }

    private static void tick(MachineEntity e) { MachineEntity.tick(e.getLevel(), e.getBlockPos(), e.getBlockState(), e); }

    /** A bag of river water through both machines. */
    static void chain(ServerLevel level, BlockPos at) {
        BlockPos up = at.above(30);
        MachineEntity boiler = put(level, up, ModBlocks.BOILER), filterer = put(level, up.above(), ModBlocks.FILTERER);
        load(boiler, true);
        load(filterer, false);
        for (int i = 0; i < 3000; i++) tick(boiler);
        ItemStack bag = boiler.removeItem(0, 1);
        if (!filterer.getItem(0).isEmpty()) filterer.setItem(0, ItemStack.EMPTY);
        if (!filterer.canPlaceItem(0, bag)) throw new IllegalStateException("the filterer refuses " + Water.quality(bag));
        filterer.setItem(0, bag);
        for (int i = 0; i < 1200; i++) tick(filterer);
        bag = filterer.removeItem(0, 1);
        if (Water.gulps(bag) != 30 || Water.quality(bag) != WaterQuality.CLEAN) throw new IllegalStateException("after both: " + Water.gulps(bag) + " " + Water.quality(bag));
        boiler.clearContent();
        filterer.clearContent();
        for (BlockPos p : List.of(up, up.above())) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        Scenes.log("dirty bag, boiler 150 s, filterer 60 s: 30 gulps of clean water");
    }

    private static double air(ServerLevel level, Built b, BlockState source) {
        b.put(3, 0, 3, source);
        Room r = new Room(RoomScan.of(level, b.at(1, 1, 1)), 10, 0);
        r.advance(level, 20, p -> null);
        return r.air();
    }

    static void heat(ServerLevel level, BlockPos at) {
        Built b = Built.room(level, at.above(30), Blocks.OAK_PLANKS, 7, 3);
        double cold = air(level, b, Blocks.AIR.defaultBlockState()), furnace = air(level, b, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.LIT, true)),
                boiler = air(level, b, ModBlocks.BOILER.defaultBlockState().setValue(BoilerBlock.LIT, true));
        b.clear();
        Scenes.log(String.format(Locale.ROOT, "room air: no fire %.1f, furnace %.1f, boiler %.1f", cold, furnace, boiler));
        // a furnace is a full block, which stores a little heat itself; the boiler counts like a campfire
        if (Math.abs(boiler - furnace) > 0.3 || boiler < cold + 1) throw new IllegalStateException("the boiler heats differently from a furnace");
    }

    /** 100 working and 100 idle machines. */
    static void cost(ServerLevel level, BlockPos at) {
        List<MachineEntity> working = new ArrayList<>(), idle = new ArrayList<>();
        for (int i = 0; i < 4 * EACH; i++) {
            boolean boiler = i % 2 == 0;
            MachineEntity e = put(level, at.offset(i % 10, 30 + i / 100, i / 10 % 10), boiler ? ModBlocks.BOILER : ModBlocks.FILTERER);
            if (i < 2 * EACH) working.add(e);
            else idle.add(e);
        }
        Scenes.log(String.format(Locale.ROOT, "cost, 100 machines per tick: working %.4f ms, idle %.4f ms", cost(working, true), cost(idle, false)));
        double all = cost(working, true) + cost(idle, false);
        for (List<MachineEntity> l : List.of(working, idle)) for (MachineEntity e : l) { e.clearContent(); level.setBlock(e.getBlockPos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); }
        if (all > BUDGET_MS) throw new IllegalStateException("machines cost " + all + " ms per tick");
    }

    private static double cost(List<MachineEntity> machines, boolean work) {
        long sum = 0;
        for (int i = -WARM_UP; i < SAMPLES; i++) {
            if (work && i % 1000 == 0) for (int m = 0; m < machines.size(); m++) load(machines.get(m), m % 2 == 0);       // before any of them is done
            long t = System.nanoTime();
            for (MachineEntity e : machines) tick(e);
            if (i >= 0) sum += System.nanoTime() - t;
        }
        return sum / 1e6 / SAMPLES;
    }
}
