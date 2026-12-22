package io.github.yanney.cobblemonluckyskyblock.show;

import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Optional;

/**
 * Serveur → client, à chaque changement : de quoi dessiner le compteur de casses et la barre de Giratina.
 *
 * @param tier   palier de la Ball, de 1 à 4 ; 0 : pas de compteur ici
 * @param breaks nombre de casses
 * @param next   casses du palier suivant, 0 au dernier palier
 * @param boss   Giratina, si le joueur est assez près
 */
public record HudPayload(int tier, int breaks, int next, Optional<Boss> boss) implements CustomPacketPayload {

    /** Barre de boss : le Pokémon et ses PV restants en millièmes. */
    public record Boss(ScenePayload.Mon mon, int health) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Boss> CODEC = StreamCodec.composite(
                ScenePayload.Mon.CODEC, Boss::mon,
                ByteBufCodecs.VAR_INT, Boss::health,
                Boss::new);
    }

    /** Ce qu'un joueur voit hors d'un Lucky Skyblock : rien. */
    public static final HudPayload EMPTY = new HudPayload(0, 0, 0, Optional.empty());

    public static final Type<HudPayload> TYPE = new Type<>(CobblemonLuckySkyblock.id("hud"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HudPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HudPayload::tier,
            ByteBufCodecs.VAR_INT, HudPayload::breaks,
            ByteBufCodecs.VAR_INT, HudPayload::next,
            ByteBufCodecs.optional(Boss.CODEC), HudPayload::boss,
            HudPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
