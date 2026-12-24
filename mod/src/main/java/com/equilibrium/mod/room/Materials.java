package com.equilibrium.mod.room;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Unit;
import net.minecraft.world.level.block.state.BlockState;

/** Wall materials: {@code data/<ns>/equilibrium/material/}. Doors and windows: {@code .../airtight/}. */
public final class Materials {
    private Materials() {}

    static final Codec<Double> POSITIVE = Codec.DOUBLE.validate(v -> v > 0 && v < 1e6 ? DataResult.success(v) : DataResult.error(() -> "must be above 0: " + v));
    private static final Codec<Material> CODEC = RecordCodecBuilder.create(i -> i.group(
            POSITIVE.fieldOf("u").forGetter(Material::u),
            POSITIVE.fieldOf("c").forGetter(Material::c),
            Codec.BOOL.optionalFieldOf("airtight", false).forGetter(Material::airtight)).apply(i, Material::new));

    /** Anything no file knows: earth, sand, plants. */
    public static final Material DEFAULT = new Material(0.8, 6, false);

    private static final BlockGroups<Material> MATERIALS = new BlockGroups<>("material", id -> CODEC);
    private static final BlockGroups<Unit> AIRTIGHT = new BlockGroups<>("airtight", id -> Codec.unit(Unit.INSTANCE));

    public static void register() { HeatSources.register(); }

    public static Material of(BlockState s) { return Traits.of(s).material; }

    /** Stops air whatever its shape. */
    public static boolean airtight(BlockState s) { return Traits.of(s).airtight; }

    // ---- worked out, for Traits
    static Material find(BlockState s) {
        Material m = MATERIALS.of(s.getBlock());
        return m == null ? DEFAULT : m;
    }

    static boolean listedAirtight(BlockState s) { return AIRTIGHT.of(s.getBlock()) != null; }
}
