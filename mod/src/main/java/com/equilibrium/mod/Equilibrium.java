package com.equilibrium.mod;

import com.equilibrium.mod.climate.Climates;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Entry point: registers everything the server side needs. */
public final class Equilibrium implements ModInitializer {
    public static final String MOD_ID = "equilibrium";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(MOD_ID, path); }

    @Override public void onInitialize() {
        Climates.register();
        LOG.info("Equilibrium started");
    }
}
