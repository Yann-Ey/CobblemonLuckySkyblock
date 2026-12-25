package io.github.yanney.cobblemonluckyskyblock;

import io.github.yanney.cobblemonluckyskyblock.ball.LuckyBall;
import io.github.yanney.cobblemonluckyskyblock.command.LuckyCommand;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.draw.Surprises;
import io.github.yanney.cobblemonluckyskyblock.end.DistortionWorld;
import io.github.yanney.cobblemonluckyskyblock.end.GiratinaBoss;
import io.github.yanney.cobblemonluckyskyblock.end.LeaguePortal;
import io.github.yanney.cobblemonluckyskyblock.end.LeagueTower;
import io.github.yanney.cobblemonluckyskyblock.show.Show;
import io.github.yanney.cobblemonluckyskyblock.world.PortalIsland;
import io.github.yanney.cobblemonluckyskyblock.world.StartingIsland;
import io.github.yanney.cobblemonluckyskyblock.world.VoidChunkGenerator;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Point d'entrée du mod « Cobblemon Lucky Skyblock » (voir {@code docs/conception.md}).
 *
 * <p>Aucune logique de jeu ici : ce fichier branche chaque système au bon moment.</p>
 */
public final class CobblemonLuckySkyblock implements ModInitializer {

    /** Identifiant du mod, utilisé pour les ressources, les données et les traductions. */
    public static final String MOD_ID = "cobblemonluckyskyblock";

    /** Logger commun du mod (ne jamais utiliser System.out). */
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Construit un identifiant dans l'espace de noms du mod. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        LuckyConfig.load();
        // Avant le chargement des mondes : le type de monde (world_preset) y fait référence.
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("void"), VoidChunkGenerator.CODEC);
        Show.register();
        LuckyBall.register();
        Surprises.register();
        StartingIsland.register();
        PortalIsland.register();
        DistortionWorld.register();
        GiratinaBoss.register();
        LeaguePortal.register();
        LeagueTower.register();
        LuckyCommand.register();
        PlayerSaves.register();
        LOGGER.info("Cobblemon Lucky Skyblock chargé.");
    }
}
