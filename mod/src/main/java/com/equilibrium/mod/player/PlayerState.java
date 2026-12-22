package com.equilibrium.mod.player;

import com.equilibrium.core.Body;
import com.equilibrium.mod.Equilibrium;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.world.entity.player.Player;

/** A player's body temperature and wetness: saved with the player, gone when they die. Invalid values turn into normal ones. */
public final class PlayerState {
    public static final double MIN_BODY = 25, MAX_BODY = 45;

    public static final Codec<PlayerState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("body", Body.NORMAL).forGetter(PlayerState::body),
            Codec.DOUBLE.optionalFieldOf("wetness", 0.0).forGetter(PlayerState::wetness)
    ).apply(i, PlayerState::new));

    /** Not copied on death, so a respawned player starts normal. */
    private static final AttachmentType<PlayerState> TYPE = AttachmentRegistry.create(Equilibrium.id("player"),
            b -> b.persistent(CODEC).initializer(() -> new PlayerState(Body.NORMAL, 0)));

    private double body, wetness;
    /** Seconds in a critical stage not yet turned into damage. */
    double criticalSeconds;
    /** What the client knows. */
    float sentBody = Float.NaN, sentWetness = Float.NaN;

    private PlayerState(double body, double wetness) {
        setBody(body);
        setWetness(wetness);
    }

    public static PlayerState of(Player player) { return player.getAttachedOrCreate(TYPE); }

    /** Loads the class, which registers the attachment. */
    public static void register() {}

    public double body() { return body; }

    public double wetness() { return wetness; }

    public void setBody(double v) { body = Double.isNaN(v) ? Body.NORMAL : Math.clamp(v, MIN_BODY, MAX_BODY); }

    public void setWetness(double v) { wetness = Double.isNaN(v) ? 0 : Math.clamp(v, 0.0, 1.0); }
}
