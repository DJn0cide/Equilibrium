package com.equilibrium.mod.test;

import static com.equilibrium.mod.test.ClothingGameTest.LEATHER;
import static com.equilibrium.mod.test.ClothingGameTest.SLOTS;
import static com.equilibrium.mod.test.ClothingGameTest.open;

import com.equilibrium.core.Climate;
import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.item.Eating;
import com.equilibrium.mod.item.FoodValue;
import com.equilibrium.mod.machine.MachineEntity;
import com.equilibrium.mod.machine.ModBlocks;
import com.equilibrium.mod.player.Milestones;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.water.Drinking;
import com.equilibrium.mod.water.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The achievements that teach the mod. */
public final class MilestoneGameTest implements FabricGameTest {
    private static boolean has(ServerPlayer p, String id) {
        AdvancementHolder a = p.server.getAdvancements().get(Equilibrium.id(id));
        if (a == null) throw new IllegalStateException("no advancement " + id);
        return p.getAdvancements().getOrStartProgress(a).isDone();
    }

    private static void not(GameTestHelper h, ServerPlayer p, String id, String why) { h.assertFalse(has(p, id), id + ": " + why); }

    private static void reached(GameTestHelper h, ServerPlayer p, String id) { h.assertTrue(has(p, id), id + " not reached"); }

    private static ServerPlayer join(GameTestHelper h) { return TestPlayers.join(h, GameType.SURVIVAL); }

    /** Without the pack: everything but linen, which needs Meadow. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void tree(GameTestHelper h) {
        int n = 0;
        for (AdvancementHolder a : h.getLevel().getServer().getAdvancements().getAllAdvancements()) {
            if (!a.id().getNamespace().equals(Equilibrium.MOD_ID) || a.id().getPath().startsWith("recipes/")) continue;
            n++;
            AdvancementHolder at = a;
            for (int i = 0; i < 20 && at.value().parent().isPresent(); i++) {
                at = h.getLevel().getServer().getAdvancements().get(at.value().parent().get());
                h.assertTrue(at != null, a.id() + " hangs in the air");
            }
            h.assertValueEqual(at.id(), Equilibrium.id("root"), "root of " + a.id());
            var d = a.value().display().orElseThrow();
            for (Component c : new Component[]{d.getTitle(), d.getDescription()})
                h.assertTrue(c.getContents() instanceof TranslatableContents t && Language.getInstance().has(t.getKey()), "no text: " + c);
        }
        h.assertValueEqual(n, 18, "advancements");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void items(GameTestHelper h) {
        ServerPlayer p = join(h);
        Item[] items = {ModItems.WATERSKIN, ModItems.BIG_WATERSKIN, ModItems.WATER_BAG, ModItems.WOOL_CLOTH};
        String[] ids = {"waterskin", "big_waterskin", "water_bag", "cloth"};
        p.tick();
        reached(h, p, "root");
        for (int i = 0; i < 4; i++) {
            not(h, p, ids[i], "not owned yet");
            p.getInventory().add(new ItemStack(items[i]));
            p.inventoryMenu.broadcastChanges();
            reached(h, p, ids[i]);
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void water(GameTestHelper h) {
        ServerPlayer p = join(h);
        PlayerState.of(p).setThirst(5);
        Drinking.gulp(p, WaterQuality.SALTY);
        not(h, p, "sip", "salty water");
        Drinking.gulp(p, WaterQuality.DIRTY);
        reached(h, p, "sip");

        BlockPos rel = new BlockPos(2, 2, 1), at = h.absolutePos(rel);
        h.setBlock(rel, Blocks.WATER_CAULDRON);
        fill(p, at);
        not(h, p, "rain", "a cauldron filled by a bucket");
        h.setBlock(rel, Blocks.CAULDRON);
        for (int i = 0; i < 5000 && !h.getBlockState(rel).is(Blocks.WATER_CAULDRON); i++) {
            var s = h.getBlockState(rel);
            s.getBlock().handlePrecipitation(s, h.getLevel(), at, Biome.Precipitation.RAIN);
        }
        fill(p, at);
        reached(h, p, "rain");
        h.succeed();
    }

    private static void fill(ServerPlayer p, BlockPos at) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WATERSKIN));
        click(p, at);
    }

    private static void click(ServerPlayer p, BlockPos at) {
        p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    /** Takes a container with that water out of a machine. */
    private static void take(GameTestHelper h, ServerPlayer p, Block machine, WaterQuality q, ClickType how) {
        BlockPos rel = new BlockPos(3, 2, 3);
        h.setBlock(rel, Blocks.AIR);
        h.setBlock(rel, machine);
        ((MachineEntity) h.getBlockEntity(rel)).setItem(0, WaterGameTest.skin(ModItems.WATERSKIN, 5, q));
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(p, h.absolutePos(rel));
        p.containerMenu.clicked(0, 0, how, p);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void machines(GameTestHelper h) {
        for (ClickType how : new ClickType[]{ClickType.PICKUP, ClickType.QUICK_MOVE}) {
            ServerPlayer p = join(h);
            take(h, p, ModBlocks.BOILER, WaterQuality.DIRTY, how);
            not(h, p, "boiled", "taken out too early");
            take(h, p, ModBlocks.BOILER, WaterQuality.BOILED, how);
            reached(h, p, "boiled");
            take(h, p, ModBlocks.FILTERER, WaterQuality.BOILED, how);
            not(h, p, "filtered", "taken out too early");
            take(h, p, ModBlocks.FILTERER, WaterQuality.CLEAN, how);
            reached(h, p, "filtered");
        }
        h.succeed();
    }

    private static Surroundings at(double air, double fire, Room room) {
        return new Surroundings(new Climate(10, 10, 0.5, -400, -495), air, 0.5, false, false, false, fire, Double.NaN, room);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void warmth(GameTestHelper h) {
        ServerPlayer p = join(h);
        Milestones.check(p, at(0, 8, null));
        not(h, p, "fire", "not cold");
        Eating.eaten(p, new FoodValue(4, 5));
        not(h, p, "hot_drink", "not cold");
        PlayerState.of(p).setBody(35.5);
        Milestones.check(p, at(0, 0, null));
        not(h, p, "fire", "no fire");
        Eating.eaten(p, new FoodValue(6, -3));
        not(h, p, "hot_drink", "a cool drink");
        Milestones.check(p, at(0, 8, null));
        reached(h, p, "fire");
        Eating.eaten(p, new FoodValue(4, 5));
        reached(h, p, "hot_drink");
        h.succeed();
    }

    /** A room whose walls have that temperature, seen from inside. */
    private static Surroundings inside(Built b, double wallsAboveOutside) {
        RoomScan scan = RoomScan.of(b.level, b.middle());
        long now = b.level.getGameTime();
        Room r = new Room(scan, 0, now);
        r.advance(b.level, now, p -> null);
        r.setWalls(r.outside() + wallsAboveOutside);
        r.advance(b.level, now, p -> null);
        return at(r.air(), 0, r);
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void rooms(GameTestHelper h) {
        Built b = Built.room(h, Blocks.BRICKS, 5, 3);
        ServerPlayer p = join(h);
        Milestones.check(p, inside(b, 0));
        not(h, p, "walls", "walls as cold as outside");
        Milestones.check(p, inside(b, 15));
        reached(h, p, "walls");
        not(h, p, "room", "no fire");
        not(h, p, "cooled", "a warm room");
        Milestones.check(p, inside(b, -20));
        not(h, p, "cooled", "cold, but not from ice");
        b.put(1, 0, 1, Blocks.BLUE_ICE);
        Milestones.check(p, inside(b, -20));
        reached(h, p, "cooled");

        ServerPlayer q = join(h);
        b.put(1, 0, 1, Blocks.CAMPFIRE);
        Milestones.check(q, inside(b, 15));
        reached(h, q, "room");
        not(h, q, "walls", "the fire still burns");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void clothes(GameTestHelper h) {
        ServerPlayer p = join(h);
        Surroundings s = open(20, 0.5, false);
        for (int i = 0; i < 4; i++) {
            Milestones.check(p, s);
            not(h, p, "winter", i + " pieces");
            p.setItemSlot(SLOTS[i], LiningGameTest.lined(h, LEATHER[i], i < 2 ? ModItems.WOOL_CLOTH : Items.RABBIT_HIDE));
        }
        Milestones.check(p, s);
        reached(h, p, "winter");
        not(h, p, "ice_lining", "no ice yet");
        p.setItemSlot(SLOTS[0], LiningGameTest.lined(h, LEATHER[0], Items.BLUE_ICE));
        Milestones.check(p, s);
        reached(h, p, "ice_lining");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, skyAccess = true)
    public void heat(GameTestHelper h) {
        Built b = Built.room(h, Blocks.OAK_PLANKS, 5, 3);
        ServerPlayer p = join(h);
        int y = p.getBlockY();
        Milestones.check(p, open(38, 0.1, false));
        not(h, p, "deep", "a hot desert");
        Climate nether = new Climate(60, 60, 0, y + 50, y - 50);
        Milestones.check(p, new Surroundings(nether, 60, 0, false, false, false, 0, 41.5, null));
        not(h, p, "deep", "the Nether");
        not(h, p, "nether", "in the open");
        RoomScan scan = RoomScan.of(b.level, b.middle());
        Milestones.check(p, new Surroundings(nether, 30, 0, false, false, false, 0, 41.5, new Room(scan, 30, 0)));
        not(h, p, "nether", "still too warm");
        Milestones.check(p, new Surroundings(nether, 22, 0, false, false, false, 0, 41.5, new Room(scan, 22, 0)));
        reached(h, p, "nether");
        Milestones.check(p, new Surroundings(new Climate(13, 13, 0.6, y + 60, y - 5), 36, 0.6, false, false, false, 0, Double.NaN, null));
        reached(h, p, "deep");
        h.succeed();
    }
}
