package com.equilibrium.mod.test;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.water.CauldronWater;
import com.equilibrium.mod.water.ModItems;
import com.equilibrium.mod.water.Water;
import com.equilibrium.mod.water.WaterSources;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Spec section 7: what water in the world is like, and that no way through a cauldron cleans it. */
public final class WaterSourcesGameTest implements FabricGameTest {
    private static final BlockPos CAULDRON = new BlockPos(3, 2, 1);

    private static void check(GameTestHelper h, int level, WaterQuality q, String what) {
        BlockState s = h.getBlockState(CAULDRON);
        h.assertValueEqual(s.is(Blocks.WATER_CAULDRON) ? s.getValue(LayeredCauldronBlock.LEVEL) : 0, level, what + ": level");
        WaterQuality is = CauldronWater.get(h.getLevel(), h.absolutePos(CAULDRON));
        h.assertTrue(is == q, what + ": " + is);
    }

    /** Right-clicks the cauldron with that item in hand. */
    private static ItemStack click(GameTestHelper h, ServerPlayer p, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos at = h.absolutePos(CAULDRON);
        p.gameMode.useItemOn(p, h.getLevel(), held, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        return p.getMainHandItem();
    }

    /** Rain until the cauldron has that level. */
    private static void rain(GameTestHelper h, int level) {
        BlockPos at = h.absolutePos(CAULDRON);
        for (int i = 0; i < 5000; i++) {
            BlockState s = h.getLevel().getBlockState(at);
            if (s.is(Blocks.WATER_CAULDRON) && s.getValue(LayeredCauldronBlock.LEVEL) >= level) return;
            s.getBlock().handlePrecipitation(s, h.getLevel(), at, Biome.Precipitation.RAIN);
        }
    }

    private static ItemStack bottle(WaterQuality q) {
        ItemStack s = WaterGameTest.bottle();
        Water.set(s, 1, q);
        return s;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void rainIsAsGoodAsBoiled(GameTestHelper h) {
        h.setBlock(CAULDRON, Blocks.CAULDRON);
        rain(h, 1);
        check(h, 1, WaterQuality.BOILED, "first rain");
        rain(h, 3);
        check(h, 3, WaterQuality.BOILED, "more rain");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void rainDoesNotCleanDirtyWater(GameTestHelper h) {
        h.setBlock(CAULDRON, Blocks.WATER_CAULDRON);
        check(h, 1, WaterQuality.DIRTY, "unknown water");
        rain(h, 3);
        check(h, 3, WaterQuality.DIRTY, "rain on top");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bucketIsDirty(GameTestHelper h) {
        ServerPlayer p = WaterGameTest.player(h, 10, ItemStack.EMPTY);
        h.setBlock(CAULDRON, Blocks.CAULDRON);
        rain(h, 1);
        h.assertTrue(click(h, p, new ItemStack(Items.WATER_BUCKET)).is(Items.BUCKET), "bucket emptied");
        check(h, 3, WaterQuality.DIRTY, "bucket on top of rain");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bottlesKeepTheirQuality(GameTestHelper h) {
        ServerPlayer p = WaterGameTest.player(h, 10, ItemStack.EMPTY);
        h.setBlock(CAULDRON, Blocks.CAULDRON);
        h.assertTrue(click(h, p, bottle(WaterQuality.CLEAN)).is(Items.GLASS_BOTTLE), "bottle emptied");
        check(h, 1, WaterQuality.CLEAN, "clean bottle");
        click(h, p, bottle(WaterQuality.BOILED));
        check(h, 2, WaterQuality.BOILED, "boiled bottle on top");
        h.assertTrue(Water.quality(click(h, p, new ItemStack(Items.GLASS_BOTTLE))) == WaterQuality.BOILED, "bottle filled from it");
        check(h, 1, WaterQuality.BOILED, "one level taken");
        click(h, p, bottle(WaterQuality.SALTY));
        check(h, 2, WaterQuality.SALTY, "salty bottle on top");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void emptyCauldronForgets(GameTestHelper h) {
        ServerPlayer p = WaterGameTest.player(h, 10, ItemStack.EMPTY);
        h.setBlock(CAULDRON, Blocks.CAULDRON);
        rain(h, 1);
        click(h, p, new ItemStack(Items.GLASS_BOTTLE));
        check(h, 0, WaterQuality.DIRTY, "emptied");
        click(h, p, new ItemStack(Items.WATER_BUCKET));
        check(h, 3, WaterQuality.DIRTY, "refilled by bucket");
        h.setBlock(CAULDRON, Blocks.CAULDRON);
        rain(h, 1);
        h.setBlock(CAULDRON, Blocks.AIR);
        h.setBlock(CAULDRON, Blocks.WATER_CAULDRON);
        check(h, 1, WaterQuality.DIRTY, "another cauldron in its place");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void containersTakeLevels(GameTestHelper h) {
        ServerPlayer p = WaterGameTest.player(h, 10, ItemStack.EMPTY);
        h.setBlock(CAULDRON, Blocks.CAULDRON);
        rain(h, 3);
        ItemStack s = click(h, p, WaterGameTest.skin(ModItems.WATERSKIN, 3, WaterQuality.BOILED));
        h.assertValueEqual(Water.gulps(s), 5, "gulps");
        check(h, 1, WaterQuality.BOILED, "two levels taken");
        s = click(h, p, WaterGameTest.skin(ModItems.WATERSKIN, 2, WaterQuality.CLEAN));
        h.assertTrue(Water.gulps(s) == 2 && Water.quality(s) == WaterQuality.CLEAN && !p.isUsingItem(), "worse water is refused");
        p.setShiftKeyDown(true);
        s = click(h, p, s);
        h.assertTrue(Water.gulps(s) == 3 && Water.quality(s) == WaterQuality.BOILED, "sneaking mixes");
        check(h, 0, WaterQuality.DIRTY, "empty");
        h.setBlock(CAULDRON, Blocks.CAULDRON);
        rain(h, 1);
        s = click(h, p, WaterGameTest.skin(ModItems.WATERSKIN, 5, WaterQuality.CLEAN));
        h.assertValueEqual(Water.gulps(s), 5, "sneaking with a full skin at a cauldron");
        check(h, 1, WaterQuality.BOILED, "nothing taken");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cauldronIsSaved(GameTestHelper h) {
        h.setBlock(CAULDRON, Blocks.CAULDRON);
        rain(h, 1);
        BlockPos at = h.absolutePos(CAULDRON);
        CompoundTag chunk = ChunkSerializer.write(h.getLevel(), h.getLevel().getChunkAt(at));
        String saved = chunk.getCompound("fabric:attachments").getCompound("equilibrium:cauldron_water").getString(Long.toString(at.asLong()));
        h.assertValueEqual(saved, "boiled", "saved quality");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "biome")
    public void seaWaterIsSalty(GameTestHelper h) {
        BlockPos a = h.absolutePos(new BlockPos(-8, -4, -8)), b = h.absolutePos(new BlockPos(12, 12, 12)), at = h.absolutePos(CAULDRON);
        String before = h.getLevel().getBiome(at).unwrapKey().orElseThrow().location().toString();
        ServerPlayer p = WaterGameTest.player(h, 10, ItemStack.EMPTY);
        try {
            for (String biome : new String[]{"minecraft:river", "minecraft:beach", "minecraft:cold_ocean"}) {
                fill(h, a, b, biome);
                WaterQuality q = biome.endsWith("river") ? WaterQuality.DIRTY : WaterQuality.SALTY;
                h.assertTrue(WaterSources.at(h.getLevel(), at) == q, biome + ": " + WaterSources.at(h.getLevel(), at));
                h.setBlock(CAULDRON, Blocks.CAULDRON);
                click(h, p, new ItemStack(Items.WATER_BUCKET));
                check(h, 3, q, "bucket at " + biome);
            }
            rainOnSalt(h);
        } finally {
            fill(h, a, b, before);
        }
        TestPlayers.leave(p);
        h.succeed();
    }

    private static void rainOnSalt(GameTestHelper h) {
        h.setBlock(CAULDRON, Blocks.CAULDRON);
        rain(h, 2);
        check(h, 2, WaterQuality.BOILED, "rain by the sea");
    }

    private static void fill(GameTestHelper h, BlockPos a, BlockPos b, String biome) {
        h.getLevel().getServer().getCommands().performPrefixedCommand(h.getLevel().getServer().createCommandSourceStack().withSuppressedOutput(),
                String.format("fillbiome %d %d %d %d %d %d %s", a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ(), biome));
    }

    /** World generation reports the blocks it places from its worker threads, while the server thread may be waiting for that very chunk. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void aBlockPlacedByAnotherThreadWaitsForNothing(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(CAULDRON);
        BlockState full = Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3);
        // from an empty cauldron, so the game's own points of interest stay as they are
        Thread worker = new Thread(() -> level.onBlockStateChange(at, Blocks.CAULDRON.defaultBlockState(), full));
        worker.setDaemon(true);
        worker.start();
        try {
            worker.join(5000);
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
        h.assertTrue(!worker.isAlive(), "the other thread waits for the server thread");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void askingAboutAFarCauldronLoadsNoChunk(GameTestHelper h) {
        BlockPos far = h.absolutePos(CAULDRON).offset(160_000, 0, 0);
        h.assertTrue(CauldronWater.get(h.getLevel(), far) == WaterQuality.DIRTY, "water nobody knows about is dirty");
        h.assertTrue(h.getLevel().getChunkSource().getChunkNow(far.getX() >> 4, far.getZ() >> 4) == null, "loaded a chunk");
        h.succeed();
    }
}
