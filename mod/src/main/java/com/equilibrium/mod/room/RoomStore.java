package com.equilibrium.mod.room;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

/**
 * The wall temperatures of rooms nobody is in, saved with the level. A room is recognised by up to 16 of its cells, so rebuilding, splitting
 * and joining rooms keeps their heat.
 */
public final class RoomStore extends SavedData {
    public static final int MAX = 2000;
    private static final int VERSION = 1, SAMPLES = 16;
    private static final double COLDEST = -200, HOTTEST = 2000;

    private static final class Entry {
        final LongOpenHashSet samples;
        /** Cells its samples stand for. */
        double cells;
        final double walls;
        final long time;

        Entry(long[] samples, double cells, double walls, long time) {
            this.samples = new LongOpenHashSet(samples);
            this.cells = cells;
            this.walls = walls;
            this.time = time;
        }
    }

    private final Set<Entry> entries = Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    private final Long2ObjectOpenHashMap<Entry> bySample = new Long2ObjectOpenHashMap<>();
    /** Rooms in use, saved along with the others. */
    private Supplier<? extends Collection<Room>> live = List::of;

    public RoomStore() {}

    public static RoomStore of(ServerLevel level) { return of(level.getDataStorage()); }

    public static RoomStore of(DimensionDataStorage files) {
        return files.computeIfAbsent(new SavedData.Factory<>(RoomStore::new, RoomStore::load, null), "equilibrium_rooms");
    }

    void setLive(Supplier<? extends Collection<Room>> rooms) { live = rooms; }

    /** The heat of rooms in use changes all the time. */
    @Override public boolean isDirty() { return super.isDirty() || !live.get().isEmpty(); }

    public int size() { return entries.size(); }

    /** Puts a room away. */
    public void save(Room r) {
        add(entry(r));
        while (entries.size() > MAX) remove(Collections.min(entries, Comparator.comparingLong(e -> e.time)));
        setDirty();
    }

    /**
     * The room for a scan: the heat of the rooms it overlaps, by the cells they share, which is then gone from the store.
     *
     * @param settled wall temperature for cells no room knew
     */
    public Room restore(RoomScan scan, double settled, long now) {
        Map<Entry, Integer> shared = new HashMap<>();
        for (LongIterator i = scan.cells().iterator(); i.hasNext(); ) {
            long cell = i.nextLong();
            Entry e = bySample.remove(cell);
            if (e != null) shared.merge(e, 1, Integer::sum);
        }
        double cells = 0, heat = 0, most = 0, perSample = 0;
        long time = now;
        for (var s : shared.entrySet()) {
            Entry e = s.getKey();
            double part = e.cells * s.getValue() / e.samples.size();
            perSample = Math.max(perSample, e.cells / e.samples.size());
            cells += part;
            heat += part * e.walls;
            if (part > most) { most = part; time = e.time; }
            e.cells -= part;
            e.samples.removeIf(scan.cells()::contains);
            if (e.samples.isEmpty()) entries.remove(e);
        }
        if (!shared.isEmpty()) setDirty();
        // the samples count cells only to within one sample, so a difference that small is no new space
        double fresh = cells == 0 ? 1 : Math.max(0, scan.shape().cells() - cells - perSample);
        return new Room(scan, (heat + fresh * settled) / (cells + fresh), Math.min(time, now));
    }

    private static Entry entry(Room r) {
        long[] all = r.scan().cells().toLongArray();
        Arrays.sort(all);
        int n = Math.min(SAMPLES, all.length);
        long[] samples = new long[n];
        for (int i = 0; i < n; i++) samples[i] = all[(int) ((i + 0.5) * all.length / n)];
        return new Entry(samples, all.length, r.walls(), r.time());
    }

    private void add(Entry e) {
        entries.add(e);
        for (long s : e.samples.toLongArray()) {
            Entry old = bySample.put(s, e);
            if (old == null || old == e) continue;
            old.cells -= old.cells / old.samples.size();
            old.samples.remove(s);
            if (old.samples.isEmpty()) entries.remove(old);
        }
    }

    private void remove(Entry e) {
        entries.remove(e);
        for (long s : e.samples.toLongArray()) bySample.remove(s);
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Entry e : entries) list.add(write(e));
        for (Room r : live.get()) list.add(write(entry(r)));
        tag.putInt("version", VERSION);
        tag.put("rooms", list);
        return tag;
    }

    private static CompoundTag write(Entry e) {
        CompoundTag t = new CompoundTag();
        t.putLongArray("cells", e.samples.toLongArray());
        t.putDouble("size", e.cells);
        t.putDouble("walls", e.walls);
        t.putLong("time", e.time);
        return t;
    }

    public static RoomStore load(CompoundTag tag, HolderLookup.Provider registries) {
        RoomStore s = new RoomStore();
        ListTag list = tag.getList("rooms", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            long[] cells = t.getLongArray("cells");
            double walls = t.getDouble("walls"), size = t.getDouble("size");
            // written this way round, NaN fails too
            if (cells.length > 0 && size > 0 && size <= RoomScan.MAX_CELLS && walls >= COLDEST && walls <= HOTTEST) s.add(new Entry(cells, size, walls, t.getLong("time")));
        }
        return s;
    }
}
