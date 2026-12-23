package com.equilibrium.mod.client;

import com.equilibrium.core.Body;
import com.equilibrium.core.Signs;
import com.equilibrium.mod.Equilibrium;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Chattering teeth in the cold, a pounding heart in the heat: more often the worse it is. Only the player hears them. */
final class BodySounds {
    private BodySounds() {}

    /** Not registered: they never travel over the network, and a server without this mod must not miss them. */
    private static final SoundEvent SHIVER = sound("shiver"), HEARTBEAT = sound("heartbeat");
    private static final int SECOND = 20, CLICKS = 6, CLICK_TICKS = 2;
    private static final float QUIET = 0.35f;

    private static int wait, clicks;

    private static SoundEvent sound(String name) { return SoundEvent.createVariableRangeEvent(Equilibrium.id(name)); }

    static void register() { ClientTickEvents.END_CLIENT_TICK.register(BodySounds::tick); }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.isPaused()) return;
        Body.Stage stage = Body.stage(PlayerState.of(p).body());
        int pause = PlayerTicker.active(p) && EquilibriumClient.settings().sounds() ? SECOND * Signs.secondsBetweenSounds(stage) : 0;
        if (pause == 0) clicks = 0;
        if (clicks > 0 && --clicks % CLICK_TICKS == 0) p.playNotifySound(SHIVER, SoundSource.PLAYERS, QUIET, 1.6f + 0.3f * p.getRandom().nextFloat());
        wait = Math.min(Math.max(0, wait - 1), pause > 0 ? pause : Integer.MAX_VALUE);       // a worse stage does not wait for the old pause
        if (pause == 0 || wait > 0) return;
        wait = pause;
        if (stage.compareTo(Body.Stage.NORMAL) < 0) clicks = CLICKS * CLICK_TICKS;
        else p.playNotifySound(HEARTBEAT, SoundSource.PLAYERS, 2 * QUIET, 1);
    }
}
