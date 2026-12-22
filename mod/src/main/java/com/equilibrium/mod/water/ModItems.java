package com.equilibrium.mod.water;

import com.equilibrium.mod.Equilibrium;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

/** The mod's items. */
public final class ModItems {
    private ModItems() {}

    public static final WaterskinItem WATERSKIN = waterskin("waterskin", 5), BIG_WATERSKIN = waterskin("big_waterskin", 15), WATER_BAG = waterskin("water_bag", 30);

    public static final List<WaterskinItem> CONTAINERS = List.of(WATERSKIN, BIG_WATERSKIN, WATER_BAG);

    /** Lines armour; made from wool on a loom. */
    public static final Item WOOL_CLOTH = Registry.register(BuiltInRegistries.ITEM, Equilibrium.id("wool_cloth"), new Item(new Item.Properties()));

    private static WaterskinItem waterskin(String name, int gulps) { return Registry.register(BuiltInRegistries.ITEM, Equilibrium.id(name), new WaterskinItem(gulps)); }

    public static void register() {
        Water.register();
        Drinking.register();
        CauldronWater.register();
        Taps.register();
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(tab -> CONTAINERS.forEach(tab::accept));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(tab -> tab.accept(WOOL_CLOTH));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(tab -> CONTAINERS.forEach(tab::accept));
    }
}
