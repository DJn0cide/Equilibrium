package com.equilibrium.mod.player;

import com.equilibrium.core.Body;
import com.equilibrium.core.Cause;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** One line above the hotbar whenever the body gets into a worse stage, with the reason: nobody should die without knowing why. */
public final class Warnings {
    private Warnings() {}

    /** The line to show now, or null. Each stage warns again only after a better one. */
    public static Component next(ServerPlayer p) {
        PlayerState state = PlayerState.of(p);
        Body.Stage stage = Body.stage(state.body());
        int severity = PlayerTicker.active(p) ? StageEffects.severity(stage) : 0, before = state.warned;
        state.warned = severity;
        if (severity <= before) return null;
        Component what = Component.translatable("warning.equilibrium." + stage.name().toLowerCase(Locale.ROOT));
        Status s = state.status();
        return s == null || s.cause() == Cause.NONE ? what : Component.translatable("warning.equilibrium.because", what, s.causeName());
    }

    static void show(ServerPlayer p) {
        Component c = next(p);
        if (c != null) p.displayClientMessage(c, true);
    }
}
