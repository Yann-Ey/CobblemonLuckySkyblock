package io.github.yanney.cobblemonluckyskyblock.end;

import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/** Avancement de la fin de partie, sauvegardé avec le monde : décor, Giratina, portail, tour, rival. */
final class EndProgress extends SavedData {
    private static final Factory<EndProgress> FACTORY = new Factory<>(EndProgress::new, EndProgress::load, null);

    /** Le sanctuaire est posé. */
    boolean sanctuaryBuilt;
    /** Le camp (soin et retour) est posé ; à part, pour l'ajouter aux mondes créés avant lui. */
    boolean campBuilt;
    /** Nombre de blocs de la tour déjà posés, dans l'ordre de {@link LeagueTower}. */
    int towerPlaced;
    boolean towerDone;
    /** Heure de jeu à laquelle Giratina surgit ; 0 = pas encore réveillé. */
    long giratinaAt;
    /** Entité de Giratina dans le monde. */
    UUID giratinaEntity;
    /** Identifiant du Pokémon lui-même : il reste le même une fois capturé. */
    UUID giratinaPokemon;
    BlockPos giratinaPos = BlockPos.ZERO;
    boolean giratinaBeaten;
    /** Rayon déjà ouvert du portail ; -1 = fermé. */
    int portalRadius = -1;
    /** Le joueur placé au sommet de la tour. */
    UUID rival;

    static EndProgress get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, CobblemonLuckySkyblock.MOD_ID + "_end");
    }

    private static EndProgress load(CompoundTag tag, HolderLookup.Provider registries) {
        EndProgress p = new EndProgress();
        p.sanctuaryBuilt = tag.getBoolean("sanctuaryBuilt");
        p.campBuilt = tag.getBoolean("campBuilt");
        p.towerPlaced = tag.getInt("towerPlaced");
        p.towerDone = tag.getBoolean("towerDone");
        p.giratinaAt = tag.getLong("giratinaAt");
        p.giratinaEntity = tag.hasUUID("giratinaEntity") ? tag.getUUID("giratinaEntity") : null;
        p.giratinaPokemon = tag.hasUUID("giratinaPokemon") ? tag.getUUID("giratinaPokemon") : null;
        p.giratinaPos = BlockPos.of(tag.getLong("giratinaPos"));
        p.giratinaBeaten = tag.getBoolean("giratinaBeaten");
        p.portalRadius = tag.getInt("portalRadius");
        p.rival = tag.hasUUID("rival") ? tag.getUUID("rival") : null;
        return p;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("sanctuaryBuilt", sanctuaryBuilt);
        tag.putBoolean("campBuilt", campBuilt);
        tag.putInt("towerPlaced", towerPlaced);
        tag.putBoolean("towerDone", towerDone);
        tag.putLong("giratinaAt", giratinaAt);
        putUuid(tag, "giratinaEntity", giratinaEntity);
        putUuid(tag, "giratinaPokemon", giratinaPokemon);
        tag.putLong("giratinaPos", giratinaPos.asLong());
        tag.putBoolean("giratinaBeaten", giratinaBeaten);
        tag.putInt("portalRadius", portalRadius);
        putUuid(tag, "rival", rival);
        return tag;
    }

    private static void putUuid(CompoundTag tag, String key, UUID value) {
        if (value != null) {
            tag.putUUID(key, value);
        }
    }
}
