package com.equilibrium.mod.room;

import com.equilibrium.mod.room.RoomScan.Source;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;

/** The fast code against the plain code it replaced. Everything returns null if they agree, else what differs. */
public final class Compare {
    private Compare() {}

    /** The scan from one position. */
    public static String scan(ServerLevel level, BlockPos at) {
        RoomScan fast = RoomScan.of(level, at);
        ReferenceScan plain = ReferenceScan.of(level, at);
        String where = " from " + at.toShortString() + " (" + plain.kind() + ")";
        if (fast.kind() != plain.kind()) return "kind " + fast.kind() + where;
        if (!new LongOpenHashSet(fast.cells()).equals(plain.cells()) || fast.cells().size() != plain.cells().size()) return "cells " + fast.cells().size() + ", expected " + plain.cells().size() + where;
        if (fast.kind() != RoomScan.Kind.ROOM) return null;
        if (!close(fast.shape(), plain.shape())) return "shape " + fast.shape() + ", expected " + plain.shape() + where;
        if (!fast.links().equals(plain.links())) return "links" + where;
        if (!fast.doors().equals(plain.doors())) return "doors " + fast.doors() + ", expected " + plain.doors() + where;
        if (!sources(fast.sources()).equals(sources(plain.sources()))) return "sources " + sources(fast.sources()) + ", expected " + sources(plain.sources()) + where;
        for (long c : fast.cells()) for (Direction d : Direction.values()) {
            BlockPos p = BlockPos.of(c).relative(d);
            if (fast.hasSource(p.asLong()) != plain.hasSource(p)) return "source at " + p.toShortString() + where;
        }
        return null;
    }

    /** Sums may differ in the last digits. */
    private static boolean close(RoomShape a, RoomShape b) {
        return a.cells() == b.cells() && a.faces() == b.faces() && a.ground() == b.ground() && a.openings() == b.openings()
                && Math.abs(a.heat() - b.heat()) < 1e-6 && Math.abs(a.wallOut() - b.wallOut()) < 1e-6;
    }

    private static List<String> sources(List<Source> all) { return all.stream().map(s -> s.type().id() + " " + s.blocks()).toList(); }

    /** Solid blocks above. */
    public static String cover(ServerLevel level, BlockPos at) {
        int fast;
        try (BlockReader read = BlockReader.open(level)) { fast = read.cover(at.getX(), at.getY(), at.getZ()); }
        int plain = ReferenceScan.cover(level, at);
        return fast == plain ? null : "cover " + fast + ", expected " + plain + " at " + at.toShortString();
    }

    /** The warmth of the nearest fire, as it was first written. */
    public static double fireWarmth(ServerPlayer p, Room room) {
        ServerLevel level = p.serverLevel();
        Rooms rooms = Rooms.of(level);
        Vec3 at = p.getBoundingBox().getCenter();
        double nearest = 5;
        BlockPos o = BlockPos.containing(at);
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-4, -2, -4), o.offset(4, 2, 4))) {
            BlockState s = level.getBlockState(q);
            HeatSource h = HeatSources.find(s);
            if (h == null || h.cools() || !burning(s)) continue;
            if (room != null ? !room.scan().hasSource(q.asLong()) : rooms.at(q) != null) continue;
            nearest = Math.min(nearest, Math.sqrt(q.distToCenterSqr(at)));
        }
        return 12 * Math.min(1, (5 - nearest) / 4);
    }

    /** What is remembered about a block state. */
    public static String traits(ServerLevel level, BlockPos at, BlockState s) {
        Traits t = Traits.of(s);
        for (Direction d : Direction.values()) if (t.sturdy(level, at.getX(), at.getY(), at.getZ(), d.ordinal()) != s.isFaceSturdy(level, at, d)) return "face " + d + " of " + s;
        if (t.burning != burning(s)) return "burning " + s;
        if (t.source != HeatSources.find(s)) return "source " + s;
        if (t.material != Materials.find(s) || t.airtight != (Materials.find(s).airtight() || Materials.listedAirtight(s))) return "material " + s;
        if (t.fluid == s.getFluidState().isEmpty()) return "fluid " + s;
        if (t.door != (open(s) != null) || t.open != "true".equals(open(s))) return "door " + s;
        return null;
    }

    /** Whether swapping two blocks matters to a scan. */
    public static String same(ServerLevel level, BlockPos at, BlockState a, BlockState b) {
        return Traits.same(level, at, Traits.of(a), Traits.of(b)) == plainSame(level, at, a, b) ? null : "swapping " + a + " for " + b;
    }

    private static boolean plainSame(ServerLevel level, BlockPos pos, BlockState a, BlockState b) {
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

    private static boolean burning(BlockState s) {
        for (Property<?> p : s.getProperties()) if (p.getName().equals("lit") || p.getName().equals("heat")) {
            String v = s.getValue(p).toString().toLowerCase(Locale.ROOT);
            return !v.equals("false") && !v.equals("off");
        }
        return true;
    }

    private static String open(BlockState s) {
        for (Property<?> p : s.getProperties()) if (p.getName().equals("open")) return s.getValue(p).toString().toLowerCase(Locale.ROOT);
        return null;
    }
}
