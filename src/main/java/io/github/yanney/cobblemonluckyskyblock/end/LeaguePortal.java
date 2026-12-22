package io.github.yanney.cobblemonluckyskyblock.end;

import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.show.Show;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** L'anneau géant du sanctuaire : après la défaite de Giratina, il s'ouvre du centre vers le bord. */
public final class LeaguePortal {
    public static final LeaguePortalBlock BLOCK = new LeaguePortalBlock(BlockBehaviour.Properties.of()
            .noCollission().strength(-1F, 3_600_000F).lightLevel(state -> 15).noLootTable().pushReaction(PushReaction.BLOCK));
    public static final BlockEntityType<LeaguePortalBlock.Veil> BLOCK_ENTITY =
            BlockEntityType.Builder.of(LeaguePortalBlock.Veil::new, BLOCK).build(null);

    /** Un cercle de plus tous les 6 ticks : environ trois secondes en tout. */
    private static final int TICKS_PER_CIRCLE = 6;

    private LeaguePortal() {}

    public static void register() {
        Registry.register(BuiltInRegistries.BLOCK, CobblemonLuckySkyblock.id("league_portal"), BLOCK);
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CobblemonLuckySkyblock.id("league_portal"), BLOCK_ENTITY);
        ServerTickEvents.END_SERVER_TICK.register(LeaguePortal::tick);
    }

    /** Commence l'ouverture. @return faux si le portail est déjà ouvert, ou hors d'un Lucky Skyblock */
    public static boolean open(MinecraftServer server) {
        ServerLevel end = DistortionWorld.level(server);
        EndProgress progress = EndProgress.get(server);
        if (end == null || progress.portalRadius >= 0) {
            return false;
        }
        progress.portalRadius = 0;
        progress.setDirty();
        end.playSound(null, Sanctuary.RING_CENTER, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 5F, 0.8F);
        Show.sign(end.players(), Component.translatable("portal.cobblemonluckyskyblock.title"),
                Component.translatable("portal.cobblemonluckyskyblock.subtitle"));
        return true;
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % TICKS_PER_CIRCLE != 0) {
            return;
        }
        ServerLevel end = DistortionWorld.level(server);
        if (end == null) {
            return;
        }
        EndProgress progress = EndProgress.get(server);
        if (progress.portalRadius < 0 || progress.portalRadius > Sanctuary.RING_RADIUS) {
            return;
        }
        fill(end, progress.portalRadius);
        progress.portalRadius++;
        progress.setDirty();
    }

    /** Remplit l'ouverture jusqu'à ce rayon. */
    private static void fill(ServerLevel end, int radius) {
        BlockPos center = Sanctuary.RING_CENTER;
        for (int y = -radius; y <= radius; y++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos pos = center.offset(0, y, z);
                if (y * y + z * z < (radius + 0.5) * (radius + 0.5) && end.getBlockState(pos).isAir()) {
                    end.setBlock(pos, BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        end.sendParticles(ParticleTypes.REVERSE_PORTAL, center.getX() + 1.5, center.getY() + 0.5, center.getZ() + 0.5,
                60, 0.3, radius / 2.0 + 0.5, radius / 2.0 + 0.5, 0.2);
    }
}
