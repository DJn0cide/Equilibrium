package com.equilibrium.mod.client;

import com.equilibrium.core.Signs;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Frost, heat and droplets at the edges of the screen, below the rest of the HUD. Plain textures, and nothing at all while the body is fine. */
public final class ScreenEffects {
    private ScreenEffects() {}

    private static final ResourceLocation FROST = texture("frost_edge"), HEAT = texture("heat_edge"), DROPLETS = texture("droplets");
    private static final int WARM = 0xFFFF9A3C, BURNING = 0xFFD0201A, WHITE = 0xFFFFFFFF, BEHIND = -90;
    private static final float PER_SECOND = 0.5f, TICKS_PER_SECOND = 20;

    private static LocalPlayer player;
    private static float frost, heat, droplets;

    private static ResourceLocation texture(String name) { return Equilibrium.id("textures/misc/" + name + ".png"); }

    /** At the end of the game's own overlays, so not with the HUD hidden. */
    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p != player) { player = p; frost = heat = droplets = 0; }          // another world, or another life
        if (p == null) return;
        PlayerState s = PlayerState.of(p);
        float full = PlayerTicker.active(p) && mc.getCameraEntity() == p ? EquilibriumClient.settings().screenEffects() / 100f : 0, step = PER_SECOND * delta.getRealtimeDeltaTicks() / TICKS_PER_SECOND;
        frost = Mth.approach(frost, full * (float) Signs.frost(s.body()), step);
        heat = Mth.approach(heat, full * (float) Signs.heat(s.body()), step);
        droplets = Mth.approach(droplets, full * (float) Signs.droplets(s.wetness()), step);
        draw(g, DROPLETS, WHITE, droplets);
        draw(g, FROST, WHITE, frost);
        draw(g, HEAT, FastColor.ARGB32.lerp(heat, WARM, BURNING), heat);
    }

    /** Not with {@code GuiGraphics.blit}: ImmediatelyFast draws that with a shader that drops everything below 10% opacity, which cuts soft edges off. */
    private static void draw(GuiGraphics g, ResourceLocation texture, int colour, float alpha) {
        if (alpha <= 0) return;
        Matrix4f pose = g.pose().last().pose();
        int w = g.guiWidth(), h = g.guiHeight();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShaderColor(FastColor.ARGB32.red(colour) / 255f, FastColor.ARGB32.green(colour) / 255f, FastColor.ARGB32.blue(colour) / 255f, alpha);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(pose, 0, 0, BEHIND).setUv(0, 0);
        b.addVertex(pose, 0, h, BEHIND).setUv(0, 1);
        b.addVertex(pose, w, h, BEHIND).setUv(1, 1);
        b.addVertex(pose, w, 0, BEHIND).setUv(1, 0);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
