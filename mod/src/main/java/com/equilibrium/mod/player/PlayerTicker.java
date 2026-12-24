package com.equilibrium.mod.player;

import com.equilibrium.core.Body;
import com.equilibrium.core.Clothing;
import com.equilibrium.core.Thirst;
import com.equilibrium.core.Wetness;
import com.equilibrium.mod.ModRules;
import com.equilibrium.mod.item.Wearing;
import com.equilibrium.mod.net.StatePayload;
import java.util.Optional;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;

/** Updates every player once per second, spread over the ticks of that second. */
public final class PlayerTicker {
    private PlayerTicker() {}

    private static final int TICKS = 20;
    private static final float BODY_STEP = 0.05f, WETNESS_STEP = 0.02f;

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(PlayerTicker::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> resend(handler.player));
        ServerPlayerEvents.AFTER_RESPAWN.register((before, after, alive) -> resend(after));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> resend(player));
    }

    private static void tick(MinecraftServer server) {
        if (!server.tickRateManager().runsNormally()) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if ((server.getTickCount() + p.getId()) % TICKS == 0) update(p, 1);
    }

    /** One update covering that many seconds. */
    public static void update(ServerPlayer p, double seconds) {
        if (active(p)) step(p, Surroundings.of(p), seconds);
        else StageEffects.clear(p);
    }

    /** The same with given surroundings. */
    public static void apply(ServerPlayer p, Surroundings s, double seconds) {
        if (active(p)) step(p, s, seconds);
        else StageEffects.clear(p);
    }

    private static void step(ServerPlayer p, Surroundings s, double seconds) {
        PlayerState state = PlayerState.of(p);
        Clothing c = Wearing.of(p);
        state.setWetness(Wetness.step(state.wetness(), seconds, s.inWater(), s.inRain(), s.air(), s.humidity(), s.inSun(), s.fireWarmth() > 0, c));
        double withoutFood = feltWithoutFood(state, s, c), felt = withoutFood + state.warmth(), speed = ModRules.body(p.level());
        state.setBody(speed == 0 ? Body.NORMAL : Body.step(state.body(), target(state, s, c, felt), speed * seconds / 60, c, s.inWater()));
        state.setThirst(p.level().getDifficulty() == Difficulty.PEACEFUL ? Thirst.MAX : state.thirst() - thirstPerMinute(p, s, c, felt) * seconds / 60);
        state.passWarmth(seconds);
        StageEffects.apply(p, state, seconds);
        state.setStatus(Status.of(state, s, c, withoutFood + state.warmth(), speed == 0));
        Warnings.show(p);
        Milestones.check(p, s);
        send(p, state);
    }

    private static double feltWithoutFood(PlayerState state, Surroundings s, Clothing c) { return Body.felt(s.air(), s.inSun(), s.fireWarmth(), state.wetness(), s.humidity(), c); }

    static double target(PlayerState state, Surroundings s, Clothing c, double felt) { return Body.target(felt, c, s.humidity(), state.thirst() > 0, s.air(), s.hotFloor()); }

    private static double thirstPerMinute(ServerPlayer p, Surroundings s, Clothing c, double felt) {
        return ModRules.thirst(p.level()) * Thirst.perMinute(felt, s.humidity(), c, p.isSprinting(), Sickness.of(p));
    }

    // ---- the same from outside
    public static double felt(ServerPlayer p, Surroundings s) {
        PlayerState state = PlayerState.of(p);
        return feltWithoutFood(state, s, Wearing.of(p)) + state.warmth();
    }

    /** The body temperature the player is heading for. */
    public static double target(ServerPlayer p, Surroundings s) { return target(PlayerState.of(p), s, Wearing.of(p), felt(p, s)); }

    public static double thirstPerMinute(ServerPlayer p, Surroundings s) { return thirstPerMinute(p, s, Wearing.of(p), felt(p, s)); }

    /** Creative and spectator players keep their values and have no effects. */
    public static boolean active(Player p) { return p.isAlive() && !p.isCreative() && !p.isSpectator(); }

    /** Sends the state to the player's own client if it changed enough to show. */
    static void send(ServerPlayer p, PlayerState state) {
        float body = (float) state.body(), wetness = (float) state.wetness(), thirst = (float) state.thirst();
        if (Math.abs(body - state.sentBody) < BODY_STEP && Math.abs(wetness - state.sentWetness) < WETNESS_STEP
                && Thirst.shown(thirst) == Thirst.shown(state.sentThirst) && (state.status() == null || !state.status().differs(state.sentStatus))) return;
        if (!ServerPlayNetworking.canSend(p, StatePayload.TYPE)) return;
        ServerPlayNetworking.send(p, new StatePayload(body, wetness, thirst, Optional.ofNullable(state.status())));
        state.sentBody = body;
        state.sentWetness = wetness;
        state.sentThirst = thirst;
        state.sentStatus = state.status();
    }

    public static void resend(ServerPlayer p) {
        PlayerState state = PlayerState.of(p);
        state.sentBody = Float.NaN;             // never within a step of anything
        send(p, state);
    }
}
