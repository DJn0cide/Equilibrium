package com.equilibrium.mod.test;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.EquipmentSlot;
import com.equilibrium.mod.item.Wearing;
import com.equilibrium.core.Clothing;
import com.equilibrium.core.Body;
import com.equilibrium.core.Air;
import com.equilibrium.core.Climate;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.climate.Climates;
import com.equilibrium.mod.command.EquilibriumCommand;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.room.Compare;
import com.equilibrium.mod.room.HeatSource;
import com.equilibrium.mod.room.HeatSources;
import com.equilibrium.mod.room.Material;
import com.equilibrium.mod.room.Materials;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.room.RoomScan.Kind;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The fixed scenes of docs/testing.md on a real server: {@code ./gradlew :mod:runScenes -PwithGeoforge}. A simulated player visits each climate,
 * the values are logged as "SCENE" lines, then the cost of an update is measured on 4 threads (affinity 0xF) and the server stops.
 */
public final class Scenes implements ModInitializer {
    private static final int[] DEPTHS = {-170, -400, -450};
    private static final int WARMUP = 20_000, SAMPLES = 10_000;

    @Override public void onInitialize() {
        if (!Boolean.getBoolean("equilibrium.scenes")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            int start = server.getTickCount() + 40;
            ServerTickEvents.END_SERVER_TICK.register(s -> { if (s.getTickCount() == start) runAndStop(s); });
        });
    }

    private static void runAndStop(MinecraftServer server) {
        try {
            run(server);
            log("done");
        } catch (Throwable t) {
            Equilibrium.LOG.error("SCENE failed", t);
        }
        server.halt(false);
    }

    private static void run(MinecraftServer server) throws Exception {
        ServerLevel level = server.overworld();
        level.setWeatherParameters(1_000_000, 0, false, false);
        ServerPlayer p = TestPlayers.join(level, new BlockPos(0, 200, 0), GameType.SURVIVAL);
        BlockPos temperate = visit(p, "temperate", c -> Math.abs(c.yearlyMean() - 13) < 1.5 && Math.abs(c.humidity() - 0.6) < 0.1);
        level.setDayTime(9000);
        check(() -> RoomScenes.houses(level, "temperate", temperate));
        check(() -> RoomScenes.underground(level, temperate));
        BlockPos desert = visit(p, "desert", c -> c.yearlyMean() > 23 && c.humidity() < 0.2);
        check(() -> wholeDay(p, desert));
        check(() -> RoomScenes.desertHouses(level, desert));
        visit(p, "jungle", c -> c.yearlyMean() > 23 && c.humidity() > 0.8);
        BlockPos polar = visit(p, "polar", c -> c.yearlyMean() < -18);
        check(() -> RoomScenes.houses(level, "polar", polar));
        level.setDayTime(9000);
        for (int y : DEPTHS) {
            go(p, level, temperate.atY(y));
            log("depth y " + y + ": " + EquilibriumCommand.describe(p));
        }
        check(() -> packFires(p, level, temperate));
        check(() -> packMaterials());
        check(() -> rainWaterFire(p, level, temperate));
        check(() -> ItemScenes.complete());
        check(() -> ItemScenes.recipes(level));
        go(p, level, temperate);
        check(() -> ItemScenes.eatEverything(p, temperate));
        check(() -> ItemScenes.bites(p, temperate));
        check(() -> ItemScenes.tableSet(p, temperate));
        check(() -> WaterScenes.recipes(level));
        check(() -> MachineScenes.recipes(level));
        check(() -> MachineScenes.chain(level, temperate));
        check(() -> MachineScenes.heat(level, temperate));
        check(() -> WaterScenes.well(p, temperate));
        check(() -> nether(p, server));
        check(() -> WaterScenes.nether(p));
        check(() -> RoomScenes.nether(server.getLevel(Level.NETHER)));
        go(p, level, temperate);
        check(() -> ItemScenes.dress(p));
        cost(p, "temperate surface");
        go(p, level, temperate.atY(-450));
        cost(p, "y -450");
        check(() -> compare(level, temperate));
        scanCost(level, temperate);
        check(() -> MachineScenes.cost(level, temperate));
        check(() -> RoomScenes.village(level, temperate));
        TestPlayers.leave(p);
        RoomScenes.finish();
        if (!PROBLEMS.isEmpty()) throw new IllegalStateException(PROBLEMS.size() + " scenes had problems");
    }

    private interface Scene { void run() throws Exception; }

    private static final List<String> PROBLEMS = new ArrayList<>();

    /** A problem in one scene must not hide what the ones after it have to say; the run fails at the end. */
    private static void check(Scene scene) {
        try {
            scene.run();
        } catch (Exception e) {
            PROBLEMS.add(e.toString());
            Equilibrium.LOG.error("SCENE problem", e);
        }
    }

    /** Every fire of the pack must warm a player next to it when it burns, and only then. Blocks that only sound like one are listed. */
    private static void packFires(ServerPlayer p, ServerLevel level, BlockPos at) {
        go(p, level, at);
        int ok = 0;
        for (var id : BuiltInRegistries.BLOCK.keySet()) {
            if (id.getNamespace().equals("minecraft")) continue;
            BlockState s = BuiltInRegistries.BLOCK.get(id).defaultBlockState();
            HeatSource source = HeatSources.of(s);
            if (source == null || source.cools()) {
                if (id.getPath().matches(".*(stove|oven|hearth|fireplace|brazier|kiln|campfire|bonfire|fire_?pit).*")) log("not a fire: " + id);
                continue;
            }
            Property<?> lit = s.getProperties().stream().filter(x -> x.getName().equals("lit") || x.getName().equals("heat")).findFirst().orElseThrow(() -> new IllegalStateException(id + " would always burn"));
            for (BlockState v : BuiltInRegistries.BLOCK.get(id).getStateDefinition().getPossibleStates()) {
                String value = v.getValue(lit).toString();
                boolean burning = !value.equalsIgnoreCase("false") && !value.equalsIgnoreCase("off");
                if (warmth(p, level, at, v) > 0 != burning) throw new IllegalStateException(v + " burning: " + burning);
            }
            ok++;
        }
        log("pack fires that warm only while burning: " + ok);
    }

    /** Which group the pack's wall blocks land in, and what lands in none. */
    private static void packMaterials() {
        Map<String, Integer> groups = new TreeMap<>();
        List<String> rest = new ArrayList<>(), thin = new ArrayList<>();
        int all = 0;
        for (var id : BuiltInRegistries.BLOCK.keySet()) {
            BlockState s = BuiltInRegistries.BLOCK.get(id).defaultBlockState();
            boolean wall = false;
            for (Direction d : Direction.values()) wall |= s.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, d);
            if (!wall && id.getPath().matches(".*(window|pane|shutter|door|gate).*") && !Materials.airtight(s)) thin.add(id.toString());
            if (!wall) continue;
            Material m = Materials.of(s);
            groups.merge(m == Materials.DEFAULT ? "default" : "u " + m.u() + " c " + m.c(), 1, Integer::sum);
            if (m == Materials.DEFAULT) rest.add(id.toString());
            all++;
        }
        log("wall blocks " + all + ": " + groups);
        log("default: " + String.join(" ", rest));
        log("thin and not airtight: " + String.join(" ", thin));
    }

    private static double warmth(ServerPlayer p, ServerLevel level, BlockPos at, BlockState s) {
        level.setBlock(at.east(2), s, 18);
        double w = round(Surroundings.of(p).fireWarmth());
        level.setBlock(at.east(2), Blocks.AIR.defaultBlockState(), 18);
        return w;
    }

    private static void rainWaterFire(ServerPlayer p, ServerLevel level, BlockPos at) {
        go(p, level, at);
        PlayerState s = PlayerState.of(p);
        level.setBlockAndUpdate(at.east(2), Blocks.CAMPFIRE.defaultBlockState());
        log("campfire at 2 blocks: +" + round(Surroundings.of(p).fireWarmth()));
        level.setBlockAndUpdate(at.east(2), Blocks.AIR.defaultBlockState());
        level.setWeatherParameters(0, 1_000_000, true, false);
        level.setRainLevel(1);
        level.updateSkyBrightness();
        s.setWetness(0);
        for (int i = 0; i < 30; i++) PlayerTicker.update(p, 1);
        log("30 s of rain: " + EquilibriumCommand.describe(p));
        level.setWeatherParameters(1_000_000, 0, false, false);
        level.setRainLevel(0);
        s.setBody(37);
        s.setWetness(0);
    }

    private static void nether(ServerPlayer p, MinecraftServer server) {
        ServerLevel nether = server.getLevel(Level.NETHER);
        BlockPos at = new BlockPos(0, 100, 0);
        for (BlockPos b : BlockPos.betweenClosed(at.offset(-6, -4, -6), at.offset(6, 4, 6))) nether.setBlockAndUpdate(b, Blocks.AIR.defaultBlockState());
        nether.setBlockAndUpdate(at.below(), Blocks.OBSIDIAN.defaultBlockState());
        go(p, nether, at);
        log("nether: " + EquilibriumCommand.describe(p));
        for (int i = 0; i < 60; i++) p.tick();
        PlayerState.of(p).setBody(37);
        int seconds = 0;
        while (p.getHealth() >= p.getMaxHealth() && seconds < 3600) { PlayerTicker.update(p, 1); seconds++; }
        log("nether, first damage after " + round(seconds / 60.0) + " min");
        p.setHealth(p.getMaxHealth());
        PlayerState.of(p).setBody(37);
    }

    /** Goes to the nearest land with that climate and logs the warmest and the coldest hour. */
    private static BlockPos visit(ServerPlayer p, String name, Predicate<Climate> wanted) {
        ServerLevel level = p.server.overworld();
        BlockPos at = find(level, wanted);
        if (at == null) throw new IllegalStateException("no " + name + " land found");
        go(p, level, at);
        for (int hour : new int[]{15, 3}) {
            level.setDayTime((hour + 18) % 24 * 1000L);
            log(name + " " + at.toShortString() + " " + hour + ":00: " + EquilibriumCommand.describe(p));
            ItemScenes.outfits(p, name + " " + hour + ":00");
        }
        check(() -> WaterScenes.day(p, name));
        return at;
    }

    /** Two days under the desert's open sky, second by second: the third peak must be the formula's. */
    private static void wholeDay(ServerPlayer p, BlockPos at) {
        ServerLevel level = p.serverLevel();
        PlayerState state = PlayerState.of(p);
        Climate c = Climates.at(level, at);
        for (Item[] worn : List.of(new Item[0], ClothingGameTest.IRON, ClothingGameTest.LEATHER)) {
            for (int i = 0; i < 4; i++) p.setItemSlot(ClothingGameTest.SLOTS[i], i < worn.length ? new ItemStack(worn[i]) : ItemStack.EMPTY);
            Clothing clothing = Wearing.of(p);
            double body = 37, real = 0, formula = 0;
            state.setBody(37);
            for (int s = 0; s < 3600; s++) {
                double hour = (7 + s / 50.0) % 24, air = c.temperature() + Air.dayOffset(hour, c.humidity(), false);
                level.setDayTime(1000 + s * 20L);
                level.updateSkyBrightness();
                state.setWetness(0);
                state.setThirst(20);
                p.setHealth(p.getMaxHealth());
                PlayerTicker.update(p, 1);
                body = Body.step(body, Body.target(Body.felt(air, hour > 6 && hour < 18, 0, 0, c.humidity(), clothing), clothing, c.humidity(), true, air, Double.NaN), 1 / 60.0, clothing, false);
                if (s >= 2400) { real = Math.max(real, state.body()); formula = Math.max(formula, body); }
            }
            log(String.format(Locale.ROOT, "whole desert day at %.1f C, humidity %.2f, %s: hottest %.2f, formula %.2f", c.temperature(), c.humidity(), worn.length == 0 ? "bare" : worn[0], real, formula));
            if (Math.abs(real - formula) > 0.3) throw new IllegalStateException("not the formula's desert day");
        }
        for (EquipmentSlot slot : ClothingGameTest.SLOTS) p.setItemSlot(slot, ItemStack.EMPTY);
        state.setBody(37);
    }

    private static BlockPos find(ServerLevel level, Predicate<Climate> wanted) {
        for (int r = 0; r <= 1_000_000; r += 5000) for (int k = 0; k < 32; k++) {
            int x = (int) (r * Math.cos(k * Math.PI / 16)), z = (int) (r * Math.sin(k * Math.PI / 16));
            if (!wanted.test(Climates.at(level, new BlockPos(x, 64, z)))) continue;
            int y = level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
            if (y <= 66 || !wanted.test(Climates.at(level, new BlockPos(x, y, z)))) continue;
            level.getChunk(x >> 4, z >> 4);
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
            if (level.getFluidState(top.below()).isEmpty()) return top;
        }
        return null;
    }

    private static void go(ServerPlayer p, ServerLevel level, BlockPos at) {
        p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        p.hasChangedDimension();            // what a client answers; players are invulnerable until then
        if (p.serverLevel() != level || !p.isAlive() || !p.blockPosition().equals(at))
            throw new IllegalStateException("could not go to " + level.dimension().location() + " " + at + ": at " + p.level().dimension().location() + " " + p.blockPosition() + ", alive " + p.isAlive() + ", removed " + p.getRemovalReason() + ", health " + p.getHealth() + ", mode " + p.gameMode.getGameModeForPlayer());
    }

    private static void cost(ServerPlayer p, String where) {
        pinToFourThreads();
        PlayerState s = PlayerState.of(p);
        long[] ns = new long[SAMPLES];
        if (!p.isAlive() || p.isCreative()) throw new IllegalStateException("the player is not being updated");
        for (int i = -WARMUP; i < SAMPLES; i++) {
            long t = System.nanoTime();
            PlayerTicker.update(p, 1);
            t = System.nanoTime() - t;
            if (i >= 0) ns[i] = t;
            if ((i & 63) == 0) { s.setBody(37); s.setThirst(20); p.setHealth(p.getMaxHealth()); }
        }
        Arrays.sort(ns);
        double mean = Arrays.stream(ns).average().orElse(0) / 1000;
        log(String.format(Locale.ROOT, "cost, %s: mean %.1f us, median %.1f, p99 %.1f; 8 players = %.4f ms per tick", where, mean, ns[SAMPLES / 2] / 1000.0, ns[SAMPLES * 99 / 100] / 1000.0, mean * 8 / 20 / 1000));
    }

    /** The fast room code against the plain code it replaced: caves, a village, and every block state of the pack. */
    private static void compare(ServerLevel level, BlockPos at) {
        String wrong = SameResultsGameTest.everyBlockState(level, at);
        Map<Kind, Integer> kinds = new TreeMap<>();
        BlockPos village = level.findNearestMapStructure(net.minecraft.tags.StructureTags.VILLAGE, at, 40, false);
        java.util.Random r = new java.util.Random(5);
        for (int i = 0; i < 12_000 && wrong == null; i++) {
            boolean v = village != null && i % 2 == 0;
            BlockPos c = v ? village : at;
            int x = c.getX() + r.nextInt(v ? 80 : 48) - (v ? 40 : 24), z = c.getZ() + r.nextInt(v ? 80 : 48) - (v ? 40 : 24);
            level.getChunk(x >> 4, z >> 4);
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            BlockPos p = new BlockPos(x, v ? top - r.nextInt(12) : top + 5 - r.nextInt(400), z);
            if (!level.getBlockState(p).isAir() && r.nextInt(4) > 0) continue;
            wrong = Compare.scan(level, p);
            if (wrong == null) wrong = Compare.cover(level, p);
            kinds.merge(RoomScan.of(level, p).kind(), 1, Integer::sum);
        }
        if (wrong != null) throw new IllegalStateException("the fast code differs: " + wrong);
        log("same results as the plain code: " + kinds);
    }

    private static void scanCost(ServerLevel level, BlockPos at) {
        pinToFourThreads();
        Built small = Built.room(level, at.above(40), Blocks.OAK_PLANKS, 7, 3);
        scanCost(level, "7x7x3", small.middle(), Kind.ROOM);
        small.clear();
        Built hall = Built.room(level, at.above(70), Blocks.OAK_PLANKS, 20, 10);
        scanCost(level, "20x20x10", hall.middle(), Kind.ROOM);
        hall.clear();
        for (int i = 0; i < 4000; i++) {
            BlockPos b = at.offset((i * 7) % 48 - 24, -(i * 13) % 360 - 30, (i * 11) % 48 - 24);
            if (!level.getBlockState(b).isAir() || RoomScan.of(level, b).kind() != Kind.OPEN_SPACE) continue;
            scanCost(level, "cave at " + b.toShortString(), b, Kind.OPEN_SPACE);
            noise();
            RoomScenes.cost(level, at, b);
            CostScenes.run(level, at, b);
            return;
        }
        log("no cave found");
    }

    private static void scanCost(ServerLevel level, String what, BlockPos at, Kind kind) {
        long[] ns = new long[1000];
        for (int i = -1000; i < ns.length; i++) {
            long t = System.nanoTime();
            RoomScan s = RoomScan.of(level, at);
            t = System.nanoTime() - t;
            if (s.kind() != kind) throw new IllegalStateException(what + " is " + s.kind());
            if (i >= 0) ns[i] = t;
        }
        Arrays.sort(ns);
        log(String.format(Locale.ROOT, "scan, %s: median %.2f ms, p99 %.2f, max %.2f", what, ns[500] / 1e6, ns[990] / 1e6, ns[999] / 1e6));
    }

    /** The same number of runs of plain arithmetic: its outliers are the machine's, not ours. */
    private static void noise() {
        long[] ns = new long[1000];
        long x = 1;
        for (int i = -200; i < ns.length; i++) {
            long t = System.nanoTime();
            for (int k = 0; k < 1_500_000; k++) x = x * 6364136223846793005L + 1442695040888963407L ^ x >>> 17;
            t = System.nanoTime() - t;
            if (i >= 0) ns[i] = t;
        }
        Arrays.sort(ns);
        log(String.format(Locale.ROOT, "plain arithmetic for comparison: median %.2f ms, p99 %.2f, max %.2f (%d)", ns[500] / 1e6, ns[990] / 1e6, ns[999] / 1e6, x & 1));
    }

    private static void pinToFourThreads() {
        try {
            List<String> cmd = new ArrayList<>(List.of("powershell", "-NoProfile", "-Command", "(Get-Process -Id " + ProcessHandle.current().pid() + ").ProcessorAffinity = 15"));
            if (new ProcessBuilder(cmd).inheritIO().start().waitFor() != 0) log("could not set the affinity");
        } catch (Exception e) {
            log("could not set the affinity: " + e.getMessage());
        }
    }

    private static double round(double v) { return Math.round(v * 10) / 10.0; }

    static void log(String s) { Equilibrium.LOG.info("SCENE {}", s); }
}
