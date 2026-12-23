package com.equilibrium.mod.client;

import com.equilibrium.core.Body;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.client.mixin.ContainerScreenAccessor;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.Status;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A small icon in the inventory's player picture; pointing at it tells everything about the body. */
final class BodyIcon {
    private BodyIcon() {}

    static final ResourceLocation COLD = icon("cold"), FINE = icon("fine"), HOT = icon("hot");
    static final int SIZE = 9;
    /** Inside the picture's top left corner, in front of the figure. */
    private static final int X = 28, Y = 10, IN_FRONT = 200;
    /** Below this width the open recipe book takes the inventory's place. */
    private static final int NARROW = 379;

    private static ResourceLocation icon(String name) { return Equilibrium.id("status/body_" + name); }

    static void register() {
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof InventoryScreen s) ScreenEvents.afterRender(s).register((x, g, mouseX, mouseY, delta) -> render(s, g, mouseX, mouseY));
        });
    }

    private static void render(InventoryScreen s, GuiGraphics g, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        List<Component> lines = mc.player == null ? List.of() : Status.lines(mc.player, EquilibriumClient.settings().exactNumbers());
        if (lines.isEmpty() || s.width < NARROW && s.getRecipeBookComponent().isVisible()) return;
        int x = ((ContainerScreenAccessor) s).equilibrium$left() + X, y = ((ContainerScreenAccessor) s).equilibrium$top() + Y, side = Body.stage(PlayerState.of(mc.player).body()).compareTo(Body.Stage.NORMAL);
        g.pose().pushPose();
        g.pose().translate(0, 0, IN_FRONT);
        g.blitSprite(side < 0 ? COLD : side > 0 ? HOT : FINE, x, y, SIZE, SIZE);
        g.pose().popPose();
        if (mouseX >= x && mouseX < x + SIZE && mouseY >= y && mouseY < y + SIZE) g.renderComponentTooltip(mc.font, lines, mouseX, mouseY);
    }
}
