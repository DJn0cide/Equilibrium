package com.equilibrium.mod.room;

import com.equilibrium.core.Pull;
import com.equilibrium.core.RoomHeat;
import com.equilibrium.core.RoomHeat.Conditions;
import com.equilibrium.mod.ModRules;
import com.equilibrium.mod.climate.Climates;
import com.equilibrium.mod.climate.Outdoors;
import it.unimi.dsi.fastutil.objects.Reference2DoubleLinkedOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** A room and the heat in its walls. Doors and fires are read when it is advanced, so using them needs no new scan. */
public final class Room {
    private static final double TICKS_PER_HOUR = 1000, MAX_HOURS = 72;

    private final RoomScan scan;
    private double walls, air, outside;
    private long time;
    private boolean heats, cools;
    private Behind behind;
    private long behindVersion;

    /** @param time game time the wall temperature belongs to */
    public Room(RoomScan scan, double walls, long time) {
        this.scan = scan;
        this.walls = air = outside = walls;
        this.time = time;
    }

    public RoomScan scan() { return scan; }

    public double walls() { return walls; }

    public void setWalls(double v) { walls = v; }

    /** Air at the last {@link #advance}. */
    public double air() { return air; }

    /** Air outdoors at the last {@link #advance}. */
    public double outside() { return outside; }

    public long time() { return time; }

    /**
     * Brings the room to a game time. More than an hour is caught up in hourly steps, 72 at most, in dry weather and without stoves,
     * which burn out alone.
     *
     * @param known the room at a position, or null
     */
    public void advance(ServerLevel level, long now, LongFunction<Room> known) {
        behind = null;
        advance(level, now, known, 0);
    }

    /** @param version changes whenever {@code known} may give other answers than before */
    void advance(ServerLevel level, long now, LongFunction<Room> known, long version) {
        if (behind == null || behindVersion != version) {
            behind = behind(known);
            behindVersion = version;
        }
        double speed = ModRules.room(level), hours = Math.clamp((now - time) / TICKS_PER_HOUR, 0, MAX_HOURS);
        time = now;
        Outdoors o = Outdoors.at(level, scan.start());
        Around a = around(level, known, behind);
        heats = cools = false;
        for (RoomScan.Source s : a.burning) if (s.type().cools()) cools = true; else heats = true;
        int faces = scan.shape().faces();
        Conditions c = conditions(a, o, true);
        if (hours <= 1) walls = RoomHeat.walls(faces, scan.shape().heat(), walls, c, hours * speed);
        else {
            int steps = (int) Math.ceil(hours);
            double step = hours / steps;
            boolean days = Climates.hasDayCycle(level);
            for (int i = 0; i < steps; i++) walls = RoomHeat.walls(faces, scan.shape().heat(), walls, conditions(a, o.earlier(hours - (i + 0.5) * step, days), false), step * speed);
        }
        air = RoomHeat.air(faces, walls, c);
        outside = o.air(0);
    }

    /** Wall temperature of a room nobody heats, at the climate's mean. */
    static double settled(ServerLevel level, RoomScan scan) {
        Outdoors o = Outdoors.at(level, scan.start());
        double mean = o.climate().temperature(), rock = o.rock();
        Around a = new Room(scan, 0, 0).around(level, p -> null, null);
        return RoomHeat.settled(scan.shape().faces(), new Conditions(a.openings(mean, rock), a.losses(mean, mean, rock, scan.shape()), List.of(), List.of()), mean);
    }

    /**
     * What surrounds the room right now, before temperatures: pulls toward known rooms, and strengths toward spaces under a roof
     * ({@code covered} = strength times cover, which decides between outdoor air and rock).
     */
    private record Around(Pull openRooms, double open, double openCovered, Pull lossRooms, double loss, double lossCovered, double sunnyLoss, List<RoomScan.Source> burning) {
        Pull openings(double out, double rock) { return openRooms.plus(new Pull(open, open * out + openCovered * (rock - out))); }

        Pull losses(double out, double sunny, double rock, RoomShape shape) {
            return lossRooms.plus(new Pull(loss, loss * out + lossCovered * (rock - out))).plus(Pull.to(sunnyLoss, sunny)).plus(Pull.to(RoomHeat.GROUND * shape.ground(), rock));
        }
    }

    /** What the {@link RoomScan.Link}s lead to: walls to known rooms added up per room, and the strength toward everything else. A large house has hundreds. */
    private record Behind(Room[] rooms, double[] u, double loss, double lossCovered) {}

    private Behind behind(LongFunction<Room> known) {
        Reference2DoubleLinkedOpenHashMap<Room> rooms = new Reference2DoubleLinkedOpenHashMap<>();
        double loss = 0, lossCovered = 0;
        for (RoomScan.Link l : scan.links()) {
            Room other = known.apply(l.beyond());
            if (other != null && other != this) { rooms.addTo(other, l.u()); continue; }
            double k = l.u() * sheltered(l.cover());
            loss += k;
            lossCovered += k * l.cover();
        }
        return new Behind(rooms.keySet().toArray(new Room[0]), rooms.values().toDoubleArray(), loss, lossCovered);
    }

    private Around around(ServerLevel level, LongFunction<Room> known, Behind b) {
        if (b == null) b = behind(known);
        Pull openRooms = Pull.NONE, lossRooms = Pull.NONE;
        double open = RoomHeat.OPENING * scan.shape().openings(), openCovered = 0, loss = b.loss, lossCovered = b.lossCovered, sunny = scan.shape().wallOut();
        for (int i = 0; i < b.rooms.length; i++) lossRooms = lossRooms.plus(Pull.to(b.u[i], b.rooms[i].air));
        for (RoomScan.Door d : scan.doors()) {
            BlockState s = loaded(level, d.pos());
            boolean isOpen = s != null && Doors.isOpen(s);
            Room other = d.outdoors() ? null : known.apply(d.beyond());
            if (other != null && other != this) {
                if (isOpen) openRooms = openRooms.plus(Pull.to(RoomHeat.OPENING, other.air));
                else lossRooms = lossRooms.plus(Pull.to(d.u(), other.air));
            } else if (isOpen) { open += RoomHeat.OPENING; openCovered += RoomHeat.OPENING * d.cover(); }
            else if (d.outdoors()) sunny += d.u();
            else { double k = d.u() * sheltered(d.cover()); loss += k; lossCovered += k * d.cover(); }
        }
        List<RoomScan.Source> burning = new ArrayList<>();
        for (RoomScan.Source s : scan.sources()) if (burns(level, s)) burning.add(s);
        return new Around(openRooms, open, openCovered, lossRooms, loss, lossCovered, sunny, burning);
    }

    /** A loft keeps some heat; a cave or the Nether does not. */
    private static double sheltered(double cover) { return cover < 1 ? RoomHeat.SHELTERED : 1; }

    private Conditions conditions(Around a, Outdoors o, boolean someoneHere) {
        double out = o.air(0), rock = o.rock();
        List<Pull> fires = new ArrayList<>(), coolers = new ArrayList<>();
        for (RoomScan.Source s : a.burning) {
            HeatSource t = s.type();
            if (t.fuelled() && !someoneHere) continue;
            (t.cools() ? coolers : fires).add(Pull.to(t.k(), t.temperature().orElseGet(() -> RoomHeat.water(o.climate().yearlyMean(), o.humidity()))));
        }
        return new Conditions(a.openings(out, rock), a.losses(out, out + o.sunOnWalls(), rock, scan.shape()), fires, coolers);
    }

    public int openDoors(ServerLevel level) {
        int n = 0;
        for (RoomScan.Door d : scan.doors()) { BlockState s = loaded(level, d.pos()); if (s != null && Doors.isOpen(s)) n++; }
        return n;
    }

    /** Whether any fire burned in here at the last {@link #advance}. */
    public boolean heats() { return heats; }

    /** Whether anything cooled at the last {@link #advance}. */
    public boolean cools() { return cools; }

    public boolean burns(ServerLevel level, RoomScan.Source s) {
        for (int i = 0; i < s.blocks().size(); i++) {
            BlockState b = loaded(level, s.blocks().getLong(i));
            if (b != null && HeatSources.burning(b)) return true;
        }
        return false;
    }

    private static BlockState loaded(ServerLevel level, long pos) {
        LevelChunk c = level.getChunkSource().getChunkNow(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4);
        return c == null ? null : c.getBlockState(BlockPos.of(pos));
    }
}
