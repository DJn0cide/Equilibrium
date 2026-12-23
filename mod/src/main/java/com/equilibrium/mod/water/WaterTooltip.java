package com.equilibrium.mod.water;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.Equilibrium;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;

/** What the tooltip says about the water in an item. The drop is a letter of our own font ({@code font/icons.json}), drawn with the icon of the thirst bar. */
public final class WaterTooltip {
    private WaterTooltip() {}

    public static final String BLUE_DROP = "\uE000", GREEN_DROP = "\uE001";
    static final int BLUE = 0x45A3BB, GREEN = 0x5C9E12;
    private static final Style ICONS = Style.EMPTY.withFont(Equilibrium.id("icons")).withColor(ChatFormatting.WHITE);
    /** Points of the bar per drop icon. */
    public static final int PER_DROP = 2;

    /** Empty if the item is no water container. */
    public static List<Component> lines(ItemStack s) {
        if (!Water.isContainer(s)) return List.of();
        WaterQuality q = Water.quality(s);
        int room = (int) (Water.capacity(s) * WaterQuality.CLEAN.points()) / PER_DROP;
        if (q == null) return List.of(line(BLUE_DROP, "0/" + room, Component.translatable("tooltip.equilibrium.empty")));
        int drops = (int) (Water.gulps(s) * q.points()) / PER_DROP;
        Component first = line(q == WaterQuality.CLEAN ? BLUE_DROP : GREEN_DROP, drops < 0 ? "" + drops : drops + "/" + room, Component.translatable("item.equilibrium.water." + Water.name(q)));
        if (q == WaterQuality.SALTY) return List.of(first, Component.translatable("tooltip.equilibrium.salty").withStyle(ChatFormatting.DARK_GRAY));
        if (q.illness() == 0) return List.of(first);
        return List.of(first, Component.translatable("tooltip.equilibrium.illness", (int) Math.round(100 * q.illness())).withStyle(ChatFormatting.DARK_GRAY));
    }

    private static MutableComponent line(String drop, String amount, Component name) { return icon(drop, amount).append(" ").append(name); }

    /** A blue drop and an amount. */
    public static MutableComponent drops(String amount) { return icon(BLUE_DROP, amount); }

    private static MutableComponent icon(String drop, String amount) {
        return Component.empty().withStyle(ChatFormatting.GRAY).append(Component.literal(drop).withStyle(ICONS)).append(" " + amount);
    }
}
