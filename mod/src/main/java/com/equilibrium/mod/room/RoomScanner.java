package com.equilibrium.mod.room;

import com.equilibrium.mod.room.RoomScan.Door;
import com.equilibrium.mod.room.RoomScan.Kind;
import com.equilibrium.mod.room.RoomScan.Link;
import com.equilibrium.mod.room.RoomScan.Source;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Spreads through the air from a position until walls stop it, then looks behind the walls (spec section 4).
 * Air passes wherever neither block has a full face or is airtight.
 *
 * <p>The most expensive thing the mod does, so its working memory is used again for every scan, and plain air costs one look at a table.
 * {@code ReferenceScan} in the tests is the same without all that.
 */
final class RoomScanner {
    private static final RoomScanner ONE = new RoomScanner();

    private static final int LAYERS = 3, SIDES = 6;
    private static final double FULL_COVER = 10;
    /** Steps by side, in the order of {@link Direction}; side ^ 1 is the opposite one. */
    private static final int[] DX = {0, 0, 0, 0, -1, 1}, DY = {-1, 1, 0, 0, 0, 0}, DZ = {0, 0, -1, 1, 0, 0};
    private static final int FIRST_HORIZONTAL = 2;

    private ServerLevel level;
    private BlockReader read;

    /**
     * The places seen so far, by position: a table with room for twice as many as there can be. Neighbours are next to each other in memory;
     * places that share a slot move on to the next free one.
     */
    private static final int SLOTS = 1 << 16;
    private final long[] places = new long[SLOTS];
    /** 0 = free. */
    private final byte[] marks = new byte[SLOTS];
    private static final byte CELL = 1, OUTDOORS = 2, HOLDS_BLOCK = 4;
    /** The slots in use, to free them afterwards. */
    private final int[] used = new int[SLOTS];
    private int usedCount;

    /** The room's air in the order it was found, which is also the queue. */
    private final long[] cells = new long[RoomScan.MAX_CELLS + 1];
    /** What stands in a cell, null = nothing. */
    private final Traits[] inside = new Traits[RoomScan.MAX_CELLS + 1];
    private int cellCount, openings;

    // wall faces: the first block of the wall and the way through it
    private final LongArrayList wallAt = new LongArrayList();
    private final ByteArrayList wallSide = new ByteArrayList();
    private final ObjectArrayList<Traits> wallBlock = new ObjectArrayList<>();
    // sources as they were come by, often several times
    private final LongArrayList sourceAt = new LongArrayList();
    private final ObjectArrayList<HeatSource> sourceType = new ObjectArrayList<>();

    private RoomScanner() {}

    static RoomScan scan(ServerLevel level, BlockPos start) {
        try (BlockReader read = BlockReader.open(level)) {
            ONE.level = level;
            ONE.read = read;
            return ONE.scan(start);
        } finally {
            ONE.clear();
        }
    }

    private void clear() {
        level = null;
        read = null;
        for (int i = 0; i < usedCount; i++) marks[used[i]] = 0;
        usedCount = cellCount = openings = 0;
        wallAt.clear();
        wallSide.clear();
        wallBlock.clear();
        sourceAt.clear();
        sourceType.clear();
    }

    private RoomScan scan(BlockPos start) {
        Kind kind = spread(start);
        List<Link> links = new ArrayList<>();
        List<Door> doors = new ArrayList<>();
        RoomShape shape = kind == Kind.ROOM ? lookBehindWalls(links, doors) : null;
        if (kind == Kind.ROOM && shape == null) kind = Kind.UNLOADED;
        long[] air = Arrays.copyOf(cells, cellCount);
        if (kind != Kind.ROOM) return new RoomScan(start, kind, air, null, List.of(), List.of(), List.of(), new long[0]);
        List<Source> sources = new ArrayList<>();
        long[] blocks = countSources(sources);
        return new RoomScan(start, kind, air, shape, links, doors, sources, blocks);
    }

    // ---- places seen

    /** The slot of a place, or the free one it would get. */
    private int slot(int x, int y, int z, long place) {
        int i = x & 63 | (z & 31) << 6 | (y & 31) << 11;
        while (marks[i] != 0 && places[i] != place) i = i + 1 & SLOTS - 1;
        return i;
    }

    private void mark(int slot, long place, byte mark) {
        places[slot] = place;
        marks[slot] = mark;
        used[usedCount++] = slot;
    }

    private void addCell(int slot, long place, Traits block) {
        mark(slot, place, block == null ? CELL : CELL | HOLDS_BLOCK);
        cells[cellCount] = place;
        inside[cellCount++] = block;
    }

    // ---- spreading

    private Kind spread(BlockPos start) {
        int sx = start.getX(), sy = start.getY(), sz = start.getZ();
        BlockState first = read.state(sx, sy, sz);
        if (first == null) return Kind.UNLOADED;
        Traits block = first.isAir() ? null : Traits.of(first);
        if (block != null && (block.airtight || block.fluid || first.isCollisionShapeFullBlock(level, start))) return Kind.BLOCKED;
        if (outdoors(sx, sy, sz)) return Kind.OUTDOORS;
        addCell(slot(sx, sy, sz, start.asLong()), start.asLong(), block);
        for (int i = 0; i < cellCount; i++) {
            long at = cells[i];
            int x = BlockPos.getX(at), y = BlockPos.getY(at), z = BlockPos.getZ(at);
            Traits here = inside[i];
            if (here != null) source(at, here);
            for (int d = 0; d < SIDES; d++) {
                boolean closed = here != null && here.sturdy(level, x, y, z, d);
                int nx = x + DX[d], ny = y + DY[d], nz = z + DZ[d];
                long next = BlockPos.asLong(nx, ny, nz);
                int slot = slot(nx, ny, nz, next);
                byte seen = marks[slot];
                if (!closed && seen != 0 && (seen & HOLDS_BLOCK) == 0) continue;           // the usual case: air we know
                BlockState s = read.state(nx, ny, nz);
                if (s == null) return Kind.UNLOADED;
                if (closed) { wall(at, d, here); continue; }                                // the cell's own block is the wall, like a roof stair
                Traits there = s.isAir() ? null : Traits.of(s);
                if (there != null) {
                    source(next, there);
                    if (there.stops(level, nx, ny, nz, d ^ 1)) { wall(next, d, there); continue; }
                    if (there.fluid) continue;
                }
                if (seen != 0) continue;
                if (outdoors(nx, ny, nz)) {
                    mark(slot, next, there == null ? OUTDOORS : OUTDOORS | HOLDS_BLOCK);
                    openings++;
                    continue;
                }
                addCell(slot, next, there);
                if (cellCount > RoomScan.MAX_CELLS) return Kind.OPEN_SPACE;
            }
        }
        return Kind.ROOM;
    }

    private void wall(long at, int side, Traits block) {
        wallAt.add(at);
        wallSide.add((byte) side);
        wallBlock.add(block);
    }

    private void source(long at, Traits block) {
        if (block.source == null) return;
        sourceAt.add(at);
        sourceType.add(block.source);
    }

    // ---- behind the walls

    /** Null if a wall reaches into an unloaded chunk. */
    private RoomShape lookBehindWalls(List<Link> links, List<Door> doors) {
        double heat = 0, wallOut = 0;
        int ground = 0;
        boolean ceiling = level.dimensionType().hasCeiling();
        for (int i = 0; i < wallAt.size(); i++) {
            int d = wallSide.getByte(i), dx = DX[d], dy = DY[d], dz = DZ[d], layers = 0;
            long at = wallAt.getLong(i);
            int x = BlockPos.getX(at), y = BlockPos.getY(at), z = BlockPos.getZ(at);
            Traits first = wallBlock.get(i), block = first;
            double resistance = 0, stored = 0;
            boolean solid;
            do {
                resistance += block.resistance;
                stored += block.material.c();
                layers++;
                BlockState s = read.state(x += dx, y += dy, z += dz);
                if (s == null) return null;
                block = s.isAir() ? null : Traits.of(s);
                solid = block != null && block.stops(level, x, y, z, d ^ 1);
            } while (solid && layers < LAYERS);
            if (solid) {
                ground++;
                heat += first.material.c();
                continue;
            }
            heat += stored;
            long beyond = BlockPos.asLong(x, y, z);
            byte seen = marks[slot(x, y, z, beyond)];
            if ((seen & CELL) != 0) continue;                                   // furniture or a pillar
            double u = 1 / resistance;
            boolean out = seen != 0 || outdoors(x, y, z);
            double cover = out ? 0 : ceiling ? 1 : read.cover(x, y, z) / FULL_COVER;
            if (layers == 1 && first.door && first.airtight) doors.add(new Door(at, beyond, u, out, cover));
            else if (out) wallOut += u;
            else links.add(new Link(beyond, u, cover));
        }
        return new RoomShape(cellCount, wallAt.size(), heat, wallOut, ground, openings);
    }

    /** Joins the blocks of one stove and leaves out what is over the limit. Returns all blocks, sorted. */
    private long[] countSources(List<Source> sources) {
        if (sourceAt.isEmpty()) return new long[0];
        Long2ObjectOpenHashMap<HeatSource> found = new Long2ObjectOpenHashMap<>();
        for (int i = 0; i < sourceAt.size(); i++) found.put(sourceAt.getLong(i), sourceType.get(i));
        long[] all = found.keySet().toLongArray();
        Arrays.sort(all);
        Reference2IntOpenHashMap<HeatSource> count = new Reference2IntOpenHashMap<>();
        LongOpenHashSet done = new LongOpenHashSet();
        for (long at : all) {
            if (!done.add(at)) continue;
            HeatSource type = found.get(at);
            LongArrayList blocks = LongArrayList.of(at);
            if (type.joined()) for (int i = 0; i < blocks.size(); i++) for (int d = 0; d < SIDES; d++) {
                long next = BlockPos.offset(blocks.getLong(i), DX[d], DY[d], DZ[d]);
                if (found.get(next) == type && done.add(next)) blocks.add(next);
            }
            if (count.addTo(type, 1) < type.max()) sources.add(new Source(type, blocks));
        }
        return all;
    }

    // ---- indoors or not

    /**
     * Open to the sky, or under a roof edge: the next cell in a straight line is open and so is the one after it (so a small hole in a roof
     * is not "outdoors"). One covered cell may lie in between if it has air on both sides (so the cell behind a doorway is not either).
     */
    private boolean outdoors(int x, int y, int z) {
        if (sky(x, y, z)) return true;
        for (int d = FIRST_HORIZONTAL; d < SIDES; d++) {
            int dx = DX[d], dz = DZ[d];
            if (!sky(x + 2 * dx, y, z + 2 * dz) || !passes(x, y, z, d)) continue;
            int nx = x + dx, nz = z + dz;
            if (sky(nx, y, nz)) return true;
            int side = d < 4 ? 4 : 2;                                           // across
            if (sky(x + 3 * dx, y, z + 3 * dz) && passes(nx, y, nz, d) && passes(nx, y, nz, side) && passes(nx, y, nz, side ^ 1)) return true;
        }
        return false;
    }

    private boolean passes(int x, int y, int z, int d) { return lets(x, y, z, d) && lets(x + DX[d], y + DY[d], z + DZ[d], d ^ 1); }

    /** Whether air gets through that side of a block. Not where nothing is loaded. */
    private boolean lets(int x, int y, int z, int side) {
        BlockState s = read.state(x, y, z);
        return s != null && (s.isAir() || !Traits.of(s).stops(level, x, y, z, side));
    }

    /** False where nothing is loaded. */
    private boolean sky(int x, int y, int z) { return read.height(x, z) <= y; }
}
