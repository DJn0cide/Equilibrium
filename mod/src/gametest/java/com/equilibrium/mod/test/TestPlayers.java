package com.equilibrium.mod.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Real server players on a fake connection (the game's own mock player is always in creative). */
final class TestPlayers {
    private TestPlayers() {}

    static ServerPlayer join(GameTestHelper h, GameType mode) { return join(h.getLevel(), h.absolutePos(new BlockPos(1, 2, 1)), mode); }

    static ServerPlayer join(ServerLevel level, BlockPos pos, GameType mode) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "eq-test"), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection c = new DeafConnection();
        new EmbeddedChannel(c);
        level.getServer().getPlayerList().placeNewPlayer(c, p, cookie);
        p.setGameMode(mode);
        Vec3 at = Vec3.atBottomCenterOf(pos);
        p.teleportTo(level, at.x, at.y, at.z, 0, 0);
        for (int i = 0; i < 60; i++) p.tick();          // players cannot be hurt for 3 seconds after joining
        return p;
    }

    /** Sends home the players other tests left behind. For tests that count scans, each alone in its batch. */
    static void leaveAll(net.minecraft.server.level.ServerLevel level) { for (ServerPlayer p : java.util.List.copyOf(level.players())) leave(p); }

    static void leave(ServerPlayer p) { p.server.getPlayerList().remove(p); }

    /** Swallows everything: mods of the pack disconnect clients that don't answer (Cardinal Components). */
    private static final class DeafConnection extends Connection {
        DeafConnection() { super(PacketFlow.SERVERBOUND); }

        @Override public void send(Packet<?> packet, PacketSendListener listener, boolean flush) {}

        @Override public void disconnect(DisconnectionDetails details) {}

        @Override public void handleDisconnection() {}
    }
}
