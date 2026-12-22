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

    public static final BoilerBlock BOILER = block(Machine.BOILER, new BoilerBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE).noOcclusion()
            .lightLevel(s -> s.getValue(BoilerBlock.LIT) ? FURNACE_LIGHT : 0)));
    public static final BlockEntityType<BoilerEntity> BOILER_ENTITY = entity(Machine.BOILER, BoilerEntity::new, BOILER);
    public static final MenuType<MachineMenu> BOILER_MENU = registerMenu(Machine.BOILER);

    public static final FiltererBlock FILTERER = block(Machine.FILTERER, new FiltererBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.COPPER).noOcclusion()));
    public static final BlockEntityType<FiltererEntity> FILTERER_ENTITY = entity(Machine.FILTERER, FiltererEntity::new, FILTERER);
    public static final MenuType<MachineMenu> FILTERER_MENU = registerMenu(Machine.FILTERER);

    private static <B extends Block> B block(Machine m, B block) {
        Registry.register(BuiltInRegistries.BLOCK, Equilibrium.id(m.id()), block);
        Registry.register(BuiltInRegistries.ITEM, Equilibrium.id(m.id()), new BlockItem(block, new Item.Properties()));
        return block;
    }

    private static <E extends MachineEntity> BlockEntityType<E> entity(Machine m, BlockEntityType.BlockEntitySupplier<E> of, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Equilibrium.id(m.id()), BlockEntityType.Builder.of(of, block).build(null));
    }

    private static MenuType<MachineMenu> registerMenu(Machine m) {
        return Registry.register(BuiltInRegistries.MENU, Equilibrium.id(m.id()), new MenuType<>((id, inv) -> new MachineMenu(m, id, inv), FeatureFlags.VANILLA_SET));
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
