package com.equilibrium.mod.net;

import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.player.Status;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: the receiving player's own values. */
public record StatePayload(float body, float wetness, float thirst, Optional<Status> status) implements CustomPacketPayload {
    public static final Type<StatePayload> TYPE = new Type<>(Equilibrium.id("state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, StatePayload::body, ByteBufCodecs.FLOAT, StatePayload::wetness, ByteBufCodecs.FLOAT, StatePayload::thirst, ByteBufCodecs.optional(Status.CODEC), StatePayload::status, StatePayload::new);

    public static void register() { PayloadTypeRegistry.playS2C().register(TYPE, CODEC); }

    @Override public Type<StatePayload> type() { return TYPE; }
}
