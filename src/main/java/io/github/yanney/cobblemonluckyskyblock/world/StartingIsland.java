package io.github.yanney.cobblemonluckyskyblock.world;

import com.cobblemon.mod.common.world.gamerules.CobblemonGameRules;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBall;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Pose la Poké Ball vivante au tout premier lancement d'un monde Lucky Skyblock, une seule fois par monde.
 */
public final class StartingIsland {
    private static final String SAVE_NAME = CobblemonLuckySkyblock.MOD_ID + "_island";

    private StartingIsland() {}

    /** Branche le démarrage du serveur (le solo est un serveur intégré). */
    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(StartingIsland::placeIfNeeded);
    }

    /** Ne touche jamais à un monde normal : seulement à ceux qui utilisent notre générateur vide. */
    private static void placeIfNeeded(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        if (!(overworld.getChunkSource().getGenerator() instanceof VoidChunkGenerator)) {
            return;
        }
        IslandState state = overworld.getDataStorage().computeIfAbsent(IslandState.FACTORY, SAVE_NAME);
        if (state.placed) {
            return;
        }
        BlockPos pos = new BlockPos(0, LuckyConfig.get().startY, 0);
        overworld.setBlockAndUpdate(pos, LuckyBall.BLOCK.defaultBlockState());
        overworld.setDefaultSpawnPos(pos.above(), 0.0F);
        // Réapparition pile sur le bloc, jamais au bord du vide.
        overworld.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
        // Sans lit possible au début, un Phantom à la 4e nuit = chute dans le vide.
        overworld.getGameRules().getRule(GameRules.RULE_DOINSOMNIA).set(false, server);
        // Seule source de Pokémon : la Ball. Les apparitions naturelles de Cobblemon sont coupées dans ce monde.
        overworld.getGameRules().getRule(CobblemonGameRules.DO_POKEMON_SPAWNING).set(false, server);
        state.placed = true;
        state.setDirty();
        CobblemonLuckySkyblock.LOGGER.info("Poké Ball posée en {}", pos);
    }

    /** Sauvegardé avec le monde : le bloc de départ a-t-il déjà été posé ? */
    static final class IslandState extends SavedData {
        static final SavedData.Factory<IslandState> FACTORY =
                new SavedData.Factory<>(IslandState::new, IslandState::load, null);

        boolean placed;

        static IslandState load(CompoundTag tag, HolderLookup.Provider registries) {
            IslandState state = new IslandState();
            state.placed = tag.getBoolean("placed");
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("placed", placed);
            return tag;
        }
    }
}
