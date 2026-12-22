package com.equilibrium.mod.item;

import com.equilibrium.core.Thirst;
import com.equilibrium.mod.player.Milestones;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What food and drink do to the body, whether from the hand or from a dish on the table. Server thread only, except {@link #wants}. */
public final class Eating {
    private Eating() {}

    /** A player using a block. If that feeds them, they ate from it. */
    public static final class AtBlock {
        private final ServerPlayer player;
        private Item dish;
        private boolean fed;

        private AtBlock(ServerPlayer player, Item dish) {
            this.player = player;
            this.dish = dish;
        }
    }

    private static volatile AtBlock using;

    public static void eaten(ServerPlayer p, FoodValue v) {
        if (!PlayerTicker.active(p)) return;
        PlayerState state = PlayerState.of(p);
        state.setThirst(state.thirst() + v.hydration());
        if (v.warmth() != 0) state.warm(v.warmth());
        if (v.warmth() > 0) Milestones.warmed(p);
        PlayerTicker.resend(p);
    }

    /** Whether the player may eat it on a full stomach, because it quenches their thirst. Both sides. */
    public static boolean wants(Player p, ItemStack s) {
        FoodValue v = FoodKinds.of(s);
        return v != null && v.hydration() > 0 && PlayerTicker.active(p) && Thirst.shown(PlayerState.of(p).thirst()) < Thirst.MAX;
    }

    public static AtBlock startUsing(ServerPlayer p, BlockState s) {
        return using = new AtBlock(p, s.getBlock() instanceof CandleCakeBlock ? Items.CAKE : s.getBlock().asItem());
    }

    public static void stopUsing(AtBlock b) {
        using = null;
        FoodValue v = b.fed ? FoodKinds.KINDS.of(b.dish) : null;
        if (v != null) eaten(b.player, v);
    }

    /** The block being used gave out this dish. */
    public static void served(ItemStack s) {
        AtBlock b = using;          // the client thread of a single player game also comes by here
        if (b != null && s != null && !s.isEmpty()) b.dish = s.getItem();
    }

    /** Food went into this stomach. */
    public static void fed(FoodData f) {
        AtBlock b = using;
        if (b != null && b.player.getFoodData() == f) b.fed = true;
    }
}
