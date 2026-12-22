package com.equilibrium.mod.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Real server players on a fake connection (the game's own mock player is always in creative). */
final class TestPlayers {
    private TestPlayers() {}

    static ServerPlayer join(GameTestHelper h, GameType mode) {
        ServerLevel level = h.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "eq-test"), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection c = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(c);
        level.getServer().getPlayerList().placeNewPlayer(c, p, cookie);
        p.setGameMode(mode);
        Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 2, 1)));
        p.teleportTo(level, at.x, at.y, at.z, 0, 0);
        for (int i = 0; i < 60; i++) p.tick();          // players cannot be hurt for 3 seconds after joining
        return p;
    }

    static void leave(ServerPlayer p) { p.server.getPlayerList().remove(p); }
}
