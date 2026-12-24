package com.equilibrium.mod.player;

import com.equilibrium.core.Body;
import com.equilibrium.core.Cause;
import com.equilibrium.core.Clothing;
import com.equilibrium.mod.ModRules;
import com.equilibrium.mod.item.FoodTooltip;
import com.equilibrium.mod.item.Wearing;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * What a player can look up about their body besides the state itself.
 *
 * @param target body temperature these conditions lead to
 */
public record Status(float air, float felt, float target, Cause cause) {
    private static final float AIR_STEP = 0.5f, TARGET_STEP = 0.1f, DAMP = 0.2f, SOAKED = 0.7f;
    private static final Cause[] CAUSES = Cause.values();

    public static final StreamCodec<FriendlyByteBuf, Status> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, Status::air, ByteBufCodecs.FLOAT, Status::felt, ByteBufCodecs.FLOAT, Status::target,
            ByteBufCodecs.VAR_INT.map(i -> CAUSES[Mth.clamp(i, 0, CAUSES.length - 1)], Cause::ordinal), Status::cause, Status::new);

    public static Status of(ServerPlayer p, Surroundings s) { return of(PlayerState.of(p), s, Wearing.of(p), PlayerTicker.felt(p, s), ModRules.body(p.level()) == 0); }

    /** @param off bodies stay at 37 in this world */
    static Status of(PlayerState state, Surroundings s, Clothing c, double felt, boolean off) {
        return new Status((float) s.air(), (float) felt, off ? (float) Body.NORMAL : (float) PlayerTicker.target(state, s, c, felt),
                off ? Cause.NONE : Cause.of(s.air(), s.inSun(), s.fireWarmth(), state.wetness(), s.humidity(), c, state.warmth(), state.thirst() > 0, s.hotFloor()));
    }

    /** Whether the difference is worth telling the client. */
    public boolean differs(Status sent) {
        return sent == null || cause != sent.cause || Math.abs(air - sent.air) >= AIR_STEP || Math.abs(felt - sent.felt) >= AIR_STEP || Math.abs(target - sent.target) >= TARGET_STEP;
    }

    /** Name of a cause; the air is a different one in cold and heat. */
    public static String key(Cause c, boolean cold) { return "cause.equilibrium." + (c == Cause.AIR ? cold ? "cold_air" : "hot_air" : c.name().toLowerCase(Locale.ROOT)); }

    Component causeName() { return Component.translatable(key(cause, target < Body.NORMAL)); }

    /** Whether {@link #lines} has anything to tell. */
    public static boolean known(Player p) { return PlayerState.of(p).status() != null && PlayerTicker.active(p); }

    /** For the inventory; empty if there is nothing to know. Without {@code exact} there are only words. */
    public static List<Component> lines(Player p, boolean exact) {
        PlayerState state = PlayerState.of(p);
        Status s = state.status();
        if (!known(p)) return List.of();
        Component stage = Component.translatable("stage.equilibrium." + Body.stage(state.body()).name().toLowerCase(Locale.ROOT));
        Component cause = s.cause == Cause.NONE ? line("comfortable") : line("cause", s.causeName());
        if (!exact) return List.of(stage, line(state.wetness() < DAMP ? "dry" : state.wetness() < SOAKED ? "damp" : "soaked"), cause);
        Clothing c = Wearing.of(p);
        return List.of(stage, line("body", degrees(state.body()), degrees(s.target)), line("air", degrees(s.air), degrees(s.felt)), line("wetness", Math.round(100 * state.wetness())),
                line("clothing", FoodTooltip.plain(c.insulation()), FoodTooltip.plain(c.breathability())), cause);
    }

    private static Component line(String key, Object... values) { return Component.translatable("status.equilibrium." + key, values).withStyle(ChatFormatting.GRAY); }

    private static String degrees(double v) { return String.format(Locale.ROOT, "%.1f", v); }
}
