package com.equilibrium.mod.client;

import com.equilibrium.core.Thirst;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.Sickness;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiSpriteManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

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
        GuiSpriteManager sprites = mc.getGuiSprites();
        TextureAtlasSprite empty = sprites.getSprite(EMPTY), full = sprites.getSprite(ill ? FULL_ILL : FULL), half = sprites.getSprite(ill ? HALF_ILL : HALF);
        // all sprites are on one texture, so one draw is enough
        Matrix4f pose = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = 0; i < ICONS; i++) {
            int x = right - i * APART, y = top + (shake ? RANDOM.nextInt(3) - 1 : 0);
            quad(b, pose, x, y, empty);
            if (2 * i + 1 < points) quad(b, pose, x, y, full);
            else if (2 * i + 1 == points) quad(b, pose, x, y, half);
        }
        RenderSystem.setShaderTexture(0, empty.atlasLocation());
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private static void quad(BufferBuilder b, Matrix4f pose, int x, int y, TextureAtlasSprite s) {
        b.addVertex(pose, x, y, 0).setUv(s.getU0(), s.getV0());
        b.addVertex(pose, x, y + SIZE, 0).setUv(s.getU0(), s.getV1());
        b.addVertex(pose, x + SIZE, y + SIZE, 0).setUv(s.getU1(), s.getV1());
        b.addVertex(pose, x + SIZE, y, 0).setUv(s.getU1(), s.getV0());
    }

    /** Rows of hearts that a mount shows in place of hunger. */
    private static int mountRows(LocalPlayer p) {
        if (!(p.getVehicle() instanceof LivingEntity v) || !v.showVehicleHealth()) return 0;
        int hearts = Math.min(MOUNT_HEARTS, (int) (v.getMaxHealth() + 0.5f) / 2);
        return (hearts + ICONS - 1) / ICONS;
    }
}
