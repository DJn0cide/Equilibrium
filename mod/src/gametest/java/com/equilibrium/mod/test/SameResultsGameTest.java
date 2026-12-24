package com.equilibrium.mod.test;

import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.room.Compare;
import com.equilibrium.mod.room.Rooms;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The fast room code against the plain code it replaced, on random houses. {@code Scenes} does the same in a real world with the whole pack. */
public final class SameResultsGameTest implements FabricGameTest {
    private static final List<Block> BITS = List.of(Blocks.STONE, Blocks.GLASS_PANE, Blocks.OAK_TRAPDOOR, Blocks.OAK_DOOR, Blocks.STONE_STAIRS, Blocks.OAK_SLAB, Blocks.WATER,
            Blocks.LAVA, Blocks.CAMPFIRE, Blocks.FURNACE, Blocks.BLUE_ICE, Blocks.ICE, Blocks.OAK_LEAVES, Blocks.TORCH, Blocks.SHULKER_BOX, Blocks.OAK_FENCE_GATE, Blocks.WHITE_CARPET,
            Blocks.PISTON, Blocks.SNOW, Blocks.WHITE_BED, Blocks.CHEST, Blocks.MAGMA_BLOCK, Blocks.COBBLESTONE_WALL, Blocks.WHITE_WOOL);

    static void same(GameTestHelper h, String difference) { h.assertTrue(difference == null, String.valueOf(difference)); }

    private static BlockState any(Random r) {
        List<BlockState> all = BITS.get(r.nextInt(BITS.size())).getStateDefinition().getPossibleStates();
        return all.get(r.nextInt(all.size()));
    }

    /** A house with random blocks in it and in its walls, sometimes a second wall or a wide roof, sometimes with holes. */
    private static Built random(GameTestHelper h, Random r) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 7, 4);
        if (r.nextBoolean()) b.shell(1 + r.nextInt(3), Blocks.STONE_BRICKS);
        for (int i = r.nextInt(25); i > 0; i--) b.put(r.nextInt(7), r.nextInt(4), r.nextInt(7), any(r));
        for (int i = r.nextInt(12); i > 0; i--) b.put(r.nextInt(9) - 1, r.nextInt(6) - 1, r.nextBoolean() ? -1 : 7, r.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : any(r));
        if (r.nextInt(3) == 0) for (int y = 0; y < 4; y++) for (int z = 0; z < 7; z++) b.put(3, y, z, y < 2 && z == 3 ? any(r) : Blocks.BRICKS.defaultBlockState());
        return b;
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 400, batch = "random")
    public void randomHouses(GameTestHelper h) {
        Random r = new Random(7);
        for (int i = 0; i < 150; i++) {
            Built b = random(h, r);
            for (int k = 0; k < 12; k++) {
                BlockPos p = b.at(r.nextInt(11) - 2, r.nextInt(7) - 1, r.nextInt(11) - 2);
                same(h, Compare.scan(b.level, p));
                same(h, Compare.cover(b.level, p));
            }
        }
        h.succeed();
    }

    /** One house per tick, as there is only one scan per tick: more would all be seen as the first one. */
    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true, timeoutTicks = 400, batch = "random")
    public void nearestFire(GameTestHelper h) {
        int houses = 100;
        Random r = new Random(11);
        ServerPlayer p = TestPlayers.join(h, GameType.CREATIVE);
        int[] warm = new int[2];                                                // outside of rooms, in a room
        for (int i = 1; i <= houses; i++) h.runAfterDelay(i, () -> {
            Built b = random(h, r);
            for (int k = 0; k < 4; k++) b.put(r.nextInt(7), r.nextInt(4), r.nextInt(7), r.nextBoolean() ? Blocks.CAMPFIRE : Blocks.LAVA);
            Rooms.of(b.level).forget();
            BlockPos at = b.at(r.nextInt(11) - 2, r.nextInt(4), r.nextInt(11) - 2);
            p.setPos(at.getX() + r.nextDouble(), at.getY() + r.nextDouble(), at.getZ() + r.nextDouble());
            Surroundings s = Surroundings.of(p);
            double want = Compare.fireWarmth(p, s.room());
            if (want > 0) warm[s.room() == null ? 0 : 1]++;
            h.assertTrue(Math.abs(s.fireWarmth() - want) < 1e-9, "fire warmth " + s.fireWarmth() + ", expected " + want + " at " + p.position());
        });
        h.runAfterDelay(houses + 1, () -> {
            h.assertTrue(warm[0] > 10 && warm[1] > 10, "near a fire only " + warm[0] + " times outside of rooms and " + warm[1] + " times in one");
            TestPlayers.leave(p);
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyBlockState(GameTestHelper h) {
        same(h, everyBlockState(h.getLevel(), h.absolutePos(BlockPos.ZERO)));
        h.succeed();
    }

    static String everyBlockState(ServerLevel level, BlockPos at) {
        Random r = new Random(3);
        BlockState last = Blocks.AIR.defaultBlockState();
        for (Block block : BuiltInRegistries.BLOCK) for (BlockState s : block.getStateDefinition().getPossibleStates()) {
            String wrong = Compare.traits(level, at, s);
            if (wrong == null) wrong = Compare.same(level, at, last, s);
            if (wrong != null) return wrong;
            if (r.nextInt(20) == 0) last = s;
        }
        return null;
    }
}
