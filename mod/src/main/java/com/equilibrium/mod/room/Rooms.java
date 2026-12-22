package com.equilibrium.mod.room;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
        final Room room;
        final LongOpenHashSet sections;
        final long scanned;
        long used, lookedBehindDoors = Long.MIN_VALUE;
        boolean changed;

        Live(Room room, LongOpenHashSet sections, long now) {
            this.room = room;
            this.sections = sections;
            scanned = used = now;
        }
    }

    private static final class Seen {
        Live last;
        /** No scan for this player before that time. */
        long wait;
    }

    private final ServerLevel level;
    private final RoomStore store;
    private final Set<Live> live = Collections.newSetFromMap(new IdentityHashMap<>());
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

    private Room at(long pos) {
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
        RoomScan s = scan(eye);
        if (s == null) return l != null ? l : beside(eye, seen.last);
        switch (s.kind()) {
            case ROOM -> { return add(s, now); }
            case OPEN_SPACE -> seen.wait = now + CAVE;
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
        if (!s.cells().isEmpty()) {                         // else it ended at the first block, which costs nothing
            lastScan = now;
            scans++;
        }
        return s;
    }

    /** Keeps the rooms next door going and has the unknown ones behind doors looked at. */
    private void neighbours(Live l, long now) {
        boolean look = l.lookedBehindDoors == Long.MIN_VALUE || now - l.lookedBehindDoors >= UNUSED;
        if (look) l.lookedBehindDoors = now;
        for (RoomScan.Door d : l.room.scan().doors()) {
            if (d.outdoors()) continue;
            Live other = cells.get(d.beyond());
            if (other == null ? look : other.changed && now - other.scanned >= CHANGED) behindDoors.add(d.beyond());
            keep(other, l, now);
        }
        for (RoomScan.Link k : l.room.scan().links()) keep(cells.get(k.beyond()), l, now);
    }

    private void keep(Live other, Live from, long now) {
        if (other == null || other == from) return;
        other.used = now;
        advance(other, now);
    }

    private void advance(Live l, long now) { if (now - l.room.time() >= SECOND) l.room.advance(level, now, this::at); }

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
                    else if (old != null && (s.kind() == RoomScan.Kind.OPEN_SPACE || s.kind() == RoomScan.Kind.OUTDOORS)) drop(old);
                }
            }
        }
        if (now % SECOND == 0) for (Live l : List.copyOf(live)) if (now - l.used > UNUSED) drop(l);
    }

    /** Takes the heat of the rooms it replaces. */
    private Live add(RoomScan s, long now) {
        Set<Live> old = Collections.newSetFromMap(new IdentityHashMap<>());
        for (LongIterator i = s.cells().iterator(); i.hasNext(); ) {
            Live o = cells.get(i.nextLong());
            if (o != null) old.add(o);
        }
        for (Live o : old) drop(o);
        Live l = new Live(store.restore(s, Room.settled(level, s), now), sections(s), now);
        live.add(l);
        for (LongIterator i = s.cells().iterator(); i.hasNext(); ) cells.put(i.nextLong(), l);
        for (LongIterator i = l.sections.iterator(); i.hasNext(); ) sections.addTo(i.nextLong(), 1);
        l.room.advance(level, now, this::at);
        return l;
    }

    /** Puts a room into the store as it was last seen: its chunks may be gone by now, and it catches up when it is used again. */
    private void drop(Live l) {
        live.remove(l);
        for (LongIterator i = l.room.scan().cells().iterator(); i.hasNext(); ) cells.remove(i.nextLong(), l);
        for (LongIterator i = l.sections.iterator(); i.hasNext(); ) {
            long k = i.nextLong();
            if (sections.addTo(k, -1) <= 1) sections.remove(k);
        }
        store.save(l.room);
    }

    /** Puts all rooms into the store. */
    public void forget() { for (Live l : List.copyOf(live)) drop(l); }

    private static LongOpenHashSet sections(RoomScan s) {
        LongOpenHashSet all = new LongOpenHashSet();
        for (LongIterator i = s.cells().iterator(); i.hasNext(); ) {
            long c = i.nextLong();
            int x = BlockPos.getX(c), y = BlockPos.getY(c), z = BlockPos.getZ(c);
            for (int sx = x - REACH >> 4; sx <= x + REACH >> 4; sx++) for (int sy = y - REACH >> 4; sy <= y + REACH >> 4; sy++) for (int sz = z - REACH >> 4; sz <= z + REACH >> 4; sz++)
                all.add(SectionPos.asLong(sx, sy, sz));
        }
        return all;
    }

    // ---- changed blocks ----

    /** Called for every block that changes on the server, so the usual answer has to be quick. */
    public static void changed(ServerLevel level, BlockPos pos, BlockState old, BlockState now) {
        if (LEVELS.isEmpty()) return;
        Rooms r = LEVELS.get(level);
        if (r == null || !r.sections.containsKey(SectionPos.asLong(pos)) || same(level, pos, old, now)) return;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        for (int dx = -REACH; dx <= REACH; dx++) for (int dy = -REACH + Math.abs(dx); dy <= REACH - Math.abs(dx); dy++) {
            int left = REACH - Math.abs(dx) - Math.abs(dy);
            for (int dz = -left; dz <= left; dz++) {
                Live l = r.cells.get(BlockPos.asLong(x + dx, y + dy, z + dz));
                if (l != null) l.changed = true;
            }
        }
    }

    /** Whether a scan would see no difference. Doors that open and fires that go out are none. */
    private static boolean same(ServerLevel level, BlockPos pos, BlockState a, BlockState b) {
        if (HeatSources.of(a) != HeatSources.of(b) || a.getFluidState().isEmpty() != b.getFluidState().isEmpty()) return false;
        boolean airtight = Materials.airtight(a);
        if (airtight != Materials.airtight(b)) return false;
        boolean solid = airtight;
        if (!airtight) for (Direction d : Direction.values()) {
            boolean face = a.isFaceSturdy(level, pos, d);
            if (face != b.isFaceSturdy(level, pos, d)) return false;
            solid |= face;
        }
        return !solid || Materials.of(a).equals(Materials.of(b)) && Doors.canOpen(a) == Doors.canOpen(b);
    }
}
