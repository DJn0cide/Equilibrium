package com.equilibrium.mod.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a lining changes on one piece of armour.
 *
 * @param ice cools the wearer and slows overheating
 */
public record Lining(double insulation, double breathability, boolean ice) {
    static final Codec<Lining> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("insulation").forGetter(Lining::insulation), Codec.DOUBLE.fieldOf("breathability").forGetter(Lining::breathability),
            Codec.BOOL.optionalFieldOf("ice", false).forGetter(Lining::ice)).apply(i, Lining::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Lining> STREAM = StreamCodec.composite(ByteBufCodecs.DOUBLE, Lining::insulation, ByteBufCodecs.DOUBLE, Lining::breathability, ByteBufCodecs.BOOL, Lining::ice, Lining::new);
}
