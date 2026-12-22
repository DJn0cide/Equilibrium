package com.equilibrium.mod.player;

import com.equilibrium.core.Thirst;
import com.equilibrium.mod.Equilibrium;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** Illness from bad water: weaker hits, and thirst runs down twice as fast. An ordinary effect, so milk cures it. */
public final class Sickness {
    private Sickness() {}

    private static final int COLOUR = 0x3F7700;
    private static final double ATTACK = -4;        // vanilla weakness

    public static final Holder<MobEffect> EFFECT = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, Equilibrium.id("water_sickness"),
            new MobEffect(MobEffectCategory.HARMFUL, COLOUR) {}.addAttributeModifier(Attributes.ATTACK_DAMAGE, Equilibrium.id("water_sickness"), ATTACK, AttributeModifier.Operation.ADD_VALUE));

    /** Loads the class, which registers the effect. */
    public static void register() {}

    public static boolean of(Player p) { return p.hasEffect(EFFECT); }

    /** Falling ill again restarts the time. */
    public static void start(Player p) { p.addEffect(new MobEffectInstance(EFFECT, Thirst.SICK_SECONDS * 20)); }
}
