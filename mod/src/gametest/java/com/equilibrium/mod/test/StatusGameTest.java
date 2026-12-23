package com.equilibrium.mod.test;

import com.equilibrium.core.Cause;
import com.equilibrium.mod.net.StatePayload;
import com.equilibrium.mod.player.PlayerState;
import com.equilibrium.mod.player.PlayerTicker;
import com.equilibrium.mod.player.Status;
import com.equilibrium.mod.player.Surroundings;
import com.equilibrium.mod.player.Warnings;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** What players can look up about their body, and what they are told (spec section 10). */
public final class StatusGameTest implements FabricGameTest {
    private static final Surroundings COOL = ClothingGameTest.open(5, 0.6, false);

    private static String text(Component c) { return c.getString(); }

    @GameTest(template = EMPTY_STRUCTURE)
    public void payload(GameTestHelper h) {
        for (Cause c : Cause.values()) for (Optional<Status> s : List.of(Optional.of(new Status(5.5f, -3, 34.25f, c)), Optional.<Status>empty())) {
            StatePayload sent = new StatePayload(36.5f, 0.25f, 12, s);
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
            StatePayload.CODEC.encode(buf, sent);
            h.assertValueEqual(StatePayload.CODEC.decode(buf), sent, "after the trip");
            h.assertValueEqual(buf.readableBytes(), 0, "bytes left");
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sentOnChange(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        Status shade = Status.of(p, ClothingGameTest.open(20, 0.6, false));
        h.assertTrue(shade.differs(null), "nothing sent yet");
        h.assertFalse(Status.of(p, ClothingGameTest.open(20.2, 0.6, false)).differs(shade), "a little warmer");
        h.assertTrue(Status.of(p, ClothingGameTest.open(20.6, 0.6, false)).differs(shade), "warmer");
        h.assertTrue(Status.of(p, ClothingGameTest.open(20, 0.6, true)).differs(shade), "in the sun");
        TestPlayers.leave(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lines(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        h.assertTrue(Status.lines(p, true).isEmpty(), "nothing known yet");
        PlayerState.of(p).setWetness(1);
        PlayerState.of(p).setBody(34.5);
        PlayerTicker.apply(p, COOL, 1);
        String exact = String.join("\n", Status.lines(p, true).stream().map(StatusGameTest::text).toList()), words = String.join("\n", Status.lines(p, false).stream().map(StatusGameTest::text).toList());
        for (String part : List.of("34.5 °C", "5.0 °C", "-3.", "%", "wet clothes", "Insulation 0, breathability 8")) h.assertTrue(exact.contains(part), part + " in:\n" + exact);
        h.assertTrue(words.contains("wet clothes") && words.contains("Cold"), "words:\n" + words);
        h.assertFalse(words.matches("(?s).*\\d.*"), "a number in:\n" + words);
        h.assertFalse((exact + words).contains("equilibrium."), "missing text in:\n" + exact + words);
        TestPlayers.leave(p);
        h.succeed();
    }

    private static String warning(ServerPlayer p, double body) {
        PlayerState.of(p).setBody(body);
        Component c = Warnings.next(p);
        return c == null ? "" : text(c);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void warnsOnce(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.SURVIVAL);
        PlayerState.of(p).setWetness(1);
        PlayerTicker.apply(p, COOL, 0.01);
        h.assertValueEqual(warning(p, 35.5), "", "chilly");
        h.assertValueEqual(warning(p, 34.9), "You are cold: wet clothes", "cold");
        h.assertValueEqual(warning(p, 34.8), "", "still cold");
        h.assertValueEqual(warning(p, 33.9), "You are freezing: wet clothes", "freezing");
        h.assertValueEqual(warning(p, 33.4), "You are freezing to death: wet clothes", "critical");
        h.assertValueEqual(warning(p, 33.9), "", "better");
        h.assertValueEqual(warning(p, 34.9), "", "better still");
        h.assertValueEqual(warning(p, 33.9), "You are freezing: wet clothes", "freezing again");
        h.assertValueEqual(warning(p, 37), "", "fine");
        PlayerState.of(p).setWetness(0);
        PlayerTicker.apply(p, ClothingGameTest.open(35, 0.1, true), 0.01);
        h.assertValueEqual(warning(p, 39.5), "You are hot: in the sun", "hot");
        TestPlayers.leave(p);
        h.succeed();
    }

    /** Every stage and cause has its text. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void texts(GameTestHelper h) {
        for (Cause c : Cause.values()) for (boolean cold : new boolean[]{true, false}) h.assertTrue(Language.getInstance().has(Status.key(c, cold)), Status.key(c, cold));
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void creative(GameTestHelper h) {
        ServerPlayer p = TestPlayers.join(h, GameType.CREATIVE);
        PlayerState.of(p).setBody(33);
        PlayerTicker.apply(p, COOL, 1);
        h.assertTrue(Status.lines(p, true).isEmpty(), "creative players have no status");
        h.assertValueEqual(warning(p, 33), "", "nor warnings");
        p.setGameMode(GameType.SURVIVAL);
        PlayerTicker.apply(p, COOL, 1);
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(Status.lines(p, true).isEmpty(), "nor after switching");
        TestPlayers.leave(p);
        h.succeed();
    }
}
