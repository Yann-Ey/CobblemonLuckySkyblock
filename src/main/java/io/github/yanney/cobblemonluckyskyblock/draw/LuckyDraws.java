package io.github.yanney.cobblemonluckyskyblock.draw;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.labels.CobblemonPokemonLabels;
import com.cobblemon.mod.common.api.riding.RidingStyle;
import com.cobblemon.mod.common.pokemon.Species;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** Choisit ce que donne la Ball. Tout le hasard du mod passe par {@link #random}, dont on peut fixer la graine. */
public final class LuckyDraws {
    /** Compteur (et garantie) des Pokémon sur lesquels on peut voler. */
    public static final String FLYING = "#volant";
    /** Surprise qui devient un Pokémon chromatique. */
    public static final String SHINY = "shiny";

    private static RandomSource random = RandomSource.create();

    private LuckyDraws() {}

    /** Rejoue toujours la même suite de tirages (commande {@code /lucky graine}). */
    public static void seed(long seed) {
        random = RandomSource.create(seed);
    }

    static RandomSource random() {
        return random;
    }

    /** Le tirage de cette casse : d'abord ce qui manque pour ne pas être bloqué, sinon le hasard du palier. */
    public static Draw next(ServerLevel level, LuckyState state) {
        LuckyConfig config = LuckyConfig.get();
        int tier = config.tierIndex(state.breaks());
        LuckyConfig.Guarantee missing = missing(config.guarantees, state);
        Draw draw = missing != null ? guaranteed(missing, tier, state) : random(kind(config.tiers.get(tier)), tier);
        count(state, draw);
        return draw;
    }

    /** Un tirage d'une sorte donnée. */
    public static Draw random(Draw.Kind kind, int tier) {
        LuckyConfig config = LuckyConfig.get();
        LuckyConfig.Tier settings = config.tiers.get(tier);
        return switch (kind) {
            case BLOCK, ITEM -> loot(kind, kind == Draw.Kind.BLOCK ? config.blocks : config.items, tier);
            case POKEMON -> random.nextDouble() * 100 < settings.legendaryPercent
                    ? legendary(tier)
                    : pokemon(species -> !isLegendary(species), tier, random.nextDouble() * 100 < settings.shinyPercent);
            case SURPRISE -> {
                LuckyConfig.Surprise surprise = pick(config.surprises, s -> s.weight, random);
                yield surprise.id.equals(SHINY)
                        ? pokemon(species -> !isLegendary(species), tier, true)
                        : new Draw(Draw.Kind.SURPRISE, surprise.id, 1, 0, false, false);
            }
        };
    }

    /** Un légendaire ou un fabuleux, au niveau le plus haut du palier. */
    public static Draw legendary(int tier) {
        Species species = randomSpecies(LuckyDraws::isLegendary);
        return new Draw(Draw.Kind.POKEMON, id(species), 1, LuckyConfig.get().tiers.get(tier).maxLevel, false, true);
    }

    static Draw pokemon(Predicate<Species> filter, int tier, boolean shiny) {
        LuckyConfig.Tier settings = LuckyConfig.get().tiers.get(tier);
        int level = random.nextIntBetweenInclusive(settings.minLevel, settings.maxLevel);
        return new Draw(Draw.Kind.POKEMON, id(randomSpecies(filter)), 1, level, shiny, shiny);
    }

    private static Draw loot(Draw.Kind kind, List<LuckyConfig.Loot> pool, int tier) {
        // Les objets d'un mod absent (Mega Showdown) sont ignorés au lieu de donner de l'air.
        LuckyConfig.Loot loot = pick(pool, l -> l.fromTier <= tier + 1 && tier + 1 <= l.toTier && exists(l.id) ? l.weight : 0, random);
        return new Draw(kind, loot.id, random.nextIntBetweenInclusive(loot.min, loot.max), 0, false, loot.rare);
    }

    private static Draw guaranteed(LuckyConfig.Guarantee guarantee, int tier, LuckyState state) {
        if (guarantee.value.equals(FLYING)) {
            return pokemon(species -> !isLegendary(species) && canFly(species), tier, false);
        }
        return new Draw(Draw.Kind.ITEM, guarantee.value, guarantee.total - state.given(guarantee.value), 0, false, false);
    }

    /** Première garantie en retard : on a assez cassé, et la Ball n'en a pas encore donné assez. */
    static LuckyConfig.Guarantee missing(List<LuckyConfig.Guarantee> guarantees, LuckyState state) {
        for (LuckyConfig.Guarantee guarantee : guarantees) {
            if (state.breaks() >= guarantee.byBreak && state.given(guarantee.value) < guarantee.total
                    && (guarantee.value.equals(FLYING) || exists(guarantee.value))) {
                return guarantee;
            }
        }
        return null;
    }

    private static void count(LuckyState state, Draw draw) {
        state.addGiven(draw.value(), draw.count());
        if (draw.kind() == Draw.Kind.POKEMON) {
            Species species = PokemonSpecies.getByIdentifier(ResourceLocation.parse(draw.value()));
            if (species != null && canFly(species)) {
                state.addGiven(FLYING, 1);
            }
        }
    }

    private static Draw.Kind kind(LuckyConfig.Tier tier) {
        return pick(List.of(Draw.Kind.values()), kind -> switch (kind) {
            case BLOCK -> tier.blocks;
            case ITEM -> tier.items;
            case POKEMON -> tier.pokemon;
            case SURPRISE -> tier.surprises;
        }, random);
    }

    /** Tirage pondéré : un poids de 2 sort deux fois plus souvent qu'un poids de 1, un poids de 0 jamais. */
    static <T> T pick(List<T> entries, ToDoubleFunction<T> weight, RandomSource random) {
        double total = entries.stream().mapToDouble(weight).sum();
        double roll = random.nextDouble() * total;
        for (T entry : entries) {
            roll -= weight.applyAsDouble(entry);
            if (roll < 0) {
                return entry;
            }
        }
        throw new IllegalStateException("Aucun tirage possible : poids tous nuls dans config/" + CobblemonLuckySkyblock.MOD_ID + ".json");
    }

    private static Species randomSpecies(Predicate<Species> filter) {
        List<Species> species = PokemonSpecies.getImplemented().stream().filter(filter).toList();
        return species.get(random.nextInt(species.size()));
    }

    public static boolean isLegendary(Species species) {
        return species.getLabels().contains(CobblemonPokemonLabels.LEGENDARY)
                || species.getLabels().contains(CobblemonPokemonLabels.MYTHICAL);
    }

    public static boolean canFly(Species species) {
        return species.getRiding().getBehaviours() != null
                && species.getRiding().getBehaviours().containsKey(RidingStyle.AIR);
    }

    private static String id(Species species) {
        return species.getResourceIdentifier().toString();
    }

    private static boolean exists(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location != null && BuiltInRegistries.ITEM.containsKey(location);
    }
}
