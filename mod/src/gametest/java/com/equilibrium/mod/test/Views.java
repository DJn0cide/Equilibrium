package com.equilibrium.mod.test;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.item.ClothingTooltip;
import com.equilibrium.mod.item.FoodTooltip;
import com.equilibrium.mod.machine.BoilerEntity;
import com.equilibrium.mod.machine.FiltererEntity;
import com.equilibrium.mod.machine.MachineEntity;
import com.equilibrium.mod.machine.MachineMenu;
import com.equilibrium.mod.machine.ModBlocks;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.water.ModItems;
import com.equilibrium.mod.water.Water;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

/** Screenshots of everything the mod draws, in a copy of the scenes world: {@code ./gradlew :mod:runViews -PwithGeoforge}. Closes itself. */
public final class Views implements ClientModInitializer {
    /**
     * @param setup  runs on the server
     * @param slot   hotbar slot whose item is used all the time, or -1
     * @param client runs on the client a second later
     */
    private record View(String name, Consumer<ServerPlayer> setup, boolean items, int slot, boolean sneak, Consumer<Minecraft> client) {
        View(String name, Consumer<ServerPlayer> setup, boolean items) { this(name, setup, items, -1, false); }

        View(String name, Consumer<ServerPlayer> setup, boolean items, int slot, boolean sneak) { this(name, setup, items, slot, sneak, null); }

        View(String name, Consumer<ServerPlayer> setup, Consumer<Minecraft> client) { this(name, setup, false, -1, false, client); }
    }

    private static final int LOADING = 200, WAIT = 50, CLIENT = 20;
    /** From the middle of the platform. */
    private static final BlockPos BOILER = new BlockPos(-1, 250, 2), FILTERER = new BlockPos(1, 250, 2);
    private static final List<ItemStack> ITEMS = List.of(new ItemStack(ModItems.WATERSKIN), WaterGameTest.skin(ModItems.WATERSKIN, 5, WaterQuality.DIRTY), new ItemStack(ModItems.BIG_WATERSKIN),
            WaterGameTest.skin(ModItems.BIG_WATERSKIN, 9, WaterQuality.BOILED), new ItemStack(ModItems.WATER_BAG), WaterGameTest.skin(ModItems.WATER_BAG, 30, WaterQuality.CLEAN),
            WaterGameTest.skin(ModItems.WATERSKIN, 2, WaterQuality.SALTY), WaterGameTest.bottle());
    private static final List<View> VIEWS = Stream.of(
            new View("full", p -> {
                run(p, "gamemode survival", "effect clear @s", "fill ~-4 249 ~-4 ~4 249 ~4 minecraft:stone", "tp @s ~ 250 ~ 0 0", "time set 6000", "weather clear", "equilibrium set thirst 20", "equilibrium set body 37");
                for (int i = 0; i < ITEMS.size(); i++) p.getInventory().setItem(i, ITEMS.get(i).copy());
            }, false),
            new View("half", p -> run(p, "equilibrium set thirst 9"), false),
            new View("ill", p -> run(p, "equilibrium set thirst 13", "effect give @s equilibrium:water_sickness 180"), false),
            new View("under-water", p -> run(p, "effect clear @s", "fill ~-1 250 ~-1 ~1 253 ~1 minecraft:water"), false),
            new View("on-a-horse", p -> run(p, "fill ~-1 250 ~-1 ~1 253 ~1 minecraft:air", "tp @s ~ 250 ~", "summon minecraft:horse ~ ~ ~ {Tame:1b,NoAI:1b,Tags:[\"eq\"],attributes:[{id:\"minecraft:generic.max_health\",base:30}]}", "ride @s mount @e[tag=eq,limit=1]"), false),
            new View("tooltips", p -> run(p, "ride @s dismount", "kill @e[tag=eq]"), true),
            // real key presses: the server tests can't see the client's half
            new View("drink-by-hand", p -> run(p, "fill ~-4 249 ~-4 ~4 249 ~4 minecraft:stone", "fill ~-4 250 ~-4 ~4 250 ~4 minecraft:stone", "execute align xz positioned ~0.5 250 ~0.5 run tp @s ~ ~ ~ 0 90", "setblock ~ 250 ~ minecraft:water", "equilibrium set thirst 4"), false, 8, true),
            new View("drink-from-bag", p -> run(p, "setblock ~ 250 ~ minecraft:air", "effect clear @s", "equilibrium set thirst 4"), false, 5, false),
            new View("fill-at-cauldron", p -> run(p, "setblock ~ 249 ~ minecraft:water_cauldron[level=3]", "tp @s ~ 250 ~ 0 90", "equilibrium set thirst 20"), false, 2, false),
            new View("fill-at-water", p -> run(p, "setblock ~ 249 ~ minecraft:stone", "setblock ~ 250 ~ minecraft:water", "tp @s ~ 250 ~ 0 90"), false, 0, false),
            new View("machines-idle", p -> machines(p, "north", "north"), false),
            new View("machines-working", p -> {
                machines(p, "north", "north");
                BoilerEntity b = at(p, BOILER);
                b.setItem(0, WaterGameTest.skin(ModItems.WATER_BAG, 30, WaterQuality.DIRTY));
                b.setItem(1, new ItemStack(net.minecraft.world.item.Items.COAL));
                filter(p);
            }, false),
            new View("machines-turned", p -> machines(p, "east", "south"), false),
            // screens with real clicks: shift-click from the hotbar, pointing at a slot
            new View("boiler-empty", p -> { machines(p, "north", "north"); p.openMenu(Views.<BoilerEntity>at(p, BOILER)); }, mc -> point(mc, 0)),
            new View("boiler-working", p -> {
                machines(p, "north", "north");
                p.getInventory().setItem(0, WaterGameTest.bottle());
                p.getInventory().setItem(1, new ItemStack(net.minecraft.world.item.Items.OAK_PLANKS, 5));
                p.openMenu(Views.<BoilerEntity>at(p, BOILER));
            }, mc -> { shiftClick(mc, 0); shiftClick(mc, 1); }),
            new View("filterer-empty", p -> { machines(p, "north", "north"); p.openMenu(Views.<FiltererEntity>at(p, FILTERER)); }, mc -> { shiftClick(mc, 1); point(mc, 3); }),
            new View("filterer-working", p -> { machines(p, "north", "north"); filter(p); p.openMenu(Views.<FiltererEntity>at(p, FILTERER)); }, mc -> {}),
            new View("tips-food", ServerPlayer::closeContainer, mc -> { tooltips(mc); mc.setScreen(new Items(stacks("herbalbrews:green_tea", "minecraft:mushroom_stew", "minecraft:melon_slice", "minecraft:bread", "vinery:red_wine", "vinery:red_grapejuice", "minecraft:cake", "farm_and_charm:goulash"))); }),
            new View("tips-clothes", ServerPlayer::closeContainer, mc -> mc.setScreen(new Items(List.of(lined("minecraft:leather_boots", "equilibrium:wool_cloth"), new ItemStack(net.minecraft.world.item.Items.LEATHER_CHESTPLATE), lined("minecraft:iron_chestplate", "minecraft:blue_ice")), 1, 80))),
            new View("tips-linings", ServerPlayer::closeContainer, mc -> mc.setScreen(new Items(stacks("equilibrium:wool_cloth", "minecraft:rabbit_hide", "minecraft:blue_ice", "meadow:linen", "minecraft:red_wool"), 1, 45))),
            new View("achievements", p -> run(p, "advancement revoke @s everything", "advancement grant @s only equilibrium:root", "advancement grant @s only equilibrium:sip", "advancement grant @s only equilibrium:waterskin", "advancement grant @s only equilibrium:fire"), Views::achievements),
            // from the hand, with real key presses
            new View("drink-tea", p -> {
                p.closeContainer();
                run(p, "advancement grant @s only equilibrium:waterskin", "equilibrium set thirst 4", "tp @s ~ 250 ~ 0 -60");
                p.getInventory().setItem(3, stacks("herbalbrews:green_tea").getFirst());
            }, false, 3, false))
            .filter(v -> System.getenv("EQ_VIEWS") == null || v.name.matches(System.getenv("EQ_VIEWS"))).toList();

    private static int ticks, view;

    private static List<ItemStack> stacks(String... ids) { return Stream.of(ids).map(i -> new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(i)))).toList(); }

    private static ItemStack lined(String armour, String lining) {
        CraftingInput in = CraftingInput.of(2, 1, stacks(armour, lining));
        var level = Minecraft.getInstance().level;
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, level).orElseThrow().value().assemble(in, level.registryAccess());
    }

    /** Every item with values must say so, whatever other mods do to its tooltip. */
    private static void tooltips(Minecraft mc) {
        List<String> silent = new ArrayList<>();
        int ok = 0;
        for (var item : BuiltInRegistries.ITEM) {
            ItemStack s = new ItemStack(item);
            List<Component> ours = new ArrayList<>(FoodTooltip.lines(s));
            ours.addAll(ClothingTooltip.lines(s));
            if (ours.isEmpty()) continue;
            if (s.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL).containsAll(ours)) ok++;
            else silent.add(item.toString());
        }
        Equilibrium.LOG.info("VIEW tooltips of {} items say it; silent: {}", ok, silent);
    }

    private static void achievements(Minecraft mc) {
        ClientAdvancements a = mc.player.connection.getAdvancements();
        mc.setScreen(new AdvancementsScreen(a));
        a.setSelectedTab(a.get(Equilibrium.id("root")), true);
    }

    /** A clean platform with both machines in front of the player, facing that way. */
    private static void machines(ServerPlayer p, String boiler, String filterer) {
        p.closeContainer();
        run(p, "gamemode survival", "effect clear @s", "time set 6000", "weather clear", "equilibrium set thirst 20", "equilibrium set body 37", "execute align xz positioned ~0.5 250 ~0.5 run tp @s ~ 250 ~ 0 35");
        run(p, "fill ~-4 249 ~-4 ~4 249 ~4 minecraft:stone", "fill ~-4 250 ~-4 ~4 253 ~4 minecraft:air", "setblock ~-1 250 ~2 equilibrium:water_boiler[facing=" + boiler + "]", "setblock ~1 250 ~2 equilibrium:water_filterer[facing=" + filterer + "]");
        for (int i = 0; i < ITEMS.size(); i++) p.getInventory().setItem(i, ITEMS.get(i).copy());
        p.getInventory().setItem(7, new ItemStack(ModBlocks.BOILER));
        p.getInventory().setItem(8, new ItemStack(ModBlocks.FILTERER));
    }

    @SuppressWarnings("unchecked")
    private static <E extends MachineEntity> E at(ServerPlayer p, BlockPos from) { return (E) p.level().getBlockEntity(from.offset(p.getBlockX(), 0, p.getBlockZ())); }

    /** The filterer half way through a bag. */
    private static void filter(ServerPlayer p) {
        FiltererEntity f = at(p, FILTERER);
        f.setItem(0, WaterGameTest.skin(ModItems.WATER_BAG, 30, WaterQuality.BOILED));
        f.setItem(1, new ItemStack(net.minecraft.world.item.Items.SAND, 3));
        f.setItem(2, new ItemStack(net.minecraft.world.item.Items.COAL_BLOCK, 2));
        f.setItem(3, new ItemStack(net.minecraft.world.item.Items.WHITE_WOOL, 5));
        run(p, "data merge block ~1 250 ~2 {progress:600}");
    }

    private static void shiftClick(Minecraft mc, int hotbar) {
        MachineMenu m = (MachineMenu) mc.player.containerMenu;
        mc.gameMode.handleInventoryMouseClick(m.containerId, m.machine.slots() + 27 + hotbar, 0, ClickType.QUICK_MOVE, mc.player);
    }

    /** Puts the game's idea of the mouse on a slot, without moving the real one. */
    private static void point(Minecraft mc, int slot) {
        Slot s = mc.player.containerMenu.getSlot(slot);
        double scale = mc.getWindow().getGuiScale();
        set(mc, "xpos", scale * ((mc.screen.width - 176) / 2 + s.x + 8));
        set(mc, "ypos", scale * ((mc.screen.height - 166) / 2 + s.y + 8));
    }

    private static void set(Minecraft mc, String field, double value) {
        try {
            var f = MouseHandler.class.getDeclaredField(field);
            f.setAccessible(true);
            f.setDouble(mc.mouseHandler, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void run(ServerPlayer p, String... commands) {
        for (String c : commands) p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), c);
    }

    @Override public void onInitializeClient() {
        if (!Boolean.getBoolean("equilibrium.views")) return;
        skipFirstLaunchScreen();
        ClientTickEvents.END_CLIENT_TICK.register(Views::tick);
    }

    /** A new run folder would stop at the narrator screen. The game reads its options after this. */
    private static void skipFirstLaunchScreen() {
        Path options = FabricLoader.getInstance().getGameDir().resolve("options.txt");
        if (Files.exists(options)) return;
        try {
            Files.writeString(options, "onboardAccessibility:false\ntutorialStep:none\nsoundCategory_master:0.0\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** "Experimental settings": the world is only a copy, so no backup. */
    private static void confirm(Screen screen) {
        for (GuiEventListener c : List.copyOf(screen.children()))
            if (c instanceof Button b && b.getMessage().getContents() instanceof TranslatableContents t && (t.getKey().equals("selectWorld.backupJoinSkipButton") || t.getKey().equals("gui.yes") || t.getKey().equals("gui.proceed"))) { b.onPress(); return; }
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null && mc.screen != null) confirm(mc.screen);
        if (mc.player == null || mc.getSingleplayerServer() == null || ++ticks < LOADING) return;
        int t = ticks - LOADING;
        mc.options.pauseOnLostFocus = false;
        View now = view < VIEWS.size() ? VIEWS.get(view) : null;
        boolean use = now != null && now.slot >= 0 && t % WAIT > 9 && t % WAIT < WAIT - 1;
        if (use) mc.player.getInventory().selected = now.slot;
        mc.options.keyUse.setDown(use);
        mc.options.keyShift.setDown(use && now.sneak);
        if (t % WAIT == 0) {
            if (view == VIEWS.size()) { mc.stop(); return; }
            View v = VIEWS.get(view);
            ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
            mc.getSingleplayerServer().execute(() -> v.setup.accept(p));
            mc.gui.getChat().clearMessages(true);
            mc.setScreen(v.items ? new Items(ITEMS) : null);
        } else if (t % WAIT == CLIENT && now.client != null) {
            now.client.accept(mc);
        } else if (t % WAIT == WAIT - 2) {          // a frame before the picture
            mc.gui.getChat().clearMessages(true);
            mc.getToasts().clear();
        } else if (t % WAIT == WAIT - 1) {
            ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
            if (!p.isAlive()) { Equilibrium.LOG.error("VIEW {}: the player is dead", now.name); mc.stop(); return; }
            ItemStack held = p.getMainHandItem();
            Equilibrium.LOG.info("VIEW {}: thirst server {} client {}, holding {} with {} gulps of {}", now.name, PlayerState.of(p).thirst(), PlayerState.of(mc.player).thirst(), held, Water.gulps(held), Water.quality(held));
            if (p.containerMenu instanceof MachineMenu m) Equilibrium.LOG.info("VIEW {}: slots {}, client {}, progress {} of {}", now.name, m.getItems().subList(0, m.machine.slots()), mc.player.containerMenu.getItems().subList(0, m.machine.slots()), m.data(0), m.data(1));
            Screenshot.grab(mc.gameDirectory, "eq-" + VIEWS.get(view++).name + ".png", mc.getMainRenderTarget(), c -> Equilibrium.LOG.info("VIEW {}", c.getString()));
        }
    }

    /** Items with their tooltips. */
    private static final class Items extends Screen {
        private final List<ItemStack> items;
        private final int columns, rowHeight;

        Items(List<ItemStack> items) { this(items, 2, 56); }

        Items(List<ItemStack> items, int columns, int rowHeight) {
            super(Component.empty());
            this.items = items;
            this.columns = columns;
            this.rowHeight = rowHeight;
        }

        @Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
            g.fill(0, 0, width, height, 0xFF8B8B8B);
            for (int i = 0; i < items.size(); i++) {
                int x = 10 + i % columns * width / columns, y = 20 + i / columns * rowHeight;
                g.renderItem(items.get(i), x, y);
                g.renderItemDecorations(font, items.get(i), x, y);
                g.renderTooltip(font, items.get(i), x + 14, y + 12);
            }
        }
    }
}
