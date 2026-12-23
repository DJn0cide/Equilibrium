package com.equilibrium.mod;

import com.equilibrium.mod.climate.Climates;
import com.equilibrium.mod.command.EquilibriumCommand;
import com.equilibrium.mod.item.ClothingKinds;
import com.equilibrium.mod.item.FoodKinds;
import com.equilibrium.mod.item.Linings;
import com.equilibrium.mod.machine.ModBlocks;
import com.equilibrium.mod.net.DrinkPayload;
import com.equilibrium.mod.net.KindsPayload;
import com.equilibrium.mod.net.StatePayload;
import com.equilibrium.mod.player.Milestones;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Sickness;
import com.equilibrium.mod.room.Materials;
import com.equilibrium.mod.room.Rooms;
import com.equilibrium.mod.water.ModItems;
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
        ModRules.register();
        Climates.register();
        Materials.register();
        Rooms.register();
        FoodKinds.register();
        ClothingKinds.register();
        Linings.register();
        Sickness.register();
        PlayerState.register();
        StatePayload.register();
        DrinkPayload.register();
        KindsPayload.register();
        ModItems.register();
        ModBlocks.register();
        Milestones.register();
        PlayerTicker.register();
        EquilibriumCommand.register();
        LOG.info("Equilibrium started");
    }
}
