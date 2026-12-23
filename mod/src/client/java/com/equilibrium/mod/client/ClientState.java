package com.equilibrium.mod.client;

import com.equilibrium.mod.net.KindsPayload;
import com.equilibrium.mod.net.StatePayload;
import com.equilibrium.mod.player.PlayerState;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Keeps the own player's {@link PlayerState} as last sent by the server, so shared code can read it on both sides. */
final class ClientState {
    private ClientState() {}

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(StatePayload.TYPE, (payload, context) -> {
            PlayerState s = PlayerState.of(context.player());
            s.setBody(payload.body());
            s.setWetness(payload.wetness());
            s.setThirst(payload.thirst());
            s.setStatus(payload.status().orElse(null));
        });
        ClientPlayNetworking.registerGlobalReceiver(KindsPayload.TYPE, (payload, context) -> payload.apply());
    }
}
