package com.equilibrium.mod.test;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.machine.BoilerBlock;
import com.equilibrium.mod.machine.BoilerEntity;
import com.equilibrium.mod.machine.FiltererBlock;
import com.equilibrium.mod.machine.FiltererEntity;
import com.equilibrium.mod.machine.MachineEntity;
import com.equilibrium.mod.machine.MachineMenu;
import com.equilibrium.mod.machine.ModBlocks;
import com.equilibrium.mod.room.HeatSources;
import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.water.ModItems;
import com.equilibrium.mod.water.Water;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Spec section 7, machines. Time is driven by hand: each test runs within one server tick. */
public final class MachineGameTest implements FabricGameTest {
    private static final BlockPos AT = new BlockPos(3, 2, 3);

    @SuppressWarnings("unchecked")
    private static <E extends MachineEntity> E place(GameTestHelper h, Block block) {
        h.setBlock(AT, block);
        return (E) h.getLevel().getBlockEntity(h.absolutePos(AT));
    }

    private static void run(MachineEntity e, int ticks) { for (int i = 0; i < ticks; i++) MachineEntity.tick(e.getLevel(), e.getBlockPos(), e.getBlockState(), e); }

    private static ItemStack bottle(WaterQuality q) {
        ItemStack s = WaterGameTest.bottle();
        Water.set(s, 1, q);
        return s;
    }

    private static void water(GameTestHelper h, MachineEntity e, int gulps, WaterQuality q, String what) {
        h.assertValueEqual(Water.gulps(e.getItem(0)), gulps, what + ": gulps");
        h.assertTrue(Water.quality(e.getItem(0)) == q, what + ": " + Water.quality(e.getItem(0)));
    }

    private static ItemStack craft(GameTestHelper h, Item... grid) {
        CraftingInput in = CraftingInput.of(3, 3, java.util.Arrays.stream(grid).map(ItemStack::new).toList());
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel()).map(r -> r.value().assemble(in, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    // ---- boiler
    @GameTest(template = EMPTY_STRUCTURE)
    public void boilerRecipe(GameTestHelper h) {
        Item c = Items.COPPER_INGOT;
        h.assertTrue(craft(h, c, c, c, c, Items.FURNACE, c, c, c, c).is(ModBlocks.BOILER.asItem()), "a furnace in copper");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void boilsPerGulp(GameTestHelper h) {
        BoilerEntity e = place(h, ModBlocks.BOILER);
        run(e, 20);
        h.assertFalse(e.getBlockState().getValue(BoilerBlock.LIT), "empty: no fire");
        e.setItem(1, new ItemStack(Items.COAL));
        run(e, 20);
        h.assertValueEqual(e.getItem(1).getCount(), 1, "no water, no fuel used");
        e.setItem(0, WaterGameTest.skin(ModItems.WATERSKIN, 5, WaterQuality.DIRTY));
        run(e, 499);
        water(h, e, 5, WaterQuality.DIRTY, "499 ticks");
        h.assertTrue(e.getBlockState().getValue(BoilerBlock.LIT), "lit while boiling");
        run(e, 1);
        water(h, e, 5, WaterQuality.BOILED, "500 ticks");
        h.assertFalse(e.getBlockState().getValue(BoilerBlock.LIT), "out when done");
        h.assertValueEqual(e.fuel(), 1100, "fuel left");
        run(e, 100);
        h.assertValueEqual(e.fuel(), 1100, "kept for the next container");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void coalDoesSixteen(GameTestHelper h) {
        BoilerEntity e = place(h, ModBlocks.BOILER);
        e.setItem(0, WaterGameTest.skin(ModItems.WATER_BAG, 30, WaterQuality.DIRTY));
        e.setItem(1, new ItemStack(Items.COAL));
        run(e, 2000);
        h.assertValueEqual(e.progress(), 1600, "waits without fuel");
        h.assertFalse(e.getBlockState().getValue(BoilerBlock.LIT), "fire out");
        water(h, e, 30, WaterQuality.DIRTY, "not done");
        e.setItem(1, new ItemStack(Items.COAL));
        run(e, 1400);
        water(h, e, 30, WaterQuality.BOILED, "second coal");
        h.assertValueEqual(e.fuel(), 200, "fuel left");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void boilerRefuses(GameTestHelper h) {
        BoilerEntity e = place(h, ModBlocks.BOILER);
        for (WaterQuality q : List.of(WaterQuality.SALTY, WaterQuality.BOILED, WaterQuality.CLEAN)) h.assertFalse(e.canPlaceItem(0, bottle(q)), q + " water");
        for (ItemStack s : List.of(new ItemStack(ModItems.WATERSKIN), PotionContents.createItemStack(Items.POTION, Potions.HEALING), new ItemStack(Items.DIRT), new ItemStack(Items.WATER_BUCKET)))
            h.assertFalse(e.canPlaceItem(0, s), s.toString());
        h.assertTrue(e.canPlaceItem(0, WaterGameTest.bottle()) && e.canPlaceItem(0, WaterGameTest.skin(ModItems.WATERSKIN, 1, WaterQuality.DIRTY)), "dirty water");
        h.assertTrue(e.canPlaceItem(1, new ItemStack(Items.OAK_PLANKS)) && !e.canPlaceItem(1, new ItemStack(Items.STONE)), "fuel only");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void swapLosesProgress(GameTestHelper h) {
        BoilerEntity e = place(h, ModBlocks.BOILER);
        e.setItem(1, new ItemStack(Items.COAL));
        e.setItem(0, WaterGameTest.bottle());
        run(e, 90);
        e.setItem(0, WaterGameTest.skin(ModItems.WATER_BAG, 30, WaterQuality.DIRTY));
        h.assertValueEqual(e.progress(), 0, "swapped");
        h.assertValueEqual(e.fuel(), 1510, "fuel kept");
        run(e, 90);
        ItemStack out = e.removeItem(0, 1);
        e.setItem(0, out);
        h.assertValueEqual(e.progress(), 0, "taken out and put back");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void savedMidway(GameTestHelper h) {
        BoilerEntity e = place(h, ModBlocks.BOILER);
        e.setItem(0, WaterGameTest.skin(ModItems.WATERSKIN, 5, WaterQuality.DIRTY));
        e.setItem(1, new ItemStack(Items.COAL, 3));
        run(e, 200);
        var registries = h.getLevel().registryAccess();
        BoilerEntity again = (BoilerEntity) BlockEntity.loadStatic(e.getBlockPos(), e.getBlockState(), e.saveWithFullMetadata(registries), registries);
        h.assertTrue(again.progress() == 200 && again.fuel() == 1400 && again.data.get(3) == 1600, again.progress() + " / " + again.fuel() + " / " + again.data.get(3));
        water(h, again, 5, WaterQuality.DIRTY, "saved");
        h.assertValueEqual(again.getItem(1).getCount(), 2, "coal");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lavaGivesBucket(GameTestHelper h) {
        BoilerEntity e = place(h, ModBlocks.BOILER);
        e.setItem(0, WaterGameTest.bottle());
        e.setItem(1, new ItemStack(Items.LAVA_BUCKET));
        run(e, 1);
        h.assertTrue(e.getItem(1).is(Items.BUCKET) && e.fuel() == 19999, e.getItem(1) + " " + e.fuel());
        h.assertTrue(e.canTakeItemThroughFace(1, e.getItem(1), Direction.DOWN), "a hopper takes the bucket");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void breakingDropsAll(GameTestHelper h) {
        BoilerEntity e = place(h, ModBlocks.BOILER);
        e.setItem(0, WaterGameTest.skin(ModItems.WATERSKIN, 5, WaterQuality.DIRTY));
        e.setItem(1, new ItemStack(Items.COAL, 3));
        run(e, 10);
        h.getLevel().destroyBlock(h.absolutePos(AT), true);
        h.assertItemEntityCountIs(ModItems.WATERSKIN, AT, 2, 1);
        h.assertItemEntityCountIs(Items.COAL, AT, 2, 2);
        h.assertItemEntityCountIs(ModBlocks.BOILER.asItem(), AT, 2, 1);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void boilerHoppers(GameTestHelper h) {
        BoilerEntity e = place(h, ModBlocks.BOILER);
        h.assertTrue(HopperBlockEntity.addItem(null, e, WaterGameTest.bottle(), Direction.UP).isEmpty(), "container from the top");
        h.assertFalse(HopperBlockEntity.addItem(null, e, WaterGameTest.bottle(), Direction.UP).isEmpty(), "only one");
        h.assertFalse(HopperBlockEntity.addItem(null, e, new ItemStack(Items.COAL), Direction.UP).isEmpty(), "no fuel from the top");
        h.assertTrue(HopperBlockEntity.addItem(null, e, new ItemStack(Items.COAL), Direction.NORTH).isEmpty(), "fuel from the side");
        h.assertFalse(e.canTakeItemThroughFace(0, e.getItem(0), Direction.DOWN) || e.canTakeItemThroughFace(1, e.getItem(1), Direction.DOWN), "nothing leaves before it is done");
        run(e, 100);
        h.assertTrue(e.canTakeItemThroughFace(0, e.getItem(0), Direction.DOWN), "boiled water leaves");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void boilerWarmsRoom(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        b.put(2, 0, 2, ModBlocks.BOILER);
        RoomScan scan = RoomScan.of(b.level, b.at(1, 1, 1));
        h.assertValueEqual(scan.sources().size(), 1, "sources");
        h.assertTrue(HeatSources.of(ModBlocks.BOILER.defaultBlockState()) == HeatSources.of(Blocks.FURNACE.defaultBlockState()), "like a furnace");
        Room r = new Room(scan, 5, 0);
        h.assertFalse(r.burns(b.level, scan.sources().get(0)), "idle");
        b.put(2, 0, 2, ModBlocks.BOILER.defaultBlockState().setValue(BoilerBlock.LIT, true));
        h.assertTrue(r.burns(b.level, scan.sources().get(0)), "boiling");
        h.succeed();
    }

    // ---- filterer
    /** Slots 1 to 3 with that many of each material. */
    private static void materials(FiltererEntity e, int count) {
        e.setItem(1, new ItemStack(Items.SAND, count));
        e.setItem(2, new ItemStack(Items.COAL_BLOCK, count));
        e.setItem(3, new ItemStack(Items.WHITE_WOOL, count));
    }

    private static List<Integer> left(FiltererEntity e) { return List.of(e.getItem(1).getCount(), e.getItem(2).getCount(), e.getItem(3).getCount()); }

    @GameTest(template = EMPTY_STRUCTURE)
    public void filtererRecipe(GameTestHelper h) {
        Item m = Items.COPPER_INGOT, s = Items.COBBLESTONE;
        h.assertTrue(craft(h, m, Items.BARREL, m, s, Items.CAULDRON, s, m, s, m).is(ModBlocks.FILTERER.asItem()), "barrel, cauldron, cobblestone, copper");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void filters(GameTestHelper h) {
        FiltererEntity e = place(h, ModBlocks.FILTERER);
        materials(e, 2);
        e.setItem(0, WaterGameTest.skin(ModItems.WATER_BAG, 30, WaterQuality.BOILED));
        run(e, 1199);
        water(h, e, 30, WaterQuality.BOILED, "1199 ticks");
        h.assertValueEqual(left(e), List.of(2, 2, 2), "used up only at the end");
        h.assertTrue(e.getBlockState().getValue(FiltererBlock.FILTERING), "shows that it works");
        run(e, 1);
        water(h, e, 30, WaterQuality.CLEAN, "1200 ticks");
        h.assertValueEqual(left(e), List.of(1, 1, 1), "materials");
        h.assertFalse(e.getBlockState().getValue(FiltererBlock.FILTERING), "done");
        run(e, 1300);
        h.assertValueEqual(left(e), List.of(1, 1, 1), "clean water is not filtered again");
        e.setItem(0, bottle(WaterQuality.BOILED));
        run(e, 1200);
        water(h, e, 1, WaterQuality.CLEAN, "a bottle takes as long");
        h.assertValueEqual(left(e), List.of(0, 0, 0), "all used");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void filtererNeedsEverything(GameTestHelper h) {
        FiltererEntity e = place(h, ModBlocks.FILTERER);
        for (int slot = 1; slot <= 3; slot++) {
            materials(e, 1);
            e.setItem(slot, ItemStack.EMPTY);
            e.setItem(0, bottle(WaterQuality.BOILED));
            run(e, 10);
            h.assertValueEqual(e.progress(), 0, "without slot " + slot);
        }
        materials(e, 1);
        run(e, 600);
        h.assertValueEqual(e.progress(), 600, "half way");
        ItemStack sand = e.removeItem(1, 1);
        run(e, 1);
        e.setItem(1, sand);
        h.assertValueEqual(e.progress(), 0, "progress lost");
        h.assertValueEqual(left(e), List.of(1, 1, 1), "nothing used");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void filtererAccepts(GameTestHelper h) {
        FiltererEntity e = place(h, ModBlocks.FILTERER);
        for (WaterQuality q : List.of(WaterQuality.SALTY, WaterQuality.DIRTY, WaterQuality.CLEAN)) h.assertFalse(e.canPlaceItem(0, bottle(q)), q + " water");
        h.assertFalse(e.canPlaceItem(0, new ItemStack(ModItems.WATERSKIN)), "empty");
        h.assertTrue(e.canPlaceItem(0, bottle(WaterQuality.BOILED)), "boiled");
        h.assertTrue(e.canPlaceItem(1, new ItemStack(Items.SAND)) && e.canPlaceItem(1, new ItemStack(Items.RED_SAND)) && !e.canPlaceItem(1, new ItemStack(Items.GRAVEL)), "sand");
        h.assertTrue(e.canPlaceItem(2, new ItemStack(Items.COAL_BLOCK)) && !e.canPlaceItem(2, new ItemStack(Items.COAL)), "coal block");
        h.assertTrue(e.canPlaceItem(3, new ItemStack(Items.RED_WOOL)) && !e.canPlaceItem(3, new ItemStack(Items.RED_CARPET)), "fabric");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void rainNeedsOnlyFilter(GameTestHelper h) {
        FiltererEntity e = place(h, ModBlocks.FILTERER);
        BlockPos cauldron = new BlockPos(5, 2, 3), at = h.absolutePos(cauldron);
        h.setBlock(cauldron, Blocks.CAULDRON);
        for (int i = 0; i < 5000 && !h.getBlockState(cauldron).is(Blocks.WATER_CAULDRON); i++) {
            var s = h.getBlockState(cauldron);
            s.getBlock().handlePrecipitation(s, h.getLevel(), at, Biome.Precipitation.RAIN);
        }
        ServerPlayer p = WaterGameTest.player(h, 20, new ItemStack(ModItems.WATERSKIN));
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        h.assertTrue(e.canPlaceItem(0, p.getMainHandItem()), "rain: " + Water.quality(p.getMainHandItem()));
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void filtererHoppers(GameTestHelper h) {
        FiltererEntity e = place(h, ModBlocks.FILTERER);
        for (ItemStack s : List.of(new ItemStack(Items.WHITE_WOOL), new ItemStack(Items.COAL_BLOCK), new ItemStack(Items.SAND), bottle(WaterQuality.BOILED)))
            h.assertTrue(HopperBlockEntity.addItem(null, e, s, Direction.NORTH).isEmpty(), "from the side: " + s);
        h.assertValueEqual(left(e), List.of(1, 1, 1), "each in its own slot");
        h.assertValueEqual(e.getSlotsForFace(Direction.DOWN).length, 1, "only the container leaves below");
        h.assertFalse(e.canTakeItemThroughFace(0, e.getItem(0), Direction.DOWN), "not before it is done");
        run(e, 1200);
        h.assertTrue(e.canTakeItemThroughFace(0, e.getItem(0), Direction.DOWN), "clean water leaves");
        h.succeed();
    }

    // ---- screens
    private static void quickMove(ServerPlayer p, ItemStack s) {
        p.getInventory().setItem(20, s);
        for (Slot slot : p.containerMenu.slots) if (slot.container == p.getInventory() && slot.getContainerSlot() == 20) p.containerMenu.clicked(slot.index, 0, ClickType.QUICK_MOVE, p);
    }

    /** Opens the machine by clicking the block. */
    private static MachineMenu open(GameTestHelper h, ServerPlayer p) {
        BlockPos at = h.absolutePos(AT);
        p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        return (MachineMenu) p.containerMenu;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void menus(GameTestHelper h) {
        FiltererEntity e = place(h, ModBlocks.FILTERER);
        ServerPlayer a = WaterGameTest.player(h, 20, ItemStack.EMPTY), b = WaterGameTest.player(h, 20, ItemStack.EMPTY);
        MachineMenu first = open(h, a), second = open(h, b);
        quickMove(a, new ItemStack(Items.WHITE_WOOL, 3));
        quickMove(a, new ItemStack(Items.SAND, 64));
        quickMove(a, new ItemStack(Items.COAL_BLOCK, 2));
        h.assertValueEqual(left(e), List.of(64, 2, 3), "shift-click finds the slot");
        quickMove(a, bottle(WaterQuality.DIRTY));
        h.assertTrue(e.getItem(0).isEmpty(), "dirty water stays out");
        quickMove(a, bottle(WaterQuality.BOILED));
        quickMove(a, bottle(WaterQuality.BOILED));
        h.assertValueEqual(e.getItem(0).getCount(), 1, "one container");
        h.assertTrue(second.getSlot(0).getItem() == first.getSlot(0).getItem(), "both see the same");
        first.clicked(0, 0, ClickType.PICKUP, a);
        second.clicked(0, 0, ClickType.PICKUP, b);
        h.assertTrue(Water.isContainer(first.getCarried()) && second.getCarried().isEmpty(), "only one gets it");
        h.assertTrue(first.stillValid(a), "open");
        h.getLevel().destroyBlock(h.absolutePos(AT), true);
        h.assertFalse(first.stillValid(a) || second.stillValid(b), "closed when broken");
        h.assertItemEntityCountIs(Items.SAND, AT, 2, 64);
        h.assertItemEntityCountIs(ModBlocks.FILTERER.asItem(), AT, 2, 1);
        TestPlayers.leave(a);
        TestPlayers.leave(b);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void boilerMenu(GameTestHelper h) {
        BoilerEntity e = place(h, ModBlocks.BOILER);
        ServerPlayer p = WaterGameTest.player(h, 20, ItemStack.EMPTY);
        MachineMenu m = open(h, p);
        quickMove(p, new ItemStack(Items.LAVA_BUCKET));
        quickMove(p, WaterGameTest.skin(ModItems.WATERSKIN, 2, WaterQuality.DIRTY));
        run(e, 50);
        h.assertValueEqual(List.of(m.data(0), m.data(1), m.data(2), m.data(3)), List.of(50, 200, 19950, 20000), "numbers for the screen");
        m.clicked(1, 0, ClickType.QUICK_MOVE, p);
        h.assertTrue(e.getItem(1).isEmpty() && p.getInventory().contains(new ItemStack(Items.BUCKET)), "the bucket comes back");
        TestPlayers.leave(p);
        h.succeed();
    }

    /** More Culling takes a "cullface" as a promise that the block closes that side, and leaves out what is behind it: a hole in the ground if it does not. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void culledSidesAreClosed(GameTestHelper h) throws IOException {
        int n = 32;                                                             // half pixels, seen at their middle
        for (String name : List.of("water_boiler", "water_boiler_lit", "water_filterer", "water_filterer_filtering")) {
            JsonObject model;
            try (var in = new InputStreamReader(ModBlocks.class.getResourceAsStream("/assets/equilibrium/models/block/" + name + ".json"), StandardCharsets.UTF_8)) {
                model = JsonParser.parseReader(in).getAsJsonObject();
            }
            for (Direction side : Direction.values()) {
                boolean[] closed = new boolean[n * n];
                boolean culled = false;
                for (JsonElement e : model.getAsJsonArray("elements")) {
                    JsonObject face = e.getAsJsonObject().getAsJsonObject("faces").getAsJsonObject(side.getName());
                    if (face == null || !face.has("cullface")) continue;
                    culled = true;
                    JsonArray from = e.getAsJsonObject().getAsJsonArray("from"), to = e.getAsJsonObject().getAsJsonArray("to");
                    int a = side.getAxis() == Direction.Axis.X ? 1 : 0, b = side.getAxis() == Direction.Axis.Z ? 1 : 2;
                    for (int i = 0; i < n; i++) for (int k = 0; k < n; k++) {
                        double u = (i + 0.5) / 2, v = (k + 0.5) / 2;
                        if (u > from.get(a).getAsDouble() && u < to.get(a).getAsDouble() && v > from.get(b).getAsDouble() && v < to.get(b).getAsDouble()) closed[i * n + k] = true;
                    }
                }
                if (!culled) continue;
                int open = 0;
                for (boolean c : closed) if (!c) open++;
                h.assertTrue(open == 0, name + ": " + 100 * open / closed.length + "% of the culled side " + side + " is open");
            }
        }
        h.succeed();
    }
}
