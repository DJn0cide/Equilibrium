package com.equilibrium.mod.client;

import com.equilibrium.mod.net.DrinkPayload;
import com.equilibrium.mod.water.Drinking;
import com.equilibrium.mod.water.WaterSources;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/** Asks the server for a gulp while use is held, sneaking, with an empty hand, at open water. An empty hand sends nothing by itself. */
final class HandDrinking {
    private HandDrinking() {}

    private static final int TICKS = 20;
    private static int wait;

    static void register() { ClientTickEvents.END_CLIENT_TICK.register(HandDrinking::tick); }

    private static void tick(Minecraft mc) {
        if (wait > 0) wait--;
        if (wait > 0 || mc.player == null || mc.screen != null || !mc.options.keyUse.isDown() || !Drinking.handReady(mc.player) || WaterSources.lookedAt(mc.player) == null) return;
        if (!ClientPlayNetworking.canSend(DrinkPayload.TYPE)) return;
        ClientPlayNetworking.send(new DrinkPayload());
        mc.player.swing(InteractionHand.MAIN_HAND);
        wait = TICKS;
    }
}
