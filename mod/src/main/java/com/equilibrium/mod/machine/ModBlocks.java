package com.equilibrium.mod.machine;

import com.equilibrium.mod.Equilibrium;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** The mod's blocks, with their items, entities and menus. */
public final class ModBlocks {
    private ModBlocks() {}

    private static final int FURNACE_LIGHT = 13;

    public static final BoilerBlock BOILER = block("water_boiler", new BoilerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE).noOcclusion()
            .lightLevel(s -> s.getValue(BoilerBlock.LIT) ? FURNACE_LIGHT : 0)));
    public static final BlockEntityType<BoilerEntity> BOILER_ENTITY = entity("water_boiler", BoilerEntity::new, BOILER);
    public static final MenuType<MachineMenu> BOILER_MENU = menu("water_boiler", Machine.BOILER);

    public static final FiltererBlock FILTERER = block("water_filterer", new FiltererBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.COPPER).noOcclusion()));
    public static final BlockEntityType<FiltererEntity> FILTERER_ENTITY = entity("water_filterer", FiltererEntity::new, FILTERER);
    public static final MenuType<MachineMenu> FILTERER_MENU = menu("water_filterer", Machine.FILTERER);

    private static <B extends Block> B block(String name, B block) {
        Registry.register(BuiltInRegistries.BLOCK, Equilibrium.id(name), block);
        Registry.register(BuiltInRegistries.ITEM, Equilibrium.id(name), new BlockItem(block, new Item.Properties()));
        return block;
    }

    private static <E extends MachineEntity> BlockEntityType<E> entity(String name, BlockEntityType.BlockEntitySupplier<E> of, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Equilibrium.id(name), BlockEntityType.Builder.of(of, block).build(null));
    }

    private static MenuType<MachineMenu> menu(String name, Machine machine) {
        return Registry.register(BuiltInRegistries.MENU, Equilibrium.id(name), new MenuType<>((id, inv) -> new MachineMenu(machine, id, inv), FeatureFlags.VANILLA_SET));
    }

    static MenuType<MachineMenu> menu(Machine m) {
        return switch (m) {
            case BOILER -> BOILER_MENU;
            case FILTERER -> FILTERER_MENU;
        };
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(tab -> {
            tab.accept(BOILER);
            tab.accept(FILTERER);
        });
    }
}
