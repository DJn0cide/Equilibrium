package com.equilibrium.mod.player;

import com.equilibrium.core.Air;
import com.equilibrium.core.Body;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.item.Lining;
import com.equilibrium.mod.item.Linings;
import com.equilibrium.mod.room.Room;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Events for the achievements in {@code data/equilibrium/advancement}, which teach the mod step by step: criterion {@code equilibrium:milestone}
 * with an {@code event}. Steps about owning an item use the game's own criterion.
 */
public final class Milestones {
    private Milestones() {}

    private static final double COLD = 36, CLEARLY = 5, HOT = 35, COOL = 27;

    private record Event(Optional<ContextAwarePredicate> player, String event) implements SimpleCriterionTrigger.SimpleInstance {
        static final Codec<Event> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Event::player), Codec.STRING.fieldOf("event").forGetter(Event::event)).apply(i, Event::new));
    }

    private static final class Trigger extends SimpleCriterionTrigger<Event> {
        @Override public Codec<Event> codec() { return Event.CODEC; }

        void reach(ServerPlayer p, String event) { trigger(p, e -> e.event.equals(event)); }
    }

    private static final Trigger TRIGGER = Registry.register(BuiltInRegistries.TRIGGER_TYPES, Equilibrium.id("milestone"), new Trigger());

    /** Loads the class, which registers the criterion. */
    public static void register() {}

    /** Does nothing if the player has it already. */
    public static void reach(ServerPlayer p, String event) { TRIGGER.reach(p, event); }

    /** Steps about where the player is and what they wear. Once per update. */
    public static void check(ServerPlayer p, Surroundings s) {
        if (s.fireWarmth() > 0 && PlayerState.of(p).body() < COLD) reach(p, "fire");
        boolean deadlyHeat = !Double.isNaN(s.hotFloor());
        if (!deadlyHeat && s.air() >= HOT && Air.rock(s.climate(), p.getBlockY()) >= s.climate().yearlyMean() + CLEARLY) reach(p, "deep");
        Room r = s.room();
        if (r != null) {
            if (deadlyHeat && r.air() < COOL) reach(p, "nether");
            if (r.air() <= r.outside() - CLEARLY && r.runs(p.serverLevel(), true)) reach(p, "cooled");
            boolean warmAir = r.air() >= r.outside() + CLEARLY, warmWalls = r.walls() >= r.outside() + CLEARLY;
            if (warmAir || warmWalls) {
                boolean fire = r.runs(p.serverLevel(), false);
                if (warmAir && fire) reach(p, "room");
                if (warmWalls && !fire) reach(p, "walls");
            }
        }
        int warm = 0;
        for (ItemStack worn : p.getArmorSlots()) {
            Lining l = Linings.of(worn);
            if (l == null) continue;
            if (l.insulation() > 0) warm++;
            if (l.ice()) reach(p, "ice_lining");
            if (l.breathability() > 0) reach(p, "linen");
        }
        if (warm == 4) reach(p, "winter");
    }

    /** Food or drink that warms, while the body is too cold. */
    public static void warmed(ServerPlayer p) { if (Body.stage(PlayerState.of(p).body()).compareTo(Body.Stage.NORMAL) < 0) reach(p, "hot_drink"); }
}
