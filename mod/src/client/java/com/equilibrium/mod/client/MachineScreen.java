package com.equilibrium.mod.client;

import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.machine.Machine;
import com.equilibrium.mod.machine.MachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The screen of both machines. Positions as in docs/TEXTURES.md. An empty slot tells what it wants. */
final class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final Part FLAME = new Part("water_boiler/lit", 81, 36, 14, 14), BUBBLES = new Part("water_boiler/bubbles", 60, 14, 12, 29), DRIP = new Part("water_filterer/drip", 84, 35, 8, 16);

    /** A picture that shows a share of itself. */
    private record Part(ResourceLocation sprite, int x, int y, int width, int height) {
        Part(String name, int x, int y, int width, int height) { this(Equilibrium.id("container/" + name), x, y, width, height); }

        /** @param of 0 while there is nothing to show */
        private int shown(int part, int of) { return of <= 0 ? 0 : Math.clamp((long) Math.ceil((double) height * part / of), 0, height); }

        void fromBottom(GuiGraphics g, int left, int top, int part, int of) {
            int h = shown(part, of);
            if (h > 0) g.blitSprite(sprite, width, height, 0, height - h, left + x, top + y + height - h, width, h);
        }

        void fromTop(GuiGraphics g, int left, int top, int part, int of) {
            int h = shown(part, of);
            if (h > 0) g.blitSprite(sprite, width, height, 0, 0, left + x, top + y, width, h);
        }
    }

    private final ResourceLocation background;

    MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        background = Equilibrium.id("textures/gui/container/" + menu.machine.id() + ".png");
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override protected void renderBg(GuiGraphics g, float delta, int mouseX, int mouseY) {
        g.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int progress = menu.data(0), duration = menu.data(1);
        if (menu.machine == Machine.BOILER) {
            FLAME.fromBottom(g, leftPos, topPos, menu.data(2), menu.data(3));
            BUBBLES.fromBottom(g, leftPos, topPos, progress, duration);
        } else DRIP.fromTop(g, leftPos, topPos, progress, duration);
    }

    @Override protected void renderTooltip(GuiGraphics g, int mouseX, int mouseY) {
        super.renderTooltip(g, mouseX, mouseY);
        if (hoveredSlot != null && hoveredSlot.index < menu.machine.slots() && !hoveredSlot.hasItem() && menu.getCarried().isEmpty())
            g.renderTooltip(font, Component.translatable("gui.equilibrium." + menu.machine.id() + ".slot" + hoveredSlot.index), mouseX, mouseY);
    }
}
