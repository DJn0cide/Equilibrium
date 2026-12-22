package com.equilibrium.mod.command;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.equilibrium.core.Air;
import com.equilibrium.core.Body;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Surroundings;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Debug command: {@code /equilibrium get [player]} and {@code /equilibrium set body|wetness <value> [player]}. */
public final class EquilibriumCommand {
    private EquilibriumCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(literal("equilibrium").requires(s -> s.hasPermission(2))
                .then(literal("get").executes(c -> get(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(argument("player", EntityArgument.player()).executes(c -> get(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(literal("set")
                        .then(value("body", PlayerState.MIN_BODY, PlayerState.MAX_BODY, PlayerState::setBody))
                        .then(value("wetness", 0, 1, PlayerState::setWetness)))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> value(String name, double min, double max, BiConsumer<PlayerState, Double> setter) {
        return literal(name).then(argument("value", DoubleArgumentType.doubleArg(min, max))
                .executes(c -> set(c.getSource(), c.getSource().getPlayerOrException(), setter, DoubleArgumentType.getDouble(c, "value")))
                .then(argument("player", EntityArgument.player())
                        .executes(c -> set(c.getSource(), EntityArgument.getPlayer(c, "player"), setter, DoubleArgumentType.getDouble(c, "value")))));
    }

    private static int set(CommandSourceStack source, ServerPlayer p, BiConsumer<PlayerState, Double> setter, double v) throws CommandSyntaxException {
        setter.accept(PlayerState.of(p), v);
        PlayerTicker.resend(p);
        return get(source, p);
    }

    private static int get(CommandSourceStack source, ServerPlayer p) {
        source.sendSuccess(() -> Component.literal(describe(p)), false);
        return 1;
    }

    public static String describe(ServerPlayer p) {
        Surroundings s = Surroundings.of(p);
        PlayerState state = PlayerState.of(p);
        int y = p.getBlockY();
        return String.format(Locale.ROOT, "climate %.1f C (year %.1f), humidity %.2f, rock %.1f, air %.1f, felt %.1f%s%s%s, fire +%.1f%nbody %.2f -> %.2f, %s, wetness %.0f%%",
                s.climate().temperature(), s.climate().yearlyMean(), s.humidity(), Air.rock(s.climate(), y), s.air(), PlayerTicker.felt(p, s),
                s.inSun() ? ", sun" : "", s.inRain() ? ", rain" : "", s.inWater() ? ", water" : "", s.fireWarmth(),
                state.body(), PlayerTicker.target(p, s), Body.stage(state.body()), 100 * state.wetness());
    }
}
