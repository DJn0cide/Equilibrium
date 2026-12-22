package com.equilibrium.mod.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Rooms for tests, in the air above the test arena (whose barrier walls would count as walls). */
final class Built {
    private static final int UP = 20, QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    final ServerLevel level;
    /** Lowest north-west air cell. */
    final BlockPos in;
    final int width, height;

    private Built(ServerLevel level, BlockPos in, int width, int height) {
        this.level = level;
        this.in = in;
        this.width = width;
        this.height = height;
    }

    /** A closed box of one block, floating in cleared air. */
    static Built room(GameTestHelper h, Block walls, int width, int height) { return room(h.getLevel(), h.absolutePos(new BlockPos(1, UP, 1)), walls, width, height); }

    static Built room(ServerLevel level, BlockPos in, Block walls, int width, int height) {
        Built b = new Built(level, in, width, height);
        b.clear();
        b.shell(0, walls);
        return b;
    }

    /** Leaves nothing but air. */
    void clear() { for (BlockPos p : BlockPos.betweenClosed(in.offset(-4, -6, -4), in.offset(width + 3, height + 5, width + 3))) put(p, Blocks.AIR.defaultBlockState()); }

    /** The same dug out of solid stone. */
    static Built cave(ServerLevel level, BlockPos in, int width, int height) {
        Built b = new Built(level, in, width, height);
        for (int out = 6; out >= 0; out--) b.shell(out, Blocks.STONE);
        b.fill(Blocks.AIR);
        return b;
    }

    /** Fills the inside. */
    void fill(Block block) { for (BlockPos p : BlockPos.betweenClosed(in, in.offset(width - 1, height - 1, width - 1))) put(p, block.defaultBlockState()); }

    /** Fills the layer of blocks that many blocks outside the first wall. */
    void shell(int out, Block block) {
        for (BlockPos p : BlockPos.betweenClosed(in.offset(-1 - out, -1 - out, -1 - out), in.offset(width + out, height + out, width + out))) {
            BlockPos r = p.subtract(in);
            if (r.getX() == -1 - out || r.getX() == width + out || r.getZ() == -1 - out || r.getZ() == width + out || r.getY() == -1 - out || r.getY() == height + out) put(p, block.defaultBlockState());
        }
    }

    void put(BlockPos p, BlockState s) { level.setBlock(p, s, QUIET); }

    /** Relative to the first air cell. */
    void put(int x, int y, int z, BlockState s) { put(in.offset(x, y, z), s); }

    void put(int x, int y, int z, Block b) { put(x, y, z, b.defaultBlockState()); }

    BlockPos at(int x, int y, int z) { return in.offset(x, y, z); }

    BlockPos middle() { return in.offset(width / 2, height / 2, width / 2); }

    /** An oak door in the north wall. */
    void door(int x, boolean open) {
        BlockState s = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.OPEN, open);
        put(x, 0, -1, s);
        put(x, 1, -1, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }
}
