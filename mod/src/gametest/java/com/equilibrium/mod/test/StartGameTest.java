package com.equilibrium.mod.test;

import com.equilibrium.mod.Equilibrium;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** The mod loads on a server without Geoforge or any other mod of the pack. */
public final class StartGameTest implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void startsWithoutGeoforge(GameTestHelper h) {
        h.assertTrue(FabricLoader.getInstance().isModLoaded(Equilibrium.MOD_ID), "Equilibrium is not loaded");
        h.assertFalse(FabricLoader.getInstance().isModLoaded("geoforge"), "this run is meant to be without Geoforge");
        h.succeed();
    }
}
