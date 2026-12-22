package com.equilibrium.mod.test;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.water.ModItems;
import com.equilibrium.mod.water.Water;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Screenshots of everything the mod draws, in a copy of the scenes world: {@code ./gradlew :mod:runViews -PwithGeoforge}. Closes itself. */
public final class Views implements ClientModInitializer {
    /**
     * @param setup runs on the server
     * @param slot  hotbar slot whose item is used all the time, or -1
     */
    private record View(String name, Consumer<ServerPlayer> setup, boolean items, int slot, boolean sneak) {
        View(String name, Consumer<ServerPlayer> setup, boolean items) { this(name, setup, items, -1, false); }
    }

    private static final int LOADING = 200, WAIT = 50;
    private static final List<ItemStack> ITEMS = List.of(new ItemStack(ModItems.WATERSKIN), WaterGameTest.skin(ModItems.WATERSKIN, 5, WaterQuality.DIRTY), new ItemStack(ModItems.BIG_WATERSKIN),
            WaterGameTest.skin(ModItems.BIG_WATERSKIN, 9, WaterQuality.BOILED), new ItemStack(ModItems.WATER_BAG), WaterGameTest.skin(ModItems.WATER_BAG, 30, WaterQuality.CLEAN),
            WaterGameTest.skin(ModItems.WATERSKIN, 2, WaterQuality.SALTY), WaterGameTest.bottle());
    private static final List<View> VIEWS = List.of(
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
            new View("drink-by-hand", p -> run(p, "fill ~-1 249 ~-1 ~1 249 ~1 minecraft:stone", "tp @s ~ 250 ~ 0 90", "setblock ~ 250 ~ minecraft:water", "equilibrium set thirst 4"), false, 8, true),
            new View("drink-from-bag", p -> run(p, "setblock ~ 250 ~ minecraft:air", "effect clear @s", "equilibrium set thirst 4"), false, 5, false),
            new View("fill-at-cauldron", p -> run(p, "setblock ~ 249 ~ minecraft:water_cauldron[level=3]", "tp @s ~ 250 ~ 0 90", "equilibrium set thirst 20"), false, 2, false),
            new View("fill-at-water", p -> run(p, "setblock ~ 249 ~ minecraft:stone", "setblock ~ 250 ~ minecraft:water", "tp @s ~ 250 ~ 0 90"), false, 0, false));

    private static int ticks, view;

    private static void run(ServerPlayer p, String... commands) {
        for (String c : commands) p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), c);
    }

    @Override public void onInitializeClient() { if (Boolean.getBoolean("equilibrium.views")) ClientTickEvents.END_CLIENT_TICK.register(Views::tick); }

    private static void tick(Minecraft mc) {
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
            mc.setScreen(v.items ? new Items() : null);
        } else if (t % WAIT == WAIT - 1) {
            ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
            ItemStack held = p.getMainHandItem();
            Equilibrium.LOG.info("VIEW {}: thirst server {} client {}, holding {} with {} gulps of {}", now.name, PlayerState.of(p).thirst(), PlayerState.of(mc.player).thirst(), held, Water.gulps(held), Water.quality(held));
            Screenshot.grab(mc.gameDirectory, "eq-" + VIEWS.get(view++).name + ".png", mc.getMainRenderTarget(), c -> Equilibrium.LOG.info("VIEW {}", c.getString()));
        }
    }

    /** Every container with its tooltip. */
    private static final class Items extends Screen {
        Items() { super(Component.empty()); }

        @Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
            g.fill(0, 0, width, height, 0xFF8B8B8B);
            for (int i = 0; i < ITEMS.size(); i++) {
                int x = 10 + i % 2 * width / 2, y = 20 + i / 2 * 56;
                g.renderItem(ITEMS.get(i), x, y);
                g.renderItemDecorations(font, ITEMS.get(i), x, y);
                g.renderTooltip(font, ITEMS.get(i), x + 14, y + 12);
            }
        }
    }
}
