package com.equilibrium.mod.client;

import com.equilibrium.mod.machine.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.BiomeColors;

/** Client entry point. */
public final class EquilibriumClient implements ClientModInitializer {
    private static final int PLAIN_WATER = 0x3F76E4;

    @Override public void onInitializeClient() {
        ClientState.register();
        HandDrinking.register();
        ItemLooks.register();
        ThirstBar.register();
        BodyIcon.register();
        MenuScreens.register(ModBlocks.BOILER_MENU, MachineScreen::new);
        MenuScreens.register(ModBlocks.FILTERER_MENU, MachineScreen::new);
        ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> level == null || pos == null ? PLAIN_WATER : BiomeColors.getAverageWaterColor(level, pos), ModBlocks.BOILER, ModBlocks.FILTERER);
    }
}
