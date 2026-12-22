package com.equilibrium.mod.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Insulation and breathability of one piece. Files hold the values of a full set of four. */
public record ClothingValue(double insulation, double breathability) {
    static final int PIECES = 4;
    /** An empty slot, or something that is no clothing. */
    public static final ClothingValue BARE = new ClothingValue(0, 2);
    /** Armour nobody listed. */
    static final ClothingValue PLATE = new ClothingValue(0, 0);

    static final Codec<ClothingValue> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("insulation").forGetter(v -> v.insulation * PIECES), Codec.DOUBLE.fieldOf("breathability").forGetter(v -> v.breathability * PIECES))
            .apply(i, (in, br) -> new ClothingValue(in / PIECES, br / PIECES)));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClothingValue> STREAM = StreamCodec.composite(ByteBufCodecs.DOUBLE, ClothingValue::insulation, ByteBufCodecs.DOUBLE, ClothingValue::breathability, ClothingValue::new);
}
