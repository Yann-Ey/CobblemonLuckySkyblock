package io.github.yanney.cobblemonluckyskyblock.show;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.draw.LuckyState;
import io.github.yanney.cobblemonluckyskyblock.end.GiratinaBoss;
import io.github.yanney.cobblemonluckyskyblock.world.VoidChunkGenerator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Tient à jour le compteur et la barre de boss de chaque joueur, en n'envoyant que ce qui a changé. */
final class HudSync {
    private static final int PERIOD_TICKS = 2;
    private static final double BOSS_DISTANCE = 80;

    /** Dernier affichage envoyé à chacun. */
    private static final Map<UUID, HudPayload> SENT = new HashMap<>();

    private HudSync() {}

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(HudSync::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SENT.remove(handler.getPlayer().getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SENT.clear());
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % PERIOD_TICKS != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            HudPayload hud = view(player);
            if (!hud.equals(SENT.getOrDefault(player.getUUID(), HudPayload.EMPTY))) {
                SENT.put(player.getUUID(), hud);
                Show.send(List.of(player), hud);
            }
        }
    }

    private static HudPayload view(ServerPlayer player) {
        ServerLevel overworld = player.getServer().overworld();
        if (!(overworld.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return HudPayload.EMPTY;
        }
        if (player.level().dimension() == Level.END) { // la Ball est loin : seul Giratina compte
            return new HudPayload(0, 0, 0, boss(player));
        }
        LuckyConfig config = LuckyConfig.get();
        int breaks = LuckyState.get(overworld).breaks();
        int tier = config.tierIndex(breaks) + 1;
        return new HudPayload(tier, breaks, tier < config.tiers.size() ? config.tiers.get(tier).fromBreak : 0, Optional.empty());
    }

    private static Optional<HudPayload.Boss> boss(ServerPlayer player) {
        PokemonEntity giratina = GiratinaBoss.present();
        if (giratina == null || giratina.level() != player.level() || player.distanceTo(giratina) > BOSS_DISTANCE) {
            return Optional.empty();
        }
        Pokemon pokemon = giratina.getPokemon();
        return Optional.of(new HudPayload.Boss(Show.mon(pokemon), Math.round(1000 * GiratinaBoss.healthRatio(pokemon))));
    }
}
