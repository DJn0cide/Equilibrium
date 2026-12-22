package com.equilibrium.mod.net;

import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.item.ClothingKinds;
import com.equilibrium.mod.item.ClothingValue;
import com.equilibrium.mod.item.FoodKinds;
import com.equilibrium.mod.item.FoodValue;
import com.equilibrium.mod.item.Lining;
import com.equilibrium.mod.item.Linings;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;

/** Server to client, on joining and after /reload: the values of food, clothing and linings, which only the server's data packs know. For tooltips. */
public record KindsPayload(Map<Item, FoodValue> food, Map<Item, ClothingValue> clothing, Map<Item, Lining> linings) implements CustomPacketPayload {
    public static final Type<KindsPayload> TYPE = new Type<>(Equilibrium.id("kinds"));
    public static final StreamCodec<RegistryFriendlyByteBuf, KindsPayload> CODEC = StreamCodec.composite(
            table(FoodValue.STREAM), KindsPayload::food, table(ClothingValue.STREAM), KindsPayload::clothing, table(Lining.STREAM), KindsPayload::linings, KindsPayload::new);

    private static <T> StreamCodec<RegistryFriendlyByteBuf, Map<Item, T>> table(StreamCodec<RegistryFriendlyByteBuf, T> value) {
        return ByteBufCodecs.map(HashMap::new, ByteBufCodecs.registry(Registries.ITEM), value);
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> { if (ServerPlayNetworking.canSend(player, TYPE)) ServerPlayNetworking.send(player, current()); });
    }

    public static KindsPayload current() { return new KindsPayload(new HashMap<>(FoodKinds.KINDS.table()), new HashMap<>(ClothingKinds.KINDS.table()), new HashMap<>(Linings.KINDS.table())); }

    /** On the client. */
    public void apply() {
        FoodKinds.KINDS.receive(food);
        ClothingKinds.KINDS.receive(clothing);
        Linings.KINDS.receive(linings);
    }

    @Override public Type<KindsPayload> type() { return TYPE; }
}
