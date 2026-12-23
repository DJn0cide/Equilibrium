package com.equilibrium.mod.water;

import com.equilibrium.core.Thirst;
import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.ModRules;
import com.equilibrium.mod.net.DrinkPayload;
import com.equilibrium.mod.player.Milestones;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Sickness;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Every gulp of water ends up here. */
public final class Drinking {
    private Drinking() {}

    static void register() {
        UseItemCallback.EVENT.register((p, level, hand) -> {
            ItemStack s = p.getItemInHand(hand);
            return Water.isBottle(s) && refuses(p) ? InteractionResultHolder.fail(s) : InteractionResultHolder.pass(s);
        });
        ServerPlayNetworking.registerGlobalReceiver(DrinkPayload.TYPE, (payload, context) -> byHand(context.player()));
    }

    /** A bar that looks full takes nothing. Creative players may always drink, without effect. */
    public static boolean refuses(Player p) { return PlayerTicker.active(p) && Thirst.shown(PlayerState.of(p).thirst()) >= Thirst.MAX; }

    public static void gulp(ServerPlayer p, WaterQuality q) {
        if (!PlayerTicker.active(p)) return;
        PlayerState state = PlayerState.of(p);
        state.setThirst(state.thirst() + q.points());
        if (q == WaterQuality.DIRTY) Milestones.reach(p, "sip");
        if (makesIll(q, ModRules.illness(p.level()), p.getRandom())) Sickness.start(p);
        PlayerTicker.resend(p);
    }

    /** @param factor 1 = the normal chance */
    public static boolean makesIll(WaterQuality q, double factor, RandomSource random) { return random.nextDouble() < factor * q.illness(); }

    /** A gulp of open water from the hand, if the player really can: the client only asks. */
    public static boolean byHand(ServerPlayer p) {
        if (!PlayerTicker.active(p) || !handReady(p)) return false;
        BlockPos water = WaterSources.lookedAt(p);
        if (water == null || !PlayerState.of(p).gulpByHand(p.level().getGameTime())) return false;
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.5f, 0.9f + 0.2f * p.getRandom().nextFloat());
        gulp(p, WaterSources.at(p.level(), water));
        return true;
    }

    /** Sneaking with an empty hand, and thirsty. */
    public static boolean handReady(Player p) { return p.isShiftKeyDown() && p.getMainHandItem().isEmpty() && !p.isUsingItem() && !refuses(p); }
}
