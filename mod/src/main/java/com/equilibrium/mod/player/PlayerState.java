package com.equilibrium.mod.player;

import com.equilibrium.core.Body;
import com.equilibrium.core.Thirst;
import com.equilibrium.mod.Equilibrium;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.player.Player;

/**
 * A player's body temperature, wetness and thirst: saved with the player, gone when they die. Invalid values turn into normal ones.
 * On the client only the own player's values are known, as last sent by the server.
 */
public final class PlayerState {
    public static final double MIN_BODY = 25, MAX_BODY = 45;

    public static final Codec<PlayerState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("body", Body.NORMAL).forGetter(PlayerState::body),
            Codec.DOUBLE.optionalFieldOf("wetness", 0.0).forGetter(PlayerState::wetness),
            Codec.DOUBLE.optionalFieldOf("thirst", Thirst.MAX).forGetter(PlayerState::thirst)
    ).apply(i, PlayerState::new));

    /** Not copied on death, so a respawned player starts normal. */
    private static final AttachmentType<PlayerState> TYPE = AttachmentRegistry.create(Equilibrium.id("player"),
            b -> b.persistent(CODEC).initializer(() -> new PlayerState(Body.NORMAL, 0, Thirst.MAX)));

    private double body, wetness, thirst;
    /** Seconds in a critical stage not yet turned into damage. */
    double criticalSeconds;
    /** Seconds without water not yet turned into damage. */
    double drySeconds;
    private static final int GULP_TICKS = 20;
    private long lastGulp = -GULP_TICKS;
    /** What the client knows. */
    float sentBody = Float.NaN, sentWetness = Float.NaN, sentThirst = Float.NaN;

    private PlayerState(double body, double wetness, double thirst) {
        setBody(body);
        setWetness(wetness);
        setThirst(thirst);
    }

    public static PlayerState of(Player player) { return player.getAttachedOrCreate(TYPE); }

    /** Loads the class, which registers the attachment. */
    public static void register() {}

    public double body() { return body; }

    public double wetness() { return wetness; }

    /** 0 (empty) to 20. */
    public double thirst() { return thirst; }

    public void setBody(double v) { body = Double.isNaN(v) ? Body.NORMAL : Math.clamp(v, MIN_BODY, MAX_BODY); }

    public void setWetness(double v) { wetness = Double.isNaN(v) ? 0 : Math.clamp(v, 0.0, 1.0); }

    /** Whether a gulp by hand may happen now: one per second. Counts it if so. */
    public boolean gulpByHand(long gameTime) {
        if (gameTime - lastGulp < GULP_TICKS) return false;
        lastGulp = gameTime;
        return true;
    }

    public void setThirst(double v) { thirst = Double.isNaN(v) ? Thirst.MAX : Math.clamp(v, 0.0, Thirst.MAX); }
}
