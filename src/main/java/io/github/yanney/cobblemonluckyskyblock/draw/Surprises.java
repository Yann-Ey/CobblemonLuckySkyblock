package io.github.yanney.cobblemonluckyskyblock.draw;

import com.cobblemon.mod.common.CobblemonItems;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import io.github.yanney.cobblemonluckyskyblock.config.LuckyConfig;
import io.github.yanney.cobblemonluckyskyblock.show.NoticePayload;
import io.github.yanney.cobblemonluckyskyblock.show.Show;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Les surprises de la Ball, bonnes ou mauvaises. Leurs chances sont dans la config. */
public final class Surprises {
    public static final String CANDY_RAIN = "candy_rain";
    public static final String ELECTRODE = "electrode";
    public static final String ZUBATS = "zubats";
    /** Toutes les surprises connues, pour vérifier la config dans les tests. */
    public static final List<String> ALL = List.of(CANDY_RAIN, ELECTRODE, ZUBATS, LuckyDraws.SHINY);

    private static final int FUSE_TICKS = 60;

    /** Électrode allumés : ils explosent à la fin de la mèche, sauf s'ils ont été battus ou capturés avant. */
    private static final List<Fuse> FUSES = new ArrayList<>();

    private record Fuse(PokemonEntity electrode, long explodesAt) {}

    private Surprises() {}

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(Surprises::tickFuses);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> FUSES.clear());
    }

    static void start(ServerLevel level, BlockPos ball, String id) {
        LuckyConfig config = LuckyConfig.get();
        RandomSource random = LuckyDraws.random();
        int tier = config.tierIndex(LuckyState.get(level).breaks());
        switch (id) {
            case CANDY_RAIN -> {
                for (int i = 0; i < config.candyRainCount; i++) {
                    Rewards.pop(level, ball, new ItemStack(CobblemonItems.EXPERIENCE_CANDY_S), random.nextGaussian() * 0.04, random.nextGaussian() * 0.04);
                }
            }
            case ELECTRODE -> {
                PokemonEntity electrode = Rewards.spawnPokemon(level, ball, wild("cobblemon:electrode", tier));
                if (electrode != null) {
                    FUSES.add(new Fuse(electrode, level.getGameTime() + FUSE_TICKS));
                    level.playSound(null, ball, SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 1F, 1F);
                }
            }
            case ZUBATS -> {
                for (int i = 0; i < config.zubatCount; i++) {
                    Rewards.spawnPokemon(level, ball, wild("cobblemon:zubat", tier));
                }
            }
            default -> {
                CobblemonLuckySkyblock.LOGGER.warn("Surprise inconnue dans la config : {}", id);
                return;
            }
        }
        Rewards.cheer(level, ball);
        Show.notice(level.getServer().getPlayerList().getPlayers(), id.equals(CANDY_RAIN) ? NoticePayload.STAR : NoticePayload.BOLT,
                Component.translatable("surprise.cobblemonluckyskyblock." + id));
    }

    private static Draw wild(String species, int tier) {
        LuckyConfig.Tier settings = LuckyConfig.get().tiers.get(tier);
        int level = LuckyDraws.random().nextIntBetweenInclusive(settings.minLevel, settings.maxLevel);
        return new Draw(Draw.Kind.POKEMON, species, 1, level, false, false);
    }

    private static void tickFuses(ServerLevel level) {
        FUSES.removeIf(fuse -> {
            PokemonEntity electrode = fuse.electrode();
            if (electrode.level() != level) {
                return false;
            }
            if (electrode.isRemoved() || !electrode.getPokemon().isWild() || electrode.isBattling()) {
                return true; // capturé, tombé ou en combat : la mèche s'éteint
            }
            if (level.getGameTime() < fuse.explodesAt()) {
                level.sendParticles(ParticleTypes.SMOKE, electrode.getX(), electrode.getY() + 1, electrode.getZ(), 2, 0.1, 0.1, 0.1, 0.01);
                return false;
            }
            // Pousse et blesse, mais ne casse pas l'île : elle a coûté trop de casses.
            level.explode(electrode, electrode.getX(), electrode.getY(), electrode.getZ(), LuckyConfig.get().electrodePower, Level.ExplosionInteraction.NONE);
            electrode.discard();
            return true;
        });
    }
}
