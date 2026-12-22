package io.github.yanney.cobblemonluckyskyblock.show;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonluckyskyblock.show.ScenePayload.Mon;
import io.github.yanney.cobblemonluckyskyblock.show.ScenePayload.Side;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Tout ce que la partie montre aux joueurs : enseignes, entrée de Giratina, duel final, Panthéon et notifications. */
public final class Show {
    private Show() {}

    public static void register() {
        PayloadTypeRegistry.playS2C().register(HudPayload.TYPE, HudPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ScenePayload.TYPE, ScenePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(NoticePayload.TYPE, NoticePayload.CODEC);
        HudSync.register();
    }

    /** Enseigne en bois qui tombe du haut de l'écran. */
    public static void sign(List<ServerPlayer> players, Component title, Component subtitle) {
        send(players, new ScenePayload(ScenePayload.SIGN, title, subtitle, List.of(), List.of()));
    }

    /** Entrée d'un boss : sa silhouette, un flash, puis son nom en grand. */
    public static void boss(List<ServerPlayer> players, Pokemon pokemon) {
        send(players, new ScenePayload(ScenePayload.BOSS, Component.empty(), Component.empty(), List.of(), List.of(mon(pokemon))));
    }

    /** Écran de duel entre deux joueurs. */
    public static void versus(List<ServerPlayer> players, ServerPlayer a, ServerPlayer b) {
        send(players, new ScenePayload(ScenePayload.VERSUS, Component.empty(), Component.empty(), List.of(side(a), side(b)), List.of()));
    }

    /** Panthéon : le gagnant, son équipe, et les Pokémon encore debout de chacun. */
    public static void hall(List<ServerPlayer> players, Component title, Side winner, List<Pokemon> team, Side loser) {
        send(players, new ScenePayload(ScenePayload.HALL, title, Component.empty(), List.of(winner, loser),
                team.stream().map(Show::mon).toList()));
    }

    /** Notification avec une icône de {@link NoticePayload}. */
    public static void notice(List<ServerPlayer> players, int icon, Component text) {
        send(players, new NoticePayload(icon, ItemStack.EMPTY, text));
    }

    /** Notification avec l'image d'un objet. */
    public static void notice(List<ServerPlayer> players, ItemStack item, Component text) {
        send(players, new NoticePayload(NoticePayload.ITEM, item, text));
    }

    public static Side side(String name, List<Pokemon> team) {
        return new Side(name, team.size(), (int) team.stream().filter(pokemon -> !pokemon.isFainted()).count());
    }

    private static Side side(ServerPlayer player) {
        PlayerPartyStore party = Cobblemon.INSTANCE.getStorage().getParty(player);
        return new Side(player.getGameProfile().getName(), party.occupied(), party.occupied());
    }

    static Mon mon(Pokemon pokemon) {
        boolean normal = pokemon.getForm().getName().equals(pokemon.getSpecies().getStandardForm().getName());
        return new Mon(pokemon.getSpecies().getTranslatedName(), pokemon.getSpecies().getResourceIdentifier(),
                normal ? pokemon.getSpecies().getNationalPokedexNumber() : 0, List.copyOf(pokemon.getAspects()), pokemon.getLevel());
    }

    /** Un joueur simulé par les tests n'a pas de vrai client : on ne lui envoie rien. */
    static void send(List<ServerPlayer> players, CustomPacketPayload payload) {
        for (ServerPlayer player : players) {
            if (ServerPlayNetworking.canSend(player, payload.type())) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }
}
