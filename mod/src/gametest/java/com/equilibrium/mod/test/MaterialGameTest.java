package com.equilibrium.mod.test;

import com.equilibrium.mod.room.HeatSource;
import com.equilibrium.mod.room.HeatSources;
import com.equilibrium.mod.room.Material;
import com.equilibrium.mod.room.Materials;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LiquidBlock;

/** Which blocks insulate, store, heat and cool (spec section 4). */
public final class MaterialGameTest implements FabricGameTest {
    private static void is(GameTestHelper h, Block b, double u, double c) {
        Material m = Materials.of(b.defaultBlockState());
        h.assertTrue(m.u() == u && m.c() == c, b + " is " + m);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void materials(GameTestHelper h) {
        is(h, Blocks.OAK_PLANKS, 0.35, 1);
        is(h, Blocks.OAK_FENCE, 0.35, 1);           // by its sound
        is(h, Blocks.WHITE_WOOL, 0.35, 0.5);
        is(h, Blocks.SNOW_BLOCK, 0.35, 0.5);
        is(h, Blocks.STONE_BRICKS, 1, 16);
        is(h, Blocks.COBBLED_DEEPSLATE, 1, 16);
        is(h, Blocks.MUD_BRICKS, 0.7, 14);
        is(h, Blocks.RED_TERRACOTTA, 0.7, 14);      // sounds like stone
        is(h, Blocks.BRICK_STAIRS, 0.7, 14);        // by its name
        is(h, Blocks.GLASS, 2, 1);
        is(h, Blocks.IRON_BLOCK, 2, 1);
        is(h, Blocks.DIRT, 0.8, 6);                 // and the three broken test files named "dirt" were skipped
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void airtight(GameTestHelper h) {
        for (Block b : new Block[]{Blocks.GLASS_PANE, Blocks.OAK_DOOR, Blocks.IRON_TRAPDOOR, Blocks.BIRCH_FENCE_GATE}) h.assertTrue(Materials.airtight(b.defaultBlockState()), b + " stops air");
        for (Block b : new Block[]{Blocks.IRON_BARS, Blocks.OAK_FENCE, Blocks.OAK_LEAVES, Blocks.OAK_STAIRS}) h.assertFalse(Materials.airtight(b.defaultBlockState()), b + " lets air through");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void heatSources(GameTestHelper h) {
        var lit = Blocks.CAMPFIRE.defaultBlockState();
        var out = lit.setValue(CampfireBlock.LIT, false);
        HeatSource fire = HeatSources.of(lit);
        h.assertTrue(fire != null && fire == HeatSources.of(out), "lit and unlit are the same type");
        h.assertTrue(HeatSources.burning(lit) && !HeatSources.burning(out), "only the lit one burns");
        h.assertTrue(!fire.cools() && !fire.fuelled() && fire.k() == 16, "campfire: " + fire);
        h.assertTrue(HeatSources.of(Blocks.FURNACE.defaultBlockState()).fuelled(), "furnaces need fuel");
        HeatSource water = HeatSources.of(Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 3));
        h.assertTrue(water != null && water.cools() && water.max() == 2 && water.temperature().isEmpty(), "running water: " + water);
        h.assertTrue(HeatSources.of(Blocks.WATER.defaultBlockState()) == null, "a still pool does nothing");
        h.assertTrue(HeatSources.of(Blocks.ICE.defaultBlockState()) == null, "regular ice does nothing");
        double packed = HeatSources.of(Blocks.PACKED_ICE.defaultBlockState()).k(), blue = HeatSources.of(Blocks.BLUE_ICE.defaultBlockState()).k();
        h.assertTrue(packed == 3 && blue == 6, "packed " + packed + ", blue " + blue);
        h.assertTrue(HeatSources.of(Blocks.TORCH.defaultBlockState()) == null, "torches do nothing");
        h.succeed();
    }
}
