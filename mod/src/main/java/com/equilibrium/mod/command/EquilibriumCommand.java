package com.equilibrium.mod.command;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.equilibrium.core.Air;
import com.equilibrium.core.Body;
import com.equilibrium.core.Clothing;
import com.equilibrium.core.Thirst;
import com.equilibrium.mod.item.Wearing;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Sickness;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.room.Room;
import com.equilibrium.mod.room.RoomScan;
import com.equilibrium.mod.room.RoomShape;
import com.equilibrium.mod.room.Rooms;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Debug command: {@code /equilibrium get|room [player]} and {@code /equilibrium set body|wetness|thirst|walls <value> [player]}. */
public final class EquilibriumCommand {
    private EquilibriumCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(literal("equilibrium").requires(s -> s.hasPermission(2))
                .then(literal("get").executes(c -> get(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(argument("player", EntityArgument.player()).executes(c -> get(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(literal("room").executes(c -> room(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(argument("player", EntityArgument.player()).executes(c -> room(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(literal("set")
                        .then(literal("walls").then(argument("value", DoubleArgumentType.doubleArg(-60, 200))
                                .executes(c -> setWalls(c.getSource(), c.getSource().getPlayerOrException(), DoubleArgumentType.getDouble(c, "value")))
                                .then(argument("player", EntityArgument.player())
                                        .executes(c -> setWalls(c.getSource(), EntityArgument.getPlayer(c, "player"), DoubleArgumentType.getDouble(c, "value"))))))
                        .then(value("body", PlayerState.MIN_BODY, PlayerState.MAX_BODY, PlayerState::setBody))
                        .then(value("wetness", 0, 1, PlayerState::setWetness))
                        .then(value("thirst", 0, Thirst.MAX, PlayerState::setThirst)))));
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

    private static int room(CommandSourceStack source, ServerPlayer p) {
        source.sendSuccess(() -> Component.literal(describeRoom(p)), false);
        return 1;
    }

    private static int setWalls(CommandSourceStack source, ServerPlayer p, double v) {
        Room r = Rooms.of(p.serverLevel()).at(p);
        if (r == null) { source.sendFailure(Component.literal("Not in a room")); return 0; }
        r.setWalls(v);
        return room(source, p);
    }

    public static String describeRoom(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Room r = Rooms.of(level).at(p);
        if (r == null) {
            BlockPos eye = BlockPos.containing(p.getEyePosition());
            RoomScan s = RoomScan.of(level, eye);
            return "no room: " + s.kind().name().toLowerCase(Locale.ROOT).replace('_', ' ') + (s.kind() == RoomScan.Kind.ROOM ? ", just found; try again in a second" : "");
        }
        RoomScan s = r.scan();
        RoomShape a = s.shape();
        Map<String, Integer> sources = new TreeMap<>();
        for (RoomScan.Source x : s.sources()) sources.merge(x.type().id().getPath() + (r.burns(level, x) ? "" : " (out)"), 1, Integer::sum);
        double u = a.wallOut();
        for (RoomScan.Link l : s.links()) u += l.u();
        for (RoomScan.Door d : s.doors()) u += d.u();
        return String.format(Locale.ROOT, "room of %d blocks, %d wall faces (%d ground, the others let through %.2f on average), mean c %.1f, %d openings, door blocks %d of %d open%nsources %s%nwalls %.1f C, air %.1f, outside %.1f",
                a.cells(), a.faces(), a.ground(), u / Math.max(1, a.faces() - a.ground()), a.heat() / Math.max(1, a.faces()), a.openings(), r.openDoors(level), s.doors().size(), sources, r.walls(), r.air(), r.outside());
    }

    public static String describe(ServerPlayer p) {
        Surroundings s = Surroundings.of(p);
        PlayerState state = PlayerState.of(p);
        Clothing worn = Wearing.of(p);
        int y = p.getBlockY();
        return String.format(Locale.ROOT, "climate %.1f C (year %.1f), humidity %.2f, rock %.1f, air %.1f, felt %.1f%s%s%s, fire +%.1f%nbody %.2f -> %.2f, %s, wetness %.0f%%, thirst %.1f, losing %.2f per minute%s, food %+.0f C for %.0f s%ninsulation %.2f, breathability %.2f, ice linings %d",
                s.climate().temperature(), s.climate().yearlyMean(), s.humidity(), Air.rock(s.climate(), y), s.air(), PlayerTicker.felt(p, s),
                s.inSun() ? ", sun" : "", s.inRain() ? ", rain" : "", s.inWater() ? ", water" : "", s.fireWarmth(),
                state.body(), PlayerTicker.target(p, s), Body.stage(state.body()), 100 * state.wetness(), state.thirst(), PlayerTicker.thirstPerMinute(p, s), Sickness.of(p) ? ", ill" : "", state.warmth(), state.warmthSeconds(),
                worn.insulation(), worn.breathability(), worn.iceLinings());
    }
}
