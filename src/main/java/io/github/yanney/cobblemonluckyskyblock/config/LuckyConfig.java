package io.github.yanney.cobblemonluckyskyblock.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Réglages du mod, lus dans {@code config/cobblemonluckyskyblock.json} (créé au premier lancement).
 *
 * <p>Tout ce qui change l'équilibre de la partie est ici, pour l'ajuster sans recompiler.</p>
 */
public final class LuckyConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cobblemonluckyskyblock.json");

    private static LuckyConfig instance = new LuckyConfig();

    /** Hauteur (Y) du bloc de départ. */
    public int startY = 64;

    /** Bloc de départ provisoire, en attendant la Poké Ball vivante. */
    public String startBlock = "minecraft:grass_block";

    /** Cache l'avertissement « Paramètres expérimentaux » de Minecraft. */
    public boolean hideExperimentalWarning = true;

    /** Dresseurs de la Ligue, dans l'ordre des combats. Le dernier est le Rival. */
    public List<Trainer> league = defaultLeague();

    /** Un dresseur : son équipe et son niveau par rapport à celle du joueur. */
    public static final class Trainer {
        /** Identifiant court, utilisé par {@code /lucky dresseur <id>}. */
        public String id = "";
        /** Nom affiché. */
        public String name = "";
        /** Force de l'IA de combat de Cobblemon, de 0 (au hasard) à 5 (la meilleure). */
        public int skill = 5;
        /** Niveau de ses Pokémon = moyenne de l'équipe du joueur + ce nombre. */
        public int levelOffset;
        /** Équipe au format Cobblemon, sans le niveau : {@code "charizard held_item=... moves=a,b,c,d"}. */
        public List<String> team = new ArrayList<>();

        public Trainer() {}

        public Trainer(String id, String name, int levelOffset, String... team) {
            this.id = id;
            this.name = name;
            this.levelOffset = levelOffset;
            this.team = new ArrayList<>(List.of(team));
        }
    }

    private static List<Trainer> defaultLeague() {
        return new ArrayList<>(List.of(
                new Trainer("glace", "Conseil Glace", -2,
                        "weavile moves=icepunch,nightslash,lowkick,swordsdance",
                        "mamoswine moves=earthquake,iciclecrash,iceshard,stoneedge",
                        "lapras held_item=cobblemon:leftovers moves=icebeam,surf,thunderbolt,bodyslam"),
                new Trainer("combat", "Conseil Combat", -1,
                        "conkeldurr moves=drainpunch,machpunch,icepunch,knockoff",
                        "lucario moves=aurasphere,flashcannon,darkpulse,vacuumwave",
                        "machamp held_item=cobblemon:leftovers moves=closecombat,knockoff,bulletpunch,stoneedge"),
                new Trainer("spectre", "Conseil Spectre", 0,
                        "dusknoir moves=shadowpunch,earthquake,icepunch,shadowsneak",
                        "chandelure moves=shadowball,flamethrower,energyball,calmmind",
                        "gengar held_item=cobblemon:life_orb moves=shadowball,sludgebomb,thunderbolt,willowisp"),
                new Trainer("dragon", "Conseil Dragon", 1,
                        "haxorus moves=outrage,earthquake,poisonjab,swordsdance",
                        "dragapult moves=dragondarts,phantomforce,uturn,thunderbolt",
                        "garchomp held_item=cobblemon:life_orb moves=dragonclaw,earthquake,stoneedge,fireblast"),
                new Trainer("rival", "Rival", 2,
                        "snorlax held_item=cobblemon:leftovers moves=bodyslam,crunch,earthquake,rest",
                        "gyarados moves=waterfall,icefang,earthquake,dragondance",
                        "metagross moves=meteormash,zenheadbutt,bulletpunch,earthquake",
                        "lugia moves=aeroblast,psychic,icebeam,calmmind",
                        "mewtwo held_item=cobblemon:life_orb moves=psystrike,icebeam,aurasphere,shadowball",
                        "charizard held_item=mega_showdown:charizardite_x moves=dragonclaw,flareblitz,earthquake,dragondance")));
    }

    public static LuckyConfig get() {
        return instance;
    }

    /** @return le dresseur demandé, ou {@code null} s'il n'existe pas */
    public Trainer trainer(String id) {
        for (Trainer trainer : league) {
            if (trainer.id.equals(id)) {
                return trainer;
            }
        }
        return null;
    }

    /** Lit le fichier, ou le crée. Un fichier illisible est laissé intact : on joue avec les valeurs par défaut. */
    public static void load() {
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                LuckyConfig read = GSON.fromJson(reader, LuckyConfig.class);
                if (read != null) {
                    instance = read;
                }
            } catch (IOException | JsonParseException e) {
                CobblemonLuckySkyblock.LOGGER.error("Config illisible, valeurs par défaut utilisées : {}", FILE, e);
                return;
            }
        }
        if (instance.league == null) {
            instance.league = defaultLeague();
        }
        try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
            GSON.toJson(instance, writer);
        } catch (IOException e) {
            CobblemonLuckySkyblock.LOGGER.error("Impossible d'écrire la config {}", FILE, e);
        }
    }
}
