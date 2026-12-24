package com.equilibrium.mod.item;

import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.water.WaterTooltip;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/** What the tooltip says about food and drink: drops of the thirst bar, and warmth. */
public final class FoodTooltip {
    private FoodTooltip() {}

    private static final int WARM = 0xE08A3C, COOL = 0x45A3BB;

    /** Empty if it does neither. */
    public static List<Component> lines(ItemStack s) {
        FoodValue v = FoodKinds.of(s);
        if (v == null) return List.of();
        List<Component> out = new ArrayList<>();
        if (v.hydration() != 0) {
            MutableComponent drops = WaterTooltip.drops(signed(v.hydration() / WaterTooltip.PER_DROP));
            boolean onlyPlaced = s.getItem() instanceof BlockItem && !s.has(DataComponents.FOOD) && s.getUseAnimation() != UseAnim.DRINK;
            out.add(onlyPlaced ? drops.append(" ").append(Component.translatable("tooltip.equilibrium.per_bite")) : drops);
        }
        if (v.warmth() != 0) out.add(Component.translatable("tooltip.equilibrium.warmth", signed(v.warmth()), PlayerState.WARMTH_SECONDS / 60).withColor(v.warmth() > 0 ? WARM : COOL));
        return out;
    }

    /** With its sign, and decimals only if there are any. */
    static String signed(double v) { return (v > 0 ? "+" : "") + plain(v); }

    public static String plain(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
