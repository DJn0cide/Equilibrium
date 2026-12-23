package com.equilibrium.mod.player;

import com.equilibrium.core.Body;
import com.equilibrium.core.Thirst;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.ModRules;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** What each body stage does to the player: weaker, then slower, then damage. Cold and heat work alike; thirst comes on top. */
public final class StageEffects {
    private StageEffects() {}

    public static final ResourceLocation MODIFIER = Equilibrium.id("body_temperature"), THIRST = Equilibrium.id("thirst");
    static final ResourceKey<DamageType> COLD = ResourceKey.create(Registries.DAMAGE_TYPE, Equilibrium.id("cold")), HEAT = ResourceKey.create(Registries.DAMAGE_TYPE, Equilibrium.id("heat")),
            DRY = ResourceKey.create(Registries.DAMAGE_TYPE, Equilibrium.id("thirst"));
    private static final double MINING = -0.25, ATTACK = -0.2, MOVEMENT = -0.2;
    private static final float HUNGER_PER_SECOND = 0.1f, DAMAGE = 1, LAST = 1;
    private static final double SECONDS_PER_DAMAGE = 2;

    /** 0 fine, 1 cold or hot, 2 freezing or heat stroke, 3 critical. */
    public static int severity(Body.Stage s) { return Math.max(0, Math.abs(s.ordinal() - Body.Stage.NORMAL.ordinal()) - 1); }

    static void apply(ServerPlayer p, PlayerState state, double seconds) {
        Body.Stage stage = Body.stage(state.body());
        int severity = severity(stage);
        boolean cold = stage.ordinal() < Body.Stage.NORMAL.ordinal();
        modifiers(p, severity, state.thirst() <= Thirst.WEAK);
        thirst(p, state, seconds);
        if (severity >= 1 && cold) p.causeFoodExhaustion((float) (HUNGER_PER_SECOND * seconds));
        if (severity >= 2) p.setSprinting(false);
        if (severity < 3 || p.level().getDifficulty() == Difficulty.PEACEFUL) { state.criticalSeconds = 0; return; }
        state.criticalSeconds += seconds;
        int hits = (int) (state.criticalSeconds / SECONDS_PER_DAMAGE);
        state.criticalSeconds -= hits * SECONDS_PER_DAMAGE;
        if (hits > 0) hurt(p, cold ? COLD : HEAT, hits * DAMAGE);
    }

    /** Damage while the bar is empty. Peaceful keeps it full. */
    private static void thirst(ServerPlayer p, PlayerState state, double seconds) {
        if (state.thirst() > 0) { state.drySeconds = 0; return; }
        state.drySeconds += seconds;
        int hits = (int) (state.drySeconds / Thirst.SECONDS_PER_DAMAGE);
        state.drySeconds -= hits * Thirst.SECONDS_PER_DAMAGE;
        if (hits > 0) hurt(p, DRY, hits * DAMAGE);
    }

    /** Leaves half a heart if a game rule says so. */
    private static void hurt(ServerPlayer p, ResourceKey<DamageType> type, float amount) {
        if (!ModRules.death(p.level())) amount = Math.min(amount, p.getHealth() - LAST);
        if (amount > 0) p.hurt(p.damageSources().source(type), amount);
    }

    static void clear(ServerPlayer p) { modifiers(p, 0, false); }

    private static void modifiers(ServerPlayer p, int severity, boolean thirsty) {
        set(p, MODIFIER, Attributes.BLOCK_BREAK_SPEED, severity >= 1 ? MINING : 0);
        set(p, MODIFIER, Attributes.ATTACK_SPEED, severity >= 1 ? ATTACK : 0);
        set(p, MODIFIER, Attributes.MOVEMENT_SPEED, severity >= 2 ? MOVEMENT : 0);
        set(p, THIRST, Attributes.BLOCK_BREAK_SPEED, thirsty ? MINING : 0);
        set(p, THIRST, Attributes.MOVEMENT_SPEED, thirsty ? MOVEMENT : 0);
    }

    private static void set(ServerPlayer p, ResourceLocation id, Holder<Attribute> attribute, double amount) {
        AttributeInstance a = p.getAttribute(attribute);
        if (a == null || a.hasModifier(id) == (amount != 0)) return;       // each attribute has one fixed amount
        if (amount == 0) a.removeModifier(id);
        else a.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
}
