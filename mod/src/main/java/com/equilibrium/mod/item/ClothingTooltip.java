package com.equilibrium.mod.item;

import com.equilibrium.core.Body;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** What the tooltip says about clothes, and about what clothes are lined with. */
public final class ClothingTooltip {
    private ClothingTooltip() {}

    /** Empty for anything that counts like an empty slot and is no lining. */
    public static List<Component> lines(ItemStack s) {
        List<Component> out = new ArrayList<>();
        ClothingValue v = Wearing.value(s);
        if (!v.equals(ClothingValue.BARE)) out.add(line("clothing", FoodTooltip.plain(v.insulation()), FoodTooltip.plain(v.breathability())));
        Lining in = Linings.of(s), material = Linings.KINDS.of(s.getItem());
        if (in != null) out.add(in.ice() ? line("lined_ice", Linings.material(s).getDescription(), cooling()) : line("lined", Linings.material(s).getDescription()));
        if (material != null) out.add(line("lines", material.ice() ? Component.translatable("tooltip.equilibrium.lines.ice", cooling()) : changes(material)));
        else if (Linings.makesCloth(s)) out.add(line("loom", Linings.WOOL_PER_CLOTH));
        return out;
    }

    private static String cooling() { return FoodTooltip.plain(Body.ICE_COOLING); }

    /** Only what the lining changes. */
    private static Component changes(Lining l) {
        MutableComponent out = Component.empty();
        if (l.insulation() != 0) out.append(Component.translatable("tooltip.equilibrium.lines.insulation", FoodTooltip.signed(l.insulation())));
        if (l.insulation() != 0 && l.breathability() != 0) out.append(", ");
        if (l.breathability() != 0) out.append(Component.translatable("tooltip.equilibrium.lines.breathability", FoodTooltip.signed(l.breathability())));
        return out;
    }

    private static Component line(String key, Object... args) { return Component.translatable("tooltip.equilibrium." + key, args).withStyle(ChatFormatting.GRAY); }
}
