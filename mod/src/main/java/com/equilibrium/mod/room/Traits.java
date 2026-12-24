package com.equilibrium.mod.room;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** What a block state means for rooms and fires, worked out once per state: one scan asks tens of thousands of times. Server thread only. */
public final class Traits {
    private static final Direction[] ALL = Direction.values();
    private static final Reference2ObjectOpenHashMap<BlockState, Traits> KNOWN = new Reference2ObjectOpenHashMap<>();

    private final BlockState state;
    final Material material;
    /** 1 / u */
    final double resistance;
    /** Stops air whatever its shape. */
    final boolean airtight;
    final boolean fluid;
    /** Has an "open" property: a door, gate, trapdoor or shutter. */
    final boolean door, open;
    /** Its shape depends on the place, like a shulker box, so its faces have to be asked for every time. */
    final boolean dynamic;
    /** One bit per full face, by {@link Direction#ordinal}. */
    final byte faces;
    /** The kind of source, burning or not, or null. */
    final HeatSource source;
    final boolean burning;

    private Traits(BlockState s) {
        state = s;
        material = Materials.find(s);
        resistance = 1 / material.u();
        airtight = material.airtight() || Materials.listedAirtight(s);
        fluid = !s.getFluidState().isEmpty();
        String o = property(s, "open");
        door = o != null;
        open = "true".equals(o);
        dynamic = s.getBlock().hasDynamicShape();
        int all = 0;
        if (!dynamic) for (Direction d : ALL) if (s.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, d)) all |= 1 << d.ordinal();
        faces = (byte) all;
        source = HeatSources.find(s);
        String fire = property(s, "lit", "heat");
        burning = fire == null || !fire.equals("false") && !fire.equals("off");
    }

    public static Traits of(BlockState s) {
        Traits t = KNOWN.get(s);
        if (t == null) KNOWN.put(s, t = new Traits(s));
        return t;
    }

    /** After data packs or tags have changed. */
    static void forget() { KNOWN.clear(); }

    /** By name, because pack mods bring their own properties, and the game compares those by identity. Null if there is none. */
    private static String property(BlockState s, String... names) {
        for (Property<?> p : s.getProperties()) for (String n : names) if (p.getName().equals(n)) return s.getValue(p).toString().toLowerCase(Locale.ROOT);
        return null;
    }

    /** Whether that side is a full face. */
    boolean sturdy(ServerLevel level, int x, int y, int z, int side) {
        return dynamic ? state.isFaceSturdy(level, new BlockPos(x, y, z), ALL[side]) : (faces >> side & 1) != 0;
    }

    /** Whether air cannot get in on that side. */
    boolean stops(ServerLevel level, int x, int y, int z, int side) { return airtight || sturdy(level, x, y, z, side); }

    /** A source that is on right now. */
    public boolean warms() { return source != null && !source.cools() && burning; }

    /** Whether a scan would see no difference between two blocks at the same place. Doors that open and fires that go out are none. */
    static boolean same(ServerLevel level, BlockPos pos, Traits a, Traits b) {
        if (a.source != b.source || a.fluid != b.fluid || a.airtight != b.airtight) return false;
        boolean solid = a.airtight;
        if (!solid) for (int d = 0; d < ALL.length; d++) {
            boolean face = a.sturdy(level, pos.getX(), pos.getY(), pos.getZ(), d);
            if (face != b.sturdy(level, pos.getX(), pos.getY(), pos.getZ(), d)) return false;
            solid |= face;
        }
        return !solid || a.door == b.door && a.material.equals(b.material);
    }
}
