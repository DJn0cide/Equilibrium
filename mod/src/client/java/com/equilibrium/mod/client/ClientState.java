package com.equilibrium.mod.client;

import com.equilibrium.core.Body;
import com.equilibrium.mod.net.StatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** The own player's values as last sent by the server. */
public final class ClientState {
    private ClientState() {}

    private static float body = (float) Body.NORMAL, wetness;

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(StatePayload.TYPE, (payload, context) -> { body = payload.body(); wetness = payload.wetness(); });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { body = (float) Body.NORMAL; wetness = 0; });
    }

    public static float body() { return body; }

    public static float wetness() { return wetness; }
}
