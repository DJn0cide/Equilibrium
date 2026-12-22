package com.equilibrium.mod.net;

import com.equilibrium.mod.Equilibrium;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the player wants to drink open water from the hand. The server checks everything itself. */
public record DrinkPayload() implements CustomPacketPayload {
    public static final Type<DrinkPayload> TYPE = new Type<>(Equilibrium.id("drink"));
    private static final StreamCodec<RegistryFriendlyByteBuf, DrinkPayload> CODEC = StreamCodec.unit(new DrinkPayload());

    public static void register() { PayloadTypeRegistry.playC2S().register(TYPE, CODEC); }

    @Override public Type<DrinkPayload> type() { return TYPE; }
}
