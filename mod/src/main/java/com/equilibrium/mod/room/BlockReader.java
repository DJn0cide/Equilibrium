package com.equilibrium.mod.room;

import java.util.Arrays;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Reads many blocks near each other without asking the level for the chunk every time. Never loads a chunk. There is one, for the server thread:
 * {@link #open} it, read, and {@link #close} it in the same breath, or it keeps chunks in memory and misses changes.
 */
public final class BlockReader implements AutoCloseable {
    private static final BlockReader ONE = new BlockReader();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final int SECTIONS = 64, COLUMNS = 1024, MAX_COVER = 10;
    /** No section is that deep. */
    private static final long NONE = SectionPos.asLong(0, -(1 << 19), 0);
    /** What {@link #height} says where nothing is loaded. */
    static final int UNLOADED = Integer.MAX_VALUE;

    private ServerLevel level;
    private final long[] keys = new long[SECTIONS];
    private final LevelChunkSection[] sections = new LevelChunkSection[SECTIONS];
    /** What a missing section reads as: air, or null for unloaded. */
    private final BlockState[] otherwise = new BlockState[SECTIONS];
    private final long[] columns = new long[COLUMNS];
    private final int[] heights = new int[COLUMNS];
    /** Tells the columns of this use from older ones. */
    private final int[] uses = new int[COLUMNS];
    private int use;

    private BlockReader() {}

    public static BlockReader open(ServerLevel level) {
        ONE.level = level;
        ONE.use++;
        Arrays.fill(ONE.keys, NONE);
        return ONE;
    }

    @Override public void close() {
        level = null;
        Arrays.fill(sections, null);
    }

    /** Null where nothing is loaded. */
    public BlockState state(int x, int y, int z) {
        int i = slot(x >> 4, y >> 4, z >> 4);
        LevelChunkSection s = sections[i];
        return s == null ? otherwise[i] : s.getBlockState(x & 15, y & 15, z & 15);
    }

    /** By section coordinates. Null if it holds only air or is not loaded. */
    public LevelChunkSection section(int x, int y, int z) { return sections[slot(x, y, z)]; }

    private int slot(int x, int y, int z) {
        int i = x & 3 | (z & 3) << 2 | (y & 3) << 4;
        long key = SectionPos.asLong(x, y, z);
        if (keys[i] != key) {
            keys[i] = key;
            LevelChunk c = level.getChunkSource().getChunkNow(x, z);
            int at = level.getSectionIndexFromSectionY(y);
            LevelChunkSection s = c == null || at < 0 || at >= c.getSectionsCount() ? null : c.getSection(at);
            sections[i] = s == null || s.hasOnlyAir() ? null : s;
            otherwise[i] = c == null ? null : AIR;
        }
        return i;
    }

    /** The lowest position with nothing solid at or above it. Leaves don't count. */
    int height(int x, int z) {
        int i = x & 31 | (z & 31) << 5;
        long key = (long) x << 32 | z & 0xFFFFFFFFL;
        if (columns[i] != key || uses[i] != use) {
            columns[i] = key;
            uses[i] = use;
            LevelChunk c = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            heights[i] = c == null ? UNLOADED : c.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
        }
        return heights[i];
    }

    /** Solid blocks between a position and the sky, at most 10. Counted from the top, so it stays cheap in deep caves. */
    public int cover(int x, int y, int z) {
        int top = height(x, z), n = 0;
        if (top == UNLOADED) return 0;
        for (int at = top - 1; at > y && n < MAX_COVER; at--) {
            LevelChunkSection s = section(x >> 4, at >> 4, z >> 4);
            if (s == null) at &= ~15;                       // down to its last block, which is air like the rest
            else if (s.getBlockState(x & 15, at & 15, z & 15).blocksMotion()) n++;
        }
        return n;
    }
}
