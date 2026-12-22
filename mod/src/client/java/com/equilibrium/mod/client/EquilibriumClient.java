package com.equilibrium.mod.client;

import net.fabricmc.api.ClientModInitializer;

/** Client entry point. */
public final class EquilibriumClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ClientState.register();
        HandDrinking.register();
        ItemLooks.register();
        ThirstBar.register();
    }
}
