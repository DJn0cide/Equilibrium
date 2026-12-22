package com.equilibrium.mod.test;

import com.equilibrium.core.Climate;
import com.equilibrium.mod.climate.Climates;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Climate without Geoforge: dimension files, then the biome. */
public final class ClimateGameTest implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void netherIsSixtyAndDry(GameTestHelper h) {
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        Climate c = Climates.at(nether, new BlockPos(0, 64, 0));
        h.assertValueEqual(c.temperature(), 60.0, "temperature");
        h.assertValueEqual(c.yearlyMean(), 60.0, "yearly mean");
        h.assertValueEqual(c.humidity(), 0.0, "humidity");
        h.assertValueEqual(Climates.hotFloor(nether), 41.5, "hot floor");
        h.assertFalse(Climates.hasDayCycle(nether), "the Nether has no day");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void endIsCold(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        Climate c = Climates.at(end, new BlockPos(0, 64, 0));
        h.assertValueEqual(c.temperature(), -5.0, "temperature");
        h.assertValueEqual(c.humidity(), 0.2, "humidity");
        h.assertTrue(Double.isNaN(Climates.hotFloor(end)), "the End has no hot floor");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vanillaOverworldFollowsTheBiome(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = h.absolutePos(BlockPos.ZERO);
        for (int y : new int[]{-64, 63, 319}) {
            Climate c = Climates.at(level, p.atY(y));
            for (double v : new double[]{c.temperature(), c.yearlyMean(), c.humidity()}) h.assertTrue(Double.isFinite(v), "not finite at y " + y);
            h.assertTrue(c.humidity() >= 0 && c.humidity() <= 1, "humidity " + c.humidity());
            h.assertTrue(c.lavaY() < c.magmaY(), "lava zone above the magma");
        }
        // plains: base temperature 0.8, downfall 0.4
        h.assertTrue(Math.abs(Climates.at(level, p.atY(63)).temperature() - 15) < 0.01, "plains at sea level");
        h.assertTrue(Math.abs(Climates.at(level, p.atY(163)).temperature() - 9.8) < 0.01, "100 blocks higher");
        h.assertTrue(Math.abs(Climates.at(level, p.atY(63)).humidity() - 0.4) < 0.01, "plains humidity");
        h.assertTrue(Climates.hasDayCycle(level), "the overworld has days");
        h.succeed();
    }
}
