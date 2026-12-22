package com.equilibrium.mod.room;

import com.equilibrium.mod.player.Surroundings;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectAVLTreeMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Spreads through the air from a position until walls stop it, then looks behind the walls (spec section 4).
 * Air passes wherever neither block has a full face or is airtight. Never loads a chunk.
 */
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
    private static final int LAYERS = 3;
    private static final double FULL_COVER = 10;
    private static final Direction[] ALL = Direction.values();

    private final ServerLevel level;
    private final BlockPos start;
    private Kind kind;
    private final LongOpenHashSet cells = new LongOpenHashSet(), open = new LongOpenHashSet();
    private final List<Link> links = new ArrayList<>();
    private final List<Door> doors = new ArrayList<>();
    private final List<Source> sources = new ArrayList<>();
    private RoomShape shape;

    // walls found while spreading: the air cell and the direction
    private final LongArrayList wallCells = new LongArrayList();
    private final ByteArrayList wallSides = new ByteArrayList();
    private final Long2ObjectAVLTreeMap<HeatSource> found = new Long2ObjectAVLTreeMap<>();
    private LevelChunk chunk;
    private boolean unloaded;
    private final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

    private RoomScan(ServerLevel level, BlockPos start) {
        this.level = level;
        this.start = start.immutable();
    }

    public static RoomScan of(ServerLevel level, BlockPos start) {
        RoomScan s = new RoomScan(level, start);
        s.kind = s.spread();
        if (s.kind == Kind.ROOM) {
            s.lookBehindWalls();
            s.countSources();
            if (s.unloaded) s.kind = Kind.UNLOADED;
        }
        return s;
    }

    public Kind kind() { return kind; }

    public BlockPos start() { return start; }

    /** The room's air, or for an open space the part that was looked at. */
    public LongSet cells() { return cells; }

    /** Null unless a room. */
    public RoomShape shape() { return shape; }

    public List<Link> links() { return links; }

    public List<Door> doors() { return doors; }

    public List<Source> sources() { return sources; }

    /** Whether a source at that position heats or cools this room. */
    public boolean hasSource(BlockPos p) { return found.containsKey(p.asLong()); }

    private Kind spread() {
        BlockState first = state(start);
        if (unloaded) return Kind.UNLOADED;
        if (Materials.airtight(first) || first.isCollisionShapeFullBlock(level, start) || !first.getFluidState().isEmpty()) return Kind.BLOCKED;
        if (outdoors(start.getX(), start.getY(), start.getZ())) return Kind.OUTDOORS;
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        queue.enqueue(start.asLong());
        cells.add(start.asLong());
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
        while (!queue.isEmpty()) {
            p.set(queue.dequeueLong());
            BlockState here = state(p);
            source(p, here);
            for (Direction d : ALL) {
                n.setWithOffset(p, d);
                boolean closed = here.isFaceSturdy(level, p, d);
                BlockState there = state(n);
                if (unloaded) return Kind.UNLOADED;
                if (!closed) source(n, there);
                if (!closed && !there.getFluidState().isEmpty() && !stops(there, n, d.getOpposite())) continue;
                if (closed || stops(there, n, d.getOpposite())) {
                    wallCells.add(p.asLong());
                    wallSides.add((byte) d.get3DDataValue());
                    continue;
                }
                long key = n.asLong();
                if (cells.contains(key) || open.contains(key)) continue;
                if (outdoors(n.getX(), n.getY(), n.getZ())) { open.add(key); continue; }
                cells.add(key);
                if (cells.size() > MAX_CELLS) return Kind.OPEN_SPACE;
                queue.enqueue(key);
            }
        }
        return Kind.ROOM;
    }

    private boolean stops(BlockState s, BlockPos p, Direction side) { return !s.isAir() && (s.isFaceSturdy(level, p, side) || Materials.airtight(s)); }

    private void lookBehindWalls() {
        double heat = 0, wallOut = 0;
        int ground = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < wallCells.size(); i++) {
            Direction d = Direction.from3DDataValue(wallSides.getByte(i));
            p.set(wallCells.getLong(i));
            BlockState s = state(p);
            if (!s.isFaceSturdy(level, p, d)) s = state(p.move(d));            // else the cell's own block is the wall, like a roof stair
            BlockState firstState = s;
            long firstPos = p.asLong();
            Material first = Materials.of(s);
            double resistance = 0, stored = 0;
            int layers = 0;
            boolean solid = true;
            for (; solid && layers < LAYERS; layers++) {
                Material wall = Materials.of(s);
                resistance += 1 / wall.u();
                stored += wall.c();
                s = state(p.move(d));
                solid = stops(s, p, d.getOpposite());
            }
            if (unloaded) return;
            if (solid) {
                ground++;
                heat += first.c();
                continue;
            }
            heat += stored;
            long beyond = p.asLong();
            if (cells.contains(beyond)) continue;                               // furniture or a pillar
            double u = 1 / resistance;
            boolean out = open.contains(beyond) || outdoors(p.getX(), p.getY(), p.getZ());
            double cover = out ? 0 : Surroundings.cover(level, p) / FULL_COVER;
            if (layers == 1 && isDoor(firstState)) doors.add(new Door(firstPos, beyond, u, out, cover));
            else if (out) wallOut += u;
            else links.add(new Link(beyond, u, cover));
        }
        shape = new RoomShape(cells.size(), wallCells.size(), heat, wallOut, ground, open.size());
    }

    private static boolean isDoor(BlockState s) { return Doors.canOpen(s) && Materials.airtight(s); }

    private void source(BlockPos p, BlockState s) {
        HeatSource h = HeatSources.of(s);
        if (h != null) found.put(p.asLong(), h);
    }

    /** Joins the blocks of one stove and leaves out what is over the limit. */
    private void countSources() {
        Map<HeatSource, Integer> count = new HashMap<>();
        LongOpenHashSet done = new LongOpenHashSet();
        for (var e : found.long2ObjectEntrySet()) {
            HeatSource type = e.getValue();
            if (!done.add(e.getLongKey())) continue;
            LongArrayList blocks = LongArrayList.of(e.getLongKey());
            if (type.joined()) for (int i = 0; i < blocks.size(); i++) for (Direction d : ALL) {
                long next = BlockPos.offset(blocks.getLong(i), d);
                if (found.get(next) == type && done.add(next)) blocks.add(next);
            }
            if (count.merge(type, 1, Integer::sum) <= type.max()) sources.add(new Source(type, blocks));
        }
    }

    /**
     * Open to the sky, or under a roof edge: the next cell in a straight line is open and so is the one after it (so a small hole in a roof
     * is not "outdoors"). One covered cell may lie in between if it has air on both sides (so the cell behind a doorway is not either).
     */
    private boolean outdoors(int x, int y, int z) {
        if (sky(x, y, z)) return true;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int dx = d.getStepX(), dz = d.getStepZ();
            boolean near = sky(x + dx, y, z + dz), far = sky(x + 2 * dx, y, z + 2 * dz);
            if (!far || !passes(x, y, z, d)) continue;
            if (near) return true;
            Direction side = d.getClockWise();
            int nx = x + dx, nz = z + dz;
            if (sky(x + 3 * dx, y, z + 3 * dz) && passes(nx, y, nz, d) && passes(nx, y, nz, side) && passes(nx, y, nz, side.getOpposite())) return true;
        }
        return false;
    }

    private boolean passes(int x, int y, int z, Direction d) {
        m.set(x, y, z);
        BlockState a = known(m);
        if (a == null || stops(a, m, d)) return false;
        m.move(d);
        BlockState b = known(m);
        return b != null && !stops(b, m, d.getOpposite());
    }

    /** Nothing solid above; leaves don't count. */
    static boolean openToSky(ServerLevel level, BlockPos p) { return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()) <= p.getY(); }

    /** False where nothing is loaded. */
    private boolean sky(int x, int y, int z) {
        LevelChunk c = chunk(x >> 4, z >> 4);
        return c != null && c.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) < y;
    }

    private BlockState known(BlockPos p) {
        LevelChunk c = chunk(p.getX() >> 4, p.getZ() >> 4);
        return c == null ? null : c.getBlockState(p);
    }

    private BlockState state(BlockPos p) {
        BlockState s = known(p);
        if (s != null) return s;
        unloaded = true;
        return Blocks.AIR.defaultBlockState();
    }

    private LevelChunk chunk(int x, int z) {
        if (chunk == null || chunk.getPos().x != x || chunk.getPos().z != z) {
            LevelChunk c = level.getChunkSource().getChunkNow(x, z);
            if (c == null) return null;
            chunk = c;
        }
        return chunk;
    }
}
