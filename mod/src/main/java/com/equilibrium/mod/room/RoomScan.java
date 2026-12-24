package com.equilibrium.mod.room;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongImmutableList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/** What {@link RoomScanner} found around a position: a room with its walls, or why it is none. Holds on to nothing of the level. */
public final class RoomScan {
    public enum Kind {
        ROOM,
        /** Larger than {@link #MAX_CELLS}: a cave. */
        OPEN_SPACE,
        OUTDOORS,
        /** The start is inside a wall, a door or a fluid: says nothing. */
        BLOCKED,
        /** Reaches unloaded chunks: says nothing. */
        UNLOADED
    }

    /** A wall with a covered space behind it. {@code cover}: 0 = just a leafy roof, 1 = 10 or more solid blocks above. */
    public record Link(long beyond, double u, double cover) {}

    /** One door, trapdoor, gate or shutter block, open or closed. */
    public record Door(long pos, long beyond, double u, boolean outdoors, double cover) {}

    /** One source; a stove of several blocks burns if any of them does. */
    public record Source(HeatSource type, LongArrayList blocks) {}

    public static final int MAX_CELLS = 4000;

    private final BlockPos start;
    private final Kind kind;
    /** Nearest to the start first. */
    final long[] cells;
    private final RoomShape shape;
    private final List<Link> links;
    private final List<Door> doors;
    private final List<Source> sources;
    /** Every block of a source, also those over the limit; sorted. */
    private final long[] sourceBlocks;
    private long[] samples;

    RoomScan(BlockPos start, Kind kind, long[] cells, RoomShape shape, List<Link> links, List<Door> doors, List<Source> sources, long[] sourceBlocks) {
        this.start = start;
        this.kind = kind;
        this.cells = cells;
        this.shape = shape;
        this.links = links;
        this.doors = doors;
        this.sources = sources;
        this.sourceBlocks = sourceBlocks;
    }

    /** Server thread only. Never loads a chunk. */
    public static RoomScan of(ServerLevel level, BlockPos start) { return RoomScanner.scan(level, start.immutable()); }

    public Kind kind() { return kind; }

    public BlockPos start() { return start; }

    /** The room's air, or for an open space the part that was looked at. */
    public LongList cells() { return new LongImmutableList(cells); }

    /** Null unless a room. */
    public RoomShape shape() { return shape; }

    public List<Link> links() { return links; }

    public List<Door> doors() { return doors; }

    public List<Source> sources() { return sources; }

    /** Whether a source at that position heats or cools this room. */
    public boolean hasSource(long pos) { return Arrays.binarySearch(sourceBlocks, pos) >= 0; }

    /** At most that many cells from all over the room, by which it is recognised later. Always asked for with the same number. */
    long[] samples(int max) {
        if (samples == null) {
            long[] all = cells.clone();
            Arrays.sort(all);
            samples = new long[Math.min(max, all.length)];
            for (int i = 0; i < samples.length; i++) samples[i] = all[(int) ((i + 0.5) * all.length / samples.length)];
        }
        return samples;
    }

    /** Nothing solid above; leaves don't count. */
    static boolean openToSky(ServerLevel level, BlockPos p) { return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()) <= p.getY(); }
}
