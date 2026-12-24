package com.equilibrium.mod.room;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** Fires, ice and running water: {@code data/<ns>/equilibrium/heat_source/}. */
public final class HeatSources {
    private HeatSources() {}

    private static final BlockGroups<HeatSource> SOURCES = new BlockGroups<>("heat_source", HeatSources::codec);

    static void register() {}

    private static Codec<HeatSource> codec(ResourceLocation id) {
        return RecordCodecBuilder.create(i -> i.group(
                Materials.POSITIVE.fieldOf("k").forGetter(HeatSource::k),
                Codec.doubleRange(-100, 2000).optionalFieldOf("temperature").forGetter(HeatSource::temperature),
                Codec.BOOL.optionalFieldOf("cools", false).forGetter(HeatSource::cools),
                Codec.BOOL.optionalFieldOf("fuelled", false).forGetter(HeatSource::fuelled),
                Codec.BOOL.optionalFieldOf("joined", false).forGetter(HeatSource::joined),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("max", Integer.MAX_VALUE).forGetter(HeatSource::max)
        ).apply(i, (k, t, cools, fuelled, joined, max) -> new HeatSource(id, k, t, cools, fuelled, joined, max)));
    }

    /** The kind of source, burning or not, or null. */
    public static HeatSource of(BlockState s) { return Traits.of(s).source; }

    /** Looked up by name: some pack stoves have their own "lit" property, and Brewery's oven has "heat" (off, weak, lit). Lava and ice have neither. */
    public static boolean burning(BlockState s) { return Traits.of(s).burning; }

    /** Worked out, for {@link Traits}. */
    static HeatSource find(BlockState s) {
        HeatSource h = s.isAir() ? null : SOURCES.of(s.getBlock());
        if (h == null || h.temperature().isPresent()) return h;
        FluidState f = s.getFluidState();
        return f.isEmpty() || f.isSource() ? null : h;
    }
}
