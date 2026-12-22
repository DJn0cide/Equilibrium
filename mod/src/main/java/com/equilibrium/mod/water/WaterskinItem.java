package com.equilibrium.mod.water;

import com.equilibrium.core.WaterQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Waterskin, big waterskin and water bag: they differ only in size. Use fills at open water and drinks elsewhere; sneaking pours out. */
public final class WaterskinItem extends Item {
    private static final int DRINK_TICKS = 32, BAR = 13;

    private final int capacity;

    WaterskinItem(int capacity) {
        super(new Properties().stacksTo(1));
        this.capacity = capacity;
    }

    public int capacity() { return capacity; }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        boolean sneaking = p.isSecondaryUseActive();
        BlockPos water = WaterSources.lookedAt(p);
        if (water != null && Water.hasRoom(s)) {
            WaterQuality q = WaterSources.at(level, water);
            if (sneaking || !Water.spoils(s, q)) {
                Water.add(s, capacity, q);
                return done(level, p, s, SoundEvents.BOTTLE_FILL);
            }
        }
        if (water == null && sneaking && Water.gulps(s) > 0) {
            Water.set(s, 0, null);
            return done(level, p, s, SoundEvents.BOTTLE_EMPTY);
        }
        if (Water.gulps(s) == 0 || Drinking.refuses(p)) return InteractionResultHolder.fail(s);
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    private static InteractionResultHolder<ItemStack> done(Level level, Player p, ItemStack s, SoundEvent sound) {
        p.playSound(sound, 1, 1);
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }

    @Override public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer p && Water.gulps(s) > 0) Drinking.gulp(p, p.hasInfiniteMaterials() ? Water.quality(s) : Water.take(s));
        return s;
    }

    @Override public int getUseDuration(ItemStack s, LivingEntity entity) { return DRINK_TICKS; }

    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }

    @Override public boolean isBarVisible(ItemStack s) { return Water.gulps(s) > 0; }

    @Override public int getBarWidth(ItemStack s) { return Math.max(1, Math.round((float) BAR * Water.gulps(s) / capacity)); }

    @Override public int getBarColor(ItemStack s) { return Water.quality(s) == WaterQuality.CLEAN ? WaterTooltip.BLUE : WaterTooltip.GREEN; }
}
