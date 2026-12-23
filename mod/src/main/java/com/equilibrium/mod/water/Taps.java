package com.equilibrium.mod.water;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.player.Milestones;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Blocks to fill bottles and our containers from: cauldrons (one gulp per level) and Farm & Charm's well (one level fills any container). Also pours water
 * bottles into cauldrons. The client does not know the quality in a cauldron, so it never decides on it.
 */
final class Taps {
    private Taps() {}

    private static final boolean WELLS = FabricLoader.getInstance().isModLoaded("farm_and_charm");

    static void register() { UseBlockCallback.EVENT.register(Taps::use); }

    private static InteractionResult use(Player p, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack s = p.getItemInHand(hand);
        boolean skin = s.getItem() instanceof WaterskinItem, sneaking = p.isSecondaryUseActive();
        if (p.isSpectator() || !skin && (sneaking || !s.is(Items.GLASS_BOTTLE) && !Water.isBottle(s))) return InteractionResult.PASS;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (Water.isBottle(s)) return pour(p, level, hand, pos, state, s);
        int levels = CauldronWater.level(state);
        boolean well = levels == 0 && WELLS && TimberWell.hasWater(state);
        if (levels == 0 && !well) return InteractionResult.PASS;
        if (skin && !Water.hasRoom(s)) return sneaking ? InteractionResult.FAIL : InteractionResult.PASS;       // sneaking must not pour it out here
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;

        WaterQuality q = well ? WaterQuality.BOILED : CauldronWater.get(server, pos);
        int used = 1;
        if (!skin) {
            ItemStack filled = PotionContents.createItemStack(Items.POTION, Potions.WATER);
            Water.set(filled, 1, q);
            p.setItemInHand(hand, ItemUtils.createFilledResult(s, p, filled));
        } else if (Water.spoils(s, q) && !sneaking) {
            p.displayClientMessage(Component.translatable("message.equilibrium.worse_water"), true);
            return InteractionResult.CONSUME;
        } else {
            used = Water.add(s, well ? Water.capacity(s) : levels, q);
        }
        if (q == WaterQuality.BOILED && p instanceof ServerPlayer sp) Milestones.reach(sp, "rain");
        if (well) TimberWell.take(level, pos, state);
        else level.setBlockAndUpdate(pos, levels == used ? Blocks.CAULDRON.defaultBlockState() : state.setValue(LayeredCauldronBlock.LEVEL, levels - used));
        sound(level, pos, SoundEvents.BOTTLE_FILL);
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult pour(Player p, Level level, InteractionHand hand, BlockPos pos, BlockState state, ItemStack s) {
        int levels = CauldronWater.level(state);
        if (levels == 0 && !state.is(Blocks.CAULDRON) || levels == LayeredCauldronBlock.MAX_FILL_LEVEL) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        CauldronWater.adding(level, pos, Water.quality(s), () -> level.setBlockAndUpdate(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, levels + 1)));
        p.setItemInHand(hand, ItemUtils.createFilledResult(s, p, new ItemStack(Items.GLASS_BOTTLE)));
        sound(level, pos, SoundEvents.BOTTLE_EMPTY);
        return InteractionResult.SUCCESS;
    }

    private static void sound(Level level, BlockPos pos, SoundEvent sound) { level.playSound(null, pos, sound, SoundSource.BLOCKS, 1, 1); }
}
