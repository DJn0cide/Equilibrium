package com.equilibrium.mod.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What one helping does.
 *
 * @param hydration points of the thirst bar, may be negative
 * @param warmth    degC added to felt temperature for a while, may be negative
 */
public record FoodValue(double hydration, double warmth) {
    static final Codec<FoodValue> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.fieldOf("hydration").forGetter(FoodValue::hydration), Codec.DOUBLE.fieldOf("warmth").forGetter(FoodValue::warmth)).apply(i, FoodValue::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, FoodValue> STREAM = StreamCodec.composite(ByteBufCodecs.DOUBLE, FoodValue::hydration, ByteBufCodecs.DOUBLE, FoodValue::warmth, FoodValue::new);
}
