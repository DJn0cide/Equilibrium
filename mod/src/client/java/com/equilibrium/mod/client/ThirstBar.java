package com.equilibrium.mod.client;

import com.equilibrium.core.Thirst;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.Sickness;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;

/** Ten drops above hunger, green while ill. They shake when too low to heal. */
final class ThirstBar {
    private ThirstBar() {}

    private static final ResourceLocation EMPTY = icon("empty"), FULL = icon("full"), HALF = icon("half"), FULL_ILL = icon("full_ill"), HALF_ILL = icon("half_ill");
    private static final int ICONS = 10, SIZE = 9, APART = 8, RIGHT = 91, MOUNT_HEARTS = 30;
    private static final RandomSource RANDOM = RandomSource.create();

    private static ResourceLocation icon(String name) { return Equilibrium.id("hud/thirst_" + name); }

    static void register() { HudRenderCallback.EVENT.register(ThirstBar::render); }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || mc.gameMode == null || !mc.gameMode.canHurtPlayer() || mc.getCameraEntity() != p || p.level().getDifficulty() == Difficulty.PEACEFUL) return;
        int points = Thirst.shown(PlayerState.of(p).thirst()), right = g.guiWidth() / 2 + RIGHT - SIZE;
        int top = Thirst.barTop(g.guiHeight(), mountRows(p), p.isEyeInFluid(FluidTags.WATER) || p.getAirSupply() < p.getMaxAirSupply());
        boolean ill = Sickness.of(p), shake = points <= Thirst.NO_HEALING && mc.gui.getGuiTicks() % (points * 3 + 1) == 0;
        RenderSystem.enableBlend();
        for (int i = 0; i < ICONS; i++) {
            int x = right - i * APART, y = top + (shake ? RANDOM.nextInt(3) - 1 : 0);
            g.blitSprite(EMPTY, x, y, SIZE, SIZE);
            if (2 * i + 1 < points) g.blitSprite(ill ? FULL_ILL : FULL, x, y, SIZE, SIZE);
            else if (2 * i + 1 == points) g.blitSprite(ill ? HALF_ILL : HALF, x, y, SIZE, SIZE);
        }
        RenderSystem.disableBlend();
    }

    /** Rows of hearts that a mount shows in place of hunger. */
    private static int mountRows(LocalPlayer p) {
        if (!(p.getVehicle() instanceof LivingEntity v) || !v.showVehicleHealth()) return 0;
        int hearts = Math.min(MOUNT_HEARTS, (int) (v.getMaxHealth() + 0.5f) / 2);
        return (hearts + ICONS - 1) / ICONS;
    }
}
