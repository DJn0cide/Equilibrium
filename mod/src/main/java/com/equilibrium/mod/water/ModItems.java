package com.equilibrium.mod.water;

import com.equilibrium.mod.Equilibrium;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;

/** The mod's items. */
public final class ModItems {
    private ModItems() {}

    public static final WaterskinItem WATERSKIN = waterskin("waterskin", 5), BIG_WATERSKIN = waterskin("big_waterskin", 15), WATER_BAG = waterskin("water_bag", 30);

    public static final List<WaterskinItem> CONTAINERS = List.of(WATERSKIN, BIG_WATERSKIN, WATER_BAG);

    private static WaterskinItem waterskin(String name, int gulps) { return Registry.register(BuiltInRegistries.ITEM, Equilibrium.id(name), new WaterskinItem(gulps)); }

    public static void register() {
        Water.register();
        Drinking.register();
        CauldronWater.register();
        Taps.register();
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(tab -> CONTAINERS.forEach(tab::accept));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(tab -> CONTAINERS.forEach(tab::accept));
    }
}
