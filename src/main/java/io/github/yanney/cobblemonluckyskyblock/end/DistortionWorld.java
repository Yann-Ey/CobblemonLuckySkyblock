package io.github.yanney.cobblemonluckyskyblock.end;

import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.world.VoidChunkGenerator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * Pose le {@link Sanctuary} dans l'End, une seule fois par monde, au premier lancement (environ une seconde).
 *
 * <p>L'End de ce type de monde a son propre type de dimension ({@code dimension_type/distortion.json}) : Minecraft
 * n'y lance donc pas son combat du dragon.</p>
 */
public final class DistortionWorld {
    private DistortionWorld() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(DistortionWorld::buildIfNeeded);
    }

    /** @return l'End du mod, ou {@code null} si ce monde n'est pas un Lucky Skyblock */
    static ServerLevel level(MinecraftServer server) {
        ServerLevel end = server.getLevel(Level.END);
        return end != null && end.getChunkSource().getGenerator() instanceof VoidChunkGenerator ? end : null;
    }

    private static void buildIfNeeded(MinecraftServer server) {
        ServerLevel end = level(server);
        if (end == null) {
            return;
        }
        EndProgress progress = EndProgress.get(server);
        if (!progress.sanctuaryBuilt) {
            buildSanctuary(end, progress);
        }
        if (!progress.campBuilt) {
            Camp.build(end);
            progress.campBuilt = true;
            progress.setDirty();
        }
    }

    private static void buildSanctuary(ServerLevel end, EndProgress progress) {
        Map<BlockPos, BlockState> plan = Sanctuary.plan();
        plan.forEach((pos, state) -> end.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        progress.sanctuaryBuilt = true;
        progress.setDirty();
        CobblemonLuckySkyblock.LOGGER.info("Sanctuaire posé : {} blocs", plan.size());
    }
}
