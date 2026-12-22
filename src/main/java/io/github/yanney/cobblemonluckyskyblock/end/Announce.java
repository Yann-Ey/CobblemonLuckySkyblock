package io.github.yanney.cobblemonluckyskyblock.end;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Affiche un grand titre au milieu de l'écran. */
final class Announce {
    private Announce() {}

    static void title(List<ServerPlayer> players, Component title, Component subtitle) {
        for (ServerPlayer player : players) {
            player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
        }
    }
}
