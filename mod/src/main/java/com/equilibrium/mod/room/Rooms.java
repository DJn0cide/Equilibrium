package com.equilibrium.mod.room;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The rooms in use in a level: finds the one a player is in, watches it for changed blocks and puts it into the {@link RoomStore} when nobody
 * needs it any more. All limits are here: one scan per tick on the whole server, a changed room every 2 seconds, a player in a cave every 5.
 */
public final class Rooms {
    private static final int SECOND = 20, CHANGED = 2 * SECOND, CAVE = 5 * SECOND, UNUSED = 60 * SECOND;
    /** A wall is up to 3 blocks thick and the space behind it matters too. */
    private static final int REACH = 4;

    private static final Map<ServerLevel, Rooms> LEVELS = new IdentityHashMap<>();
    private static long lastScan = -1;
    private static long scans;

    private static final class Live {
        final RoomScan scan;
        Room room;
        final long[] sections;
        final long scanned;
        long used, lookedBehindDoors = Long.MIN_VALUE;
        boolean changed;
        /** From behind a door, no scan of a changed room before that time. */
        long retry;
        /** The known rooms behind the walls, as of that version of the room list. */
        Live[] behindWalls;
        long version = -1;

        Live(RoomScan scan, long now) {
            this.scan = scan;
            sections = sections(scan);
            scanned = used = now;
            retry = now + CHANGED;
        }
    }

    private static final class Seen {
        Live last;
        /** No scan for this player before that time. */
        long wait;
        /** The open space they were in when last scanned; each player keeps one. */
        Cave cave;
    }

    /** An open space somebody was in. While they stay in the part we saw and nothing around it changes, it needs no new scan. */
    private static final class Cave {
        final long[] cells;
        final long seen;
        /** Changes above matter however high they are: they may open the sky. */
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        Cave(RoomScan s, long now) {
            cells = s.cells;
            seen = now;
            for (long c : cells) {
                int x = BlockPos.getX(c), y = BlockPos.getY(c), z = BlockPos.getZ(c);
                minX = Math.min(minX, x - REACH);
                maxX = Math.max(maxX, x + REACH);
                minY = Math.min(minY, y - REACH);
                minZ = Math.min(minZ, z - REACH);
                maxZ = Math.max(maxZ, z + REACH);
            }
        }

        boolean near(BlockPos p) { return p.getX() >= minX && p.getX() <= maxX && p.getZ() >= minZ && p.getZ() <= maxZ && p.getY() >= minY; }

        boolean holds(long pos) {
            for (long c : cells) if (c == pos) return true;
            return false;
        }
    }

    private final ServerLevel level;
    private final RoomStore store;
    private final ReferenceOpenHashSet<Live> live = new ReferenceOpenHashSet<>();
    /** Goes up whenever a room comes or goes. */
    private long version;
    /** Those that nothing has changed in. */
    private final List<Cave> caves = new ArrayList<>();
    private final Long2ObjectOpenHashMap<Live> cells = new Long2ObjectOpenHashMap<>();
    /** How many rooms a change in this section could touch. */
    private final Long2IntOpenHashMap sections = new Long2IntOpenHashMap();
    private final Map<ServerPlayer, Seen> players = new WeakHashMap<>();
    private final LongLinkedOpenHashSet behindDoors = new LongLinkedOpenHashSet();

    private Rooms(ServerLevel level) {
        this.level = level;
        store = RoomStore.of(level);
        store.setLive(this::inUse);
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            Rooms r = LEVELS.get(level);
            if (r != null) r.tick();
        });
        ServerWorldEvents.UNLOAD.register((server, level) -> {
            LEVELS.remove(level);                           // the store has saved the rooms in use along with the level
            lastScan = -1;
        });
    }

    public static Rooms of(ServerLevel level) { return LEVELS.computeIfAbsent(level, Rooms::new); }

    /** All scans since the game started. */
    public static long scans() { return scans; }

    private Collection<Room> inUse() {
        List<Room> all = new ArrayList<>(live.size());
        for (Live l : live) all.add(l.room);
        return all;
    }

    /** The known room at a position, or null. Never looks for one. */
    public Room at(BlockPos pos) { return at(pos.asLong()); }

    public Room at(long pos) {
        Live l = cells.get(pos);
        return l == null ? null : l.room;
    }

    /** The room a player's head is in, up to date to the second; null outdoors, in caves and until its turn to be scanned has come. */
    public Room at(ServerPlayer p) {
        BlockPos eye = BlockPos.containing(p.getEyePosition());
        long now = level.getGameTime();
        Seen seen = players.computeIfAbsent(p, x -> new Seen());
        Live l = RoomScan.openToSky(level, eye) ? null : find(eye, seen, now);
        seen.last = l;
        if (l == null) return null;
        l.used = now;
        neighbours(l, now);
        advance(l, now);
        return l.room;
    }

    private Live find(BlockPos eye, Seen seen, long now) {
        Live l = cells.get(eye.asLong());
        if (l != null && (!l.changed || now - l.scanned < CHANGED)) return l;
        if (now < seen.wait) return l != null ? l : beside(eye, seen.last);
        if (l == null && inKnownCave(eye)) {
            seen.wait = now + CAVE;
            return null;
        }
        RoomScan s = scan(eye);
        if (s == null) return l != null ? l : beside(eye, seen.last);
        switch (s.kind()) {
            case ROOM -> { return add(s, now); }
            case OPEN_SPACE -> {
                seen.wait = now + CAVE;
                caves.remove(seen.cave);
                caves.add(seen.cave = new Cave(s, now));
            }
            case UNLOADED -> { seen.wait = now + CHANGED; return l != null ? l : beside(eye, seen.last); }
            case BLOCKED -> { return l != null ? l : beside(eye, seen.last); }
            case OUTDOORS -> {}
        }
        if (l != null) drop(l);
        return null;
    }

    /** The last room if it is right next to this position: heads pass through doors, beds and water. */
    private Live beside(BlockPos eye, Live last) {
        if (last == null || !live.contains(last)) return null;
        for (BlockPos p : BlockPos.betweenClosed(eye.offset(-1, -1, -1), eye.offset(1, 1, 1))) if (cells.get(p.asLong()) == last) return last;
        return null;
    }

    /** Null if another scan was made in this tick. */
    private RoomScan scan(BlockPos pos) {
        long now = level.getGameTime();                      // the same in all dimensions
        if (now == lastScan) return null;
        RoomScan s = RoomScan.of(level, pos);
        if (s.cells.length > 0) {                           // else it ended at the first block, which costs nothing
            lastScan = now;
            scans++;
        }
        return s;
    }

    /** Keeps the rooms next door going and has the unknown ones behind doors looked at. */
    private void neighbours(Live l, long now) {
        boolean look = l.lookedBehindDoors == Long.MIN_VALUE || now - l.lookedBehindDoors >= UNUSED;
        if (look) l.lookedBehindDoors = now;
        for (RoomScan.Door d : l.scan.doors()) {
            if (d.outdoors()) continue;
            Live other = cells.get(d.beyond());
            if (other == null ? look : other.changed && now >= other.retry) behindDoors.add(d.beyond());
            keep(other, l, now);
        }
        if (l.version != version) {
            ReferenceLinkedOpenHashSet<Live> behind = new ReferenceLinkedOpenHashSet<>();             // in the order of the walls, the same in every run
            for (RoomScan.Link k : l.scan.links()) {
                Live other = cells.get(k.beyond());
                if (other != null && other != l) behind.add(other);
            }
            l.behindWalls = behind.toArray(new Live[0]);
            l.version = version;
        }
        for (Live other : l.behindWalls) keep(other, l, now);
    }

    private void keep(Live other, Live from, long now) {
        if (other == null || other == from) return;
        other.used = now;
        advance(other, now);
    }

    private void advance(Live l, long now) { if (now - l.room.time() >= SECOND) l.room.advance(level, now, this::at, version); }

    /** Once per game tick. */
    public void tick() {
        long now = level.getGameTime();
        if (!behindDoors.isEmpty()) {
            long pos = behindDoors.firstLong();
            Live old = cells.get(pos);
            if (old != null && !old.changed) behindDoors.removeFirstLong();
            else {
                RoomScan s = scan(BlockPos.of(pos));
                if (s != null) {
                    behindDoors.removeFirstLong();
                    if (s.kind() == RoomScan.Kind.ROOM) add(s, now);
                    else if (old != null) {
                        if (s.kind() == RoomScan.Kind.OPEN_SPACE || s.kind() == RoomScan.Kind.OUTDOORS) drop(old);
                        else old.retry = now + CAVE;            // reaches unloaded chunks
                    }
                }
            }
        }
        if (now % SECOND != 0) return;
        List<Live> unused = null;
        for (Live l : live) if (now - l.used > UNUSED) (unused == null ? unused = new ArrayList<>() : unused).add(l);
        if (unused != null) for (Live l : unused) drop(l);
        if (!caves.isEmpty()) caves.removeIf(c -> now - c.seen > UNUSED);
    }

    /** Takes the heat of the rooms it replaces. */
    private Live add(RoomScan s, long now) {
        Live l = new Live(s, now), last = null;
        ReferenceLinkedOpenHashSet<Live> old = new ReferenceLinkedOpenHashSet<>();
        cells.ensureCapacity(cells.size() + s.cells.length);
        for (long c : s.cells) {
            Live o = cells.put(c, l);
            if (o != null && o != last) old.add(last = o);
        }
        for (Live o : old) drop(o);
        l.room = store.restore(s, Room.settled(level, s), now);
        live.add(l);
        for (long k : l.sections) sections.addTo(k, 1);
        version++;
        l.room.advance(level, now, this::at, version);
        return l;
    }

    /** Puts a room into the store as it was last seen: its chunks may be gone by now, and it catches up when it is used again. */
    private void drop(Live l) {
        live.remove(l);
        for (long c : l.scan.cells) cells.remove(c, l);                  // a room that replaces it has taken over most of them
        for (long k : l.sections) if (sections.addTo(k, -1) <= 1) sections.remove(k);
        version++;
        store.save(l.room);
    }

    /** Puts all rooms into the store. */
    public void forget() {
        for (Live l : List.copyOf(live)) drop(l);
        caves.clear();
    }

    /** The sections in which a change could touch the room. */
    private static long[] sections(RoomScan s) {
        LongOpenHashSet all = new LongOpenHashSet();
        long last = 0;
        for (long c : s.cells) {
            int x = BlockPos.getX(c), y = BlockPos.getY(c), z = BlockPos.getZ(c);
            int x0 = x - REACH >> 4, x1 = x + REACH >> 4, y0 = y - REACH >> 4, y1 = y + REACH >> 4, z0 = z - REACH >> 4, z1 = z + REACH >> 4;
            // cells come in the order they were found, so most are in the same sections as the one before
            long same = SectionPos.asLong(x0, y0, z0) * 8 + (x1 - x0) * 4 + (y1 - y0) * 2 + (z1 - z0);
            if (same == last && !all.isEmpty()) continue;
            last = same;
            for (int sx = x0; sx <= x1; sx++) for (int sy = y0; sy <= y1; sy++) for (int sz = z0; sz <= z1; sz++) all.add(SectionPos.asLong(sx, sy, sz));
        }
        return all.toLongArray();
    }

    // ---- changed blocks ----

    /** Called for every block that changes on the server, so the usual answer has to be quick. */
    public static void changed(ServerLevel level, BlockPos pos, BlockState old, BlockState now) {
        if (LEVELS.isEmpty()) return;
        Rooms r = LEVELS.get(level);
        if (r == null) return;
        boolean room = r.sections.containsKey(SectionPos.asLong(pos)), cave = !r.caves.isEmpty() && r.nearCave(pos);
        if (!room && !cave || Traits.same(level, pos, Traits.of(old), Traits.of(now))) return;
        if (cave) r.caves.removeIf(c -> c.near(pos));
        if (!room) return;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        for (int dx = -REACH; dx <= REACH; dx++) for (int dy = -REACH + Math.abs(dx); dy <= REACH - Math.abs(dx); dy++) {
            int left = REACH - Math.abs(dx) - Math.abs(dy);
            for (int dz = -left; dz <= left; dz++) {
                Live l = r.cells.get(BlockPos.asLong(x + dx, y + dy, z + dz));
                if (l != null) l.changed = true;
            }
        }
    }

    private boolean inKnownCave(BlockPos pos) {
        for (Cave c : caves) if (c.near(pos) && c.holds(pos.asLong())) return true;
        return false;
    }

    private boolean nearCave(BlockPos pos) {
        for (int i = 0; i < caves.size(); i++) if (caves.get(i).near(pos)) return true;
        return false;
    }
}
