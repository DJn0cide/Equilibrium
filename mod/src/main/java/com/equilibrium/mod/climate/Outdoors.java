package com.equilibrium.mod.climate;

import com.equilibrium.core.Air;
import com.equilibrium.core.Climate;
import com.equilibrium.core.RoomHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Weather and time around a position, before walls and roofs.
 *
 * @param hour    0..24, 6 = sunrise
 * @param raining where this biome has rain or snow
 * @param clear   the sun can shine: a dimension with days, no bad weather anywhere
 */
public record Outdoors(Climate climate, int y, double hour, boolean raining, boolean clear) {
    /** The hour at which the day offset is zero. */
    private static final double AVERAGE_HOUR = 9;

    public static Outdoors at(ServerLevel level, BlockPos pos) {
        boolean days = Climates.hasDayCycle(level);
        double hour = days ? (level.getDayTime() % 24000 / 1000.0 + 6) % 24 : AVERAGE_HOUR;
        return new Outdoors(Climates.at(level, pos), pos.getY(), hour, days && level.isRaining() && level.getBiome(pos).value().hasPrecipitation(), days && !level.isRaining());
    }

    /** The same place some hours earlier, in dry weather. */
    public Outdoors earlier(double hours, boolean days) {
        return days ? new Outdoors(climate, y, ((hour - hours) % 24 + 24) % 24, false, true) : this;
    }

    /** Air under that many solid blocks. */
    public double air(int cover) { return Air.at(climate, hour, raining, y, cover); }

    /** Temperature of the ground. */
    public double rock() { return Air.rock(climate, y); }

    public double humidity() { return Air.humidity(climate.humidity(), raining); }

    /** The same without rain. */
    public double dryHumidity() { return climate.humidity(); }

    public boolean sunUp() { return clear && hour > 6 && hour < 18; }

    /** What the sun adds to outer walls. */
    public double sunOnWalls() { return RoomHeat.sun(hour, clear); }
}
