package com.equilibrium.mod.water;

import com.equilibrium.core.WaterQuality;
import com.equilibrium.mod.Equilibrium;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Locale;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

/** The water inside an item. The only place that reads or changes it. No mark means dirty, so bottles of other origin still stack and work. */
public final class Water {
    private Water() {}

    public static final Codec<WaterQuality> QUALITY_CODEC = Codec.STRING.comapFlatMap(name -> {
        for (WaterQuality q : WaterQuality.values()) if (name(q).equals(name)) return DataResult.success(q);
        return DataResult.error(() -> "Unknown water: " + name);
    }, Water::name);

    private static final DataComponentType<WaterQuality> QUALITY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Equilibrium.id("water_quality"),
            DataComponentType.<WaterQuality>builder().persistent(QUALITY_CODEC)
                    .networkSynchronized(ByteBufCodecs.idMapper(ByIdMap.continuous(WaterQuality::ordinal, WaterQuality.values(), ByIdMap.OutOfBoundsStrategy.CLAMP), WaterQuality::ordinal)).build());
    private static final DataComponentType<Integer> GULPS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Equilibrium.id("gulps"),
            DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** Loads the class, which registers the components. */
    static void register() {}

    /** The name used in saves and translation keys. */
    public static String name(WaterQuality q) { return q.name().toLowerCase(Locale.ROOT); }

    /** Our containers, empty or not, and bottles of plain water. */
    public static boolean isContainer(ItemStack s) { return s.getItem() instanceof WaterskinItem || isBottle(s); }

    public static boolean isBottle(ItemStack s) {
        return s.is(Items.POTION) && s.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
    }

    public static int capacity(ItemStack s) { return s.getItem() instanceof WaterskinItem w ? w.capacity() : isBottle(s) ? 1 : 0; }

    public static int gulps(ItemStack s) { return isBottle(s) ? 1 : Math.clamp(s.getOrDefault(GULPS, 0), 0, capacity(s)); }

    /** Null when empty. */
    public static WaterQuality quality(ItemStack s) { return gulps(s) == 0 ? null : s.getOrDefault(QUALITY, WaterQuality.DIRTY); }

    /** @param q ignored for 0 gulps. A bottle always holds one gulp, so only its quality changes. */
    public static void set(ItemStack s, int gulps, WaterQuality q) {
        if (gulps <= 0 || q == WaterQuality.DIRTY) s.remove(QUALITY);
        else s.set(QUALITY, q);
        if (isBottle(s)) return;
        if (gulps <= 0) s.remove(GULPS);
        else s.set(GULPS, Math.min(gulps, capacity(s)));
    }

    /** Adds what fits and returns how much that was. All of it takes the worst quality. */
    public static int add(ItemStack s, int gulps, WaterQuality q) {
        int had = gulps(s), n = Math.min(gulps, capacity(s) - had);
        if (n <= 0) return 0;
        set(s, had + n, had == 0 ? q : WaterQuality.worst(quality(s), q));
        return n;
    }

    /** Takes one gulp out of one of our containers. */
    static WaterQuality take(ItemStack s) {
        WaterQuality q = quality(s);
        set(s, gulps(s) - 1, q);
        return q;
    }

    public static boolean hasRoom(ItemStack s) { return gulps(s) < capacity(s); }

    /** Whether that water would make worse what is already inside. */
    public static boolean spoils(ItemStack s, WaterQuality q) { return gulps(s) > 0 && q.compareTo(quality(s)) < 0; }
}
