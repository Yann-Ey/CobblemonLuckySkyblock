package io.github.yanney.cobblemonluckyskyblock.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.draw.LuckyDraws;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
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

    /** À augmenter quand l'équilibre par défaut change : l'ancien fichier est mis de côté, sinon il cacherait les nouveaux réglages. */
    private static final int VERSION = 2;

    private static LuckyConfig instance = new LuckyConfig();

    /** Version de ces réglages (voir {@link #VERSION}), à ne pas modifier. */
    public int version = VERSION;

    /** Hauteur (Y) du bloc de départ. */
    public int startY = 64;

    /** Temps pour casser la Poké Ball vivante, en ticks (20 = une seconde), quel que soit l'outil. */
    public int ballBreakTicks = 20;

    /** Paliers de la Ball, dans l'ordre. Il en faut quatre au plus (une apparence chacun). */
    public List<Tier> tiers = new ArrayList<>(List.of(
            new Tier(0, 58, 28, 12, 2, 5, 15, 0),
            new Tier(150, 52, 30, 15, 3, 15, 30, 1),
            new Tier(400, 47, 30, 18, 5, 30, 50, 4),
            new Tier(750, 42, 30, 20, 8, 50, 70, 15)));

    /** Blocs que la Ball peut donner. */
    public List<Loot> blocks = defaultBlocks();

    /** Objets que la Ball peut donner. */
    public List<Loot> items = defaultItems();

    /** Surprises et leurs chances relatives. */
    public List<Surprise> surprises = new ArrayList<>(List.of(
            new Surprise("candy_rain", 3), new Surprise("shiny", 1), new Surprise("electrode", 2), new Surprise("zubats", 2)));

    /** Anti-blocage : ce que la Ball donne sans le dire si le hasard ne l'a pas encore fait. */
    public List<Guarantee> guarantees = defaultGuarantees();

    /** Nombre de bonbons Exp. S de la pluie de bonbons. */
    public int candyRainCount = 12;
    /** Nombre de Nosferapti de la nuée. */
    public int zubatCount = 5;
    /** Force de l'explosion d'Électrode (la TNT fait 4). Elle ne casse jamais de bloc. */
    public float electrodePower = 2F;

    /** Cache l'avertissement « Paramètres expérimentaux » de Minecraft. */
    public boolean hideExperimentalWarning = true;

    /** Distance entre la Ball et l'île du portail, en blocs. Lue à la création du monde. */
    public int portalIslandDistance = 200;
    /** Hauteur (Y) du portail de l'île. */
    public int portalIslandY = 80;

    /** Giratina, au format Cobblemon. Son niveau est un minimum (voir {@link #giratinaLevelOffset}). */
    public String giratina = "giratina level=75 orb_forme=origin moves=shadowforce,dragonclaw,earthpower,aurasphere"
            + " hp_iv=31 defence_iv=31 special_defence_iv=31 hp_ev=252";
    /** Si l'équipe du joueur est forte, Giratina monte à sa moyenne + ce nombre. Sinon il tombait en deux tours. */
    public int giratinaLevelOffset = 5;
    /** Force de l'IA de Giratina, de 0 (au hasard) à 5 (la meilleure). */
    public int giratinaSkill = 5;
    /** Durée du grondement avant que Giratina surgisse, en ticks. */
    public int giratinaRiseTicks = 80;
    /** Part de vie sous laquelle Giratina peut être capturé (0,33 = un tiers). Au-dessus, les Balls rebondissent. */
    public float giratinaCatchHealth = 0.33F;
    /** Blocs de la Tour de la Ligue posés à chaque tick, dès la première arrivée dans l'End. */
    public int towerBlocksPerTick = 1000;

    /** Dresseurs. « rival » sert aussi d'équipe prête pour le joueur placé au sommet de la tour sans Pokémon. */
    public List<Trainer> league = defaultLeague();

    /** Un palier de la Ball. Les quatre premières chances sont relatives entre elles. */
    public static final class Tier {
        /** Nombre de casses à partir duquel le palier commence. */
        public int fromBreak;
        public double blocks;
        public double items;
        public double pokemon;
        public double surprises;
        public int minLevel = 1;
        public int maxLevel = 1;
        /** Parmi les Pokémon, pourcentage de légendaires et fabuleux. */
        public double legendaryPercent;
        /** Parmi les autres Pokémon, pourcentage de chromatiques. */
        public double shinyPercent = 0.5;

        public Tier() {}

        public Tier(int fromBreak, double blocks, double items, double pokemon, double surprises, int minLevel, int maxLevel, double legendaryPercent) {
            this.fromBreak = fromBreak;
            this.blocks = blocks;
            this.items = items;
            this.pokemon = pokemon;
            this.surprises = surprises;
            this.minLevel = minLevel;
            this.maxLevel = maxLevel;
            this.legendaryPercent = legendaryPercent;
        }
    }

    /** Un bloc ou un objet possible, entre deux paliers (1 à 4). */
    public static final class Loot {
        public String id = "";
        public int min = 1;
        public int max = 1;
        public double weight = 1;
        public int fromTier = 1;
        public int toTier = 4;
        /** Vrai : la Ball tremble trois fois avant de le donner. */
        public boolean rare;

        public Loot() {}

        public Loot(String id, int min, int max, double weight, int fromTier, int toTier, boolean rare) {
            this.id = id;
            this.min = min;
            this.max = max;
            this.weight = weight;
            this.fromTier = fromTier;
            this.toTier = toTier;
            this.rare = rare;
        }
    }

    /** Une surprise (voir {@code draw/Surprises}). */
    public static final class Surprise {
        public String id = "";
        public double weight = 1;

        public Surprise() {}

        public Surprise(String id, double weight) {
            this.id = id;
            this.weight = weight;
        }
    }

    /** « Au bout de {@code byBreak} casses, la Ball en a donné au moins {@code total}. » {@code #volant} = un Pokémon volant. */
    public static final class Guarantee {
        public String value = "";
        public int total = 1;
        public int byBreak;

        public Guarantee() {}

        public Guarantee(String value, int total, int byBreak) {
            this.value = value;
            this.total = total;
            this.byBreak = byBreak;
        }
    }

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

    private static List<Loot> defaultBlocks() {
        return new ArrayList<>(List.of(
                new Loot("minecraft:dirt", 2, 5, 14, 1, 2, false),
                new Loot("minecraft:oak_log", 2, 4, 12, 1, 3, false),
                new Loot("minecraft:cobblestone", 3, 8, 14, 1, 3, false),
                new Loot("minecraft:grass_block", 1, 2, 5, 1, 2, false),
                new Loot("minecraft:sand", 2, 5, 5, 1, 3, false),
                new Loot("minecraft:gravel", 2, 4, 4, 1, 3, false),
                new Loot("minecraft:clay", 1, 3, 3, 1, 3, false),
                new Loot("minecraft:oak_leaves", 2, 4, 3, 1, 2, false),
                new Loot("cobblemon:apricorn_log", 2, 4, 4, 1, 3, false),
                new Loot("minecraft:coal_ore", 1, 3, 6, 1, 3, false),
                new Loot("minecraft:iron_ore", 1, 3, 6, 1, 4, false),
                new Loot("minecraft:copper_ore", 2, 4, 2, 1, 3, false),
                new Loot("minecraft:stone_bricks", 4, 8, 4, 2, 4, false),
                new Loot("minecraft:glass", 3, 6, 4, 2, 4, false),
                new Loot("minecraft:bookshelf", 1, 2, 3, 2, 4, false),
                new Loot("minecraft:gold_ore", 1, 3, 4, 2, 4, false),
                new Loot("minecraft:lapis_ore", 1, 2, 3, 2, 4, false),
                new Loot("minecraft:redstone_ore", 1, 2, 3, 2, 4, false),
                new Loot("minecraft:obsidian", 1, 3, 3, 2, 4, false),
                new Loot("minecraft:white_wool", 2, 4, 3, 2, 4, false),
                new Loot("minecraft:diamond_ore", 1, 2, 3, 3, 4, false),
                new Loot("minecraft:emerald_ore", 1, 2, 2, 3, 4, false),
                new Loot("minecraft:quartz_block", 4, 8, 4, 3, 4, false),
                new Loot("minecraft:end_stone", 4, 8, 4, 3, 4, false),
                new Loot("minecraft:sea_lantern", 2, 4, 3, 3, 4, false),
                new Loot("minecraft:iron_block", 1, 1, 2, 3, 4, false),
                new Loot("minecraft:gold_block", 1, 1, 1.5, 4, 4, false),
                new Loot("minecraft:diamond_block", 1, 1, 0.7, 4, 4, false),
                new Loot("minecraft:purpur_block", 4, 8, 3, 4, 4, false)));
    }

    private static List<Loot> defaultItems() {
        return new ArrayList<>(List.of(
                new Loot("cobblemon:poke_ball", 2, 5, 16, 1, 3, false),
                new Loot("cobblemon:potion", 1, 3, 8, 1, 2, false),
                new Loot("cobblemon:oran_berry", 2, 4, 5, 1, 2, false),
                new Loot("minecraft:bread", 1, 3, 7, 1, 3, false),
                new Loot("minecraft:apple", 1, 3, 5, 1, 2, false),
                new Loot("minecraft:oak_sapling", 1, 2, 5, 1, 2, false),
                new Loot("minecraft:bone_meal", 2, 5, 3, 1, 3, false),
                new Loot("minecraft:wheat_seeds", 1, 3, 3, 1, 2, false),
                new Loot("minecraft:water_bucket", 1, 1, 2, 1, 2, false),
                new Loot("minecraft:lava_bucket", 1, 1, 1.5, 1, 3, false),
                new Loot("minecraft:string", 1, 3, 3, 1, 3, false),
                new Loot("minecraft:stone_pickaxe", 1, 1, 2, 1, 1, false),
                new Loot("cobblemon:exp_candy_xs", 2, 4, 4, 1, 2, false),
                new Loot("cobblemon:red_apricorn", 1, 3, 3, 1, 2, false),
                new Loot("cobblemon:great_ball", 2, 4, 12, 2, 4, false),
                new Loot("cobblemon:super_potion", 1, 3, 7, 2, 3, false),
                new Loot("cobblemon:revive", 1, 2, 5, 2, 4, false),
                new Loot("cobblemon:exp_candy_s", 2, 4, 5, 2, 3, false),
                new Loot("cobblemon:healing_machine", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:pc", 1, 1, 1, 2, 4, false),
                new Loot("minecraft:cooked_beef", 2, 4, 6, 2, 4, false),
                new Loot("minecraft:iron_pickaxe", 1, 1, 2, 2, 3, false),
                new Loot("cobblemon:fire_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:water_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:thunder_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:leaf_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:moon_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:sun_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:ice_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:dawn_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:dusk_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:shiny_stone", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:link_cable", 1, 1, 1, 2, 4, false),
                new Loot("cobblemon:ultra_ball", 2, 4, 12, 3, 4, false),
                new Loot("cobblemon:hyper_potion", 1, 3, 7, 3, 4, false),
                new Loot("cobblemon:exp_candy_m", 1, 3, 5, 3, 4, false),
                new Loot("cobblemon:leftovers", 1, 1, 2, 3, 4, false),
                new Loot("cobblemon:life_orb", 1, 1, 1.5, 3, 4, false),
                new Loot("cobblemon:choice_band", 1, 1, 1, 3, 4, false),
                new Loot("cobblemon:choice_specs", 1, 1, 1, 3, 4, false),
                new Loot("cobblemon:choice_scarf", 1, 1, 1, 3, 4, false),
                new Loot("cobblemon:focus_sash", 1, 1, 1.5, 3, 4, false),
                new Loot("cobblemon:assault_vest", 1, 1, 1, 3, 4, false),
                new Loot("cobblemon:ability_capsule", 1, 1, 1, 3, 4, false),
                new Loot("minecraft:ender_eye", 1, 1, 3, 3, 4, false),
                new Loot("minecraft:elytra", 1, 1, 0.3, 3, 4, true),
                new Loot("cobblemon:max_revive", 1, 2, 3, 4, 4, false),
                new Loot("cobblemon:full_restore", 1, 2, 5, 4, 4, false),
                new Loot("cobblemon:exp_candy_l", 1, 2, 3, 4, 4, false),
                new Loot("cobblemon:rare_candy", 1, 2, 2, 3, 4, false),
                new Loot("cobblemon:master_ball", 1, 1, 0.4, 3, 4, true),
                new Loot("mega_showdown:charizardite_x", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:charizardite_y", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:venusaurite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:blastoisinite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:gengarite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:lucarionite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:garchompite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:metagrossite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:salamencite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:tyranitarite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:gardevoirite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:gyaradosite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:alakazite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:blazikenite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:sceptilite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:swampertite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:pidgeotite", 1, 1, 0.15, 3, 4, true),
                new Loot("mega_showdown:scizorite", 1, 1, 0.15, 3, 4, true)));
    }

    private static List<Guarantee> defaultGuarantees() {
        List<Guarantee> list = new ArrayList<>(List.of(
                new Guarantee("minecraft:dirt", 4, 12),
                new Guarantee("cobblemon:poke_ball", 5, 15),
                new Guarantee("minecraft:oak_sapling", 1, 25),
                new Guarantee("minecraft:cobblestone", 8, 35),
                new Guarantee("minecraft:water_bucket", 1, 80),
                new Guarantee("cobblemon:healing_machine", 1, 180),
                new Guarantee("cobblemon:pc", 1, 220),
                new Guarantee(LuckyDraws.FLYING, 1, 300),
                new Guarantee("mega_showdown:mega_bracelet", 1, 450)));
        // 12 yeux pour le portail et 2 de secours (un œil lancé casse une fois sur cinq), un par un pendant l'Hyper Ball.
        for (int eye = 1; eye <= 14; eye++) {
            list.add(new Guarantee("minecraft:ender_eye", eye, 400 + eye * 25));
        }
        return list;
    }

    private static List<Trainer> defaultLeague() {
        return new ArrayList<>(List.of(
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

    /** @return le rang (à partir de 0) du palier atteint après ce nombre de casses */
    public int tierIndex(int breaks) {
        int index = 0;
        while (index + 1 < tiers.size() && breaks >= tiers.get(index + 1).fromBreak) {
            index++;
        }
        return index;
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
                JsonObject json = GSON.fromJson(reader, JsonObject.class);
                if (json != null && json.has("version") && json.get("version").getAsInt() >= VERSION) {
                    instance = GSON.fromJson(json, LuckyConfig.class);
                } else {
                    Files.copy(FILE, FILE.resolveSibling(FILE.getFileName() + ".ancien"), StandardCopyOption.REPLACE_EXISTING);
                    CobblemonLuckySkyblock.LOGGER.warn("Réglages d'une ancienne version : remplacés, copie gardée dans {}.ancien", FILE.getFileName());
                }
            } catch (IOException | JsonParseException e) {
                CobblemonLuckySkyblock.LOGGER.error("Config illisible, valeurs par défaut utilisées : {}", FILE, e);
                return;
            }
        }
        // Une liste vidée ou « null » dans le fichier rendrait la Ball muette : on remet celle d'origine.
        LuckyConfig defaults = new LuckyConfig();
        instance.league = orDefault(instance.league, defaults.league);
        instance.tiers = orDefault(instance.tiers, defaults.tiers);
        instance.blocks = orDefault(instance.blocks, defaults.blocks);
        instance.items = orDefault(instance.items, defaults.items);
        instance.surprises = orDefault(instance.surprises, defaults.surprises);
        if (instance.guarantees == null) {
            instance.guarantees = defaults.guarantees;
        }
        try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
            GSON.toJson(instance, writer);
        } catch (IOException e) {
            CobblemonLuckySkyblock.LOGGER.error("Impossible d'écrire la config {}", FILE, e);
        }
    }

    private static <T> List<T> orDefault(List<T> list, List<T> defaults) {
        return list == null || list.isEmpty() ? defaults : list;
    }
}
